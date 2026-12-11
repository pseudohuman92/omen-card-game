# Goal: OMEN-LORE-005 — Develop OMEN's Lore Further

- **Goal ID:** `OMEN-LORE-005`
- **Status:** `Ready for Merge` (completed 2026-12-11 on `work/omen-lore-005`)
- **Priority:** `P2`
- **Branch:** `work/omen-lore-005`
- **Dependencies:** `OMEN-LORE-002` (done, `9a33f24`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Lore/`
  - `goals/OMEN-LORE-005.md`
- **Parallelism:** 100% disjoint from `Server/`, `Client/`, `Guides/omen_cards.json`, `Card Art/`, `Website/`, and `.github/`. Safe to run immediately in parallel with any engineering or UI goal.

## Scope & Standing Invariants

Deepen and expand OMEN's canonical **Dark Low Fantasy** setting under `Lore/` — explicitly incorporating **supernatural elements blending occult, fantasy, and sci-fi** within a weathered contemporary-industrial world where magic, anomalies, mutations, necromancy, and forbidden technology carry tangible physical and institutional cost:
1. **World Cosmology, Geography & Institutions (`Lore/world/`):** Flesh out the nature of Essence, Knowledge, anomalies/rifts, major districts/cities/quarantine zones, independent brokers/black markets, and everyday civilian survival under the shadow of the five factions.
2. **Faction Deepening (`Lore/factions/`):** Expand internal sub-factions/cells, operational doctrines, rituals/protocols, recruitment, rivalries, and dual-faction borderlands (grounding all 10 dual-color pairs from `Guides/multicolor_design_ideas.md`). Preserve **Aegis Directorate** strictly as a private/transnational security, containment, and defense consortium (never a sovereign country/regime) and preserve **Edda Vale / Oren Vale** as estranged relatives.
3. **Characters, Incidents & Glossary (`Lore/characters/`, `Lore/timeline/`, `Lore/glossary.md`):** Expand character arcs/relationships, key historical incidents, creature/entity taxonomy (grounding Demons, Vampires, Aliens, Necromancers, Mutants, Undead, Constructs, Drones, and Spirits cleanly in canon), and a canonical **Subtype & Naming Glossary** to directly feed `OMEN-LORE-006`.

## Acceptance Criteria

- [x] Expand `Lore/` with cohesive Dark Low Fantasy worldbuilding (cosmology/Essence/anomalies, geography/districts, inter-faction borderlands, creature/entity taxonomy, expanded character/timeline entries, and a canonical **Subtype & Naming Glossary** for `OMEN-LORE-006`).
- [x] Maintain 100% consistency with `Lore/README.md`, `OMEN-LORE-002` canon (Aegis consortium, Edda/Oren Vale), `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, and `Guides/OMEN_Color_Pie.md` (zero edits outside `Lore/` and `goals/OMEN-LORE-005.md`).
- [x] Pass `python3 -B -W error -m unittest discover -s Scripts -v`.

## Deliverables & Local Verification (2026-12-11)

- **Added:**
  - `Lore/world/cosmology-and-essence.md`
  - `Lore/world/geography-and-civilian-life.md`
  - `Lore/world/entity-taxonomy.md`
  - `Lore/factions/subfactions-and-doctrines.md`
  - `Lore/factions/dual-faction-borderlands.md`
  - `Lore/timeline/incidents-and-chronology.md`
  - `Lore/characters/relationships-and-arcs.md`
  - `Lore/glossary.md` (complete 58-subtype catalog registry + 4 taxonomic terms + `OMEN-LORE-006` naming/flavor conventions)
- **Updated:** `Lore/README.md`, `goals/OMEN-LORE-005.md`
- **Verification:** `python3 -B -W error -m unittest discover -s Scripts -v` → **77/77 OK**; `git diff --name-only` verified strictly within `Lore/` and `goals/OMEN-LORE-005.md`.
