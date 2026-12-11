# Goal: OMEN-QA-004 — Analyze & Refactor Server Regression Tests

- **Goal ID:** `OMEN-QA-004`
- **Status:** `Approved / Queued (Phase 2 starts right after OMEN-ENGINE-003 merges)` (user approved all 5 recommendations 2026-12-11: consolidate tiny `<=3 @Test` files preserving `test_impact.py` accuracy, prune 14 unused `sets/test/*.java` stubs, optimize `DeterministicMatchReplayTest` w/ zero horizon loss, add `Guides/docs/*.md` to `is_non_runtime_meta()`, keep `Server/pom.xml` single-JVM)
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

Analyze and refactor the 1,324-test JUnit server regression suite under `Server/src/test/java/com/visitor/` to improve readability, maintainability, execution speed, fixture hygiene, and test-impact accuracy — **without ever weakening or deleting meaningful gameplay assertions**:
1. **Audit (`Guides/docs/SERVER_TEST_SUITE_AUDIT.md`):** Measure per-class runtime, identify duplicated setup/harness boilerplate, brittle synthetic fixtures, redundant/overlapping tests, unclear naming, slow tests, and gaps in `Scripts/test_impact.py` mappings.
2. **Refactor (`Server/src/test/java/com/visitor/`):** Extract shared deterministic test builders/fixtures, consolidate fragmented per-patch regression files into cohesive domain-aligned suites, eliminate flaky timing/ordering assumptions, and keep `Scripts/test_impact.py` + `Scripts/test_test_impact.py` 100% accurate.
3. **Zero Assertion Loss Invariant:** Every behavioral invariant tested before the refactor must remain covered after the refactor.

## Acceptance Criteria

- [ ] Deliver `Guides/docs/SERVER_TEST_SUITE_AUDIT.md` with per-class timing, duplication/fixture hotspots, and a concrete refactoring plan preserving 100% of behavioral coverage.
- [ ] Refactor `Server/src/test/java/com/visitor/` into cleaner shared fixtures and domain-aligned suites with zero weakened assertions and measurably improved clarity/speed.
- [ ] Update `Scripts/test_impact.py` and `Scripts/test_test_impact.py` for any moved/renamed test classes and pass `mvn -B -o test` and `python3 -B -W error -m unittest discover -s Scripts -v`.
