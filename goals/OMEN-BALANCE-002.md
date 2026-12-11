# Goal: OMEN-BALANCE-002 — P0/P1 Card Pool Balance & Interaction Pass

- **Goal ID:** `OMEN-BALANCE-002`
- **Status:** `Planned` (registered by user 2026-12-10; P1; implements approved `OMEN-BALANCE-001` P0/P1 proposals)
- **Priority:** `P1`
- **Branch:** `work/omen-balance-002`
- **Dependencies:** `OMEN-BALANCE-001` (done, `4d04dbd`), `OMEN-EVENT-001` (done)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/omen_cards.json`
  - `Server/src/main/java/com/visitor/sets/`
  - `Server/src/test/java/com/visitor/`
  - `Client/decks/`
  - `goals/OMEN-BALANCE-002.md`
- **Conflicts With (Serialize):** Any goal editing `Guides/omen_cards.json` or `Server/src/main/java/com/visitor/sets/` (`OMEN-SET-001`, `OMEN-CARDS-002`, `OMEN-LORE-004`, `OMEN-ENGINE-003`).

## Scope & Standing Invariants

Execute the P0 and P1 card pool balance & interaction proposals from `Guides/docs/CARD_POOL_ANALYSIS.md` §5 — **obtaining explicit user sign-off on exact card stat/text edits before mutating `Guides/omen_cards.json` and `Server/`**:
1. **P0 Interaction & Redundancy:** Add 4–5 Asset-removal/interaction cards across factions, rework strictly dominated `base.CalculatedErasure`, and resolve the `Insight` enabler famine (`base.SingularityProtocol` + E=2–5 `Insight` enablers).
2. **P1 Curve, Outliers & Cohesion:** Add 3–4 mono-Red top-end Units, rein in `base.Prick` (0-cost colorless Shield-stripper), trim top stat outliers (`ZombieAmalgam`, `RecklessMercenary`, `FuneralSentinel`), add per-turn caps to uncapped loop snowballs (`ChainReaction`, `EconomyofSouls`, `SynapticSymbiote`, `GenomeArchive`), differentiate 3 overlapping Blue-hybrid Action pairs, and tune win-more alt-win thresholds (`TheFinalEvolution`, `TheGreatOffering`, `TotalWar`).

## Acceptance Criteria

- [ ] Present exact before/after card diff table (preserving stable `base.*` IDs and color-pie invariants) for explicit user approval before modifying `Guides/omen_cards.json` or `Server/`.
- [ ] Implement all approved balance/interaction changes across `Guides/omen_cards.json`, `Server/src/main/java/com/visitor/sets/`, and starter decks (`Client/decks/` if affected) with consolidated unit/integration regressions.
- [ ] Pass full local verification (`mvn -B -o test`, `Client/` 11/11 headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).
