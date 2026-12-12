# Goal: OMEN-FACTION-006 — Sixth Faction Design: Fantasy/Supernatural Races, Lore, Example Art & Mechanical Identity

- **Goal ID:** `OMEN-FACTION-006`
- **Status:** `In Progress (Wave 12C — Phase 2A Canon Lore & Aesthetic Integration, parallel with NET-TERMINOLOGY-001)` — User approved `FACTION-6-GATE` (2026-12-12): **The Pale Court** (`{T}` Moonstone Teal, owns Vampires) & re-anchor **Covenant (`{P}`)** to Angelic/Infernal/Old Gods.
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

- [x] Comprehensive `Guides/docs/FACTION_006_DESIGN_PROPOSAL.md` authored covering faction name (**The Pale Court**, `{T}` Moonstone Teal), 5 Dark Low Fantasy supernatural lineages (Twilight Fae, Dusk-Vampires, Moonlit Gargoyles, Lycan Pack-Stalkers, Bog-Dryads & Spirit-Weavers), world integration, visual palette, `Veil N`/`Nocturne` + `Vigilance` mechanical identity, 5 new dual-color pairs, 14 sample cards, and explicit `FACTION-6-GATE` decision checklist; linked in `Guides/README.md`.
- [x] 6 Dark Low Fantasy example artworks (1 `512×512` RGBA crest + 5 `750×1050` `5:7` RGB lineage card concepts) converted, visually inspected via `view_file`, and staged under `Card Art/concepts/faction_006/`.
- [ ] Explicit user sign-off (`FACTION-6-GATE`) obtained before mutating canon `Lore/` or `Guides/` specs, followed by clean canon integration passing `test_docs_coherence.py` & `test_lore_coherence.py`.

## Phase 1 Verification Log (2026-12-12)

- `python3 Scripts/artwork_audit.py --strict` → **PASS** (exit 0, 0 issues, 0 duplicates).
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python` → **PASS** (`tests=107 | failures=0 | errors=0 | skipped=1`, incl. `test_docs_coherence.py` & `test_lore_coherence.py`).
- Zero canonical files (`Lore/`, `Guides/design_ideas.md`, `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, `Guides/omen_cards.json`, `Server/`, `Client/`) modified.
