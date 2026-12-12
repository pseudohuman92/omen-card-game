"""Consolidated unit & integration tests for OMEN's parallel Antigravity infrastructure.

Verifies:
  1. Compact root AGENTS.md (<8 KB, zero truncation) and thin GOALS.md (<8 KB) + valid sharded goals/*.md.
  2. Valid .agents/hooks.json, declarative .agents/agents/*.md, and .agents/skills/*/SKILL.md schemas.
  3. Zero-token PreToolUse safety_gate.py rules (deploy, force-push, destructive git, retired CI, main deploy triggers).
  4. Low-token query_specs.py card JSON lookup, filtering, TOC, bounded section extraction, and grep.
  5. Quiet local verification parsers and generic command wrapper in run_quiet_tests.py.
  6. Parallel goal_ctl.py: DAG/conflict wave planning, dual-pool quota routing/throttling,
     real SHA-256 git worktree spawn, verification plan computation, serialized flock merge gate,
     deployment-trigger halting, and clean worktree removal.
"""
from __future__ import annotations

import json
import re
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
AGENTS_DIR = REPO_ROOT / ".agents"

sys.path.insert(0, str(AGENTS_DIR / "scripts"))
sys.path.insert(0, str(AGENTS_DIR / "skills" / "omen-spec-lookup" / "scripts"))
sys.path.insert(0, str(AGENTS_DIR / "skills" / "omen-verify" / "scripts"))

import goal_ctl  # noqa: E402
import query_specs  # noqa: E402
import run_quiet_tests  # noqa: E402
import safety_gate  # noqa: E402


VALID_SUBAGENT_TOOLS = frozenset(("view_file", "replace_file_content", "write_to_file", "run_command", "send_message"))


def _git(args: list[str], cwd: Path) -> str:
    proc = subprocess.run(
        ["git", *args],
        cwd=str(cwd),
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
        check=True,
    )
    return proc.stdout.strip()


def _init_sha256_repo_with_origin(tmp: Path) -> tuple[Path, Path]:
    bare = tmp / "origin.git"
    work = tmp / "repo"
    bare.mkdir()
    work.mkdir()
    _git(["init", "--bare", "--object-format=sha256", "-b", "main"], bare)
    _git(["init", "--object-format=sha256", "-b", "main"], work)
    _git(["config", "user.name", "OMEN Test"], work)
    _git(["config", "user.email", "test@omen.local"], work)
    _git(["remote", "add", "origin", str(bare)], work)

    (work / "README.md").write_text("# OMEN Test Repo\n", encoding="utf-8")
    (work / "goals").mkdir()
    (work / "goals" / "OMEN-TEST-001.md").write_text(
        "# Goal: OMEN-TEST-001\n"
        "- **Goal ID:** `OMEN-TEST-001`\n"
        "- **Status:** `Active`\n"
        "- **Priority:** `P1`\n"
        "- **Branch:** `work/omen-test-001`\n"
        "- **Dependencies:** None\n"
        "- **Declared Write Prefixes:**\n"
        "  - `goals/OMEN-TEST-001.md`\n"
        "  - `src_a/`\n",
        encoding="utf-8",
    )
    _git(["add", "."], work)
    _git(["commit", "-m", "Initial commit"], work)
    _git(["push", "-u", "origin", "main"], work)
    return bare, work


