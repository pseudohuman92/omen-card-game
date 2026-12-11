# Goal: OMEN-ART-GUIDE-001 — Revise Visual & Art Guidelines for Distinct Faction Identities

- **Goal ID:** `OMEN-ART-GUIDE-001`
- **Status:** `In Review (Revised & Verified — Pending User Tonal Sign-Off)` (registered 2026-12-10; P2; informs `OMEN-ART-003`, `OMEN-ART-004`, `OMEN-CLIENT-UI-KIT-001`)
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

- [x] Audit `Guides/OMEN_Visual_Aesthetic_Guidelines.md` against `Lore/`, `Guides/design_ideas.md`, and representative cards from all 5 factions to identify visual overlap/homogeneity gaps.
- [ ] Present proposed faction visual-identity pillars (palette/lighting/silhouette/material/composition differentiation) for user sign-off on any major tonal shifts.
- [x] Revise `Guides/OMEN_Visual_Aesthetic_Guidelines.md` with clear per-faction visual identity specs, dual-faction visual blending rules, "do / avoid" checklists, and reusable art-direction templates, and pass `python3 -B -W error -m unittest discover -s Scripts -v`.

## Audit Summary & Key Visual-Identity Pillars (2026-12-11)

### Diagnosed Visual Overlap Gaps
1. **Shared dark-concrete soup:** Previous guidelines gave all five factions generic dark weathered concrete/steel + a single hue tint without specifying silhouette geometry, Kelvin lighting temperature, atmosphere, or camera grammar.
2. **Medical/surgical collision (Parallax vs. Strain vs. Covenant):** All three referenced hospitals/surgical theatres/anatomy (`Predictive Research Lab`, `Regenerative Chamber`, `Reanimation Chamber`).
3. **Warm-military collision (Ash vs. Aegis):** Both featured urban combat, vehicles, and warm orange/amber accents (`Barracks`/`Troop Carrier` vs. `Mobile Fortress`/`Dropship`).
4. **Machine/drone collision (Parallax vs. Aegis):** Both used drones and geometric energy without differentiating fragile exposed lab prototypes from sealed monolithic composite armour.
5. **Body-horror & industrial salvage collisions (Strain vs. Covenant; Ash vs. Strain):** Unseparated underground flesh/bone and abandoned-factory salvage aesthetics, plus zero dual-faction blending rules for the 57 hybrid cards.

### Revised Five-Faction Pillars (`Guides/OMEN_Visual_Aesthetic_Guidelines.md`)
- **Parallax (Blue) — Clinical Glass & Telemetry:** Slender/segmented silhouettes, 6000–7500K cold fluorescent/CRT lighting, dry refractive air, frosted glass/brushed aluminium, voyeuristic off-center framing-through-glass, 75/15/10 slate/navy/ice-cyan.
- **Strain (Green) — Overgrown Industrial Flesh:** Asymmetrical/knotted/branching silhouettes, 4500–5200K humid overcast factory skylight, wet specular sheen & mist, scarred flesh/staples/moss/verdigris, intrusive low-angle organic framing, 70/20/10 charcoal-umber/olive-moss/bile-ochre.
- **Covenant (Purple) — Nocturnal Archival Mortuary:** Elongated/draped/formally framed silhouettes, 2200K candlelit tenebrism (60%+ obsidian shadow), stagnant incense air, cracked leather/vellum ledgers/sealing wax/dry bone, formal centred portrait stillness, 75/15/10 obsidian/plum-parchment/amethyst-crimson.
- **Ash (Red) — Kinetic Street Insurgency:** Jagged forward-leaning kitbashed wedges, 1800–2800K fire/flare backlit combustion, choking black smoke & embers, scorched iron/rust/stencil paint, handheld 8–15° Dutch-tilt chaos, 70/20/10 soot-charcoal/rust-brick/molten-crimson.
- **Aegis (Yellow) — Monumental Brutalist Citadel:** Monolithic 45°/60° chamfered/hexagonal bilateral symmetry, 3800–4800K cool architectural floodlights + 3000K pure amber-gold, crisp smoke-free air, unrusted concrete/matte ceramic composite, locked-off one-point perspective, 75/15/10 cool-graphite/titanium/industrial-amber.
- **Dual-Faction Blending & Templates:** Added 70/30 Structural-vs-Subject hybrid blending rules across all 10 pairs, Grayscale & Blur thumbnail readability test, plus reusable `5:7` card, `1:1` icon, and Client UI kit templates while preserving all existing export/crop/border-inspection rules.

### Tonal Shifts Flagged for User Sign-Off
1. **Strain (Green) daylight/overcast lighting shift (4500–5200K):** Shifting Strain from pitch-black underground lighting to humid overcast industrial skylight sharply separates it from Covenant's nocturnal tenebrism while staying gritty and urban.
2. **Aegis (Yellow) cool-neutral substrate + pure amber-gold shift:** Stripping warm rust/orange from Aegis backgrounds (reserving warm soot/rust/orange-red exclusively for Ash) eliminates Ash-vs-Aegis thumbnail confusion.
3. **Covenant (Purple) high-key-shadow tenebrism (60%+ obsidian black) + archival paperwork focus:** Grounding Covenant in candlelit ledgers, wax seals, and quiet mortuary stillness separates it from Strain's wet living body horror and Parallax's cold clinical glass.

## Verification Log

- `python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py toc visual` — exit 0 (10 structured sections verified).
- `python3 -B -W error -m unittest discover -s Scripts -v` — **59/59 passed** (0 failures, 0 warnings).

