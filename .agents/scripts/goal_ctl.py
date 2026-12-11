#!/usr/bin/env python3
"""Parallel multi-goal orchestration CLI for OMEN.

Subcommands:
  plan    - Validate authorization, DAG dependencies, write-prefix disjointness,
            and quota-aware dual-pool (Gemini + Claude) wave scheduling.
  spawn   - Create/reuse an isolated SHA-256 git worktree on work/<goal-id>
            with zero-copy read-only Client art staging when needed.
  verify  - Compute exact impacted local suites via Scripts/test_impact.py and
            execute them quietly via run_quiet_tests.py.
  merge   - Acquire exclusive flock, enforce deployment-trigger gate, rebase
            onto origin/main, run incremental re-test ONLY if main moved,
            guarded fast-forward push main, and optionally prune worktree.
  cleanup - Safely remove a clean temporary worktree.
"""
from __future__ import annotations

import argparse
import fcntl
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
REPO_ROOT_DEFAULT = SCRIPT_DIR.parent.parent
RUN_QUIET = SCRIPT_DIR.parent / "skills" / "omen-verify" / "scripts" / "run_quiet_tests.py"

sys.path.insert(0, str(SCRIPT_DIR))
import safety_gate  # noqa: E402


def parse_goal_file(path: Path) -> dict:
    text = path.read_text(encoding="utf-8")
    meta = {
        "id": path.stem,
        "path": str(path),
        "status": "Unknown",
        "priority": "P2",
        "branch": f"work/{path.stem.lower()}",
        "dependencies": [],
        "recommended_track": "",
        "write_prefixes": [],
        "conflicts_with": [],
    }

    def grab(label: str) -> str | None:
        m = re.search(rf"^\s*-\s*\*\*{re.escape(label)}:\*\*\s*(.+)$", text, re.MULTILINE)
        return m.group(1).strip() if m else None

    if val := grab("Goal ID"):
        meta["id"] = val.strip("` ")
    if val := grab("Status"):
        m = re.match(r"`?([A-Za-z-]+)`?", val)
        meta["status"] = m.group(1) if m else val
    if val := grab("Priority"):
        meta["priority"] = val.strip("` ")
    if val := grab("Branch"):
        meta["branch"] = val.strip("` ")
    if val := grab("Recommended Quota Track"):
        meta["recommended_track"] = val
    if val := grab("Dependencies"):
        deps = re.findall(r"OMEN-[A-Z0-9-]+", val)
        # Filter out explicitly marked "(complete)" or "(done)" dependencies.
        active_deps = []
        for dep in deps:
            if not re.search(rf"{re.escape(dep)}`?\s*\((?:complete|done)\)", val, re.IGNORECASE):
                active_deps.append(dep)
        meta["dependencies"] = active_deps
    if val := grab("Conflicts With (Serialize)"):
        meta["conflicts_with"] = re.findall(r"OMEN-[A-Z0-9-]+", val)

    # Parse bulleted Declared Write Prefixes block.
    lines = text.splitlines()
    in_prefixes = False
    for line in lines:
        if re.match(r"^\s*-\s*\*\*Declared Write Prefixes:\*\*", line):
            in_prefixes = True
            continue
        if in_prefixes:
            m = re.match(r"^\s{2,}-\s*`([^`]+)`", line)
            if m:
                meta["write_prefixes"].append(m.group(1).strip())
            elif line.strip().startswith("- **") or line.strip().startswith("#"):
                in_prefixes = False
    return meta


def parse_goals_index(root: Path) -> dict[str, dict]:
    index_path = root / "GOALS.md"
    statuses: dict[str, dict] = {}
    if not index_path.is_file():
        return statuses
    for line in index_path.read_text(encoding="utf-8").splitlines():
        if not line.startswith("| `OMEN-"):
            continue
        cells = [c.strip() for c in line.strip("|").split("|")]
        if len(cells) >= 4:
            row_info = {
                "priority": cells[1],
                "status": cells[2],
                "dependencies": cells[3],
            }
            for raw_id in re.findall(r"`([^`]+)`", cells[0]):
                gid = raw_id.strip()
                if not gid.startswith("OMEN-"):
                    gid = f"OMEN-{gid}"
                statuses[gid] = row_info
    return statuses


