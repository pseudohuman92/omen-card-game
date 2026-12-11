# Goal: OMEN-BALANCE-002 — Card Pool Balance, Interaction, Text Polish & Token Schema (incl. Folded `CARDS-002`)

- **Goal ID:** `OMEN-BALANCE-002`
- **Status:** `Planned` (Wave 5A; P1 — implements `OMEN-BALANCE-001` P0/P1 proposals + folded `OMEN-CARDS-002` text/token polish)
- **Priority:** `P1`
- **Branch:** `work/omen-balance-002`
- **Dependencies:** `OMEN-BALANCE-001` (done, `4d04dbd`), `OMEN-EVENT-001` (done, `0695f69`), `OMEN-LORE-001` (done, `bf4078b`), `OMEN-COLOR-PIE-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/omen_cards.json`
  - `Guides/OMEN_Rules_Reference.md`
  - `Server/src/main/java/com/visitor/sets/`
  - `Server/src/test/java/com/visitor/`
  - `Client/decks/`
  - `goals/OMEN-BALANCE-002.md`
- **Conflicts With (Serialize):** Any goal editing `Guides/omen_cards.json` or `Server/src/main/java/com/visitor/sets/` (`OMEN-SET-001`, `OMEN-LORE-004`, `OMEN-ENGINE-003`).

## Scope & Standing Invariants

Execute the P0/P1 card pool balance & interaction pass from `CARD_POOL_ANALYSIS.md` §5 plus folded `OMEN-CARDS-002` polish — **obtaining explicit user sign-off on exact card diffs & Shield-absorption ruling before mutating `Guides/omen_cards.json` and `Server/`**:
1. **P0 Interaction & Redundancy:** Add 4–5 Asset-removal/interaction cards across factions, rework strictly dominated `base.CalculatedErasure`, and resolve the `Insight` enabler famine (`base.SingularityProtocol` + E=2–5 `Insight` enablers).
2. **P1 Curve, Outliers & Cohesion:** Add 3–4 mono-Red top-end Units, rein in `base.Prick`, trim top stat outliers (`ZombieAmalgam`, `RecklessMercenary`, `FuneralSentinel`), add per-turn caps to uncapped loop snowballs (`ChainReaction`, `EconomyofSouls`, `SynapticSymbiote`, `GenomeArchive`), differentiate 3 overlapping Blue-hybrid Action pairs, and tune win-more alt-win thresholds (`TheFinalEvolution`, `TheGreatOffering`, `TotalWar`).
3. **Text Polish & Token Schema (folded from `OMEN-CARDS-002`):** Fix `"a allied"` (`Accelerated Mutation`, `Mutagenic Serum`), `"enemy destroyed unit"` (`Mass Extinction`), `"A Soul for A Soul"`, `"cost 4 or less"` → `"{4}"` (`Out of Commission`), clarify `Protective Field` & Shield-absorption vs. *"survives damage"* in `Guides/OMEN_Rules_Reference.md` §13.14, and add `generatedOnly` JSON entries for `Bat` and `Zombie` tokens.

## Acceptance Criteria

- [ ] Present exact before/after card diff table + Shield-absorption ruling (preserving stable `base.*` IDs and color-pie invariants) for explicit user approval before modifying `Guides/omen_cards.json` or `Server/`.
- [ ] Implement all approved balance, interaction, text-polish, and `Bat`/`Zombie` token schema changes across `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Server/src/main/java/com/visitor/sets/`, and `Client/decks/` with consolidated regressions.
- [ ] Pass full local verification (`mvn -B -o test`, `Scripts/artwork_audit.py`, `Client/` 11/11 headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).
