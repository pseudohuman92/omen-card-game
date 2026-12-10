# Goal: OMEN-QA-002 — Selective Test Suite Isolation & Impact-Scoped Execution

- **Goal ID:** `OMEN-QA-002`
- **Status:** `Planned` (registered by user 2026-12-10; awaiting implementation authorization / Wave 2 scheduling)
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
- **Conflicts With (Serialize):** Any active goal modifying `Server/src/test/`, `Client/tests/`, or `Scripts/test_impact.py` (queue after active Server/Client branches land to avoid test-file merge conflicts).

## Scope & Motivation

Currently, narrow changes frequently fall back to running entire test suites:
- `Scripts/test_impact.py` only maps 3 Draft Java classes in `SERVER_IMPACT`; any other single-card or subsystem Java edit falls back to the full `mvn test` suite (1,223+ tests).
- Shared/monolithic suites in `Server/src/test/` and `Client/tests/` (`regression.gd`, `integration_smoke.gd`) bundle unrelated subsystems together, forcing full-suite execution even for isolated changes.
- Refactoring test boundaries and conservative impact selectors cuts local verification time and quota-idle wait without weakening assertions or missing cross-cutting regressions.

## Acceptance Criteria

- [ ] Audit `Server/src/test/java/com/visitor/`, `Client/tests/`, `Scripts/run_backend_integration.py`, and `Scripts/test_impact.py` (via `omen-scout`) to map actual module-to-test dependencies and identify monolithic suites causing unnecessary full-suite fallbacks.
- [ ] Decompose monolithic Server and Client test files into independently selectable, cohesive subsystem/feature suites (and scenario-selectable integration slices where safe) while preserving 100% of existing test intent and assertions.
- [ ] Expand conservative dependency mappings in `Scripts/test_impact.py` (e.g., per-card-class / subsystem Server mappings and isolated Client/integration suite selectors) and cover every new mapping and conservative full-fallback boundary in `Scripts/test_test_impact.py`.
- [ ] Wire selective suite execution cleanly into `.agents/scripts/goal_ctl.py verify` and `.agents/skills/omen-verify/scripts/run_quiet_tests.py`, keeping full-suite conservative fallback for shared core engine, protocol, autoload, and unclassified paths.
- [ ] Verify locally across `Scripts/`, `Server/`, `Client/` (headless + `xvfb-run -a`), and `Scripts/run_backend_integration.py --port 0`, documenting exact before/after suite counts and runtimes with zero weakened or dropped assertions.