def prefixes_overlap(a: str, b: str) -> bool:
    na = a.strip().lstrip("./")
    nb = b.strip().lstrip("./")
    if not na or not nb:
        return False
    return na.startswith(nb) or nb.startswith(na)


def goals_conflict(ga: dict, gb: dict) -> list[str]:
    reasons: list[str] = []
    if gb["id"] in ga.get("conflicts_with", []) or ga["id"] in gb.get("conflicts_with", []):
        reasons.append("explicit-serialize")
    for pa in ga.get("write_prefixes", []):
        for pb in gb.get("write_prefixes", []):
            if prefixes_overlap(pa, pb):
                reasons.append(f"overlap({pa} <-> {pb})")
    return reasons


def read_quota_pools(usage_json_path: str | None = None) -> dict[str, dict[str, float]]:
    """Parse Antigravity quota pools from `agy usage --json` or a supplied JSON file.

    Returns dict like:
      {"gemini": {"five_hour": 85.0, "weekly": 70.0}, "claude": {"five_hour": 100.0, "weekly": 95.0}}
    Falls back gracefully to optimistic defaults when agy CLI is unavailable.
    """
    raw_data = None
    if usage_json_path:
        raw_data = json.loads(Path(usage_json_path).read_text(encoding="utf-8"))
    elif shutil.which("agy"):
        try:
            out = subprocess.check_output(
                ["agy", "usage", "--json"],
                stderr=subprocess.DEVNULL,
                timeout=8,
                text=True,
            )
            raw_data = json.loads(out)
        except (OSError, subprocess.SubprocessError, json.JSONDecodeError):
            raw_data = None

    pools = {
        "gemini": {"five_hour": 100.0, "weekly": 100.0, "source": "default"},
        "claude": {"five_hour": 100.0, "weekly": 100.0, "source": "default"},
    }
    if not raw_data:
        return pools

    entries = raw_data if isinstance(raw_data, list) else raw_data.get("quotas") or raw_data.get("limits") or []
    if isinstance(raw_data, dict) and ("gemini" in raw_data or "claude" in raw_data):
        for name in ("gemini", "claude"):
            if isinstance(raw_data.get(name), dict):
                entry = raw_data[name]
                pools[name] = {
                    "five_hour": float(entry.get("five_hour", entry.get("fiveHourRemaining", 100.0))),
                    "weekly": float(entry.get("weekly", entry.get("weeklyRemaining", 100.0))),
                    "source": "agy-usage",
                }
        return pools

    seen_keys: set[tuple[str, str]] = set()
    for item in entries:
        if not isinstance(item, dict):
            continue
        group = str(item.get("group") or item.get("modelGroup") or item.get("model") or "").lower()
        limit_name = str(item.get("limit") or item.get("window") or "").lower()
        rem = item.get("remainingPercent", item.get("remaining"))
        if rem is None:
            continue
        try:
            pct = float(str(rem).rstrip("%"))
        except ValueError:
            continue
        target = "claude" if "claude" in group else ("gemini" if "gemini" in group else None)
        if not target:
            continue
        pools[target]["source"] = "agy-usage"
        if "5" in limit_name or "five" in limit_name or "hour" in limit_name:
            key = (target, "five_hour")
            pools[target]["five_hour"] = min(pools[target]["five_hour"], pct) if key in seen_keys else pct
            seen_keys.add(key)
        elif "week" in limit_name:
            key = (target, "weekly")
            pools[target]["weekly"] = min(pools[target]["weekly"], pct) if key in seen_keys else pct
            seen_keys.add(key)
    return pools


