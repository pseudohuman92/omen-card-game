# Goal: OMEN-QA-004 — Analyze & Refactor Server Regression Tests

- **Goal ID:** `OMEN-QA-004`
- **Status:** `Complete (Pending Merge)` (Phase 1 audit + Phase 2 refactor verified locally 2026-12-11)
- **Priority:** `P2`
- **Branch:** `work/omen-qa-004`
- **Dependencies:** `OMEN-EVENT-001` (complete)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Server/src/test/java/com/visitor/`
  - `Scripts/test_impact.py`
  - `Scripts/test_test_impact.py`
  - `Guides/docs/SERVER_TEST_SUITE_AUDIT.md`
  - `goals/OMEN-QA-004.md`
- **Conflicts With (Serialize):** Any goal modifying `Server/src/test/java/com/visitor/` or `Scripts/test_impact.py`.

## Scope & Standing Invariants

Analyze and refactor the 1,487-test JUnit server regression suite under `Server/src/test/java/com/visitor/` to improve readability, maintainability, execution speed, fixture hygiene, and test-impact accuracy — **without ever weakening or deleting meaningful gameplay assertions**:
1. **Audit (`Guides/docs/SERVER_TEST_SUITE_AUDIT.md`):** Measure per-class runtime, identify duplicated setup/harness boilerplate, brittle synthetic fixtures, redundant/overlapping tests, unclear naming, slow tests, and gaps in `Scripts/test_impact.py` mappings.
2. **Refactor (`Server/src/test/java/com/visitor/`):** Extract shared deterministic test builders/fixtures, consolidate fragmented per-patch regression files into cohesive domain-aligned suites, eliminate flaky timing/ordering assumptions, and keep `Scripts/test_impact.py` + `Scripts/test_test_impact.py` 100% accurate.
3. **Zero Assertion Loss Invariant:** Every behavioral invariant tested before the refactor must remain covered after the refactor.

## Acceptance Criteria

- [x] Deliver `Guides/docs/SERVER_TEST_SUITE_AUDIT.md` with per-class timing, duplication/fixture hotspots, and a concrete refactoring plan preserving 100% of behavioral coverage. (Completed 2026-12-11 on `work/omen-qa-004`)
- [x] Refactor `Server/src/test/java/com/visitor/` into cleaner shared fixtures and domain-aligned suites with zero weakened assertions and measurably improved clarity/speed. (Completed 2026-12-11: `111 -> 80` test classes, `133 -> 90` test/helper files, `14` dead `sets/test/` stubs pruned, `GameTestFixture.StateSnapshot` + `DeterministicTestGame` + `TestEndpoints`, wall time `121.0 s -> 75.1 s`, Surefire sum `70.218 s -> 64.890 s`, `1,487 / 1,487` PASS)
- [x] Update `Scripts/test_impact.py` and `Scripts/test_test_impact.py` for any moved/renamed test classes and pass `mvn -B -o test` and `python3 -B -W error -m unittest discover -s Scripts -v`. (Completed 2026-12-11: `Guides/docs/*.md` excluded in `is_non_runtime_meta()`, `TRANSFORM_TESTS`/`DRAFT_TESTS`/`DECK_TESTS`/`CARD_BASELINE_TESTS`/`AI_TESTS` updated, `78 / 78` Python tests PASS)

## Verification Log (2026-12-11)

- **Base `main` SHA:** `d654145` (Phase 1 audit originally measured on `7ae58c8c5b47` with `1,344` tests; rebased pre-refactor baseline on `69aa5f0` had `1,487` tests across `111` classes, `1,112 @Test`, `6,082` static `assert*`, `29,891` LOC, Maven wall time `121.0 s`, Surefire sum `70.218 s`).
- **Phase 2 Server verification (`python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-qa-004`):** `PASS | suite=server | tests=1487 | failures=0 | errors=0 | skipped=0 | elapsed=75.1s` (active Surefire class-elapsed sum `64.890 s` across `80` test classes; `1,112 @Test` preserved; `ZoneAndDeckRoutingTest` `2.659 s -> 1.085 s`, `EngineGlobalInvariantsTest` `5.343 s -> 4.712 s`).
- **Phase 2 Scripts verification (`python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python --root /tmp/omen-wt/omen-qa-004`):** `PASS | suite=python(test_*.py) | tests=78 | failures=0 | errors=0 | skipped=0 | elapsed=2.4s`.
- **Deliverables:** `Guides/docs/SERVER_TEST_SUITE_AUDIT.md`, shared `GameTestFixture`/`DeterministicTestGame`/`TestEndpoints`, 6 consolidated domain test suites (`37 -> 6` files), 14 pruned dead `sets/test/` stubs, synchronized `Scripts/test_impact.py` & `Scripts/test_test_impact.py`.


