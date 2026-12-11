# Server Regression Test Suite Audit (`OMEN-QA-004` — Phase 1)

- **Audit Date:** 2026-12-11
- **Baseline Commit:** `7ae58c8c5b47` (`work/omen-qa-004` off `main`)
- **Command Measured:** `mvn -B -o test` in `Server/` (Surefire XML reports under `Server/target/surefire-reports/TEST-*.xml`)
- **Scope:** `Server/src/test/java/com/visitor/` (119 Java files: 97 `*Test.java` classes, 22 helper/fixture files) and `Scripts/test_impact.py`

---

## 1. Quantitative Baseline

| Metric | Value | Notes |
| --- | --- | --- |
| Total Maven wall time (`mvn -B -o test`) | **108 s** (`01:48 min`) | ~50 s compile/protoc/JVM startup + 58.35 s Surefire test execution |
| Sum of Surefire class elapsed times | **58.346 s** | 97 Surefire XML suites (sequential single-JVM default) |
| Total JUnit test cases executed | **1,344** | 0 failures, 0 errors, 0 skipped |
| Total `@Test` method annotations | **969** | `AllTransformPairsPriorityLifecycleTest` (`@RunWith(Parameterized.class)`) expands 15 `@Test` methods × 26 pairs = 390 cases |
| Total `assert*` calls | **4,702** | Preserved 100% under the zero-assertion-loss invariant |
| Total test source LOC | **23,713 LOC** | Across 119 `.java` files (`22,772` LOC in 97 `*Test.java` + `941` LOC in 22 helper/fixture files) |

### 1.1 Package Breakdown

| Package | `*Test.java` Classes | Executed Tests | `@Test` Methods | Test LOC | Elapsed Time | % of Test Time |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| `com.visitor.game.parts` | 50 | 952 | 577 | 14,801 | 49.159 s | 84.3% |
| `com.visitor.game` | 18 | 126 | 126 | 2,664 | 3.764 s | 6.5% |
| `com.visitor.server` | 5 | 45 | 45 | 1,479 | 3.755 s | 6.4% |
| `com.visitor.game.events` | 20 | 192 | 192 | 2,417 | 1.121 s | 1.9% |
| `com.visitor.sets` | 4 | 29 | 29 | 1,411 | 0.547 s | 0.9% |
| **Total** | **97** | **1,344** | **969** | **22,772** | **58.346 s** | **100.0%** |

### 1.2 Top 15 Slowest Test Classes

Top 2 classes account for **55.0%** (`32.107 s`) of all Surefire execution time; Top 5 account for **73.7%** (`42.993 s`).

