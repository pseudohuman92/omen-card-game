# Goal: OMEN-LORE-004 — Card-to-Lore Integration & Aesthetic Re-Theming

- **Goal ID:** `OMEN-LORE-004`
- **Status:** `Ready for Merge` (registered 2026-12-10; P2; Phase 1 design & naming-collision audit delivered 2026-12-11; Phase 2 user-approved 4 naming-collision renames applied and verified locally 2026-12-11)
- **Priority:** `P2`
- **Branch:** `work/omen-lore-004`
- **Dependencies:** `OMEN-LORE-001` (done, `bf4078b`), `OMEN-LORE-002` (done, `9a33f24`), `OMEN-COLOR-PIE-001` (done, `7642542`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/omen_cards.json`
  - `Guides/docs/LORE_CARD_CYCLE_DESIGN.md`
  - `Server/src/main/java/com/visitor/sets/`
  - `Card Art/`
  - `goals/OMEN-LORE-004.md`
- **Conflicts With (Serialize):** Any goal editing `Guides/omen_cards.json`, `Server/src/main/java/com/visitor/sets/`, or `Card Art/` (`OMEN-SET-001`, `OMEN-BALANCE-002`, `OMEN-CARDS-002`, `OMEN-ART-003`).

## Scope & Standing Invariants

**User Canon Ruling (2026-12-10):** OMEN lore explicitly incorporates **supernatural elements — blending occult, fantasy, and sci-fi** within its contemporary dark-realism world. Do **NOT** strip or sanitize Demon, Vampire, Alien, Necromancer, or sci-fi cards (`Orbital Strike`, `Xenoengineering`, etc.); instead, ground them in OMEN's shared canon.

Bridge the 0% lore-to-card gap and resolve genuine naming collisions identified in `Guides/docs/LORE_AND_FLAVOR_ANALYSIS.md`:
1. **Canon Lore-to-Card Integration (`Guides/docs/LORE_CARD_CYCLE_DESIGN.md`):** Design the 15-card Canonical Character cycle (3/faction from `Lore/characters/`), 5 Canonical Site Assets (`Meridian Annex`, `Weir Nests`, `Ninth Ledger House`, `Cinder Row`, `Bastion Nine`), and 5 Historical Incident Actions, plus explicit lore grounding for OMEN's occult/fantasy/sci-fi card archetypes.
2. **Targeted Naming Collision Fixes Only (preserving `base.*` IDs and supernatural/sci-fi identity):** Escalate only genuine cross-faction/duplicate naming collisions (e.g., `Neural Ascendant` vs. Strain's `Ascendants`, `Mobile Citadel` vs. `The Iron Citadel`) for user sign-off before editing `Guides/omen_cards.json` or `Card Art/`.

## Acceptance Criteria

- [x] Deliver `Guides/docs/LORE_CARD_CYCLE_DESIGN.md` (15 Canonical Characters, 5 Sites, 5 Incidents) incorporating OMEN's occult, fantasy, and sci-fi canon. *(Delivered 2026-12-11; 100% compliant with `OMEN_Color_Pie.md`, `OMEN_Card_Text_Conventions.md`, Dark Low Fantasy visual guidelines, Aegis security/containment framing, and Edda/Oren Vale estranged-relatives canon.)*
- [x] Present only genuine naming-collision fixes (preserving all `base.*` IDs and supernatural/occult/fantasy/sci-fi themes) for explicit user sign-off before editing `Guides/omen_cards.json`, `Server/`, or `Card Art/`. *(4 minimal renames proposed and approved 2026-12-10.)*
- [x] Phase 2 (user-approved 2026-12-10): Apply the 4 approved naming-collision renames (preserving all `base.*` IDs, Java class names, and `Guides/docs/LORE_CARD_CYCLE_DESIGN.md` as the Phase 1 design spec — 25 new lore cycle cards deferred to a future set goal), and pass full local verification (`mvn -B -o test`, `Scripts/artwork_audit.py --strict`, `Client/` headless suites, and `Scripts/` Python tests).

## Phase 2 Applied — 4 Approved Naming-Collision Renames (2026-12-11)

All `base.*` IDs, Java class names, mechanics, stats, subtypes, and all Demon/Vampire/Alien/Necromancer/Undead/sci-fi cards remain **100% untouched**:

| # | Stable ID (Preserved) | Old Display Name | Faction / Type | Collision Rationale | Applied Display Name | Files Updated |
|---|---|---|---|---|---|---|
| 1 | `base.NeuralAscendant` | `Neural Ascendant` | Blue (`{B}{B}`) Generated Unit (Transform of `base.NeuralAnalyst`) | Cross-faction lore collision with Green/Strain's canonical `Ascendants` tendency (`Lore/factions/primordial-strain.md`). | **`Neural Savant`** | `Guides/omen_cards.json`, `Server/src/main/java/com/visitor/sets/base/NeuralAscendant.java`, `NeuralAnalyst.java`, `Card Art/base/Neural Savant.png` |
| 2 | `base.Citadel` | `Mobile Citadel` | Yellow (`{Y}{Y}{Y}`) Generated Unit (Transform of `base.Fortress`) | Same-faction Transform collision with Yellow's `The Iron Citadel` (`base.TheIronCitadel`). *(Avoids `Bastion` due to `Bastion Nine`.)* | **`Mobile Bulwark`** | `Guides/omen_cards.json`, `Server/src/main/java/com/visitor/sets/base/Citadel.java`, `Fortress.java`, `Card Art/base/Mobile Bulwark.png` |
| 3 | `base.KnowledgeBastion` | `Predictive Defense Grid` | Blue/Yellow (`{B}{B}{Y}{Y}`) Asset | Near-duplicate of `BY` Tome `Predictive Defense` (`base.PredictiveDefense`) in the same archetype (alongside `Predictive Shielding`). | **`Containment Telemetry Grid`** | `Guides/omen_cards.json`, `Server/src/main/java/com/visitor/sets/base/KnowledgeBastion.java`, `Card Art/base/Containment Telemetry Grid.png` |
| 4 | `base.RiotMutant` | `Rageborn Mutant` | Green/Red (`{G}{R}`) Unit | Near-duplicate coined prefix vs. `Riotborn Predator` (`base.RiotbornPredator`) inside the same 5-card `GR` pair. | **`Barricade Mutant`** | `Guides/omen_cards.json`, `Server/src/main/java/com/visitor/sets/base/RiotMutant.java`, `Card Art/base/Barricade Mutant.png` |

## Local Verification (Phase 2 — 2026-12-11)

- `python3 Scripts/artwork_audit.py --strict` → **PASS (`total=257 existing=257 missing=0 orphaned=0 issues=0 exact_duplicates=0`)**
- `python3 -B -W error -m unittest discover -s Scripts -v` → **PASS (`77 tests, 0 failures, 0 errors`)**
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-lore-004` (`mvn -B -o test`) → **PASS (`1344 tests, 0 failures, 0 errors, 0 skipped`)**
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite menu_and_assets --root /tmp/omen-wt/omen-lore-004` → **PASS (`54 checks, 0 failures`)**
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite regression --root /tmp/omen-wt/omen-lore-004` → **PASS (`61 checks, 0 failures`)**
- Write-scope check: modified ONLY `Guides/omen_cards.json`, 6 files in `Server/src/main/java/com/visitor/sets/base/`, 4 renamed PNGs in `Card Art/base/`, and `goals/OMEN-LORE-004.md` (zero edits to `GOALS.md`, `Client/`, `Website/`, `Scripts/deploy-*.sh`, or `.github/workflows/`).
