# Goal: OMEN-LORE-001 — Game Lore & Flavor Analysis

- **Goal ID:** `OMEN-LORE-001`
- **Status:** `Verified Locally` (analysis-only; completed 2026-12-10 on `work/omen-lore-001`; P2)
- **Priority:** `P2`
- **Branch:** `work/omen-lore-001`
- **Dependencies:** None (`Lore/`, `Guides/omen_cards.json`, `Guides/design_ideas.md`, `Guides/OMEN_Visual_Aesthetic_Guidelines.md` authoritative)
- **Recommended Quota Track:** `Orchestrator (Neon Medium -> Hydrogen Medium)` / `Claude Opus 5.5 -> Sonnet 5.5` (with `omen-scout` `model: flash` for `Lore/` + card flavor scans)
- **Declared Write Prefixes:**
  - `Guides/docs/LORE_AND_FLAVOR_ANALYSIS.md`
  - `goals/OMEN-LORE-001.md`
- **Parallelism:** Analysis-only documentation scope; 100% disjoint from `Server/`, `Client/`, `Website/`, `Card Art/`, `.github/`, `Lore/`, and `Guides/omen_cards.json`. Safe to run in parallel with any implementation wave.

## Scope & Boundaries

Conduct a comprehensive audit and critique of OMEN's worldbuilding, narrative cohesion, and card-level flavor across `Lore/` (`README.md`, `ancient-hidden-reality.md`, `conflict.md`, `factions/`, `characters/`), `Guides/design_ideas.md`, `Guides/multicolor_design_ideas.md`, `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, `Guides/OMEN_Card_Text_Conventions.md`, and `Guides/omen_cards.json` (card names, subtypes, flavor/tone, faction voice, character representation, and consistency with OMEN's contemporary dark-realism aesthetic).

- **Analysis-only authorization boundary:** Delivers a structured audit and prioritized recommendation table in `Guides/docs/LORE_AND_FLAVOR_ANALYSIS.md`. Does **not** edit `Lore/`, `Guides/omen_cards.json`, or `Website/` without explicit user approval.

## Acceptance Criteria

- [x] Audit `Lore/` canon & continuity: inventory factions, named characters, locations, events, and terminology across all `Lore/` documents and cross-check for contradictions, timeline/terminology drift, or under-developed threads.
- [x] Audit card-name & flavor-to-mechanics resonance across all 257 cards in `Guides/omen_cards.json` (covering all 5 mono-factions, 10 dual-color pairs, subtypes, and named/legendary figures represented vs. missing from `Lore/`).
- [x] Evaluate aesthetic & tonal consistency against `Guides/OMEN_Visual_Aesthetic_Guidelines.md` and `Guides/OMEN_Card_Text_Conventions.md` (flagging generic medieval-fantasy holdovers, naming clichés, or jarring tone shifts).
- [x] Deliver `Guides/docs/LORE_AND_FLAVOR_ANALYSIS.md` with prioritized, actionable worldbuilding, character-spotlight, and card-flavor/naming recommendations for explicit user review before any lore or card edits, and pass `python3 -B -W error -m unittest discover -s Scripts -v`.

## Local Verification

- `python3 -B -W error -m unittest discover -s Scripts -v`: **59/59 passed** (0 failures, 0 errors, 4.435s).
- Deliverable: `Guides/docs/LORE_AND_FLAVOR_ANALYSIS.md` (analysis-only; 0 edits to `Lore/`, `Guides/omen_cards.json`, `Website/`, `Server/`, `Client/`, or `GOALS.md`).