| Rank | Class | Tests | Elapsed | ms/Test | Primary Root Cause |
| ---: | --- | ---: | ---: | ---: | --- |
| 1 | `game.parts.DeterministicMatchReplayTest` | 11 | **23.325 s** | 2,120.5 | Single method `fullAiVsAiMatchReplaysToIdenticalFinalStateAndWinner` runs **20.334 s** (4× 200-command AI-vs-AI match executions: 2 live recorded runs with unpaused `Clock` threads + 2 full `MatchReplayVerifier.verify` replays) |
| 2 | `game.parts.EngineGlobalInvariantsTest` | 31 | **8.782 s** | 283.3 | 3 seeded fuzzers (`3.715 s + 2.407 s + 1.431 s = 7.553 s`) invoke Protobuf `TextFormat` `.build().toString()` (`snapshotMatch`) before & after every step (540+ full-state text serializations per fuzzer) |
| 3 | `game.parts.ZoneAndDeckRoutingTest` | 48 | **4.711 s** | 98.1 | 6 seeded 100-step transfer fuzzers invoke `GameTestFixture.snapshot()` (`TextFormat.toString()`) twice per step (1,200+ text serializations) |
| 4 | `game.parts.AllTransformPairsPriorityLifecycleTest` | 390 | **3.444 s** | 8.8 | 26 pairs × 15 lifecycle tests; already efficient per case (8.8 ms/test) |
| 5 | `server.MatchSerializationTest` | 21 | **2.731 s** | 130.0 | `aiCommandsAreQueuedInsteadOfMutatingDuringASendCallback` (`1.442 s`, `Thread.sleep(10)` poll loop + AI dispatch) + `timeoutEndsAPromptOnTheMatchWorkerAndStopsItsClocks` (`1.003 s`, real 1 s clock tick) |
| 6 | `game.parts.NewCardsIntegrationTest` | 28 | **1.427 s** | 51.0 | Per-test `GameTestFixture` + `Thread.sleep(10)` forecast prompt polling |
| 7 | `game.parts.ClientActionLegalityTest` | 50 | **1.169 s** | 23.4 | `seededWrongInitiativePassesNeverMutateMatch` (`0.305 s`, repeated `f.snapshot()` stringification) |
| 8 | `game.CardCatalogTest` | 5 | **1.002 s** | 200.4 | `allDraftCatalogEntriesCanBeConstructed` (`0.658 s`, full reflection scan of 226 base cards) + `twentyRoundDraftCompletesAndExportsLoadableDecks` (`0.281 s`) |
| 9 | `game.TransformFormDefinitionTest` | 5 | **0.901 s** | 180.2 | `destinationPrintedKeywordReplacement...` (`0.526 s`, iterates all catalog transform definitions) |
| 10 | `game.parts.TransformCheckpointPriorityLifecycleTest` | 50 | **0.892 s** | 17.8 | 50 lifecycle tests, 1,509 LOC; fast per test |
| 11 | `game.parts.EffectOrderingTest` | 35 | **0.821 s** | 23.5 | 35 ordering tests, 750 LOC |
| 12 | `game.parts.AlternateVictoryPositiveThresholdTest` | 71 | **0.756 s** | 10.6 | 71 threshold tests, 1,353 LOC; very fast per test |
| 13 | `game.DraftAiTest` | 3 | **0.755 s** | 251.7 | Full 40-card draft simulation + `Draft` reflection scans |
| 14 | `game.parts.NewFactionCardsTest` | 21 | **0.727 s** | 34.6 | 2× `Thread.sleep(10)` forecast prompt polling loops |
| 15 | `game.DeckTest` | 23 | **0.528 s** | 23.0 | Deck shuffle & validation across 23 cases |

### 1.3 Class-Size & Fragmentation Distribution

- **51 of 97 classes (52.6%)** execute in `< 50 ms` each (`0.664 s` combined across 215 tests).
- **41 of 97 classes (42.3%)** contain `<= 3` `@Test` methods:
  - `1 @Test`: **11 files** (e.g., `EvolutionObserverAssetsTest` 20 LOC, `PermanentAttackLifecycleTest` 22 LOC, `TransformEventMappingTest` 25 LOC, `NamedCounterProtocolTest` 25 LOC, `ChainReactionAttributionTest` 26 LOC, `PendingTransformTest` 27 LOC, `TransformActivatedAbilityOwnershipTest` 37 LOC, `TransformTriggerOwnershipTest` 45 LOC, `GameSelectedDrawSafetyTest` 20 LOC, `MatchRecorderTest` 67 LOC, `AllTransformPairsCheckpointRegressionTest` 72 LOC)
  - `2 @Test`: **18 files** (mostly 32–58 LOC single-patch regression files)
  - `3 @Test`: **12 files**
  - `4–5 @Test`: **8 files**
  - `6–15 @Test`: **33 files**
  - `16+ @Test`: **15 files** (up to `EngineGlobalInvariantsTest` at 1,580 LOC and `TransformCheckpointPriorityLifecycleTest` at 1,509 LOC)

---

## 2. Structural & Hygiene Findings

### 2.1 Duplicated Harness, Stubs, and Setup Boilerplate