class CustomizationLayoutTests(unittest.TestCase):
    def test_root_agents_and_goals_stay_under_size_budget(self):
        agents_bytes = (REPO_ROOT / "AGENTS.md").stat().st_size
        goals_bytes = (REPO_ROOT / "GOALS.md").stat().st_size
        self.assertLess(agents_bytes, 8000, f"AGENTS.md ({agents_bytes} B) exceeded 8 KB budget")
        self.assertLess(goals_bytes, 8000, f"GOALS.md ({goals_bytes} B) exceeded 8 KB budget")
        # Confirm archives contain the verbatim snapshots.
        self.assertIn("pre-compaction", (REPO_ROOT / "AGENTS_HISTORY.md").read_text(encoding="utf-8"))
        self.assertIn("pre-sharding at 3c71ef3", (REPO_ROOT / "GOALS_HISTORY.md").read_text(encoding="utf-8"))

    def test_active_goals_have_valid_sharded_files(self):
        index = goal_ctl.parse_goals_index(REPO_ROOT)
        active_ids = [
            gid for gid, row in index.items()
            if "active" in row["status"].lower() or "resumed" in row["status"].lower()
        ]
        sharded_files = sorted((REPO_ROOT / "goals").glob("OMEN-*.md"))
        self.assertGreaterEqual(len(sharded_files), 4)
        for gid in active_ids:
            gpath = REPO_ROOT / "goals" / f"{gid}.md"
            self.assertTrue(gpath.is_file(), f"Missing sharded goal file {gpath}")
        for gpath in sharded_files:
            meta = goal_ctl.parse_goal_file(gpath)
            self.assertEqual(meta["id"], gpath.stem)
            self.assertTrue(meta["branch"].startswith("work/"))
            self.assertTrue(meta["write_prefixes"], f"{gpath.stem} missing Declared Write Prefixes")

    def test_hooks_json_schema_and_target_script(self):
        hooks = json.loads((AGENTS_DIR / "hooks.json").read_text(encoding="utf-8"))
        self.assertIn("omen-safety-and-efficiency-gate", hooks)
        pre = hooks["omen-safety-and-efficiency-gate"]["PreToolUse"]
        self.assertEqual(pre[0]["matcher"], "run_command")
        cmd = pre[0]["hooks"][0]["command"]
        self.assertIn("./scripts/safety_gate.py", cmd)
        self.assertTrue((AGENTS_DIR / "scripts" / "safety_gate.py").is_file())

    def test_custom_subagents_and_skills_frontmatter(self):
        for name, expected_model in (("omen-scout.md", "flash"), ("omen-goal-worker.md", "inherit")):
            text = (AGENTS_DIR / "agents" / name).read_text(encoding="utf-8")
            self.assertTrue(text.startswith("---\n"))
            fm = text.split("---\n", 2)[1]
            self.assertIn(f"model: {expected_model}", fm)
            tools = re.findall(r"^\s*-\s*([a-z_]+)\s*$", fm.split("tools:", 1)[1].split("subagent:", 1)[0], re.MULTILINE)
            self.assertTrue(tools)
            for tool in tools:
                self.assertIn(tool, VALID_SUBAGENT_TOOLS, f"Unexpected tool name '{tool}' in {name}")
            skills = re.findall(r"skills/([a-z0-9-]+)", fm)
            for skill in skills:
                self.assertTrue((AGENTS_DIR / "skills" / skill / "SKILL.md").is_file())

        for skill_name in ("omen-spec-lookup", "omen-verify", "omen-goal-worker", "omen-parallel-dispatch"):
            skill_md = (AGENTS_DIR / "skills" / skill_name / "SKILL.md").read_text(encoding="utf-8")
            self.assertIn(f"name: {skill_name}", skill_md)
            self.assertIn("description:", skill_md)

    def test_pages_workflow_uses_ubuntu_latest_auto_push_and_desktop_stays_manual(self):
        pages_yml = (REPO_ROOT / ".github" / "workflows" / "pages.yml").read_text(encoding="utf-8")
        self.assertIn("runs-on: ubuntu-latest", pages_yml)
        self.assertNotIn("self-hosted", pages_yml)
        self.assertIn("push:", pages_yml)
        self.assertIn("workflow_dispatch:", pages_yml)
        self.assertIn("git init --object-format=sha256", pages_yml)
        self.assertIn("Website/check-site.py", pages_yml)
        self.assertIn("Website/smoke-test.cjs", pages_yml)
        self.assertIn("actions/upload-pages-artifact@v3", pages_yml)
        self.assertIn("actions/deploy-pages@v4", pages_yml)
        for manual_wf in ("desktop-exports.yml", "desktop-native-smoke.yml"):
            wf_path = REPO_ROOT / ".github" / "workflows" / manual_wf
            if wf_path.is_file():
                wf_text = wf_path.read_text(encoding="utf-8")
                self.assertIn("workflow_dispatch:", wf_text)
                self.assertNotRegex(wf_text, r"(?m)^\s+push:\s*$")


