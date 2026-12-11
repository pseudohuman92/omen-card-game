# Goal: OMEN-QA-004 — Analyze & Refactor Server Regression Tests

- **Goal ID:** `OMEN-QA-004`
- **Status:** `In Progress — Phase 2 Execution (5 Trade-Offs Approved 2026-12-11)` (user approved all 5 recommendations: consolidate tiny `<=3 @Test` files preserving `test_impact.py` accuracy, prune 14 unused `sets/test/*.java` stubs, optimize `DeterministicMatchReplayTest` w/ zero horizon loss, add `Guides/docs/*.md` to `is_non_runtime_meta()`, keep `Server/pom.xml` single-JVM)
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

Analyze and refactor the 1,344-test JUnit server regression suite under `Server/src/test/java/com/visitor/` to improve readability, maintainability, execution speed, fixture hygiene, and test-impact accuracy — **without ever weakening or deleting meaningful gameplay assertions**:
1. **Audit (`Guides/docs/SERVER_TEST_SUITE_AUDIT.md`):** Measure per-class runtime, identify duplicated setup/harness boilerplate, brittle synthetic fixtures, redundant/overlapping tests, unclear naming, slow tests, and gaps in `Scripts/test_impact.py` mappings.
2. **Refactor (`Server/src/test/java/com/visitor/`):** Extract shared deterministic test builders/fixtures, consolidate fragmented per-patch regression files into cohesive domain-aligned suites, eliminate flaky timing/ordering assumptions, and keep `Scripts/test_impact.py` + `Scripts/test_test_impact.py` 100% accurate.
3. **Zero Assertion Loss Invariant:** Every behavioral invariant tested before the refactor must remain covered after the refactor.

## Acceptance Criteria

- [x] Deliver `Guides/docs/SERVER_TEST_SUITE_AUDIT.md` with per-class timing, duplication/fixture hotspots, and a concrete refactoring plan preserving 100% of behavioral coverage. (Completed 2026-12-11 on `work/omen-qa-004`)
- [ ] Refactor `Server/src/test/java/com/visitor/` into cleaner shared fixtures and domain-aligned suites with zero weakened assertions and measurably improved clarity/speed.
- [ ] Update `Scripts/test_impact.py` and `Scripts/test_test_impact.py` for any moved/renamed test classes and pass `mvn -B -o test` and `python3 -B -W error -m unittest discover -s Scripts -v`.

## Phase 1 Baseline & Verification Log (2026-12-11)

- **Base `main` SHA:** `7ae58c8c5b47`
- **Server baseline (`mvn -B -o test` in `Server/`):** `Tests run: 1344, Failures: 0, Errors: 0, Skipped: 0` across `97` test classes (`969 @Test` annotations, `4,702` assertions, `23,713` LOC across `119` test/helper files); Maven wall time `01:48 min`, Surefire class-elapsed sum `58.346 s`.
- **Top runtime hotspots:** `DeterministicMatchReplayTest` (`23.325 s`, single AI-vs-AI method `20.334 s`), `EngineGlobalInvariantsTest` (`8.782 s`), `ZoneAndDeckRoutingTest` (`4.711 s`), `AllTransformPairsPriorityLifecycleTest` (`3.444 s`, 390 parameterized cases), `MatchSerializationTest` (`2.731 s`).
- **Scripts unit tests (`python3 -B -W error -m unittest discover -s Scripts -v`):** `Ran 77 tests in 4.658s` (`OK`).
- **Deliverable:** `Guides/docs/SERVER_TEST_SUITE_AUDIT.md` (baseline tables, duplication/reflection/sleep/dead-fixture findings, `test_impact.py` audit, phased Phase 2 plan, and 5 design trade-offs for sign-off).