1. **15 separate `extends Game` test subclasses** across 13 files:
   - `DeterministicGame` (3 copies: `OmenCards001TestSupport`, `AllTransformPairsCheckpointRegressionTest`, `AllTransformPairsPriorityLifecycleTest`)
   - `ChoosingGame` (4 copies: `TransformDestinationFactoriesTest`, `DebtCardBatchTest`, `MulticolorCardsTest`, `NewFactionCardsTest`)
   - `RecordingGame` / `ForecastRecordingGame` (4 copies: `AlternateVictoryPositiveThresholdTest`, `ForecastLifecycleTest`, `TransformCheckpointCardTriggersTest`, `MatchSerializationTest`)
   - `DebtGame` (2 copies: `DebtCardBatchTest`, `DebtLifecycleTest`)
   - `FailingGame` / `FailingNestedDamageGame` (2 in `ActionDamageAttributionRegressionTest`)
2. **Duplicated match-setup helpers** across `MulticolorCardsTest`, `NewCardsIntegrationTest`, `NewFactionCardsTest`, `StrainCardsTest`, `ClientActionLegalityTest`, and `OmenCards001TestSupport`:
   - `board(card, owner)` (5 copies), `fund(player, energy, color, amount)` (5 copies), `resolve()` / `resolveTop()` (6 copies), `assignAttack` / `assignBlock` / `selectGroup` / `selections`.
3. **Duplicated server/endpoint stubs** across `game/` and `server/`:
   - 4 copies of `extends DraftEndpoint` (`CardCatalogTest`, `DraftAiTest`, `GameServerDraftQueueTest`, `PendingDecisionCorrelationTest`)
   - 3 copies of `implements GameEndpointInterface` (`GameServerLegalityTest`, `MatchSerializationTest`, `PendingDecisionCorrelationTest`, plus anonymous class in `DeterministicMatchReplayTest`)
   - 2 copies of `extends GeneralEndpoint` (`GameServerConstructedQueueTest`, `GameServerDraftQueueTest`)
   - 2 identical copies of `PromptSpell extends Cantrip` (`GameServerLegalityTest`, `MatchSerializationTest`)
4. **Duplicated event-engine test stubs** across `game/events/`:
   - `applies()` / `id()` / `sourceCardId()` / `propose()` / `source()` / `register()` re-declared across 6 event-contract/replacement test files.

### 2.2 Brittle Fixtures, Reflection, Timing, and Resource Leaks

1. **29 reflective accesses to private `Base.turnCount`** across 10 test files (total 81 `getDeclaredField`/`getDeclaredMethod` calls across 15 files). Any field rename in `Base` breaks 10 test files simultaneously. A single helper on `GameTestFixture` (e.g., `advanceGlobalTurn()` / `setGlobalTurn(int)`) isolates this to one location (or uses package-private access in `com.visitor.game.parts`).
2. **9 `Thread.sleep(10)` polling loops** across 5 files:
   - 7 of 9 are copy-pasted `while (System.nanoTime() < deadline) { msg = f.game.getLastMessage(...); if (...) break; Thread.sleep(10); }` loops in `HiddenCardPromptTest` (4), `NewFactionCardsTest` (2), `NewCardsIntegrationTest` (1), and `EngineGlobalInvariantsTest` (1).
   - 1 poll loop in `MatchSerializationTest#aiCommandsAreQueuedInsteadOfMutatingDuringASendCallback` (`1.442 s` total method time).
   - Replacing polling with a shared `PromptCaptureEndpoint` (`BlockingQueue<ServerGameMessage>` with `poll(timeout)`) or shared `GameTestFixture.awaitPrompt(...)` eliminates copy-pasted sleep loops and reduces flakiness under load.
3. **5 test classes instantiate `Game`/`Player` without `GameTestFixture` or `close()`**:
   - `DraftAiTest` (creates `new Player` with live `Clock` thread, never calls `game.close()` or `clock.interrupt()`), `CardCatalogTest`, `TransformActivatedAbilityOwnershipTest`, `TransformCheckpointTransactionTest`, `TransformTriggerOwnershipTest`.
   - `DeterministicMatchReplayTest#runRecordedAiVsAiMatch` calls `game.close()` in `finally`, but does not pause player clocks before executing 200 commands.
