# Goal: OMEN-ART-GUIDE-001 — Revise Visual & Art Guidelines for Distinct Faction Identities

- **Goal ID:** `OMEN-ART-GUIDE-001`
- **Status:** `Revised & Verified (2026-12-10 Dark Low Fantasy Redesign)` (registered 2026-12-10; P2; informs `OMEN-ART-003`, `OMEN-ART-004`, `OMEN-CLIENT-UI-KIT-001`)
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
2. **Sharp visual differentiation per faction:** Define distinct silhouette language, architectural/environmental motifs, lighting temperature & contrast rules, surface/material vocabulary, camera/composition tendencies, signature color-accent ratios, and explicit "do / never do" visual anti-patterns for all 5 factions and dual-color blends — unified under OMEN's **Dark Low Fantasy** visual identity (2026-12-10 user ruling).
3. **Actionable art-direction templates:** Include reusable prompt/art-direction rubrics for card art (`5:7`), icons (`1:1`), and UI components so `OMEN-ART-003`, `OMEN-ART-004`, and `OMEN-CLIENT-UI-KIT-001` produce unmistakably faction-distinct artwork.

## Acceptance Criteria

- [x] Audit `Guides/OMEN_Visual_Aesthetic_Guidelines.md` against `Lore/`, `Guides/design_ideas.md`, and representative cards from all 5 factions to identify visual overlap/homogeneity gaps.
- [x] Present proposed faction visual-identity pillars (palette/lighting/silhouette/material/composition differentiation) and incorporate the 2026-12-10 user visual-direction ruling (**Dark Low Fantasy**, real occult/fantasy/sci-fi elements, Aegis private/transnational containment consortium, and the 3 tonal shifts).
- [x] Revise `Guides/OMEN_Visual_Aesthetic_Guidelines.md` with clear per-faction visual identity specs, dual-faction visual blending rules, "do / avoid" checklists, and reusable art-direction templates, and pass `python3 -B -W error -m unittest discover -s Scripts -v`.

## Audit Summary & Key Visual-Identity Pillars (2026-12-11)

### Diagnosed Visual Overlap Gaps
1. **Shared dark-concrete soup:** Previous guidelines gave all five factions generic dark weathered concrete/steel + a single hue tint without specifying silhouette geometry, Kelvin lighting temperature, atmosphere, or camera grammar.
2. **Medical/surgical collision (Parallax vs. Strain vs. Covenant):** All three referenced hospitals/surgical theatres/anatomy (`Predictive Research Lab`, `Regenerative Chamber`, `Reanimation Chamber`).
3. **Warm-military collision (Ash vs. Aegis):** Both featured urban combat, vehicles, and warm orange/amber accents (`Barracks`/`Troop Carrier` vs. `Mobile Fortress`/`Dropship`).
4. **Machine/drone collision (Parallax vs. Aegis):** Both used drones and geometric energy without differentiating fragile exposed lab prototypes from sealed monolithic composite armour.
5. **Body-horror & industrial salvage collisions (Strain vs. Covenant; Ash vs. Strain):** Unseparated underground flesh/bone and abandoned-factory salvage aesthetics, plus zero dual-faction blending rules for the 57 hybrid cards.

### Revised Five-Faction Pillars (`Guides/OMEN_Visual_Aesthetic_Guidelines.md`)
- **Parallax (Blue) — Arcane-Clinical Glass & Telemetry:** Slender/segmented silhouettes, 6000–7500K cold fluorescent/CRT lighting, dry refractive air, frosted glass/brushed aluminium/etched quartz, voyeuristic off-center framing-through-glass, 75/15/10 slate/navy/ice-cyan.
- **Strain (Green) — Overgrown Chimeric Flesh:** Asymmetrical/knotted/branching silhouettes, 4500–5200K humid overcast factory skylight, wet specular sheen & mist, scarred flesh/chitin/bone/staples/moss/verdigris, intrusive low-angle organic framing, 70/20/10 charcoal-umber/olive-moss/bile-ochre.
- **Covenant (Purple) — Nocturnal Occult Mortuary:** Elongated/draped/formally framed silhouettes, 2200K candlelit tenebrism (60%+ obsidian shadow), stagnant incense air, cracked leather/vellum ledgers/sealing wax/dry bone, formal centred portrait stillness, 75/15/10 obsidian/plum-parchment/amethyst-crimson.
- **Ash (Red) — Kinetic Street Insurgency:** Jagged forward-leaning kitbashed wedges, 1800–2800K fire/flare/forge backlit combustion, choking black smoke & embers, scorched iron/rust/stencil paint/alchemical residue, handheld 8–15° Dutch-tilt urgency, 70/20/10 soot-charcoal/rust-brick/molten-crimson.
- **Aegis (Yellow) — Monumental Containment Citadel:** Monolithic 45°/60° chamfered/hexagonal bilateral symmetry, 3800–4800K cool architectural floodlights + 3000K pure amber-gold ward-barriers, crisp smoke-free air, unrusted concrete/matte ceramic composite, locked-off one-point perspective, 75/15/10 cool-graphite/titanium/industrial-amber (private/transnational containment consortium, never a sovereign regime).
- **Dual-Faction Blending & Templates:** Added 70/30 Structural-vs-Subject hybrid blending rules across all 10 pairs, Grayscale & Blur thumbnail readability test, plus reusable Dark Low Fantasy `5:7` card, `1:1` icon, and Client UI kit templates while preserving all existing export/crop/border-inspection rules.

### 2026-12-10 Dark Low Fantasy Redesign Log
- **User Visual-Direction Ruling Applied:** *"Omen is not dark-realism. It is dark low fantasy. Redesign the visual aesthetics guidelines accordingly."*
- **Core Identity & Rendering Overhaul:** Removed all `dark-realism` / `contemporary dark-realism` / `urban realism` framing across Sections 1–7 and Section 10. Replaced with cohesive **Dark Low Fantasy** art direction: painterly traditional-media brushwork (oil/gouache/charcoal weight), moody chiaroscuro, weathered contemporary-industrial physicality colliding directly with genuine, perilous, costly occult, dark-fantasy, and restrained sci-fi elements (explicitly rejecting both sterile photorealism and glossy high-fantasy spectacle).
- **Preserved Canon & Technical Invariants:** Maintained all 5 distinct faction pillars, the 3 approved tonal shifts (Strain humid overcast skylight, Aegis cool-graphite + pure amber-gold vs. Ash warm rust/embers, Covenant 60%+ obsidian candlelit tenebrism), Aegis's private/transnational containment consortium canon, all 10 dual-faction 70/30 rules, and all Section 8–9 export/aspect-ratio/8px-gap/zero-margin/border-inspection invariants.

## Verification Log

- `python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py toc visual` — exit 0 (10 structured sections verified).
- `python3 -B -W error -m unittest discover -s Scripts -v` — **77/77 passed** (0 failures, 0 warnings).
- Residual `dark-realism` / `urban realism` / `grounded realism` check on `Guides/OMEN_Visual_Aesthetic_Guidelines.md` — **0 matches**.

