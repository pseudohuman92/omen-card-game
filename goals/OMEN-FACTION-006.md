# Goal: OMEN-FACTION-006 — Sixth Faction Design: Fantasy/Supernatural Races, Lore, Example Art & Mechanical Identity

- **Goal ID:** `OMEN-FACTION-006`
- **Status:** `Approved / Queued (Wave 12B — Parallel with CLIENT-POLISH-002 & BALANCE-003; Design Gate)` (Phase 1 proposal + example art stops at `FACTION-6-GATE` before mutating canon `Lore/`/`Guides/`)
- **Priority:** `P2`
- **Branch:** `work/omen-faction-006`
- **Dependencies:** `OMEN-ART-005` (done), `OMEN-MODES-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` (parent `generate_image` required for example faction art & emblem)
- **Declared Write Prefixes:**
  - `Guides/docs/FACTION_006_DESIGN_PROPOSAL.md`
  - `Guides/README.md`
  - `Guides/design_ideas.md`
  - `Guides/OMEN_Visual_Aesthetic_Guidelines.md`
  - `Lore/`
  - `Card Art/concepts/faction_006/`
  - `goals/OMEN-FACTION-006.md`
- **Conflicts With (Serialize):** Any goal editing `Lore/`, `Guides/design_ideas.md`, `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, or `Guides/README.md`.

## Scope & Standing Invariants

Design OMEN's **sixth faction** composed of grounded Dark Low Fantasy **fantasy/supernatural races**, establishing deep world-integrated lore, bespoke example artwork, and a mechanical identity cleanly distinct from all 5 existing factions (`Parallax` Blue, `Primordial Strain` Green, `Hollow Covenant` Purple, `Ash Front` Red, `Aegis Directorate` Yellow):

1. **Phase 1 — Design Proposal, Lore Draft & Example Art (Mandatory User Gate Before Canon Mutation):**
   - Author `Guides/docs/FACTION_006_DESIGN_PROPOSAL.md` proposing:
     - **Faction Identity & Supernatural Races:** Name, origin, internal tensions, societal structure, and 3–4 grounded fantasy/supernatural lineages/races that fit OMEN's moody Dark Low Fantasy tone without breaking existing canon (`Lore/world-overview.md`, `Lore/factions/`).
     - **Visual & Color Identity:** Distinct faction color/palette, architectural/material language, sigil/emblem concept, and aesthetic standards matching `Guides/OMEN_Visual_Aesthetic_Guidelines.md`.
     - **Distinct Mechanical Identity & Color Pie Niche:** Clear strengths, deliberate weaknesses, resource/zone interaction, 1–2 signature faction mechanics/keywords, and 6–8 illustrative example card designs (Units, Assets, Actions, Fast Actions, Tome) proving clear mechanical separation from Blue (forecast/tempo/draw), Green (growth/graft/combat stats), Purple (debt/void/sacrifice), Red (burn/shrapnel/aggro), and Yellow (shield/lockdown/transform).
   - Generate & visually inspect **5–6 Dark Low Fantasy example illustrations** (faction emblem + 4–5 signature supernatural race/environment card art concepts at `750×1050` / `5:7`) stored under `Card Art/concepts/faction_006/`.
   - **STOP & ESCALATE (`FACTION-6-GATE`):** Present the complete lore, visual, and mechanical identity proposal + example art to the user for explicit approval before mutating canon `Lore/` files, `Guides/design_ideas.md`, `Guides/OMEN_Rules_Reference.md`, or any gameplay code.
2. **Phase 2 — Post-Approval Canon Integration (Only After Explicit User Sign-Off):**
   - Integrate the approved 6th faction into `Lore/factions/`, `Lore/glossary.md`, `Lore/README.md`, `Guides/design_ideas.md`, `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, and `Guides/README.md`.
   - Verify `Scripts/test_docs_coherence.py`, `Scripts/test_lore_coherence.py`, and `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python` pass cleanly.

## Acceptance Criteria

- [ ] Comprehensive `Guides/docs/FACTION_006_DESIGN_PROPOSAL.md` authored covering faction name, supernatural races, world integration, visual palette, and a sharply distinct mechanical identity with example card concepts.
- [ ] 5–6 Dark Low Fantasy example artworks (faction emblem + signature race/card concepts) generated, visually inspected via `view_file`, and staged under `Card Art/concepts/faction_006/`.
- [ ] Explicit user sign-off (`FACTION-6-GATE`) obtained before mutating canon `Lore/` or `Guides/` specs, followed by clean canon integration passing `test_docs_coherence.py` & `test_lore_coherence.py`.
