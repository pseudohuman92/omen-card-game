# Goal: OMEN-BALANCE-002 — Card Pool Balance, Interaction, Text Polish & Token Schema (incl. Folded `CARDS-002`)

- **Goal ID:** `OMEN-BALANCE-002`
- **Status:** `Done — Ready for Merge` (Wave 5B; P1 — implemented all user-approved `OMEN-BALANCE-001` P0/P1 proposals + `OMEN-COLOR-PIE-001` Option A rulings + folded `OMEN-CARDS-002` text/token polish)
- **Priority:** `P1`
- **Branch:** `work/omen-balance-002`
- **Dependencies:** `OMEN-BALANCE-001` (done, `4d04dbd`), `OMEN-EVENT-001` (done, `0695f69`), `OMEN-LORE-001` (done, `bf4078b`), `OMEN-COLOR-PIE-001` (done, all 7 Option A rulings approved 2026-12-10)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/BALANCE_PASS_DIFF_PROPOSAL.md` (Phase 1)
  - `Guides/omen_cards.json` (Phase 2 — gated on user sign-off)
  - `Guides/OMEN_Rules_Reference.md` (Phase 2 — gated on user sign-off)
  - `Server/src/main/java/com/visitor/sets/` (Phase 2 — gated on user sign-off)
  - `Server/src/test/java/com/visitor/` (Phase 2 — gated on user sign-off)
  - `Client/decks/` (Phase 2 — gated on user sign-off)
  - `goals/OMEN-BALANCE-002.md`
- **Conflicts With (Serialize):** Any goal editing `Guides/omen_cards.json` or `Server/src/main/java/com/visitor/sets/` (`OMEN-SET-001`, `OMEN-LORE-004`, `OMEN-ENGINE-003`).

## Scope & Standing Invariants

Execute the P0/P1 card pool balance & interaction pass from `CARD_POOL_ANALYSIS.md` §5, all 7 approved `OMEN-COLOR-PIE-001` Option A rulings, plus folded `OMEN-CARDS-002` polish — **obtaining explicit user sign-off on exact card diffs & Shield-absorption ruling before mutating `Guides/omen_cards.json` and `Server/`**:
1. **Color-Pie Break & Major Bend Fixes (10 existing cards):** `base.Prick` (6A), `base.RealityRejection` (5A), `base.SingularityProtocol` (5A + Insight/Extrapolate), Red/Yellow draw & sweeper tightening (`SpoilsofWar`, `CombatSupplies`, `BlitzRobbers`/`NotoriousRaiders`, `EmergencyResupply`, `BarrierRecyclingSystem`, `OrbitalStrike`).
2. **P0 Interaction & Redundancy (6 existing + 9 new main cards):** 5-faction Asset interaction (Decision 1A: Red `DemolitionCharge`, Green `StructuralReclamation`, Purple `ForeclosureWrit` [`Lien N`], Yellow `ContainmentLockdown` [`Lockdown N`], Blue reworked `CalculatedErasure` & `RealityRejection` [`Displace N`]), narrow Blue `Cancel` (`SignalInterruption`, 2A), hand disruption (`LedgerAudit`, `ComplianceHold`, 3A), opponent graveyard `Purge` (`SoulForeclosure`, `SanctuaryQuarantine`, `RecycledBiomass`, 7A), and 5 `Insight 1` enablers (bringing main `Insight` enablers from 3 → 9).
3. **P1 Curve, Outliers & Cohesion (13 existing + 4 new mono-Red Units):** 4 mono-Red top-end Units (`CinderRowBreacher`, `OrdnanceVanguard`, `ScorchlineDemolisher`, `AshfrontSiegebreaker`; mono-Red Units 7 → 11), 3 stat trims (`ZombieAmalgam`, `RecklessMercenary`, `FuneralSentinel`), 4 per-turn caps (`ChainReaction`, `EconomyofSouls`, `SynapticSymbiote`, `GenomeArchive`), 3 Blue-hybrid Action differentiations (`DirectedEvolution`, `CalculatedAssault`, `ContingencyMatrix`), and 3 alt-win threshold reductions (`TheFinalEvolution`, `TheGreatOffering`, `TotalWar`).
4. **Text Polish & Token Schema (folded from `OMEN-CARDS-002`, 8 existing + 2 `generatedOnly`):** Wording fixes (`AcceleratedMutation`, `ExperimentalSerum`, `Contagion`, `ASoulforASoul`, `OutofCommision`, `ProtectiveField`), `Guides/OMEN_Rules_Reference.md` §13.14 Shield-absorption + `ProtectiveField` ruling + Fortify alignment (`ArmoredSurvivor`, `BastionEvolution`), and `generatedOnly` JSON entries for `base.Bat` and `base.Zombie`.

## Phase 1 Deliverable & User Approval Checklist

- **Proposal Document:** `Guides/docs/BALANCE_PASS_DIFF_PROPOSAL.md` (**37** existing cards modified with zero ID renames; **15** new cards added = 13 main-deckable + 2 `generatedOnly` tokens; catalog 257 → 272).
- **Awaiting Explicit User Sign-Off On:**
  1. `base.Prick`: Rec. A1 (Red `{R}`, E=1 Fast forked 1-dmg ping to up to 2 enemy units) vs. Alt A2 (Colorless E=1 Fast 1-dmg to unit without Shield).
  2. Color-Pie & Draw/Sweeper reworks (9 other cards in §1).
  3. P0 Interaction & `Insight` batch (6 existing + 9 new main cards in §2).
  4. P1 Curve, Stat Trims, Loop Caps, Blue-Hybrid differentiations, and Alt-Win thresholds (13 existing + 4 new mono-Red Units in §3).
  5. Folded `OMEN-CARDS-002` text polish, §13.14 Option 1 Shield-absorption + `ProtectiveField` ruling, and `base.Bat`/`base.Zombie` `generatedOnly` JSON entries (§4).

## Acceptance Criteria

- [x] Present exact before/after card diff table + Shield-absorption ruling (preserving stable `base.*` IDs and color-pie invariants) in `Guides/docs/BALANCE_PASS_DIFF_PROPOSAL.md` for explicit user approval before modifying `Guides/omen_cards.json` or `Server/`.
- [x] Implement all approved balance, interaction, text-polish, and `Bat`/`Zombie` token schema changes across `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Server/src/main/java/com/visitor/sets/`, `Card Art/base/`, and `Server/src/test/java/com/visitor/` with consolidated regressions.
- [x] Pass full local verification (`mvn -B -o test`, `Scripts/artwork_audit.py --strict`, `Client/` 11/11 headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).

## Phase 2 Implementation & Local Verification (2026-12-11)

- **Catalog & Art Delta:** 257 → **272** cards (239 main-deckable, 33 `generatedOnly` incl. `base.Bat` & `base.Zombie`); **37** existing cards modified with zero `base.*` ID renames; **15** new card classes + **15** `750x1050` Dark Low Fantasy artworks installed in `Card Art/base/`; `Card Art/base/A Soul for A Soul.png` renamed to `Card Art/base/A Soul for a Soul.png`.
- **Engine Primitives:** Added `Shrapnel N` numbered keyword, `Displace N` deck-tuck, `Lien N` turn-start upkeep tax, `Lockdown N` Asset ability/observer/Transform/alt-win disable, impulse reveal + EOT purge, temporary hand cost tax (`ComplianceHold`), composite discard target zones (`Both_Discard_Pile`, `Opponent_Discard_Pile`), and `shieldAbsorbedThisTurn` turn history.
- **Local Verification Results:**
  - `python3 Scripts/artwork_audit.py --strict` → **PASS** (272/272, 0 missing, 0 orphaned, 0 issues, 0 exact duplicates)
  - `python3 -B -W error -m unittest discover -s Scripts -v` → **PASS** (77/77)
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-balance-002` → **PASS** (1411/1411, 0 failures, 0 errors, 0 skipped; includes 16 new tests in `OmenBalance002RegressionTest`)
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite all --root /tmp/omen-wt/omen-balance-002` → **PASS** (11/11 headless suites)
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration --root /tmp/omen-wt/omen-balance-002` → **PASS** (120/120 checks, `--port 0`)

