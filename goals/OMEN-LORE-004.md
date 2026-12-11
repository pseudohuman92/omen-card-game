# Goal: OMEN-LORE-004 — Card-to-Lore Integration & Aesthetic Re-Theming

- **Goal ID:** `OMEN-LORE-004`
- **Status:** `Planned` (registered by user 2026-12-10; P2; implements `OMEN-LORE-001` R2.1–R2.2 & R3.1–R3.3)
- **Priority:** `P2`
- **Branch:** `work/omen-lore-004`
- **Dependencies:** `OMEN-LORE-001` (done, `bf4078b`), `OMEN-LORE-002` (Aegis org lore + folded `LORE-003` hygiene)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/omen_cards.json`
  - `Guides/docs/LORE_CARD_CYCLE_DESIGN.md`
  - `Server/src/main/java/com/visitor/sets/`
  - `Card Art/`
  - `goals/OMEN-LORE-004.md`
- **Conflicts With (Serialize):** Any goal editing `Guides/omen_cards.json`, `Server/src/main/java/com/visitor/sets/`, or `Card Art/` (`OMEN-SET-001`, `OMEN-BALANCE-002`, `OMEN-CARDS-002`, `OMEN-ART-003`).

## Scope & Standing Invariants

Bridge the 0% lore-to-card gap and resolve aesthetic/naming holdovers identified in `Guides/docs/LORE_AND_FLAVOR_ANALYSIS.md` §4 (R2.1–R2.2, R3.1–R3.3) — **escalating exact rename/re-theme tables for user approval before mutating `Guides/omen_cards.json` or `Card Art/`**:
1. **Aesthetic & Naming Refinements (preserving `base.*` IDs and mechanics):** Re-theme off-setting holdovers (`Demon`, `Alien`, `Vampire`, `Stormtrooper`, `Nuclear Blast`, `Orbital Strike`, `Neural Ascendant` collision with Strain's Ascendants, `Mobile Citadel` collision with `The Iron Citadel`, and `Human/Robber`) and sync card art filenames/illustrations cleanly.
2. **Canonical Character/Site/Incident Cycle Design (`Guides/docs/LORE_CARD_CYCLE_DESIGN.md`):** Design the 15-card Canonical Character cycle (3/faction from `Lore/characters/`), 5 Canonical Site Assets (`Meridian Annex`, `Weir Nests`, `Ninth Ledger House`, `Cinder Row`, `Bastion Nine`), and 5 Historical Incident Actions.

## Acceptance Criteria

- [ ] Present exact card rename/subtype re-theme table (preserving all `base.*` IDs) for explicit user sign-off before editing `Guides/omen_cards.json`, `Server/`, or `Card Art/`.
- [ ] Apply all approved renames/re-themes across `Guides/omen_cards.json`, `Server/`, and `Card Art/` (with `Scripts/artwork_audit.py` reporting 0 missing/orphaned art) and deliver `Guides/docs/LORE_CARD_CYCLE_DESIGN.md`.
- [ ] Pass full local verification (`mvn -B -o test`, `Scripts/artwork_audit.py`, `Client/` headless suites, and `Scripts/` Python tests).