def assign_quota_track(
    goal: dict,
    pools: dict[str, dict[str, float]],
    slot_idx: int,
    tier: str = "ultra",
    strategy: str = "max-work",
) -> dict:
    gid = goal["id"]
    primary_track = goal.get("recommended_track", "").split("(", 1)[0].strip().lower()
    is_heavy = gid in ("OMEN-ENGINE-001", "OMEN-EVENT-001") or "orchestrator" in primary_track
    is_light = "qa" in gid.lower() or "read-only" in goal.get("status", "").lower() or (
        "hydrogen" in primary_track and "cards" not in gid.lower()
    )
    g_ok = pools["gemini"]["five_hour"] >= 15.0 and pools["gemini"]["weekly"] >= 10.0
    c_ok = pools["claude"]["five_hour"] >= 15.0 and pools["claude"]["weekly"] >= 10.0

    # Balance across BOTH Gemini and Claude weekly + 5-hour pools so neither weekly cap sits idle.
    if g_ok and c_ok:
        g_score = min(pools["gemini"]["five_hour"], pools["gemini"]["weekly"])
        c_score = min(pools["claude"]["five_hour"], pools["claude"]["weekly"])
        if abs(g_score - c_score) >= 15.0:
            # Strongly favor the under-utilized pool on slot 0, alternate on subsequent slots.
            lead_pool = "gemini" if g_score > c_score else "claude"
            other_pool = "claude" if lead_pool == "gemini" else "gemini"
            preferred_pool = lead_pool if (slot_idx % 2 == 0) else other_pool
        else:
            preferred_pool = "gemini" if (slot_idx % 2 == 0) else "claude"
    elif g_ok:
        preferred_pool = "gemini"
    elif c_ok:
        preferred_pool = "claude"
    else:
        return {
            "pool": "wait-reset",
            "model": "pause-until-5h-reset",
            "subagent_tier": "inherit",
            "failover": "none (both pools <15% remaining)",
        }

    # Economy-first escalation ladder under max-work (even on Ultra): maximize completed goals per quota unit.
    high_planner = (strategy == "max-speed" and tier == "ultra")
    if preferred_pool == "gemini":
        if is_heavy:
            planner = "Neon High" if high_planner else "Neon Medium"
            model = f"Orchestrator ({planner} -> Hydrogen Medium)"
            subagent_tier = "pro" if high_planner else "inherit"
            failover = "Orchestrator (Claude Opus 5.5 -> Claude Sonnet 5.5)"
        elif is_light:
            model = "Gemini 4 Hydrogen (Low/Medium)"
            subagent_tier = "flash"
            failover = "Claude Sonnet 5.5"
        else:
            model = "Orchestrator (Neon Medium -> Hydrogen Medium)" if high_planner else "Gemini 4 Hydrogen (Medium)"
            subagent_tier = "inherit" if high_planner else "flash"
            failover = "Claude Sonnet 5.5"
    else:
        if is_heavy:
            model = "Orchestrator (Claude Opus 5.5 -> Claude Sonnet 5.5)"
            subagent_tier = "pro" if high_planner else "inherit"
            failover = "Orchestrator (Neon High -> Hydrogen Medium)" if high_planner else "Orchestrator (Neon Medium -> Hydrogen Medium)"
        elif is_light:
            model = "Claude Sonnet 5.5"
            subagent_tier = "flash"
            failover = "Gemini 4 Hydrogen (Low/Medium)"
        else:
            model = "Claude Sonnet 5.5"
            subagent_tier = "inherit" if high_planner else "flash"
            failover = "Gemini 4 Hydrogen (Medium)"

    return {
        "pool": preferred_pool,
        "model": model,
        "subagent_tier": subagent_tier,
        "failover": failover if (g_ok and c_ok) else "wait-for-5h-reset",
    }