4. **14 of 18 synthetic cards under `Server/src/test/java/com/visitor/sets/test/` are dead code**:
   - Only 4 are referenced anywhere in `Server/src/`: `Attacher`, `MultiActivatedAbilities`, `MultiActivatedAbilitiesWithMultiTargeting`, `MultiTargetCantrip`.
   - The remaining 14 (`Deathtouchy`, `Defendery`, `FirstStriky`, `Flyingy`, `Hasty`, `Lifelinky`, `MultiSelectionCantrip`, `Reachy`, `SingleActivatedAbility`, `SingleTargetCantrip`, `TestTome`, `TestsName`, `Tramply`, `Vigilanty` — ~370 LOC) have zero static or dynamic (`"test."`) references.
5. **Protobuf `TextFormat` bottleneck in `GameTestFixture.snapshot()`**:
   - `GameTestFixture.snapshot()` returns `state.build().toString()` (Protobuf `TextFormat` reflection) for both players. In `ZoneAndDeckRoutingTest` and `EngineGlobalInvariantsTest`, this is called hundreds of times per test in tight loops. Comparing a lightweight value object holding the two built `Types.GameStateP` messages (using generated structural `equals()` and formatting to string lazily only on mismatch) preserves 100% assertion strength while cutting fuzzer runtime dramatically.

### 2.3 `Scripts/test_impact.py` Audit

- **Zero broken/stale references today:** All hardcoded classes in `DRAFT_TESTS` (2), `DECK_TESTS` (4), `CARD_BASELINE_TESTS` (2), `AI_TESTS` (2), `TRANSFORM_TESTS` (24), and all 11 keys in `SERVER_IMPACT` exist on disk. All 24 `*Transform*Test` classes in the repo are present in `TRANSFORM_TESTS`.
- **Set-card selective accuracy:** 254 / 258 cards under `sets/base/` and `sets/token/` resolve selectively. Only 4 cards (`Assassin`, `Citadel`, `Drone`, `Sentry`) fall back to the full suite because their simple class names collide via `\b<Name>\b` with `CardSubtype` enum constants or comments in `Card.java` / `Turns.java`.
- **Identified gaps / maintenance friction:**
  1. `Guides/docs/*.md` is not excluded in `is_non_runtime_meta`, so editing documentation under `Guides/docs/` (including this audit!) triggers full server + full client + full integration test runs.
  2. `TRANSFORM_TESTS` hardcodes 24 individual class names; any Phase 2 consolidation/rename of Transform tests requires lockstep updates to `Scripts/test_impact.py` and `Scripts/test_test_impact.py`.
  3. Non-set production files: 92 / 103 files (including `game/events/*` [31 files], `game/parts/*` [20 files], `server/*` [7 files]) have no explicit `SERVER_IMPACT` mapping and conservatively fall back to the full server suite. `game/events/*` is a strong candidate for an explicit `EVENT_ENGINE_TESTS` mapping if desired, though conservative full fallback on core engine changes remains safest.
  4. Editing any of the 22 non-`*Test.java` helper files conservatively triggers full server suite fallback (desirable for shared fixtures).

---

## 3. Phased Zero-Assertion-Loss Refactoring Plan (Phase 2)

Every refactoring step strictly preserves **all 4,702+ assertions and all 1,344+ executed behavioral scenarios** (no tests deleted, no assertions weakened).

