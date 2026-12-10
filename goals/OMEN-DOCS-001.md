# Goal: OMEN-DOCS-001 — Repository Documentation Revision, Refactor & Reorganization

- **Goal ID:** `OMEN-DOCS-001`
- **Status:** `Planned` (documentation-only; registered by user 2026-12-10; awaiting authorization to begin)
- **Priority:** `P2`
- **Branch:** `work/omen-docs-001`
- **Dependencies:** None (prefer running after active `OMEN-RULES-001`, `OMEN-TUTORIAL-001`, `OMEN-AUDIO-001`, and `OMEN-EVENT-001` doc updates settle, or coordinate write prefixes to avoid conflicts)
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5` (with `omen-scout` `model: flash` for full repository documentation inventory)
- **Declared Write Prefixes:**
  - `README.md`
  - `Guides/` (excluding `Guides/omen_cards.json`, which triggers `pages.yml` deployment!)
  - `Lore/`
  - `Server/docs/`
  - `Client/src/proto/README.md`
  - `Scripts/NATIVE_ART_TOOLS.md`
  - `goals/OMEN-DOCS-001.md`
- **Safety & Deployment Boundaries:** Never touch `Guides/omen_cards.json`, `Website/**`, or `Client/assets/**` (which trigger `.github/workflows/pages.yml`); preserve `AGENTS.md` (<8 KB), nested `AGENTS.md` files, `AGENTS_HISTORY.md`, `GOALS_HISTORY.md`, and latest approved design rulings verbatim without losing provenance.

## Scope & Standing Invariants

Audit, revise, deduplicate, and reorganize repository documentation across `README.md`, `Guides/`, `Guides/Implementation/`, `Guides/docs/`, `Lore/`, `Server/docs/`, and tooling READMEs so every authoritative spec has a single clear home, zero contradictory obsolete patches, accurate cross-links, and concise navigable structure.

- **Preserve authority & history:** Do not silently alter approved gameplay mechanics, card metadata, or settled user rulings while reorganizing; move superseded historical patches into clearly labeled archives rather than deleting provenance. Update `.agents/skills/omen-spec-lookup/scripts/query_specs.py` aliases if any `Guides/` paths move.

## Acceptance Criteria

- [ ] Inventory all Markdown/text documentation files across the repository (via `omen-scout`), mapping current authority, duplication, obsolete/superseded patches (especially in `Guides/Implementation/OMEN_Implementation_Guide.md` and `Guides/docs/`), broken internal links, and stale counts/instructions.
- [ ] Propose the target documentation directory layout, archive strategy, and canonical ownership map for explicit user approval before moving or deleting files.
- [ ] Revise, deduplicate, and reorganize approved documentation into the target layout, ensuring every doc matches current approved rules (Action + Fast supertype, retired Research/Graft, persistent Knowledge, local verification, per-goal branching, latest rulings) with zero broken relative links.
- [ ] Update any script/skill path references (e.g., `query_specs.py` aliases, `Scripts/test_impact.py` if needed) and verify locally via link/reference audit + `python3 -B -W error -m unittest discover -s Scripts -v`.
