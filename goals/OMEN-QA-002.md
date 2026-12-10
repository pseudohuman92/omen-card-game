# Goal: OMEN-QA-002 — Selective Test Suite Isolation & Impact-Scoped Execution

- **Goal ID:** `OMEN-QA-002`
- **Status:** `Complete (Verified Locally; Ready for Coordinator Merge)`
- **Priority:** `P1`
- **Branch:** `work/omen-qa-002`
- **Dependencies:** `OMEN-QA-001` (complete), `OMEN-INFRA-PARALLEL-AGENTS` (complete)
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5` (`subagent: inherit` for test decomposition; `omen-scout` `model: flash` for dependency graph audit)
- **Declared Write Prefixes:**
  - `Scripts/test_impact.py`
  - `Scripts/test_test_impact.py`
  - `Scripts/run_backend_integration.py`
  - `.agents/scripts/goal_ctl.py`
  - `.agents/skills/omen-verify/scripts/run_quiet_tests.py`
  - `Server/src/test/java/com/visitor/`
  - `Client/tests/`
  - `goals/OMEN-QA-002.md`
  - `Client/src/GameBoard/GameBoard.gd` (minimal offline tutorial_mode baseline fix)
- **Conflicts With (Serialize):** Any active goal modifying `Server/src/test/`, `Client/tests/`, or `Scripts/test_impact.py` (queue after active Server/Client branches land to avoid test-file merge conflicts).

## Scope & Motivation

Currently, narrow changes frequently fall back to running entire test suites:
- `Scripts/test_impact.py` only maps 3 Draft Java classes in `SERVER_IMPACT`; any other single-card or subsystem Java edit falls back to the full `mvn test` suite (1,284 tests).
- Shared/monolithic suites in `Server/src/test/` and `Client/tests/` (`regression.gd`, `integration_smoke.gd`) bundle unrelated subsystems together, forcing full-suite execution even for isolated changes.
- Refactoring test boundaries and conservative impact selectors cuts local verification time and quota-idle wait without weakening assertions or missing cross-cutting regressions.

## Acceptance Criteria

- [x] Audit `Server/src/test/java/com/visitor/`, `Client/tests/`, `Scripts/run_backend_integration.py`, and `Scripts/test_impact.py` to map actual module-to-test dependencies and identify monolithic suites causing unnecessary full-suite fallbacks.
- [x] Decompose monolithic Server and Client test files into independently selectable, cohesive subsystem/feature suites (and scenario-selectable integration slices where safe) while preserving 100% of existing test intent and assertions.
- [x] Expand conservative dependency mappings in `Scripts/test_impact.py` (per-card-class + Deck/Transform/Draft subsystem Server mappings, isolated Client suites, and draft/ai/full integration selectors) and cover every new mapping and conservative full-fallback boundary in `Scripts/test_test_impact.py`.
- [x] Wire selective suite execution cleanly into `.agents/scripts/goal_ctl.py verify` and `.agents/skills/omen-verify/scripts/run_quiet_tests.py`, keeping full-suite conservative fallback for shared core engine, protocol, autoload, and unclassified paths.
- [x] Verify locally across `Scripts/`, `Server/`, `Client/` (headless + `xvfb-run -a`), and `Scripts/run_backend_integration.py --port 0`, documenting exact before/after suite counts and runtimes with zero weakened or dropped assertions.

## Verification & Before/After Evidence (2026-12-10)

### Offline Client Baseline Fixes
- `Client/src/GameBoard/GameBoard.gd`: guarded async lethal-combat pre-reconciliation delay with `not tutorial_mode` so offline `Tutorial.gd` synchronous state sync and target collection stay consistent (fixed `tutorial_flow` Step 43 `unit:finisher` failure and freed lambda capture).
- `Client/tests/suite_zone_movement.gd`: aligned combat collision assertion with simultaneous attacker/blocker impact presentation (`618750a`) with `xvfb-run` safe tween cleanup margin (`0.60s` + `process_frame`).
- `Scripts/run_backend_integration.py`: skipped `shutil.copytree` when zero-copy worktree symlinks already resolve to `Card Art/{base,placeholders}`.

### Suite Decomposition Summary
- **Server (`Server/src/test/java/com/visitor/`)**:
  - `OmenCards001CatalogueAndMechanicsRegressionTest.java` (29 tests) -> `OmenCards001TestSupport.java` + `OmenCards001CatalogueRegressionTest.java` (3), `OmenCards001BlueMechanicsRegressionTest.java` (5), `OmenCards001YellowAegisRegressionTest.java` (12), `OmenCards001CombatAndGraveyardRegressionTest.java` (9).
  - `TransformCheckpointIntegrationTest.java` (87 tests) -> `TransformCheckpointCardTriggersTest.java` (24), `TransformCheckpointStateAndContractTest.java` (13), `TransformCheckpointPriorityLifecycleTest.java` (50).
  - Total Server test classes: **87 -> 92**; total JUnit tests preserved: **1,284 -> 1,284** (0 dropped, 0 weakened).
- **Client (`Client/tests/`)**:
  - Extracted `suite_menu_and_assets.gd`, `suite_deck_collection.gd`, and `suite_socket_transport.gd` from `regression.gd`; wired all **11** isolated suites (including `touch_controls`) into `regression.gd`, `Scripts/test_impact.py`, and `run_quiet_tests.py`.
  - Split `integration_smoke.gd` and `Scripts/run_backend_integration.py` into scenario-selectable `full` (106+ min / 120 checks), `draft` (29 checks), `ai` (50+ min), and `pvp` (28+ min) slices.

### Before vs. After Local Verification Counts & Runtimes
- **Python (`python3 -B -W error -m unittest discover -s Scripts -v`)**:
  - Before: 61 tests passed in 1.53s.
  - After: **66 tests passed in 1.79s** (0 failures, 0 warnings).
- **Server (`run_quiet_tests.py server --root .`)**:
  - Before (full cold): 87 classes / 1,284 tests in 99.6s (single-card edit fell back to full suite).
  - After (full): **92 classes / 1,284 tests in 38.8s** (0 failures, 0 errors, 0 skipped).
  - After (selective single-card edit e.g. `QuantumReactor.java` -> 3 classes): **13 tests in 6.4s** (~15.5x faster than cold full run / ~6.1x faster than warm full run).
- **Client Headless (`run_quiet_tests.py client --root . --suite all`)**:
  - Before: 7 suites registered (missing `touch_controls`), 2 failing (`tutorial_flow`, `zone_movement`), `regression` 10.3s.
  - After: **11/11 suites PASS** (`regression` 8.8s, `menu_and_assets` 6.9s, `deck_collection` 6.4s, `socket_transport` 6.2s, `sound_effects` 8.6s, `tutorial_flow` 9.5s, `incremental_updates` 7.4s, `zone_movement` 8.3s, `card_ui_controls` 9.5s, `draft_builder` 6.7s, `touch_controls` 10.2s).
- **Client Graphical (`run_quiet_tests.py client --root . --suite all --graphical`)**:
  - After: **11/11 suites PASS** under `xvfb-run -a` (`regression` 31.7s, `menu_and_assets` 11.8s, `deck_collection` 8.8s, `socket_transport` 8.2s, `sound_effects` 10.7s, `tutorial_flow` 22.5s, `incremental_updates` 9.6s, `zone_movement` 11.5s, `card_ui_controls` 22.8s, `draft_builder` 8.9s, `touch_controls` 16.3s).
- **Backend Integration (`run_quiet_tests.py integration --root . --scenario ...`)**:
  - Selective `--scenario draft` (`--port 0`): **PASS, checks=29, failures=0, elapsed=43.0s**.
  - Full `--scenario full` (`--port 0`): **PASS, checks=120, failures=0, elapsed=72.4s**.