def build_wave_plan(
    root: Path,
    goal_ids: list[str],
    pools: dict[str, dict[str, float]],
    allow_any: bool = False,
    tier: str = "ultra",
    strategy: str = "max-work",
    max_parallel_override: int | None = None,
) -> dict:
    index = parse_goals_index(root)
    goals: list[dict] = []
    errors: list[str] = []

    for gid in goal_ids:
        gpath = root / "goals" / f"{gid}.md"
        if not gpath.is_file():
            errors.append(f"{gid}: missing sharded file goals/{gid}.md")
            continue
        meta = parse_goal_file(gpath)
        status_norm = meta["status"].lower()
        if not allow_any and status_norm not in ("active", "resumed"):
            errors.append(f"{gid}: status '{meta['status']}' is not Active/Resumed (pass --allow-any to override)")
            continue
        # Check external incomplete dependencies.
        for dep in meta["dependencies"]:
            dep_row = index.get(dep, {})
            dep_status = dep_row.get("status", "").lower()
            if "complete" not in dep_status and dep not in goal_ids:
                errors.append(f"{gid}: blocked by incomplete dependency {dep} ({dep_row.get('status', 'unknown')})")
        goals.append(meta)

    if errors:
        return {"ok": False, "errors": errors, "pools": pools, "waves": []}

    # Under max-work on Ultra, cap at 3 disjoint goals/wave (4 under max-speed) to avoid rework & VM contention.
    base_max = 4 if (tier == "ultra" and strategy == "max-speed") else 3
    if pools["gemini"]["five_hour"] < 15.0 and pools["claude"]["five_hour"] < 15.0:
        max_per_wave = 1
    elif pools["gemini"]["five_hour"] < 25.0 and pools["claude"]["five_hour"] < 25.0:
        max_per_wave = 1 if strategy == "max-work" else 2
    elif pools["gemini"]["five_hour"] < 25.0 or pools["claude"]["five_hour"] < 25.0:
        max_per_wave = 2
    else:
        max_per_wave = base_max
    if max_parallel_override is not None:
        max_per_wave = max(1, max_parallel_override)

    remaining = list(goals)
    placed_ids: set[str] = set()
    waves: list[list[dict]] = []
    conflicts_report: list[str] = []

    while remaining:
        wave: list[dict] = []
        next_remaining: list[dict] = []
        for g in remaining:
            unmet_internal = [d for d in g["dependencies"] if d in goal_ids and d not in placed_ids]
            if unmet_internal or len(wave) >= max_per_wave:
                next_remaining.append(g)
                continue
            conflict_found = False
            for existing in wave:
                reasons = goals_conflict(g, existing)
                if reasons:
                    conflicts_report.append(f"{g['id']} <-> {existing['id']}: {', '.join(reasons)}")
                    conflict_found = True
                    break
            if conflict_found:
                next_remaining.append(g)
            else:
                wave.append(g)
        if not wave:
            return {
                "ok": False,
                "errors": ["Cyclic dependency detected among requested goals."],
                "pools": pools,
                "waves": [],
            }
        enriched_wave = []
        for idx, g in enumerate(wave):
            placed_ids.add(g["id"])
            enriched_wave.append({
                "id": g["id"],
                "branch": g["branch"],
                "priority": g["priority"],
                "write_prefixes": g["write_prefixes"],
                "allocation": assign_quota_track(g, pools, idx, tier=tier, strategy=strategy),
            })
        waves.append(enriched_wave)
        remaining = next_remaining

    return {
        "ok": True,
        "errors": [],
        "tier": tier,
        "strategy": strategy,
        "pools": pools,
        "max_parallel_per_wave": max_per_wave,
        "serialized_conflicts": conflicts_report,
        "waves": waves,
    }


def _git(cmd: list[str], cwd: Path, check: bool = True) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        ["git", *cmd],
        cwd=str(cwd),
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
        check=check,
    )


def spawn_worktree(
    root: Path,
    goal_id: str,
    base_ref: str = "origin/main",
    worktree_root: Path = Path("/tmp/omen-wt"),
    stage_client: bool = False,
) -> dict:
    gpath = root / "goals" / f"{goal_id}.md"
    branch = f"work/{goal_id.lower()}"
    prefixes: list[str] = []
    if gpath.is_file():
        meta = parse_goal_file(gpath)
        branch = meta["branch"]
        prefixes = meta["write_prefixes"]

    wt_dir = (worktree_root / goal_id.lower()).resolve()
    wt_dir.parent.mkdir(parents=True, exist_ok=True)

    # Resolve base ref (fallback to local HEAD if origin/main absent in local test repos).
    base_check = _git(["rev-parse", "--verify", base_ref], root, check=False)
    effective_base = base_ref if base_check.returncode == 0 else "HEAD"
    base_sha = _git(["rev-parse", effective_base], root).stdout.strip()

    if wt_dir.exists() and (wt_dir / ".git").exists():
        cur_branch = _git(["rev-parse", "--abbrev-ref", "HEAD"], wt_dir).stdout.strip()
        if cur_branch != branch:
            raise RuntimeError(f"Existing worktree {wt_dir} is on branch '{cur_branch}', expected '{branch}'")
    else:
        branch_exists = _git(["show-ref", "--verify", f"refs/heads/{branch}"], root, check=False).returncode == 0
        if branch_exists:
            _git(["worktree", "add", str(wt_dir), branch], root)
        else:
            _git(["worktree", "add", "-b", branch, str(wt_dir), effective_base], root)

    need_client_stage = stage_client or any(p.startswith("Client/") for p in prefixes)
    if need_client_stage and (wt_dir / "Client").is_dir():
        sys.path.insert(0, str(RUN_QUIET.parent))
        import run_quiet_tests  # noqa: E402
        run_quiet_tests.stage_client_assets_zero_copy(wt_dir)

    return {
        "goal_id": goal_id,
        "branch": branch,
        "worktree": str(wt_dir),
        "base_ref": effective_base,
        "base_sha": base_sha,
        "client_staged": need_client_stage,
    }


