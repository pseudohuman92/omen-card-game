---
name: omen-goal-worker
description: >-
  Runbook for executing one authorized OMEN goal end-to-end inside an isolated
  SHA-256 git worktree with minimal token and quota usage, strict phase ordering,
  and guarded branch publication.
---

# OMEN Single-Goal Autonomous Runbook

## 1. Bootstrap (1 Parallel Turn)
1. Read `goals/<GOAL-ID>.md` (never dump `GOALS_HISTORY.md` unless a criterion explicitly points to an archived checklist).
2. Confirm your isolated worktree and branch via:
   `python3 .agents/scripts/goal_ctl.py spawn <GOAL-ID>`
3. Inspect the nearest nested `AGENTS.md` (`Server/`, `Server/src/main/proto/`, `Client/`) for your write scope.

## 2. Targeted Audit (Low-Quota)
- For >5 files or call-site inventories, invoke declarative `.agents/agents/omen-scout.md` (`model: flash`) and cap its response at `<=50` lines.
- For card/rule details, run `python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py` instead of raw `view_file` on `Guides/`.
- Escalate immediately if any material unresolved design decision arises.

## 3. Production Implementation Phase (Single-Pass Large Batch)
1. Implement **all** independently actionable approved production edits inside your declared write prefixes (batch independent reads in parallel turns).
2. Do not run intermediate full regression suites between production edits; run at most one quiet compile check (`python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --compile-only`).
3. Never edit `GOALS.md` during parallel branch execution (update only `goals/<GOAL-ID>.md`).

## 4. Context Compaction & Consolidated Tests
1. Run `/compact Keep modified files, invariants implemented, and open test criteria; now author consolidated regressions.`
2. Perform mandatory pre-test review, author/adapt meaningful regressions (20+ related scenarios when feasible; preserve assertions), and keep `Scripts/test_impact.py` + `Scripts/test_test_impact.py` accurate.

## 5. Quiet Local Verification & Guarded Push
1. Execute `python3 .agents/scripts/goal_ctl.py verify <GOAL-ID> --cwd <worktree>`.
2. On failure: iterate fixes against narrow failing selectors (`--narrow FailingTest` or isolated client suite), then re-run full impacted verification once.
3. On pass: record exact commands and counts in `goals/<GOAL-ID>.md`, commit on `work/<goal-id-lowercase>`, and guarded push (`git push -u origin work/<goal-id-lowercase>`).
4. If working standalone (not under a parallel coordinator) and all goal acceptance criteria are closed, land via `python3 .agents/scripts/goal_ctl.py merge <GOAL-ID> --cleanup` (halting for user approval if any deployment trigger is reported).