### Phase 2A — Shared Deterministic Test Fixture & Support Layer (`~1,200–1,600 LOC` boilerplate reduction)
1. **Enhance `com.visitor.game.parts.GameTestFixture`** (and introduce `com.visitor.game.parts.DeterministicTestGame` + `com.visitor.server.TestEndpoints`):
   - `GameTestFixture`: add fluent helpers `fund(player, energy, color, amount)`, `board(card, owner)`, `discard(card, owner)`, `resolveTop()`, `advanceGlobalTurn(turnOwner)`, `assignAttack(...)`, `assignBlock(...)`, `selectGroup(...)`, `selections(...)`, and `awaitPrompt(player, predicate, timeout)` (backed by `BlockingQueue` capture where applicable).
   - `GameTestFixture.StateSnapshot`: replace eager `TextFormat.toString()` in `snapshot()` with a structural `GameStateP` pair (`equals`/`hashCode` on protobuf messages, lazy `toString()` only on assertion failure). Keep `snapshot()` returning `StateSnapshot` (or `assertStateUnchanged(before)`) so existing `assertEquals(before, f.snapshot())` calls compile cleanly and produce identical failure diffs.
   - `DeterministicTestGame extends Game`: configurable deterministic `selectFromZone`, `forecast`, `selectX`, optional recording hooks (`recordedEvents`, `recordedForecasts`, `recordedDebt`), replacing 11 of the 15 duplicated `extends Game` inner classes (`DeterministicGame`, `ChoosingGame`, `RecordingGame`, `DebtGame`).
   - `com.visitor.server.TestEndpoints`: shared `RecordingGameEndpoint`, `RecordingDraftEndpoint`, `RecordingGeneralEndpoint`, and `PromptSpell`, deduplicating 11 inner stub classes across `server/` and `game/`.
   - Fix `DraftAiTest` and the 4 unclosed `Game` test classes to cleanly close resources/clocks.

### Phase 2B — Consolidate Fragmented Per-Patch Regression Suites (`97 -> ~58–65` classes, zero assertion loss)
Consolidate the 41 tiny (`1–3 @Test`) single-patch files into cohesive domain-aligned suites while keeping large, well-scoped suites (`EngineGlobalInvariantsTest`, `ZoneAndDeckRoutingTest`, `ClientActionLegalityTest`, `EffectOrderingTest`, `DeterministicMatchReplayTest`, `AllTransformPairsPriorityLifecycleTest`, `OmenCards001*RegressionTest`) intact:

| Target Domain Suite | Consolidated Source Files (Examples) | Rationale |
| --- | --- | --- |
| `game.parts.CombatKeywordRegressionTest` | `FirstStrikeWaveSnapshotRegressionTest` (2), `KillerAttackEntryRegressionTest` (2), `KillerWaveEntryRegressionTest` (2), `FightLethalOrderingRegressionTest` (3), `PermanentAttackLifecycleTest` (1), `MobilizeReadyRegressionTest` (2), `MobilizeCommandCardsTest` (4), `CommandAuraRegressionTest` (2) | 8 tiny combat/attack/mobilize patch files (18 `@Test`, ~375 LOC) -> 1 cohesive combat regression suite |
| `game.parts.CardBatchRegressionTest` *(or split by color/mechanic)* | `AcquisitionTomeBatchTest` (3), `EngineSupportCardBatchTest` (2), `PurpleUtilityCardBatchTest` (2), `BarrierRecyclingSystemTest` (2), `EvolutionObserverAssetsTest` (1), `SacrificeCounterAssetsTest` (2), `NeuralCollectiveTest` (2), `RecursivePredictionTest` (2), `SingularityProtocolTest` (2), `AlternateVictoryAssetsTest` (3) | 10 tiny 1–3 `@Test` card-batch/asset files (21 `@Test`, ~410 LOC) -> 1–2 cohesive card-mechanic suites |
| `game.parts.EventAndDrainRegressionTest` | `ChainReactionAttributionTest` (1), `ChainReactionRuntimeTest` (3), `DrainInvariantRegressionTest` (3), `SpellExchangeLegalityRegressionTest` (3), `NamedCounterProtocolTest` (1), `GameBufferedEventPublicationTest` (3), `GameBufferedOutboundMessagesTest` (2) | 7 tiny 1–3 `@Test` runtime/buffering/drain files (16 `@Test`, ~300 LOC) -> 1–2 cohesive suites |
| `game.TransformCoreModelTest` | `PendingTransformTest` (1), `PendingTransformQueueTest` (3), `TransformEventMappingTest` (1), `TransformActivatedAbilityOwnershipTest` (1), `TransformTriggerOwnershipTest` (1), `TransformFormMetadataTest` (2), `TransformCheckpointTransactionTest` (3), `TransformSourceOwnedDefinitionTest` (4) | 8 tiny `game/` transform unit files (16 `@Test`, ~380 LOC) -> 1 cohesive transform model suite (also shrinks `TRANSFORM_TESTS` in `test_impact.py` from 24 to ~17 entries!) |
| `game.events.GameEventStagingSuiteTest` | `GameSelectedDrawSafetyTest` (1), `GameLiveCardPreStateTest` (3), `GameStagedEventOperationTest` (7), `GameEventStagingTest` (8) | 4 small `game/events/` staging files (19 `@Test`, ~230 LOC) -> 1 cohesive staging suite |

