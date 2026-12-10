# Goal: OMEN-INFRA-PARALLEL-AGENTS — Parallel Multi-Goal Antigravity Structure & Quota Optimization

- **Goal ID:** `OMEN-INFRA-PARALLEL-AGENTS`
- **Status:** `Complete` (2026-12-10; verified locally, calibrated for Google AI Ultra + Mode B Single-chat orchestration + Max-Work-per-Quota)
- **Priority:** `P1`
- **Branch:** `work/omen-infra-parallel-agents`
- **Dependencies:** None
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `AGENTS.md`
  - `AGENTS_HISTORY.md`
  - `GOALS.md`
  - `GOALS_HISTORY.md`
  - `goals/`
  - `.agents/`
  - `Scripts/test_impact.py`
  - `Scripts/test_test_impact.py`
  - `Scripts/test_parallel_agent_infra.py`
- **Deployment Triggers:** None (`Website/**`, `Guides/omen_cards.json`, `Client/assets/**`, `Scripts/deploy-*.sh` untouched).

## Acceptance Criteria

- [x] Archived verbatim pre-compaction `AGENTS.md` (44,520 B) into `AGENTS_HISTORY.md` and compacted root `AGENTS.md` under 8 KB (eliminating Antigravity's 24 KB silent truncation).
- [x] Archived verbatim pre-sharding `GOALS.md` (`3c71ef3`, 196,613 B) into `GOALS_HISTORY.md`, replaced `GOALS.md` with a `<6 KB` thin dependency/status index, and created sharded `goals/<GOAL-ID>.md` files for all active/resumed goals with declared write prefixes.
- [x] Installed zero-token `.agents/hooks.json` + `.agents/scripts/safety_gate.py` enforcing deployment, force-push, destructive git, retired CI-polling, and main deployment-trigger guards.
- [x] Installed `.agents/scripts/goal_ctl.py` supporting Google AI Ultra + `max-work` weekly-balanced dual-pool `plan` (with `agy usage --json` parsing), SHA-256 git worktree `spawn`, quiet impact-aware `verify`, serialized `flock` `merge` with deployment-trigger halting and conditional incremental re-testing, and safe `cleanup`.
- [x] Installed declarative custom subagents `.agents/agents/{omen-scout.md,omen-goal-worker.md}`, progressive-disclosure skills `.agents/skills/{omen-spec-lookup,omen-verify,omen-goal-worker,omen-parallel-dispatch}` (Mode B + Ultra + Max-Work default), `query_specs.py`, `run_quiet_tests.py` (with Maven rwlock offline-cache auto-fallback), and `maven-surefire-plugin` warmup in `.agents/environment.json`.
- [x] Updated `Scripts/test_impact.py` + `Scripts/test_test_impact.py` for `goals/*.md`, `AGENTS_HISTORY.md`, `GOALS_HISTORY.md`, and `.agents/**`.
- [x] Authored consolidated Python unit suite `Scripts/test_parallel_agent_infra.py` and verified locally.

## Local Verification Evidence (2026-12-10)

- `python3 -B -m unittest discover -s Scripts -v` → **56/56 OK** (0 failures, 0 errors, 0 skips)
- `python3 .agents/scripts/goal_ctl.py plan OMEN-ENGINE-001 OMEN-EVENT-001 OMEN-CARDS-001 OMEN-ART-QA-002` → Ultra `max-work` Wave 1 schedules 3 disjoint goals across Gemini & Claude pools with economy-first model ladder; Wave 2 serializes overlapping `OMEN-EVENT-001`.
- `python3 .agents/scripts/goal_ctl.py verify OMEN-INFRA-PARALLEL-AGENTS --cwd .` → **PASS** (`56/56`)
- `python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py card base.AlphaPredator "Total War"` → exact compact card extracts.
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --compile-only` → **PASS** (1-line summary, offline Maven).
