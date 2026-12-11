# Goal: OMEN-LORE-004 — Card-to-Lore Integration & Aesthetic Re-Theming

- **Goal ID:** `OMEN-LORE-004`
- **Status:** `Awaiting User Sign-Off (Phase 1 Complete)` (registered 2026-12-10; P2; Phase 1 design & naming-collision audit delivered 2026-12-11; Phase 2 mutations to `Guides/omen_cards.json`, `Server/`, and `Card Art/` gated on explicit user sign-off)
- **Priority:** `P2`
- **Branch:** `work/omen-lore-004`
- **Dependencies:** `OMEN-LORE-001` (done, `bf4078b`), `OMEN-LORE-002` (done, `9a33f24`), `OMEN-COLOR-PIE-001` (done, `7642542`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/omen_cards.json` *(Phase 2 only — untouched in Phase 1)*
  - `Guides/docs/LORE_CARD_CYCLE_DESIGN.md`
  - `Server/src/main/java/com/visitor/sets/` *(Phase 2 only — untouched in Phase 1)*
  - `Card Art/` *(Phase 2 only — untouched in Phase 1)*
  - `goals/OMEN-LORE-004.md`
- **Conflicts With (Serialize):** Any goal editing `Guides/omen_cards.json`, `Server/src/main/java/com/visitor/sets/`, or `Card Art/` (`OMEN-SET-001`, `OMEN-BALANCE-002`, `OMEN-CARDS-002`, `OMEN-ART-003`).

## Scope & Standing Invariants

**User Canon Ruling (2026-12-10):** OMEN lore explicitly incorporates **supernatural elements — blending occult, fantasy, and sci-fi** within its contemporary dark-realism world. Do **NOT** strip or sanitize Demon, Vampire, Alien, Necromancer, or sci-fi cards (`Orbital Strike`, `Xenoengineering`, etc.); instead, ground them in OMEN's shared canon.

Bridge the 0% lore-to-card gap and resolve genuine naming collisions identified in `Guides/docs/LORE_AND_FLAVOR_ANALYSIS.md`:
1. **Canon Lore-to-Card Integration (`Guides/docs/LORE_CARD_CYCLE_DESIGN.md`):** Design the 15-card Canonical Character cycle (3/faction from `Lore/characters/`), 5 Canonical Site Assets (`Meridian Annex`, `Weir Nests`, `Ninth Ledger House`, `Cinder Row`, `Bastion Nine`), and 5 Historical Incident Actions, plus explicit lore grounding for OMEN's occult/fantasy/sci-fi card archetypes.
2. **Targeted Naming Collision Fixes Only (preserving `base.*` IDs and supernatural/sci-fi identity):** Escalate only genuine cross-faction/duplicate naming collisions (e.g., `Neural Ascendant` vs. Strain's `Ascendants`, `Mobile Citadel` vs. `The Iron Citadel`) for user sign-off before editing `Guides/omen_cards.json` or `Card Art/`.

## Acceptance Criteria

- [x] Deliver `Guides/docs/LORE_CARD_CYCLE_DESIGN.md` (15 Canonical Characters, 5 Sites, 5 Incidents) incorporating OMEN's occult, fantasy, and sci-fi canon. *(Delivered 2026-12-11; 100% compliant with `OMEN_Color_Pie.md`, `OMEN_Card_Text_Conventions.md`, Dark Low Fantasy visual guidelines, Aegis security/containment framing, and Edda/Oren Vale estranged-relatives canon.)*
- [x] Present only genuine naming-collision fixes (preserving all `base.*` IDs and supernatural/occult/fantasy/sci-fi themes) for explicit user sign-off before editing `Guides/omen_cards.json`, `Server/`, or `Card Art/`. *(4 minimal renames proposed below; zero mutations made to card DB, Server, or Card Art.)*
- [ ] Phase 2 (after explicit user sign-off): Apply approved naming-collision fixes and/or canonical lore cycle entries, and pass full local verification (`mvn -B -o test`, `Scripts/artwork_audit.py`, `Client/` headless suites, and `Scripts/` Python tests).

## Phase 1 Escalation — Minimal Naming-Collision Rename Proposal (For User Sign-Off)

Read-only audit of all 257 cards in `Guides/omen_cards.json` found **0 exact duplicate names** and **4 genuine naming collisions**. All `base.*` IDs, mechanics, stats, subtypes, and all Demon/Vampire/Alien/Necromancer/Undead/sci-fi cards remain **100% untouched**:

| # | Stable ID (Preserved) | Current Display Name | Faction / Type | Collision Rationale | Proposed Display Name | Phase 2 Scope |
|---|---|---|---|---|---|---|
| 1 | `base.NeuralAscendant` | `Neural Ascendant` | Blue (`{B}{B}`) Generated Unit (Transform of `base.NeuralAnalyst`) | Cross-faction lore collision with Green/Strain's canonical `Ascendants` tendency (`Lore/factions/primordial-strain.md`). | **`Neural Savant`** | Display name, `base.NeuralAnalyst` Transform text, art filename |
| 2 | `base.Citadel` | `Mobile Citadel` | Yellow (`{Y}{Y}{Y}`) Generated Unit (Transform of `base.Fortress`) | Same-faction Transform collision with Yellow's `The Iron Citadel` (`base.TheIronCitadel`). *(Avoids `Bastion` due to `Bastion Nine`.)* | **`Mobile Bulwark`** | Display name, `base.Fortress` Transform text, art filename |
| 3 | `base.KnowledgeBastion` | `Predictive Defense Grid` | Blue/Yellow (`{B}{B}{Y}{Y}`) Asset | Near-duplicate of `BY` Tome `Predictive Defense` (`base.PredictiveDefense`) in the same archetype (alongside `Predictive Shielding`). | **`Containment Telemetry Grid`** | Display name & art filename only |
| 4 | `base.RiotMutant` | `Rageborn Mutant` | Green/Red (`{G}{R}`) Unit | Near-duplicate coined prefix vs. `Riotborn Predator` (`base.RiotbornPredator`) inside the same 5-card `GR` pair. | **`Barricade Mutant`** | Display name & art filename only |

## Local Verification (Phase 1 — 2026-12-11)

- `python3 -B -W error -m unittest discover -s Scripts -v` → **PASS (77 tests, 0 failures, 0 errors)**
- Write-scope check: modified ONLY `Guides/docs/LORE_CARD_CYCLE_DESIGN.md` and `goals/OMEN-LORE-004.md` (zero edits to `GOALS.md`, `Guides/omen_cards.json`, `Server/`, `Card Art/`, `Lore/`, `Client/`, or `Website/`).