*(Large domain suites like `TransformCheckpointPriorityLifecycleTest`, `AlternateVictoryPositiveThresholdTest`, `GameInactiveZoneTransactionTest`, and `OmenCards001*RegressionTest` remain separate and focused.)*

### Phase 2C — Runtime Optimization & `test_impact.py` Synchronization
1. **Structural `GameStateP` snapshots** in `GameTestFixture.snapshot()` and `EngineGlobalInvariantsTest.snapshotMatch()`: expected to cut `EngineGlobalInvariantsTest` (`8.78 s`) and `ZoneAndDeckRoutingTest` (`4.71 s`) by **~50–70%** (~`7–9 s` saved) with zero behavioral change.
2. **Pause clocks + deduplicate redundant replay in `DeterministicMatchReplayTest`**: pausing clocks in `runRecordedAiVsAiMatch` and verifying `Files.readAllBytes(log1)` equals `Files.readAllBytes(log2)` before running `MatchReplayVerifier.verify(log1)` (instead of running `verify(log2)` on byte-identical JSONL) cuts 1 of the 4 full 200-command executions (~`5 s` saved) with zero coverage loss; see Trade-off #3 below.
3. **Update `Scripts/test_impact.py` & `Scripts/test_test_impact.py`** in lockstep with any consolidated/renamed test classes, and verify with `mvn -B -o test` + `python3 -B -W error -m unittest discover -s Scripts -v`.

**Expected Phase 2 Impact:**
- Test classes: `97 -> ~60–65` (eliminates ~32–37 tiny 1–3 `@Test` per-patch fragments).
- Boilerplate LOC: `-1,200 to -1,800 LOC` net reduction (plus `-370 LOC` if unused `sets/test/` stubs are pruned).
- Surefire execution time: `58.35 s -> ~42–46 s` (`~20–28%` faster) purely from structural snapshots, clock hygiene, and avoiding redundant byte-identical replay verification, with **100% assertion preservation**.

---

## 4. Material Design & Organization Trade-Offs (For Sign-Off Before Phase 2)

1. **Test-Class Consolidation vs. `Scripts/test_impact.py` Granularity:**
   - *Trade-off:* Consolidating tiny per-patch `*Test.java` files into domain-aligned suites reduces class sprawl (`97 -> ~60–65`) and simplifies `TRANSFORM_TESTS`, but when a single card in `sets/base/` is edited, `_resolve_set_card_tests()` selects every `*Test.java` that mentions that card — so merging unrelated card tests into one larger class slightly widens selective runs for those cards (typically +20–50 ms).
   - *Recommendation:* Consolidate tiny `1–3 @Test` engine/mechanic files (`Combat`, `TransformCoreModel`, `GameEventStaging`, `Buffered/Drain`) and group card-batch files by color/mechanic rather than into one giant monolith, keeping selective runs `< 1 s`.
2. **Pruning 14 Unused Synthetic Cards under `Server/src/test/java/com/visitor/sets/test/`:**
   - *Trade-off:* Deleting the 14 unreferenced stub cards removes ~370 LOC of dead test code, but if any future test author expects `Hasty`/`Flyingy`/etc. as quick keyword stubs, they would use real base cards or a fluent `TestCardBuilder` instead.
   - *Recommendation:* Prune the 14 dead stubs in Phase 2A and provide a tiny reusable `TestCardFactory` on `GameTestFixture` if synthetic units/spells are needed.
