# Goal: OMEN-BALANCE-004 — Apply Approved OMEN-BALANCE-003 Set 2 Card Balance, Draft Collation & AI Tuning

- **Goal ID:** `OMEN-BALANCE-004`
- **Status:** `Complete — Verified on work/omen-balance-004 (ready for Coordinator merge)`
- **Priority:** `P1`
- **Branch:** `work/omen-balance-004`
- **Dependencies:** `OMEN-BALANCE-003` (done), `OMEN-NET-TERMINOLOGY-001`
- **Recommended Quota Track:** `Orchestrator (Pro)`
- **Declared Write Prefixes:**
  - `Guides/omen_cards.json`
  - `Guides/docs/SET2_BALANCE_REPORT.md`
  - `Server/src/main/java/com/visitor/sets/set2/`
  - `Server/src/main/java/com/visitor/sets/base/NeuralShutdown.java`
  - `Server/src/main/java/com/visitor/sets/base/SignalInterruption.java`
  - `Server/src/main/java/com/visitor/game/Draft.java`
  - `Server/src/main/java/com/visitor/game/DraftAi.java`
  - `Server/src/main/java/com/visitor/game/AiStrategy.java`
  - `Server/src/main/java/com/visitor/ai/`
  - `Server/src/test/java/com/visitor/card/`
  - `Server/src/test/java/com/visitor/ai/`
  - `Server/src/test/java/com/visitor/game/`
  - `Server/src/test/java/com/visitor/sets/OmenBalance002RegressionTest.java`
  - `goals/OMEN-BALANCE-004.md`
- **Conflicts With (Serialize):** Any goal editing `Guides/omen_cards.json`, `Server/src/main/java/com/visitor/sets/`, or `Server/src/main/java/com/visitor/ai/`. *(100% write-disjoint from `OMEN-AUTH-UI-001`!)*

## Scope & Standing Invariants

Apply all user-approved recommendations from `Guides/docs/SET2_BALANCE_REPORT.md` §6 cleanly while maintaining 100% parity between `Guides/omen_cards.json`, Java card classes, and `CardCatalogMetadataParityTest` (and preserving all color-pie invariants):

1. **High-Priority Set 2 Hybrid Buffs (`Guides/omen_cards.json` + `Server/src/main/java/com/visitor/sets/set2/`):**
   - `set2.MnemonicReclaimer`: reduce Knowledge from 3 pips to `{B}{P}` (2 pips) and buff stats `2/3` → `2/4`.
   - `set2.AshenReclaimer`: buff stats `3/4` → `4/4` and reduce Knowledge `{P}{R}{R}` → `{P}{R}`.
   - `set2.MemorialWard`: reduce Essence cost by `1` (keep text/effects cleanly synced with JSON).
   - `set2.DefensiveCalculation` & `set2.PredictiveShielding`: keep `{B}{Y}` (already 2 pips) and add `Forecast 1` rider (`Forecast 1` before draw on `DefensiveCalculation`; `When this Asset enters play, Forecast 1.` on `PredictiveShielding`).
2. **Targeted Blue Disruption Soft Nerf (`Guides/omen_cards.json` + `Server/src/main/java/com/visitor/sets/base/`):**
   - Increase Knowledge requirement by `+1{B}` on `base.NeuralShutdown` (`{B}` → `{B}{B}`) and `base.SignalInterruption` (`{B}{B}` → `{B}{B}{B}`).
3. **Draft Hybrid-Pair Normalized Collation (`Server/src/main/java/com/visitor/game/Draft.java` + `AiStrategyBenchmark.java`):**
   - Apply pair-normalized hybrid weighting during Draft pack collation (`Draft.sampleNormalizedPack`) so Purple/Red (14 hybrids, weight `0.5` each) is offered at the same pair frequency (`7.0` total weight) as the other 9 hybrid pairs (7 each, weight `1.0`).
4. **AI Heuristic Tuning (`Server/src/main/java/com/visitor/game/DraftAi.java`, `Server/src/main/java/com/visitor/game/AiStrategy.java`):**
   - Improved `DraftAi` valuation to penalize inefficient 4+ cost bodies and narrow Blitz lords (`base.InsurgentCommander`) and stop classifying face-only pings as unit removal.
   - Improved `AiStrategy` self-sacrifice sequencing (defer pre-combat ready-attacker sacrifices, avoid sacrificing high-value bombs into minor outlets, fix enemy threat scoring on sacrifice+removal spells like `base.ASoulforaSoul`, and fix `NaturalSelection` pairwise targeting when `Playable` emits a 0-target resolve effect).
5. **Post-Patch Re-Simulation & Report Update (`Guides/docs/SET2_BALANCE_REPORT.md`):**
   - Re-ran `Scripts/card_balance_audit.py --markdown --strict` and deterministic `Set2BalanceSimulationTest` batch (seed `20261212`, 175 games, 0 failures) and appended **§7 Post-Patch Delta** to `Guides/docs/SET2_BALANCE_REPORT.md`.

## Acceptance Criteria

- [x] All approved card adjustments are synced 1:1 between `Guides/omen_cards.json` and Java card classes (`CardCatalogMetadataParityTest` PASS, `card_balance_audit.py --strict` PASS, 0 color-pie violations).
- [x] Draft collation normalizes hybrid-pair offer rates and AI heuristics fix `InsurgentCommander` trap picking + Purple sacrifice sequencing (covered by `OmenBalance004RegressionTest` + full JUnit suite).
- [x] Full local verification passes (`server`, `python`, `integration:full` `--port 0`) and `Guides/docs/SET2_BALANCE_REPORT.md` records verified before/after metrics.

## Local Verification Receipt (2026-12-12)

- `python3 Scripts/card_balance_audit.py --markdown --strict` → **PASS** (272 cards, 239 deck-buildable, 0 color-pie violations)
- `java ... com.visitor.ai.Set2BalanceSimulationTest --seed 20261212 --matches-per-pair 1 --bo3-pairs 15 --drafts 10 --sealed 8 --out /tmp/omen-set2-balance-sim-post.json` → **PASS** (175 games, 0 failures; Bo1 P1 `55.2% → 50.5%`, Mono/Hybrid gap `17.1pp → 8.6pp`, Draft Purple/Red share `35.0% → 15.0%`, Sealed P1 `62.5% → 56.3%`)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server` → **PASS** (`tests=1660 | failures=0 | errors=0 | skipped=0`)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python` → **PASS** (`tests=120 | failures=0 | errors=0 | skipped=0`)
- `python3 Scripts/run_backend_integration.py --root . --report /tmp/bal004_int.json --port 0 --scenario full` → **PASS** (`import=passed, server=passed, checks=146, failures=0`)