def compute_verification_plan(
    root: Path,
    changed_paths: list[str],
    narrow: str | None = None,
    client_suite: str | None = None,
    integration_scenario: str | None = None,
) -> dict:
    sys.path.insert(0, str(root / "Scripts"))
    import test_impact  # noqa: E402

    # Ignore zero-copy staged runtime asset mirrors under Client/assets/card-{data,images}/
    # unless tracked in git diff; staged copies are generated locally by run_quiet_tests.
    run_python = any(
        p.startswith(("Scripts/", ".agents/", "goals/")) or p in ("AGENTS.md", "GOALS.md")
        for p in changed_paths
    )
    run_protocol = any(
        p.startswith(("Server/src/main/proto/", "Client/src/proto/"))
        or p in ("Scripts/protocol_schema.py", "Scripts/test_protocol_schema.py")
        for p in changed_paths
    )
    server_paths = [
        p for p in test_impact.server_relevant_paths(changed_paths)
        if p.startswith(("Server/", "Guides/omen_cards.json")) or p == "Scripts/protocol_schema.py"
    ]
    run_server = bool(server_paths)
    server_tests = [narrow] if (narrow and run_server) else (test_impact.server_selection(server_paths, str(root)) if run_server else [])

    client_relevant = [p for p in test_impact.relevant_paths(changed_paths) if p.startswith(("Client/", "Guides/omen_cards.json", "Card Art/"))]
    if client_suite:
        client_suites = (client_suite,) if client_suite != "all" else test_impact.CLIENT
    else:
        client_suites = test_impact.client_selection(changed_paths) if client_relevant else ()

    integration_triggers = (
        "Server/src/main/proto/",
        "Client/src/proto/",
        "Client/src/GlobalScripts/",
        "Client/src/GameSocket.gd",
        "Client/src/ServerSocket.gd",
        "Client/src/Draft/DraftSocket.gd",
        "Client/tests/integration_smoke.",
        "Scripts/run_backend_integration.py",
    )
    run_integration = bool(integration_scenario) or any(
        p.startswith(integration_triggers)
        or p in test_impact.DRAFT_INTEGRATION_PATHS
        or p in test_impact.AI_INTEGRATION_PATHS
        for p in changed_paths
    ) or (run_server and bool(client_relevant))
    selected_integration = (
        integration_scenario
        if integration_scenario
        else (test_impact.integration_selection(changed_paths) if run_integration else None)
    )

    deploy_triggers = [p for p in changed_paths if safety_gate.is_deploy_trigger_path(p)]

    return {
        "changed_count": len(changed_paths),
        "python": run_python,
        "protocol": run_protocol,
        "server": run_server,
        "server_scope": "none" if not run_server else ("selective" if server_tests else "full"),
        "server_tests": server_tests,
        "client_scope": "none" if not client_suites else ("full" if tuple(client_suites) == test_impact.CLIENT else "selective"),
        "client_suites": list(client_suites),
        "integration": selected_integration,
        "deploy_triggers": deploy_triggers,
    }


def cmd_plan(args: argparse.Namespace) -> int:
    root = Path(args.root).resolve()
    pools = read_quota_pools(args.usage_json)
    plan = build_wave_plan(
        root,
        args.goals,
        pools,
        allow_any=args.allow_any,
        tier=args.tier,
        strategy=args.strategy,
        max_parallel_override=args.max_parallel,
    )
    if args.json:
        print(json.dumps(plan, indent=2))
        return 0 if plan["ok"] else 1
    if not plan["ok"]:
        for err in plan["errors"]:
            print(f"BLOCKED: {err}", file=sys.stderr)
        return 1
    print(
        f"QUOTA POOLS (tier={plan['tier']}, strategy={plan['strategy']}) | "
        f"gemini: 5h={pools['gemini']['five_hour']:.0f}% wk={pools['gemini']['weekly']:.0f}% "
        f"| claude: 5h={pools['claude']['five_hour']:.0f}% wk={pools['claude']['weekly']:.0f}% "
        f"| max_parallel={plan['max_parallel_per_wave']}"
    )
    if plan["serialized_conflicts"]:
        print("SERIALIZED CONFLICTS:")
        for c in plan["serialized_conflicts"]:
            print(f"  - {c}")
    for w_idx, wave in enumerate(plan["waves"], 1):
        print(f"WAVE {w_idx} ({len(wave)} parallel):")
        for item in wave:
            alloc = item["allocation"]
            print(
                f"  - {item['id']} [{item['branch']}] -> pool={alloc['pool']} | "
                f"model={alloc['model']} | subagent={alloc['subagent_tier']} | failover={alloc['failover']}"
            )
    return 0