class SafetyGateTests(unittest.TestCase):
    def test_blocks_deploy_scripts_but_allows_help_and_inspection(self):
        for cmd in (
            "./Scripts/deploy-ec2.sh",
            "bash Scripts/deploy-godot-web.sh --prod",
            "sh Scripts/deploy-itch.sh",
        ):
            res = safety_gate.evaluate_command(cmd)
            self.assertEqual(res.get("decision"), "deny", f"Expected deny for: {cmd}")

        for ok_cmd in (
            "./Scripts/deploy-ec2.sh --help",
            "cat Scripts/deploy-ec2.sh",
            "rg deploy-ec2.sh AGENTS.md",
        ):
            self.assertEqual(safety_gate.evaluate_command(ok_cmd), {}, f"Unexpected block for: {ok_cmd}")

    def test_blocks_destructive_git_and_allows_guarded_lease_push(self):
        for cmd in (
            "git push --force origin main",
            "git push -f origin work/foo",
            "git reset --hard HEAD~1",
            "git clean -fd",
            "git clean -xfd",
        ):
            res = safety_gate.evaluate_command(cmd)
            self.assertEqual(res.get("decision"), "deny", f"Expected deny for: {cmd}")

        for ok_cmd in (
            "git push --force-with-lease=refs/heads/work/foo:abc origin work/foo",
            "git push -u origin work/omen-engine-001",
            "git status -sb",
        ):
            self.assertEqual(safety_gate.evaluate_command(ok_cmd), {}, f"Unexpected block for: {ok_cmd}")

    def test_blocks_retired_ci_polling(self):
        for cmd in (
            "git fetch origin runner-reports",
            "gh run watch 123456",
            "gh workflow run server-tests.yml",
        ):
            res = safety_gate.evaluate_command(cmd)
            self.assertEqual(res.get("decision"), "deny", f"Expected deny for: {cmd}")

        self.assertEqual(safety_gate.evaluate_command("rg runner-reports AGENTS.md"), {})

    def test_force_ask_on_main_push_touching_deploy_triggers(self):
        with tempfile.TemporaryDirectory() as td:
            _, work = _init_sha256_repo_with_origin(Path(td))
            # Non-deploy commit on main -> allowed by hook.
            (work / "README.md").write_text("updated\n", encoding="utf-8")
            _git(["add", "README.md"], work)
            _git(["commit", "-m", "Doc update"], work)
            self.assertEqual(safety_gate.evaluate_command("git push origin main", str(work)), {})

            # Deploy-trigger commit touching Website/ -> force_ask on push to main.
            (work / "Website").mkdir()
            (work / "Website" / "index.html").write_text("<h1>Hi</h1>\n", encoding="utf-8")
            _git(["add", "Website/index.html"], work)
            _git(["commit", "-m", "Website change"], work)
            res = safety_gate.evaluate_command("git push origin main", str(work))
            self.assertEqual(res.get("decision"), "force_ask")
            self.assertIn("Website/index.html", res.get("reason", ""))

            # Pushing to a non-main goal branch is NOT blocked by main deploy-trigger check.
            self.assertEqual(safety_gate.evaluate_command("git push origin work/website-preview", str(work)), {})

    def test_cli_stdin_stdout_protojson_contract(self):
        payload = json.dumps({
            "toolCall": {"id": "t1", "name": "run_command", "args": {"CommandLine": "git push --force origin main"}},
            "cwd": str(REPO_ROOT),
        })
        proc = subprocess.run(
            [sys.executable, str(AGENTS_DIR / "scripts" / "safety_gate.py")],
            input=payload,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            text=True,
            check=True,
        )
        out = json.loads(proc.stdout)
        self.assertEqual(out["decision"], "deny")
        self.assertIn("reason", out)


