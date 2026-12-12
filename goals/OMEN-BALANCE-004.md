# Goal: OMEN-BALANCE-004 — Apply Approved OMEN-BALANCE-003 Set 2 Card Balance, Draft Collation & AI Tuning

- **Goal ID:** `OMEN-BALANCE-004`
- **Status:** `Approved / Queued (Wave 12D — Parallel with AUTH-UI-001)` (explicitly approved & requested by user 2026-12-12)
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
  - `Server/src/main/java/com/visitor/ai/`
  - `Server/src/test/java/com/visitor/card/`
  - `Server/src/test/java/com/visitor/ai/`
  - `Server/src/test/java/com/visitor/game/`
  - `goals/OMEN-BALANCE-004.md`
- **Conflicts With (Serialize):** Any goal editing `Guides/omen_cards.json`, `Server/src/main/java/com/visitor/sets/`, or `Server/src/main/java/com/visitor/ai/`. *(100% write-disjoint from `OMEN-AUTH-UI-001`!)*

## Scope & Standing Invariants

Apply all user-approved recommendations from `Guides/docs/SET2_BALANCE_REPORT.md` §6 cleanly while maintaining 100% parity between `Guides/omen_cards.json`, Java card classes, and `CardCatalogMetadataParityTest` (and preserving all color-pie invariants):

1. **High-Priority Set 2 Hybrid Buffs (`Guides/omen_cards.json` + `Server/src/main/java/com/visitor/sets/set2/`):**
   - `set2.MnemonicReclaimer`: reduce Knowledge from 3 pips to `{B}{P}` (2 pips) and buff stats `2/3` → `2/4`.
   - `set2.AshenReclaimer`: buff stats `3/4` → `4/4` and reduce Knowledge `{P}{R}{R}` → `{P}{R}`.
   - `set2.MemorialWard`: reduce Essence cost by `1` (keep text/effects cleanly synced with JSON).
   - `set2.DefensiveCalculation` & `set2.PredictiveShielding`: reduce Knowledge by `1` pip to `{B}{Y}` and add `Forecast 1` rider so reactive B/Y spells smooth draws and stop stranding in hand.
2. **Targeted Blue Disruption Soft Nerf (`Guides/omen_cards.json` + `Server/src/main/java/com/visitor/sets/base/`):**
   - Increase Knowledge requirement by `+1{B}` on `base.NeuralShutdown` and `base.SignalInterruption` to temper Blue's 85.7% Bo1 AI control win rate without breaking mono-Blue identity.
3. **Draft Hybrid-Pair Normalized Collation (`Server/src/main/java/com/visitor/game/Draft.java`):**
   - Apply pair-normalized hybrid weighting during Draft pack collation so Purple/Red (14 hybrids) is offered at the same pair frequency as the other 9 hybrid pairs (7 each), eliminating the 35% Purple/Red Draft skew.
4. **AI Heuristic Tuning (`Server/src/main/java/com/visitor/ai/`):**
   - Improve `DraftAi` valuation so inefficient high-cost bodies like `base.InsurgentCommander` are no longer 100%-picked traps.
   - Improve `AiStrategy` self-sacrifice sequencing so Purple/Covenant sacrifice decks play cleaner lines.
5. **Post-Patch Re-Simulation & Report Update (`Guides/docs/SET2_BALANCE_REPORT.md`):**
   - Re-run `Scripts/card_balance_audit.py --markdown --strict` and the deterministic 176-game `Set2BalanceSimulationTest` batch (seed `20261212`) and append a concise **§7 Post-Patch Delta** table to `Guides/docs/SET2_BALANCE_REPORT.md`.

## Acceptance Criteria

- [ ] All approved card adjustments are synced 1:1 between `Guides/omen_cards.json` and Java card classes (`CardCatalogMetadataParityTest` PASS, `card_balance_audit.py --strict` PASS, 0 color-pie violations).
- [ ] Draft collation normalizes hybrid-pair offer rates and AI heuristics fix `InsurgentCommander` trap picking + Purple sacrifice sequencing (covered by JUnit tests).
- [ ] Full local verification passes (`server`, `python`, `integration:full` `--port 0`) and `Guides/docs/SET2_BALANCE_REPORT.md` records verified before/after metrics.
