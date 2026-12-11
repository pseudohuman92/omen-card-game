# Goal: OMEN-WEB-002 — Modern Card Game Webpage Redesign

- **Goal ID:** `OMEN-WEB-002`
- **Status:** `Planned` (registered by user 2026-12-10; P2; follows `OMEN-WEB-001` content sync)
- **Priority:** `P2`
- **Branch:** `work/omen-web-002`
- **Dependencies:** `OMEN-WEB-001` (content & `sync-art.py` cleanup)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Website/`
  - `goals/OMEN-WEB-002.md`
- **Parallelism:** Disjoint from `Server/`, `Client/`, `Card Art/`, `Guides/`, `.github/`; serialize with `OMEN-WEB-001`. (`pages.yml` is manual `workflow_dispatch`-only.)

## Scope & Standing Invariants

Redesign `Website/` into a polished, modern digital card-game website aligned with `Guides/OMEN_Visual_Aesthetic_Guidelines.md` and `Lore/`:
1. **Modern Card-Game Information Architecture & Visual Design:** Atmospheric hero section showcasing OMEN's 5 factions and signature card art, interactive faction showcase, fast/filterable Card Gallery (faction/type/cost/keyword search + high-res card inspection modal), clean How-to-Play / Rules overview, Lore hub, and Download/Play CTA — responsive across desktop and mobile viewports.
2. **Design Approval Gate:** Present visual mockups / layout architecture and palette/typography system for user approval before rewriting production `Website/` pages.
3. **Preserve Build & Smoke Contracts:** Keep `Website/check-site.py`, `Website/optimise-art.py`, `Website/smoke-test.cjs` (updated for new routes/selectors), and static GitHub Pages compatibility (`_site/`) working cleanly.

## Acceptance Criteria

- [ ] Audit existing `Website/` pages/assets and present a modern card-game redesign proposal (layout, typography, palette, interactive card gallery & faction showcase) for user approval.
- [ ] Implement the redesigned responsive website under `Website/` with zero broken links, clean JS (`node --check`), and crisp card art presentation.
- [ ] Capture and locally inspect desktop & mobile browser screenshots via Playwright, and pass `Website/check-site.py`, `Website/smoke-test.cjs`, and `python3 -B -W error -m unittest discover -s Scripts -v`.