class SpecLookupTests(unittest.TestCase):
    def test_card_lookup_by_id_name_and_missing(self):
        cards = query_specs.load_cards(REPO_ROOT)
        self.assertEqual(len(cards), 272)
        found, missing = query_specs.lookup_cards(cards, ["base.AlphaPredator", "Total Insurrection", "NonExistentCardXYZ"])
        ids = [c["id"] for c in found]
        self.assertIn("base.AlphaPredator", ids)
        self.assertIn("base.TotalInsurrection", ids)
        self.assertEqual(missing, ["NonExistentCardXYZ"])
        compact = query_specs.format_card_compact(found[0])
        self.assertLess(len(compact), 600)

    def test_card_filter_and_guide_section_bounds(self):
        cards = query_specs.load_cards(REPO_ROOT)
        fast_actions = query_specs.filter_cards(cards, card_type="Action", supertype="Fast")
        self.assertGreater(len(fast_actions), 0)
        for c in fast_actions:
            self.assertIn("Fast", c.get("supertypes") or [])

        rules_path = query_specs.resolve_guide(REPO_ROOT, "rules")
        toc = query_specs.extract_toc(rules_path, max_depth=2)
        self.assertGreater(len(toc), 3)
        sec = query_specs.extract_sections(rules_path, "Transform", max_bytes=2000)
        self.assertIn("Transform", sec)
        self.assertLessEqual(len(sec.encode("utf-8")), 2300)


class QuietRunnerTests(unittest.TestCase):
    def test_maven_pass_and_fail_parsing(self):
        pass_log = (
            "[INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0 - in com.visitor.A\n"
            "[INFO] Results:\n"
            "[INFO] Tests run: 1223, Failures: 0, Errors: 0, Skipped: 0\n"
            "[INFO] BUILD SUCCESS\n"
        )
        parsed = run_quiet_tests.parse_maven_output(pass_log)
        self.assertEqual(parsed["summary"], {"tests": 1223, "failures": 0, "errors": 0, "skipped": 0})
        self.assertEqual(parsed["diagnostics"], [])

        fail_log = (
            "[ERROR] Failures:\n"
            "[ERROR]   DeckTest.testInvalid:42 expected:<1> but was:<2>\n"
            "[INFO] Tests run: 10, Failures: 1, Errors: 0, Skipped: 0\n"
            "[INFO] BUILD FAILURE\n"
        )
        parsed_fail = run_quiet_tests.parse_maven_output(fail_log)
        self.assertEqual(parsed_fail["summary"]["failures"], 1)
        self.assertTrue(any("DeckTest.testInvalid" in line for line in parsed_fail["diagnostics"]))

    def test_python_unittest_parser_and_generic_cmd(self):
        out = "test_a ... ok\nFAIL: test_b\nAssertionError: boom\nRan 5 tests in 0.12s\nFAILED (failures=1)\n"
        parsed = run_quiet_tests.parse_python_unittest_output(out)
        self.assertEqual(parsed["summary"], {"tests": 5, "failures": 1, "errors": 0, "skipped": 0})
        self.assertTrue(any("AssertionError: boom" in line for line in parsed["diagnostics"]))

        with tempfile.TemporaryDirectory() as td:
            log_file = Path(td) / "cmd.log"
            rc = run_quiet_tests.main(["cmd", "--cwd", td, "--log-file", str(log_file), "--", sys.executable, "-c", "print('hello')"])
            self.assertEqual(rc, 0)
            self.assertIn("hello", log_file.read_text(encoding="utf-8"))