def cmd_spawn(args: argparse.Namespace) -> int:
    root = Path(args.root).resolve()
    info = spawn_worktree(
        root=root,
        goal_id=args.goal,
        base_ref=args.base,
        worktree_root=Path(args.worktree_root),
        stage_client=args.stage_client,
    )
    if args.json:
        print(json.dumps(info, indent=2))
    else:
        print(
            f"SPAWNED | goal={info['goal_id']} | branch={info['branch']} "
            f"| cwd={info['worktree']} | base={info['base_sha'][:12]} | client_staged={info['client_staged']}"
        )
    return 0


def execute_verification_plan(cwd: Path, goal_id: str, vplan: dict, graphical: bool = False) -> int:
    rc = 0
    log_dir = Path(tempfile.gettempdir()) / "omen-verify-logs" / goal_id.lower()
    if vplan["python"]:
        r = subprocess.run(
            [sys.executable, str(RUN_QUIET), "python", "--root", str(cwd), "--log-file", str(log_dir / "python.log")]
        ).returncode
        rc = rc or r
    if vplan["protocol"]:
        r = subprocess.run(
            [sys.executable, str(RUN_QUIET), "protocol", "--root", str(cwd), "--log-file", str(log_dir / "protocol.log")]
        ).returncode
        rc = rc or r
    if vplan["server"]:
        cmd = [sys.executable, str(RUN_QUIET), "server", "--root", str(cwd), "--log-file", str(log_dir / "server.log")]
        if vplan["server_tests"]:
            cmd.extend(["--test", ",".join(vplan["server_tests"])])
        r = subprocess.run(cmd).returncode
        rc = rc or r
    if vplan["client_suites"]:
        for suite in vplan["client_suites"]:
            cmd = [
                sys.executable,
                str(RUN_QUIET),
                "client",
                "--root",
                str(cwd),
                "--suite",
                suite,
                "--log-file",
                str(log_dir / f"client-{suite}.log"),
            ]
            if graphical:
                cmd.append("--graphical")
            r = subprocess.run(cmd).returncode
            rc = rc or r
    if vplan["integration"]:
        r = subprocess.run(
            [
                sys.executable,
                str(RUN_QUIET),
                "integration",
                "--root",
                str(cwd),
                "--scenario",
                vplan["integration"],
                "--log-file",
                str(log_dir / "integration.log"),
            ]
        ).returncode
        rc = rc or r
    return rc


def cmd_verify(args: argparse.Namespace) -> int:
    cwd = Path(args.cwd).resolve()
    base_check = _git(["rev-parse", "--verify", args.base], cwd, check=False)
    effective_base = args.base if base_check.returncode == 0 else "HEAD~1"
    diff_out = _git(["diff", "--name-only", f"{effective_base}...HEAD"], cwd, check=False).stdout
    untracked = _git(["status", "--porcelain"], cwd, check=False).stdout
    changed = [line.strip() for line in diff_out.splitlines() if line.strip()]
    for line in untracked.splitlines():
        if len(line) > 3:
            status = line[:2]
            p = line[3:].strip().split(" -> ")[-1]
            if status == "??" and p.startswith(("Client/assets/card-data/", "Client/assets/card-images/")):
                continue
            if p and p not in changed:
                changed.append(p)

    vplan = compute_verification_plan(
        cwd,
        changed,
        narrow=args.narrow,
        client_suite=args.client_suite,
        integration_scenario=args.integration_scenario,
    )
    if args.dry_run:
        print(json.dumps(vplan, indent=2))
        return 0

    rc = execute_verification_plan(cwd, args.goal, vplan, graphical=args.graphical)
    if vplan["deploy_triggers"]:
        print(f"DEPLOY_TRIGGER_WARNING | paths={','.join(vplan['deploy_triggers'])}")
    print(f"VERIFY_COMPLETE | goal={args.goal} | status={'PASS' if rc == 0 else 'FAIL'} | changed={vplan['changed_count']}")
    return rc


