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

- [ ] Seeded 272-card fuzzer and multi-cycle concurrency soak tests pass deterministically with 0 exceptions, 0 replay drift, and 0 thread/map leaks. *(Soak suite 6/6 PASS, Draft & Bo3 fuzzers PASS; 108-game 272-card fuzzer and 12-game replay parity fuzzer uncovered 2 real `IllegalStateException` defects in `Server/src/main/java/` outside this goal's declared write prefixes — see Findings below.)*
- [x] `Scripts/test_impact.py` accurately maps all Wave 8–11 Server & Client suites and `Scripts/test_test_impact.py` passes.
- [ ] Full Server (`mvn -B -o test`), Python, and `--port 0` Integration verification passes. *(Python 102/102 PASS; `ConcurrencyAndLeakSoakTest` 6/6 PASS; full Server blocked on the 2 engine defects below.)*

## Real Engine Defects Uncovered by the 272-Card Fuzzer (Outside Write Prefixes)

1. **`Base.java` / `PendingTransformQueue.java` (Blocking):** `IllegalStateException: Only a card still in Play can Transform` (`TransformCheckpointTransaction.java:100` ← `PendingTransformQueue.processNextAtCheckpoint:49` ← `Base.processPendingTransformsAtCheckpoint:558` ← `TurnManager.changePhase:32`). `Base.java` never removes a card from `pendingTransforms` when it leaves Play (`leavePlay` / `extractCard` / `destroy` / `purge`).
2. **`Actions.java:552` / `EventStagingEngine.java:2203` (Blocking):** `IllegalStateException: Death incarnation already published` (`EventStagingEngine.prepareDeathObservation:2203` ← `Actions.destroyWithCombatCredit:327` ← `Actions.destroyAttackedUnits:554` ← `TurnManager.endTurn:84`).
3. **`TurnManager.java:64-67` (Secondary):** `unsetAttackers()` / `unsetBlockers()` run after `dealCombatDamage()` → `game.gameEnd()` has already recorded the `MatchRecorder` final snapshot, causing `MatchReplayVerifier.verify(jsonl)` snapshot mismatch on combat-lethal endings.
4. **`Card.java:1236-1250` (Secondary):** `toCardMessage()` omits `knowledgeCost` when `playable == null` (choice-based Tomes such as `set2.Bioinformatics` and `base.TheForbiddenTestament`).

## Verification Log (2026-12-12)

- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python --root /tmp/omen-wt/omen-qa-005` → `PASS | tests=102 | failures=0 | errors=0 | skipped=0 | elapsed=10.6s`
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-qa-005 --test ConcurrencyAndLeakSoakTest` → `PASS | tests=6 | failures=0 | errors=0 | skipped=0 | elapsed=49.7s`
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-qa-005 --test AllCardsLegalActionFuzzerTest` → `FAIL | tests=4 | failures=0 | errors=2` (2/4 pass: Bo3 & Draft fuzzers; 2/4 expose real `Server/src/main/java/` engine bugs #1 & #2 above).
- `python3 Scripts/run_backend_integration.py --root /tmp/omen-wt/omen-qa-005 --report /tmp/qa005_int.json --port 0 --scenario full` → `PASS (import=passed, server=passed, checks=146, failures=0)`
