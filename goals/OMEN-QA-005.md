# Goal: OMEN-QA-005 — Server 272-Card Legal-Action Rules Fuzzer, Concurrency Soak & Test-Impact Accuracy

- **Goal ID:** `OMEN-QA-005`
- **Status:** `Approved / Queued (Wave 11D — Parallel with VISUAL-QA-001)` (approved by user 2026-12-11)
- **Priority:** `P2`
- **Branch:** `work/omen-qa-005`
- **Dependencies:** `OMEN-OPS-001`, `OMEN-COHERENCE-001` (done), `OMEN-ENGINE-005`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Scripts/test_impact.py`
  - `Scripts/test_test_impact.py`
  - `Server/src/test/java/com/visitor/`
  - `goals/OMEN-QA-005.md`
- **Conflicts With (Serialize):** Any goal editing `Scripts/test_impact.py` or `Server/src/test/java/com/visitor/`. *(100% write-disjoint from Client-only `OMEN-VISUAL-QA-001` — visual diffing & `run_quiet_tests.py visual` live in `OMEN-VISUAL-QA-001`.)*

## Scope & Standing Invariants

1. **Seeded 272-Card Legal-Action Rules Fuzzer:** Expand `EngineGlobalInvariantsTest` to fuzz 100+ randomized legal-action full games across ALL 272 `base.*` + `set2.*` cards, Bo3 transitions, Draft picks, and mid-match reconnects asserting zero uncaught exceptions, deterministic replay hash parity, and privacy invariants (`MatchStateInvariants`).
2. **Concurrency & Leak Soak Suite:** Multi-hundred-cycle soak test across `MatchExecutor`, `RunMatchmakingQueue`, `Bo3Series`, `Draft`, `PrivateLobbyManager`, and `SessionRegistry` asserting bounded maps and zero leaked threads.
3. **Test-Impact Mapping Audit (`Scripts/test_impact.py`):** Fix missing mappings for Bo3 (`suite_bo3_sideboard.gd`), Runs, Emotes, Store, Card Variants, Social/Spectator, and `Server/` subsystems, covered by `Scripts/test_test_impact.py`.

## Acceptance Criteria

- [ ] Seeded 272-card fuzzer and multi-cycle concurrency soak tests pass deterministically with 0 exceptions, 0 replay drift, and 0 thread/map leaks.
- [ ] `Scripts/test_impact.py` accurately maps all Wave 8–11 Server & Client suites and `Scripts/test_test_impact.py` passes.
- [ ] Full Server (`mvn -B -o test`), Python, and `--port 0` Integration verification passes.
