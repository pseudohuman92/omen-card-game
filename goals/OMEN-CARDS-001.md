# Goal: OMEN-CARDS-001 — Complete 257-Card Catalogue & Transform Lifecycle

- **Goal ID:** `OMEN-CARDS-001`
- **Status:** `Complete` (P1; verified & merged 2026-12-10; Server 1,284/1,284, integration:full 120/120, Python 61/61)
- **Priority:** `P1`
- **Branch:** `work/omen-cards-001`
- **Dependencies:** `OMEN-PROTO-001` (complete)
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` or `Claude Sonnet 5.5` (escalate selectively for shared engine fixes)
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/sets/`
  - `Server/src/test/java/com/visitor/sets/`
  - `goals/OMEN-CARDS-001.md`
- **Parallelism:** Disjoint from `Server/.../game/` core edits; safe to run in parallel with `OMEN-ENGINE-001` (or `OMEN-EVENT-001`), `OMEN-ART-QA-002`, and Client-only goals.

## Approved Rulings & Latest Verified State

- **Catalogue parity baseline:** 257 approved card records, 26 Transform pairs, 0 missing Java classes, 1 legacy extra class `base.SkyMarcher` (preserved pending explicit disposition), 257 artwork filename matches.
- **Alternate-victory rulings (2026-12-09):** Nonrespondable settlement at existing event checkpoints (no Fast/priority response window); revalidate source/controller/condition at settlement; simultaneous qualifying claims award victory to the **turn player** (no draw protocol outcome needed).
- **Final completion & reconciliation (2026-12-10):**
  - Landed full 257-card `Server/src/main/java/com/visitor/sets/` parity batch (183 files + 1,320-line `OmenCards001CatalogueAndMechanicsRegressionTest.java`).
  - Fixed `NeurogeneticCultivator` entry-trigger ordering bug (gain `{B}` before evaluating `{B}{B}{G}{G}` threshold) and `BloodPrice` deck-out filler in `OmenCards001CatalogueAndMechanicsRegressionTest`.
  - Reconciled 5 legacy `Server/src/test/java/com/visitor/game/parts/` test classes (`ClientActionLegalityTest`, `StrainCardsTest`, `MulticolorCardsTest`, `NewCardsIntegrationTest`, `NewFactionCardsTest`) with current `Guides/omen_cards.json` (retired `Research`/`Graft`, no Red Trample, no Yellow Vigilance, updated printed stats/costs/triggers).
  - **Local verification (2026-12-10):**
    - `run_quiet_tests.py server`: **1,284 / 1,284 PASS** (0 failures, 0 errors, 0 skipped)
    - `run_quiet_tests.py integration --scenario full`: **120 / 120 PASS** (0 failures)
    - `python3 -B -W error -m unittest discover -s Scripts -v`: **61 / 61 PASS**

## Acceptance Criteria

- [x] Recalculate current catalogue coverage locally and verify all 257 approved card records (`base.SkyMarcher` preserved without unapproved deletion).
- [x] Verify and complete remaining card-specific rules discrepancies against `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, and `Guides/Implementation/OMEN_Implementation_Guide.md`.
- [x] Complete and locally verify full Transform lifecycle invariants across all 26 pairs.
- [x] Complete consolidated card-specific real-engine regressions (`OmenCards001CatalogueAndMechanicsRegressionTest` + reconciled `game/parts/` tests).
- [x] Verify locally across Server (1,284/1,284), Python (61/61 `-W error`), and standalone backend integration (`integration:full` 120/120).