def cmd_merge(args: argparse.Namespace) -> int:
    root = Path(args.root).resolve()
    branch = f"work/{args.goal.lower()}"
    gpath = root / "goals" / f"{args.goal}.md"
    if gpath.is_file():
        branch = parse_goal_file(gpath)["branch"]

    lock_path = Path(args.lock_file)
    lock_path.parent.mkdir(parents=True, exist_ok=True)
    with lock_path.open("w", encoding="utf-8") as lock_fh:
        fcntl.flock(lock_fh.fileno(), fcntl.LOCK_EX)
        _git(["fetch", args.remote, args.main_branch], root)
        remote_main = f"{args.remote}/{args.main_branch}"
        expected_main_sha = _git(["rev-parse", remote_main], root).stdout.strip()

        changed = [
            line.strip()
            for line in _git(["diff", "--name-only", f"{remote_main}...{branch}"], root).stdout.splitlines()
            if line.strip()
        ]
        triggers = [p for p in changed if safety_gate.is_deploy_trigger_path(p)]
        if triggers and not args.allow_deploy_trigger:
            print(
                f"HALT_DEPLOY_TRIGGER | goal={args.goal} | paths={','.join(triggers)} "
                "| Explicit user approval required before merging to main.",
                file=sys.stderr,
            )
            return 2

        merge_base = _git(["merge-base", remote_main, branch], root).stdout.strip()
        main_advanced = (args.verified_base and args.verified_base != expected_main_sha) or (merge_base != expected_main_sha)

        wt_path = (Path(args.worktree_root) / args.goal.lower()).resolve()
        if main_advanced:
            rebase_cwd = wt_path if wt_path.is_dir() else root
            if merge_base != expected_main_sha:
                if rebase_cwd == root:
                    _git(["checkout", branch], root)
                rb = _git(["rebase", remote_main], rebase_cwd, check=False)
                if rb.returncode != 0:
                    _git(["rebase", "--abort"], rebase_cwd, check=False)
                    print(f"MERGE_CONFLICT | goal={args.goal} | Rebase onto {remote_main} failed; aborted cleanly.", file=sys.stderr)
                    return 3
            if args.retest_on_advance:
                intervening = [
                    line.strip()
                    for line in _git(["diff", "--name-only", f"{merge_base}..{expected_main_sha}"], root).stdout.splitlines()
                    if line.strip()
                ]
                union_paths = sorted(set(changed) | set(intervening))
                vplan = compute_verification_plan(rebase_cwd, union_paths)
                retest_rc = execute_verification_plan(rebase_cwd, args.goal, vplan)
                if retest_rc != 0:
                    print(f"MERGE_RETEST_FAILED | goal={args.goal} | rc={retest_rc}", file=sys.stderr)
                    return retest_rc

        if _git(["rev-parse", "--abbrev-ref", "HEAD"], root).stdout.strip() != args.main_branch:
            _git(["checkout", args.main_branch], root)
        _git(["merge", "--ff-only", remote_main], root)
        _git(["merge", "--ff-only", branch], root)
        new_main_sha = _git(["rev-parse", "HEAD"], root).stdout.strip()

        if not args.skip_push:
            _git(
                ["push", f"--force-with-lease=refs/heads/{args.main_branch}:{expected_main_sha}", args.remote, args.main_branch],
                root,
            )

        if args.cleanup and wt_path.is_dir():
            _git(["worktree", "remove", "--force", str(wt_path)], root)

        print(
            f"MERGED | goal={args.goal} | branch={branch} | old_main={expected_main_sha[:12]} "
            f"| new_main={new_main_sha[:12]} | main_advanced={main_advanced} | pushed={not args.skip_push}"
        )
        return 0


