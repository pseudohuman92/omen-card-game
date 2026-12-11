# Goal: OMEN-LORE-002 — Redesign Aegis Lore as an Organization (Not a Country/Regime)

- **Goal ID:** `OMEN-LORE-002`
- **Status:** `Planned` (registered by user 2026-12-10; P2)
- **Priority:** `P2`
- **Branch:** `work/omen-lore-002`
- **Dependencies:** `OMEN-LORE-001` (done, `bf4078b`), `OMEN-ART-GUIDE-001` (done)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Lore/`
  - `Guides/design_ideas.md`
  - `Guides/OMEN_Visual_Aesthetic_Guidelines.md`
  - `goals/OMEN-LORE-002.md`
- **Parallelism:** Disjoint from `Server/`, `Client/`, `Card Art/`, `Website/`, `.github/`; serialize with any other `Lore/` or `Guides/OMEN_Visual_Aesthetic_Guidelines.md` edit.

## Scope & Standing Invariants

Redesign **Aegis (The Aegis Directorate)** across `Lore/` and aligned design docs so Aegis reads as a **private/transnational security, containment, and defense organization** (corporate-paramilitary consortium, contracted municipal defense grids, private checkpoints, industrial R&D facilities, compliance divisions) rather than a sovereign nation-state, territorial country, or authoritarian political regime:
1. **Audit current regime/state framing:** Identify every country/regime/sovereign-state trope across `Lore/factions/aegis.md`, `Lore/conflict.md`, `Lore/README.md`, `Lore/characters/` (Aegis figures), `Guides/design_ideas.md`, and `Guides/OMEN_Visual_Aesthetic_Guidelines.md`.
2. **Rewrite Aegis organizational identity:** Reframe Aegis's mission, structure (board/directorate, contracted security zones, containment protocols, logistics & R&D divisions), funding/influence, recruitment, and rivalries with Parallax, Strain, Covenant, and Ash around organizational power rather than territorial statehood.
3. **Preserve canon & mechanics alignment:** Maintain Aegis's Shield/Defender/Transform/fortification mechanical identity and cool-graphite + pure amber-gold visual identity, flagging any card-name/flavor mismatches (e.g., state-regime card names) as optional follow-up proposals rather than mutating `Guides/omen_cards.json` without approval.

## Acceptance Criteria

- [ ] Audit all Aegis references across `Lore/` and `Guides/` and present key organizational identity pillars (name, structure, operational footprint, tone) for quick sign-off if any major character/canon shift is needed.
- [ ] Rewrite `Lore/factions/aegis.md` and update cross-references in `Lore/conflict.md`, `Lore/README.md`, Aegis character bios, `Guides/design_ideas.md`, and `Guides/OMEN_Visual_Aesthetic_Guidelines.md` so Aegis consistently reads as an organization rather than a country/regime.
- [ ] Pass `python3 -B -W error -m unittest discover -s Scripts -v` with zero broken internal links or terminology drift.
