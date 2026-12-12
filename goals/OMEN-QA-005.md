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
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/test/java/com/visitor/`
  - `goals/OMEN-QA-005.md`
- **Conflicts With (Serialize):** Any goal editing `Scripts/test_impact.py` or `Server/src/test/java/com/visitor/`. *(100% write-disjoint from Client-only `OMEN-VISUAL-QA-001` — visual diffing & `run_quiet_tests.py visual` live in `OMEN-VISUAL-QA-001`.)*

## Scope & Standing Invariants

1. **Seeded 272-Card Legal-Action Rules Fuzzer:** Expand `EngineGlobalInvariantsTest` to fuzz 100+ randomized legal-action full games across ALL 272 `base.*` + `set2.*` cards, Bo3 transitions, Draft picks, and mid-match reconnects asserting zero uncaught exceptions, deterministic replay hash parity, and privacy invariants (`MatchStateInvariants`).
2. **Concurrency & Leak Soak Suite:** Multi-hundred-cycle soak test across `MatchExecutor`, `RunMatchmakingQueue`, `Bo3Series`, `Draft`, `PrivateLobbyManager`, and `SessionRegistry` asserting bounded maps and zero leaked threads.
3. **Test-Impact Mapping Audit (`Scripts/test_impact.py`):** Fix missing mappings for Bo3 (`suite_bo3_sideboard.gd`), Runs, Emotes, Store, Card Variants, Social/Spectator, and `Server/` subsystems, covered by `Scripts/test_test_impact.py`.

## Acceptance Criteria

- [x] Seeded 272-card fuzzer and multi-cycle concurrency soak tests pass deterministically with 0 exceptions, 0 replay drift, and 0 thread/map leaks.
- [x] `Scripts/test_impact.py` accurately maps all Wave 8–11 Server & Client suites and `Scripts/test_test_impact.py` passes.
- [x] Full Server (`mvn -B -o test`), Python, and `--port 0` Integration verification passes.

## Real Engine Defects Uncovered & Fixed via 272-Card Fuzzer (Coordinator-Authorized)

1. **`Base.java` / `Card.java` (`leavePlay`):** Fixed `IllegalStateException: Only a card still in Play can Transform` (`TransformCheckpointTransaction.java:100` ← `TurnManager.changePhase:32`) by adding `Base.cancelPendingTransform(UUID)`, calling it from `Card.leavePlay()`, and pruning stale non-Play queued requests in `Base.processPendingTransformsAtCheckpoint()`.
2. **`Card.java` (`inheritTransformRuntimeStateFrom`):** Fixed `IllegalStateException: Death incarnation already published` (`EventStagingEngine.prepareDeathObservation:2203` ← `Actions.destroyAttackedUnits:554`) by copying `battlefieldGeneration = source.battlefieldGeneration` alongside `id = source.id` across Transform.
3. **`TurnManager.java` (`BLOCK_PLAY`):** Moved `if (game.ended) return;` immediately after `game.dealCombatDamage()` (before `unsetAttackers()` / `unsetBlockers()`) so terminal match snapshots remain immutable and `MatchReplayVerifier.verify(jsonl)` passes 100% on combat-lethal endings.

## Verification Log (2026-12-12)

- `python3 .agents/scripts/goal_ctl.py verify OMEN-QA-005 --cwd /tmp/omen-wt/omen-qa-005` → `VERIFY_COMPLETE | goal=OMEN-QA-005 | status=PASS | changed=8`
  - `python(test_*.py)`: `PASS | tests=102 | failures=0 | errors=0 | skipped=0 | elapsed=7.3s`
  - `server`: `PASS | tests=1633 | failures=0 | errors=0 | skipped=0 | elapsed=252.4s` (incl. `AllCardsLegalActionFuzzerTest` 4/4 & `ConcurrencyAndLeakSoakTest` 6/6)
- `python3 Scripts/run_backend_integration.py --root /tmp/omen-wt/omen-qa-005 --report /tmp/qa005_int.json --port 0 --scenario full` → `PASS (import=passed, server=passed, checks=146, failures=0)`
