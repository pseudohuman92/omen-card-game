# Goal: OMEN-ART-GUIDE-001 — Revise Visual & Art Guidelines for Distinct Faction Identities

- **Goal ID:** `OMEN-ART-GUIDE-001`
- **Status:** `Planned` (registered by user 2026-12-10; P2; informs `OMEN-ART-003`, `OMEN-ART-004`, `OMEN-CLIENT-UI-KIT-001`)
- **Priority:** `P2`
- **Branch:** `work/omen-art-guide-001`
- **Dependencies:** None (`Guides/OMEN_Visual_Aesthetic_Guidelines.md`, `Guides/design_ideas.md`, `Guides/multicolor_design_ideas.md`, `Lore/` authoritative)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/OMEN_Visual_Aesthetic_Guidelines.md`
  - `goals/OMEN-ART-GUIDE-001.md`
- **Parallelism:** Documentation/guidelines scope; 100% disjoint from `Server/`, `Client/`, `Website/`, `Card Art/`, `.github/`.

## Scope & Standing Invariants

Review and revise `Guides/OMEN_Visual_Aesthetic_Guidelines.md` so each of the 5 OMEN factions (**Parallax / Blue**, **Strain / Green**, **Covenant / Purple**, **Ash / Red**, **Aegis / Yellow**) — plus their 10 dual-faction intersections — has an unmistakably distinct, immediately readable visual identity reflected in card art, frames, and UI assets:
1. **Audit current overlap:** Identify where existing faction palettes, lighting, silhouettes, environments, and brushwork blur together across the 257-card catalog.
2. **Sharp visual differentiation per faction:** Define distinct silhouette language, architectural/environmental motifs, lighting temperature & contrast rules, surface/material vocabulary, camera/composition tendencies, signature color-accent ratios, and explicit "do / never do" visual anti-patterns for all 5 factions and dual-color blends — while preserving OMEN's unified contemporary dark-realism world.
3. **Actionable art-direction templates:** Include reusable prompt/art-direction rubrics for card art (`5:7`), icons (`1:1`), and UI components so `OMEN-ART-003`, `OMEN-ART-004`, and `OMEN-CLIENT-UI-KIT-001` produce unmistakably faction-distinct artwork.

## Acceptance Criteria

- [ ] Audit `Guides/OMEN_Visual_Aesthetic_Guidelines.md` against `Lore/`, `Guides/design_ideas.md`, and representative cards from all 5 factions to identify visual overlap/homogeneity gaps.
- [ ] Present proposed faction visual-identity pillars (palette/lighting/silhouette/material/composition differentiation) for user sign-off on any major tonal shifts.
- [ ] Revise `Guides/OMEN_Visual_Aesthetic_Guidelines.md` with clear per-faction visual identity specs, dual-faction visual blending rules, "do / avoid" checklists, and reusable art-direction templates, and pass `python3 -B -W error -m unittest discover -s Scripts -v`.