3. **`DeterministicMatchReplayTest#fullAiVsAiMatchReplaysToIdenticalFinalStateAndWinner` (`20.334 s`, 34.9% of suite):**
   - *Trade-off:* Currently executes two 200-command AI-vs-AI runs AND calls `MatchReplayVerifier.verify()` on both logs (4× 200 commands). Asserting byte-identical logs (`assertArrayEquals(readAllBytes(log1), readAllBytes(log2))`) + running `MatchReplayVerifier.verify(log1)` once (plus pausing clocks) saves ~5 s with **zero assertion loss** (two identical inputs to a deterministic verifier cannot differ). Going further (e.g., lowering `maxCommands` from 200 to 100) would save another ~8–10 s but would shorten the AI-vs-AI match horizon.
   - *Recommendation:* Keep `maxCommands = 200` (zero horizon loss), pause clocks, and assert byte-identical logs + single `verify(log1)`.
4. **Excluding `Guides/docs/*.md` in `Scripts/test_impact.py` (`is_non_runtime_meta`):**
   - *Trade-off:* Adding `Guides/docs/` (Markdown docs only, NOT `Guides/omen_cards.json`) to `is_non_runtime_meta()` prevents doc-only edits from triggering full Server + Client + Integration verification, while keeping `Guides/omen_cards.json` fully covered.
   - *Recommendation:* Add `path.startswith("Guides/docs/") and path.endswith(".md")` to `is_non_runtime_meta()` in Phase 2 alongside `test_test_impact.py` coverage.
5. **Surefire Parallelism (`forkCount` / `parallel=classes`):**
   - *Trade-off:* Enabling Surefire multi-JVM fork parallelism (`forkCount=2`) in `Server/pom.xml` would cut wall time further, but `Server/pom.xml` is outside `OMEN-QA-004`'s declared write prefixes and some `server/` tests share static `Server.gameServer` state (safe across forked JVMs, unsafe within one JVM).
   - *Recommendation:* Keep `Server/pom.xml` untouched in `OMEN-QA-004`; pursue single-JVM algorithmic wins (structural snapshots + clock hygiene) first.

---

## 5. Phase 2 Execution Results (2026-12-11)

All 5 recommendations above were approved and executed end-to-end on `work/omen-qa-004` (rebased onto `main` @ `d654145`, which expanded the server suite from 1,344 to 1,487 tests across 111 classes).

### 5.1 Before / After Metrics (Rebased `main` @ `d654145` Baseline vs. Phase 2)

| Metric | Before (Pre-Refactor @ `69aa5f0`) | After (Phase 2) | Delta |
| --- | ---: | ---: | ---: |
| Executed JUnit test cases (`mvn -B -o test`) | **1,487** | **1,487** | **0 (100% preserved)** |
| `@Test` method annotations | **1,112** | **1,112** | **0 (100% preserved)** |
| Failures / Errors / Skipped | **0 / 0 / 0** | **0 / 0 / 0** | **Clean** |
| `*Test.java` classes | **111** | **80** | **-31 (-27.9%)** |
| Total `.java` files under `Server/src/test/java/com/visitor/` | **133** (111 tests + 22 helpers) | **90** (80 tests + 10 helpers) | **-43 (-32.3%)** |
| Tiny fragmented classes (`<= 3 @Test`) | **42** | **9** | **-33 (-78.6%)** |
| Unused `sets/test/*.java` stubs | **14** | **0** | **-14 pruned** |
| Total test + helper LOC | **29,891** | **29,415** | **-476 net LOC** |
| Maven wall time (`run_quiet_tests.py server`) | **121.0 s** | **75.1 s** | **-45.9 s (-37.9%)** |
| Active Surefire class-elapsed sum | **70.218 s** | **64.890 s** | **-5.328 s (-7.6%)** |
| `ZoneAndDeckRoutingTest` elapsed | **2.659 s** | **1.085 s** | **-1.574 s (-59.2%)** |
| `EngineGlobalInvariantsTest` elapsed | **5.343 s** | **4.712 s** | **-0.631 s (-11.8%)** |
| `Scripts/` Python unit tests (`test_*.py`) | **77 PASS** | **78 PASS** | **+1 new meta-path check** |

