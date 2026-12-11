# Goal: OMEN-LORE-004 — Card-to-Lore Integration & Aesthetic Re-Theming

- **Goal ID:** `OMEN-LORE-004`
- **Status:** `Planned` (registered by user 2026-12-10; P2; implements `OMEN-LORE-001` R2.1–R2.2 & R3.1–R3.3)
- **Priority:** `P2`
- **Branch:** `work/omen-lore-004`
- **Dependencies:** `OMEN-LORE-001` (done, `bf4078b`), `OMEN-LORE-002` (done, `9a33f24`), `OMEN-COLOR-PIE-001` (faction mechanical color pies)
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

- [ ] Deliver `Guides/docs/LORE_CARD_CYCLE_DESIGN.md` (15 Canonical Characters, 5 Sites, 5 Incidents) incorporating OMEN's occult, fantasy, and sci-fi canon.
- [ ] Present only genuine naming-collision fixes (preserving all `base.*` IDs and supernatural/occult/fantasy/sci-fi themes) for explicit user sign-off before editing `Guides/omen_cards.json`, `Server/`, or `Card Art/`.
- [ ] Pass full local verification (`mvn -B -o test`, `Scripts/artwork_audit.py`, `Client/` headless suites, and `Scripts/` Python tests).
