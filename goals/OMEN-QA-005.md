# Goal: OMEN-QA-005 — Automated Visual Regression Diffing, 272-Card Rules Fuzzer & Soak Tests

- **Goal ID:** `OMEN-QA-005`
- **Status:** `Approved / Queued (Wave 12A)` (approved by user 2026-12-11)
- **Priority:** `P2`
- **Branch:** `work/omen-qa-005`
- **Dependencies:** `OMEN-OPS-001`, `OMEN-COHERENCE-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Scripts/test_impact.py`
  - `Scripts/test_test_impact.py`
  - `Scripts/visual_compare.py`
  - `.agents/skills/omen-verify/scripts/run_quiet_tests.py`
  - `Client/tests/`
  - `Server/src/test/java/com/visitor/`
  - `goals/OMEN-QA-005.md`
- **Conflicts With (Serialize):** Any goal editing `Scripts/test_impact.py` or `Client/tests/`.

## Scope & Standing Invariants

1. **Automated Visual Diff Gate:** Wire `Scripts/visual_compare.py` + `*_ui_visual_check.tscn` scenes into a `run_quiet_tests.py visual` mode with deterministic golden baselines and perceptual thresholds; retire/fold orphaned `todo_screenshots.gd` and fix `Scripts/test_impact.py` mapping for `suite_bo3_sideboard.gd`.
2. **Seeded 272-Card Legal-Action Rules Fuzzer:** Expand `EngineGlobalInvariantsTest` to fuzz 100+ randomized legal-action full games across ALL 272 `base.*` + `set2.*` cards, Bo3 transitions, Draft picks, and mid-match reconnects asserting zero uncaught exceptions, deterministic replay hash parity, and privacy invariants.
3. **Concurrency & Leak Soak Suite:** Multi-hundred-cycle soak test across `MatchExecutor`, `RunMatchmakingQueue`, `Bo3Series`, `Draft`, and `SessionRegistry` asserting bounded maps and zero leaked threads.

## Acceptance Criteria

- [ ] `run_quiet_tests.py visual` executes deterministic `xvfb-run -a` perceptual diff checks cleanly; `test_impact.py` accurately maps all Bo3/Run/Emote/Variant suites.
- [ ] Seeded 272-card fuzzer and multi-cycle concurrency soak tests pass deterministically with 0 exceptions, 0 replay drift, and 0 thread/map leaks.
- [ ] Full Server, Client, Python, and Integration local verification passes.