### 5.2 Summary of Implemented Changes

1. **Shared Test Fixtures & Helpers (`Server/src/test/java/com/visitor/`):**
   - Enhanced [`GameTestFixture`](../../Server/src/test/java/com/visitor/game/parts/GameTestFixture.java) with structural `StateSnapshot` (Protobuf `equals()` with lazy `toString()` on failure), centralized `Base.turnCount` helpers (`setGlobalTurn`, `advanceGlobalTurn`, `advanceGlobalTurnAndStart`), fluent setup helpers (`fund`, `fundMax`, `board`, `discard`, `resolveTop`, `selectGroup`, `selections`, `assignAttack`, `assignBlock`), and 1 ms prompt helpers (`awaitPrompt`, `runWithForecastTopOrder`).
   - Added [`DeterministicTestGame`](../../Server/src/test/java/com/visitor/game/parts/DeterministicTestGame.java) and [`TestEndpoints`](../../Server/src/test/java/com/visitor/server/TestEndpoints.java) (`RecordingGameEndpoint`, `RecordingDraftEndpoint`, `PromptSpell`), deduplicating inner `DeterministicGame`/`ChoosingGame`/`Capture`/`PromptSpell` classes across `OmenCards001TestSupport`, `AllTransformPairsPriorityLifecycleTest`, `AllTransformPairsCheckpointRegressionTest`, `NewFactionCardsTest`, `NewCardsIntegrationTest`, `HiddenCardPromptTest`, `GameServerLegalityTest`, `MatchSerializationTest`, and `DraftAiTest` (also closing `Game` and interrupting `Draft` clocks in `DraftAiTest`).
2. **Dead Stub Pruning:** Deleted all 14 unreferenced `Server/src/test/java/com/visitor/sets/test/*.java` stubs (verified 0 references across `Server/` and `Scripts/`).
3. **Fragmented-File Consolidation (37 files -> 6 domain suites, zero assertion loss):**
   - `game.parts.CombatKeywordRegressionTest` (8 -> 1, 18 `@Test`, 56 assertions)
   - `game.parts.CardBatchMechanicsRegressionTest` (5 -> 1, 11 `@Test`, 53 assertions)
   - `game.parts.AssetPayoffRegressionTest` (5 -> 1, 10 `@Test`, 44 assertions)
   - `game.parts.EventAndDrainRegressionTest` (7 -> 1, 16 `@Test`, 51 assertions)
   - `game.TransformCoreModelTest` (8 -> 1, 16 `@Test`, 100 assertions)
   - `game.events.GameEventStagingSuiteTest` (4 -> 1, 19 `@Test`, 38 assertions)
4. **Hotspot Optimization:** Structural `GameTestFixture.StateSnapshot` across fuzzers (`ZoneAndDeckRoutingTest` -59.2%, `EngineGlobalInvariantsTest` -11.8%), plus pausing player clocks and asserting byte-identical JSONL logs + single `MatchReplayVerifier.verify(log1)` in `DeterministicMatchReplayTest` with zero horizon loss (`maxCommands = 200` preserved).
5. **`Scripts/test_impact.py` & `Scripts/test_test_impact.py`:** Excluded `Guides/docs/*.md` in `is_non_runtime_meta()` (while preserving `Guides/omen_cards.json`), updated `TRANSFORM_TESTS` (`24 -> 17` entries with `TransformCoreModelTest`), and added newly merged `AiStrategyAndDraftTest`, `AiSimulationHarnessTest`, `CardCatalogMetadataParityTest`, and `OmenSet001Set2RegressionTest` mappings with 0 missing references.