def cmd_cleanup(args: argparse.Namespace) -> int:
    root = Path(args.root).resolve()
    wt_dir = (Path(args.worktree_root) / args.goal.lower()).resolve()
    if not wt_dir.exists():
        print(f"CLEANUP_SKIP | goal={args.goal} | worktree not present: {wt_dir}")
        return 0
    dirty = _git(["status", "--porcelain"], wt_dir).stdout.strip()
    if dirty and not args.force:
        print(f"CLEANUP_REFUSED | dirty worktree: {wt_dir} (pass --force to override)", file=sys.stderr)
        return 1
    cmd = ["worktree", "remove"]
    if args.force:
        cmd.append("--force")
    cmd.append(str(wt_dir))
    _git(cmd, root)
    print(f"CLEANED | goal={args.goal} | removed={wt_dir}")
    return 0


def build_parser() -> argparse.ArgumentParser:
    p = argparse.ArgumentParser(description="OMEN parallel multi-goal orchestration CLI.")
    sub = p.add_subparsers(dest="cmd", required=True)

    pp = sub.add_parser("plan", help="Validate independence, write scopes, and dual-pool quota waves.")
    pp.add_argument("goals", nargs="+", help="Goal IDs (e.g. OMEN-ENGINE-001 OMEN-CARDS-001 OMEN-ART-QA-002).")
    pp.add_argument("--root", default=str(REPO_ROOT_DEFAULT))
    pp.add_argument("--usage-json", default=None, help="Optional JSON snapshot overriding `agy usage --json`.")
    pp.add_argument("--tier", choices=("ultra", "pro"), default="ultra", help="Antigravity subscription tier (default: ultra).")
    pp.add_argument("--strategy", choices=("max-work", "max-speed"), default="max-work", help="Optimization target (default: max-work).")
    pp.add_argument("--max-parallel", type=int, default=None, help="Optional explicit cap on parallel goals per wave.")
    pp.add_argument("--allow-any", action="store_true", help="Include Planned/non-Active goals when planning.")
    pp.add_argument("--json", action="store_true")

    ps = sub.add_parser("spawn", help="Create isolated SHA-256 git worktree for a goal.")
    ps.add_argument("goal", help="Goal ID.")
    ps.add_argument("--root", default=str(REPO_ROOT_DEFAULT))
    ps.add_argument("--base", default="origin/main")
    ps.add_argument("--worktree-root", default="/tmp/omen-wt")
    ps.add_argument("--stage-client", action="store_true")
    ps.add_argument("--json", action="store_true")

    pv = sub.add_parser("verify", help="Run impact-selected quiet local verification in a worktree.")
    pv.add_argument("goal", help="Goal ID.")
    pv.add_argument("--cwd", default=str(REPO_ROOT_DEFAULT))
    pv.add_argument("--base", default="origin/main")
    pv.add_argument("--narrow", default=None, help="Specific JUnit test selector during diagnosis.")
    pv.add_argument("--client-suite", default=None, help="Specific Client suite selector (or 'all') during diagnosis.")
    pv.add_argument("--integration-scenario", choices=("full", "draft", "ai", "pvp"), default=None, help="Specific backend integration scenario override.")
    pv.add_argument("--graphical", action="store_true")
    pv.add_argument("--dry-run", action="store_true")

    pm = sub.add_parser("merge", help="Serialized flock merge gate from goal branch into main.")
    pm.add_argument("goal", help="Goal ID.")
    pm.add_argument("--root", default=str(REPO_ROOT_DEFAULT))
    pm.add_argument("--remote", default="origin")
    pm.add_argument("--main-branch", default="main")
    pm.add_argument("--lock-file", default="/tmp/omen-merge.lock")
    pm.add_argument("--worktree-root", default="/tmp/omen-wt")
    pm.add_argument("--verified-base", default=None)
    pm.add_argument("--allow-deploy-trigger", action="store_true")
    pm.add_argument("--retest-on-advance", action="store_true")
    pm.add_argument("--skip-push", action="store_true")
    pm.add_argument("--cleanup", action="store_true")

    pc = sub.add_parser("cleanup", help="Remove a clean temporary goal worktree.")
    pc.add_argument("goal", help="Goal ID.")
    pc.add_argument("--root", default=str(REPO_ROOT_DEFAULT))
    pc.add_argument("--worktree-root", default="/tmp/omen-wt")
    pc.add_argument("--force", action="store_true")
    return p


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    return {
        "plan": cmd_plan,
        "spawn": cmd_spawn,
        "verify": cmd_verify,
        "merge": cmd_merge,
        "cleanup": cmd_cleanup,
    }[args.cmd](args)


if __name__ == "__main__":
    raise SystemExit(main())