class GoalCtlTests(unittest.TestCase):
    def test_wave_planner_serializes_overlapping_core_and_parallelizes_disjoint(self):
        pools = {
            "gemini": {"five_hour": 90.0, "weekly": 80.0, "source": "test"},
            "claude": {"five_hour": 100.0, "weekly": 95.0, "source": "test"},
        }
        # Completed goals are blocked unless allow_any=True.
        gated = goal_ctl.build_wave_plan(REPO_ROOT, ["OMEN-ART-QA-002"], pools, allow_any=False)
        self.assertFalse(gated["ok"])
        plan = goal_ctl.build_wave_plan(
            REPO_ROOT,
            ["OMEN-ENGINE-001", "OMEN-EVENT-001", "OMEN-CARDS-001", "OMEN-ART-QA-002"],
            pools,
            allow_any=True,
        )
        self.assertTrue(plan["ok"], plan["errors"])
        # ENGINE-001 and EVENT-001 overlap on Server/.../game/ -> must NOT share a wave.
        for wave in plan["waves"]:
            ids = {item["id"] for item in wave}
            self.assertFalse({"OMEN-ENGINE-001", "OMEN-EVENT-001"}.issubset(ids))
        # Wave 1 schedules ENGINE-001, CARDS-001, and ART-QA-002 concurrently across both pools.
        self.assertEqual(len(plan["waves"]), 2)
        wave1_by_id = {item["id"]: item for item in plan["waves"][0]}
        self.assertEqual(set(wave1_by_id.keys()), {"OMEN-ENGINE-001", "OMEN-CARDS-001", "OMEN-ART-QA-002"})
        self.assertNotIn("Orchestrator", wave1_by_id["OMEN-CARDS-001"]["allocation"]["model"])
        self.assertEqual({item["allocation"]["pool"] for item in plan["waves"][0]}, {"gemini", "claude"})
        self.assertEqual([item["id"] for item in plan["waves"][1]], ["OMEN-EVENT-001"])

    def test_quota_throttling_and_single_pool_failover(self):
        low_gemini = {
            "gemini": {"five_hour": 5.0, "weekly": 60.0, "source": "test"},
            "claude": {"five_hour": 85.0, "weekly": 90.0, "source": "test"},
        }
        plan = goal_ctl.build_wave_plan(REPO_ROOT, ["OMEN-ENGINE-001", "OMEN-ART-QA-002"], low_gemini, allow_any=True)
        self.assertTrue(plan["ok"])
        self.assertEqual(plan["max_parallel_per_wave"], 2)
        for wave in plan["waves"]:
            for item in wave:
                self.assertEqual(item["allocation"]["pool"], "claude")

        both_low = {
            "gemini": {"five_hour": 10.0, "weekly": 40.0, "source": "test"},
            "claude": {"five_hour": 10.0, "weekly": 40.0, "source": "test"},
        }
        plan_low = goal_ctl.build_wave_plan(REPO_ROOT, ["OMEN-ART-QA-002"], both_low, allow_any=True)
        self.assertEqual(plan_low["max_parallel_per_wave"], 1)
        self.assertEqual(plan_low["waves"][0][0]["allocation"]["pool"], "wait-reset")

    def test_weekly_balanced_pool_routing_and_max_work_economy_ladder(self):
        # When Gemini weekly headroom lags Claude by >=15%, slot 0 routes to Claude first
        # so both Ultra weekly budgets deliver maximum total work.
        skewed = {
            "gemini": {"five_hour": 95.0, "weekly": 45.0, "source": "test"},
            "claude": {"five_hour": 90.0, "weekly": 95.0, "source": "test"},
        }
        plan = goal_ctl.build_wave_plan(
            REPO_ROOT,
            ["OMEN-ENGINE-001", "OMEN-CARDS-001", "OMEN-ART-QA-002"],
            skewed,
            allow_any=True,
            tier="ultra",
            strategy="max-work",
        )
        self.assertTrue(plan["ok"])
        self.assertEqual(plan["strategy"], "max-work")
        self.assertEqual(plan["max_parallel_per_wave"], 3)
        w1 = plan["waves"][0]
        self.assertEqual(w1[0]["allocation"]["pool"], "claude")
        self.assertEqual(w1[0]["allocation"]["subagent_tier"], "inherit")
        # Economy-first ladder: CARDS-001 uses Hydrogen/Sonnet + flash subagent (not Orchestrator High).
        self.assertEqual(w1[1]["allocation"]["pool"], "gemini")
        self.assertIn("Hydrogen", w1[1]["allocation"]["model"])
        self.assertEqual(w1[1]["allocation"]["subagent_tier"], "flash")
        self.assertEqual(w1[2]["allocation"]["subagent_tier"], "flash")

        # Contrast with max-speed on Ultra (allows 4-way wave & Neon High planner).
        fast_plan = goal_ctl.build_wave_plan(
            REPO_ROOT,
            ["OMEN-ENGINE-001"],
            {"gemini": {"five_hour": 100.0, "weekly": 100.0}, "claude": {"five_hour": 100.0, "weekly": 100.0}},
            allow_any=True,
            tier="ultra",
            strategy="max-speed",
        )
        self.assertEqual(fast_plan["max_parallel_per_wave"], 4)
        self.assertIn("Neon High", fast_plan["waves"][0][0]["allocation"]["model"])

    def test_usage_json_parser(self):
        with tempfile.TemporaryDirectory() as td:
            ufile = Path(td) / "usage.json"
            ufile.write_text(
                json.dumps({
                    "quotas": [
                        {"group": "Gemini Models", "limit": "5-hour", "remainingPercent": 42},
                        {"group": "Gemini Models", "limit": "weekly", "remainingPercent": 65},
                        {"group": "Claude Models", "limit": "5-hour", "remainingPercent": 98},
                        {"group": "Claude Models", "limit": "weekly", "remainingPercent": 91},
                    ]
                }),
                encoding="utf-8",
            )
            pools = goal_ctl.read_quota_pools(str(ufile))
            self.assertEqual(pools["gemini"]["five_hour"], 42.0)
            self.assertEqual(pools["gemini"]["weekly"], 65.0)
            self.assertEqual(pools["claude"]["five_hour"], 98.0)
            self.assertEqual(pools["claude"]["weekly"], 91.0)

    def test_sha256_worktree_spawn_merge_deploy_gate_and_cleanup(self):
        with tempfile.TemporaryDirectory() as td:
            tmp = Path(td)
            bare, work = _init_sha256_repo_with_origin(tmp)
            wt_root = tmp / "wt"
            lock_file = tmp / "merge.lock"

            info = goal_ctl.spawn_worktree(work, "OMEN-TEST-001", base_ref="origin/main", worktree_root=wt_root)
            wt_dir = Path(info["worktree"])
            self.assertTrue(wt_dir.is_dir())
            self.assertEqual(_git(["rev-parse", "--abbrev-ref", "HEAD"], wt_dir), "work/omen-test-001")
            self.assertEqual(_git(["rev-parse", "--show-object-format"], wt_dir), "sha256")

            # Commit a non-deploy change in the isolated worktree.
            (wt_dir / "src_a").mkdir()
            (wt_dir / "src_a" / "feature.txt").write_text("ok\n", encoding="utf-8")
            _git(["add", "src_a/feature.txt"], wt_dir)
            _git(["commit", "-m", "Add feature"], wt_dir)

            # Merge cleanly to origin/main and remove worktree.
            rc = goal_ctl.main([
                "merge", "OMEN-TEST-001",
                "--root", str(work),
                "--worktree-root", str(wt_root),
                "--lock-file", str(lock_file),
                "--verified-base", info["base_sha"],
                "--cleanup",
            ])
            self.assertEqual(rc, 0)
            self.assertFalse(wt_dir.exists())
            self.assertTrue((work / "src_a" / "feature.txt").is_file())
            self.assertEqual(_git(["rev-parse", "main"], work), _git(["rev-parse", "main"], bare))

            # Now test deploy-trigger halt on a second branch touching Website/.
            (work / "goals" / "OMEN-TEST-DEPLOY.md").write_text(
                "# Goal: OMEN-TEST-DEPLOY\n"
                "- **Goal ID:** `OMEN-TEST-DEPLOY`\n"
                "- **Status:** `Active`\n"
                "- **Branch:** `work/omen-test-deploy`\n"
                "- **Declared Write Prefixes:**\n"
                "  - `Website/`\n",
                encoding="utf-8",
            )
            _git(["add", "goals/OMEN-TEST-DEPLOY.md"], work)
            _git(["commit", "-m", "Add deploy test goal"], work)
            _git(["push", "origin", "main"], work)

            info2 = goal_ctl.spawn_worktree(work, "OMEN-TEST-DEPLOY", base_ref="origin/main", worktree_root=wt_root)
            wt2 = Path(info2["worktree"])
            (wt2 / "Website").mkdir()
            (wt2 / "Website" / "index.html").write_text("<h1>Deploy</h1>\n", encoding="utf-8")
            _git(["add", "Website/index.html"], wt2)
            _git(["commit", "-m", "Touch website"], wt2)

            rc_halt = goal_ctl.main([
                "merge", "OMEN-TEST-DEPLOY",
                "--root", str(work),
                "--worktree-root", str(wt_root),
                "--lock-file", str(lock_file),
            ])
            self.assertEqual(rc_halt, 2, "Expected merge gate to halt on Website/ deployment trigger")

            # Clean worktree removal succeeds.
            rc_clean = goal_ctl.main(["cleanup", "OMEN-TEST-DEPLOY", "--root", str(work), "--worktree-root", str(wt_root)])
            self.assertEqual(rc_clean, 0)
            self.assertFalse(wt2.exists())


if __name__ == "__main__":
    unittest.main()
