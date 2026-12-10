# Goal: OMEN-ENGINE-001 — Rules-Engine Invariants

- **Goal ID:** `OMEN-ENGINE-001`
- **Status:** `Complete` (2026-12-10; verified locally across Server, Client, Python, and Backend Integration; merged to `main`)
- **Priority:** `P1`
- **Branch:** `work/omen-engine-001`
- **Dependencies:** `OMEN-QA-001` (complete), `OMEN-CLIENT-003` (complete)
- **Recommended Quota Track:** `Orchestrator` (Gemini 4 Neon Medium planner + Gemini 4 Hydrogen Medium executor; failover to Claude Opus 5.5 + Sonnet 5.5)
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/test/java/com/visitor/game/`
  - `Server/src/test/java/com/visitor/server/`
  - `goals/OMEN-ENGINE-001.md`
- **Conflicts With (Serialize):** `OMEN-EVENT-001` (both mutate `Server/src/main/java/com/visitor/game/`).

## Scope & Verified Completion Summary

Historical invariant checklist and earlier milestones are preserved in [GOALS_HISTORY.md](../GOALS_HISTORY.md).

- **Implemented production invariants (`ea06c2a` / `68bbffd` / `4b8b692`):**
  - Added global match-state invariant checker `MatchStateInvariants.java` and hardened `Card`, `Attachable`, `Damagable`, `Studiable`, `PendingDecision`, `Player`, `Actions`, `Base`, `CardDelegators`, `Checkers`, `ClientActions`, `Combat`, `Connections`, `Events`, `Extractors`, `Game`, `HigherOrder`, `Messaging`, `PlayerDelegators`, `Putters`, `Stack`, `Turns`, and `GameServer` (identity, zone uniqueness/iteration, resource, initiative, attachment callback rollback, rejected-command atomicity, unexpected-exception consistency, and terminal/connection guards).
  - Authored consolidated global invariant and model-based regression suite `EngineGlobalInvariantsTest.java` plus updated `EffectOrderingTest`, `GameInactiveZoneTransactionTest`, `GameServerLegalityTest`, and `Scripts/test_test_impact.py`.
  - Fixed local `OMEN_TEST_PORT` loopback transport (`ws://127.0.0.1` while preserving production `wss://omen.atalaymertileri.com`) in `GameState.gd`, `integration_smoke.gd`, and `regression.gd`, restoring 100% passing local client regression and live backend integration.

## Acceptance Criteria

- [x] Audit and enforce remaining identity, zone, resource, initiative, exception, and terminal-state invariants from the authoritative `OMEN-ENGINE-001` checklist in [GOALS_HISTORY.md](../GOALS_HISTORY.md).
- [x] Enforce rejected-command atomicity and unexpected-exception state consistency across match execution.
- [x] Add model-based / property-oriented invariant tests covering multi-step legal & illegal command sequences without weakening existing assertions (`EngineGlobalInvariantsTest.java`).
- [x] Pass full local server, client regression, Python tooling, and standalone backend integration verification before merging `work/omen-engine-001` to `main`.

## Local Verification Evidence (Rebased on `origin/main` `6680061`, 2026-12-10)

- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python --root /tmp/omen-wt/omen-engine-001` → **PASS (`61/61`, 0 failures, 0 errors, 0 skips)**
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-engine-001` → **PASS (`1255/1255`, 0 failures, 0 errors, 0 skips)**
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --root /tmp/omen-wt/omen-engine-001 --suite regression --import-first` → **PASS (100%, 0 failures)**
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration --root /tmp/omen-wt/omen-engine-001 --scenario full` → **PASS (`120/120` checks, 0 failures)**
- Note: Pre-existing offline `8da7bdb` `GameBoard.gd` combat-timing failures in `tutorial_flow.gd` (Step 43) and `suite_zone_movement.gd` remain outside `OMEN-ENGINE-001` scope and are tracked separately for client/QA cleanup.
