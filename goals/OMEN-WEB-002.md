# Goal: OMEN-WEB-002 — Modern Card Game Webpage Redesign (incl. Folded `WEB-001` Sync & `sync-art.py`)

- **Goal ID:** `OMEN-WEB-002`
- **Status:** `Planned` (Wave 4B; P2 — absorbs `OMEN-WEB-001` rules sync, `sync-art.py` Drive removal, and `check-site.py` guards)
- **Priority:** `P2`
- **Branch:** `work/omen-web-002`
- **Dependencies:** `OMEN-RULES-001` (done), `OMEN-ART-GUIDE-001` (distinct faction visual identities), `OMEN-LORE-001` (lore/flavor audit)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Website/`
  - `goals/OMEN-WEB-002.md`
- **Parallelism:** Disjoint from `Server/`, `Client/`, `Card Art/`, `Guides/`, `.github/`. (`pages.yml` is manual `workflow_dispatch`-only.)

## Scope & Standing Invariants

Redesign `Website/` once cleanly into a polished, modern digital card-game website aligned with the revised `Guides/OMEN_Visual_Aesthetic_Guidelines.md`, `Lore/`, and 257-card `Guides/omen_cards.json` (absorbing all remaining `OMEN-WEB-001` / `OMEN-ART-001` website hygiene):
1. **Modern Card-Game Design & IA:** Atmospheric hero showcasing OMEN's 5 distinct factions and signature card art, interactive faction showcase, fast filterable Card Gallery (faction/type/cost/keyword search + high-res card modal), accurate How-to-Play / Rules overview (zero stale *"Adapt and Harvest"* disclaimers or `Visitor%20-%20...` placeholders), Lore hub, and Download/Play CTA — responsive across desktop and mobile.
2. **Design Approval Gate:** Present layout architecture, visual mockups, and palette/typography system for explicit user approval before rewriting production `Website/` pages.
3. **Retire Google Drive `sync-art.py` & Harden `check-site.py` (folded from `OMEN-WEB-001`):** Replace Google Drive logic in `Website/sync-art.py` with direct repo/raw-GitHub `Card Art/` syncing; extend `Website/check-site.py` to fail on broken links, retired OMEN terms (`Research`/`Graft`/`Visitor` placeholders), and `Guides/omen_cards.json` drift; update `Website/smoke-test.cjs` for new routes/selectors.

## Acceptance Criteria

- [ ] Audit existing `Website/` pages/assets and present a modern card-game redesign proposal (layout, typography, per-faction palette, interactive card gallery) for user approval.
- [ ] Implement the redesigned responsive website under `Website/` reflecting current 257-card OMEN mechanics with zero retired terms, zero `Visitor` placeholders, and Drive-free `Website/sync-art.py`.
- [ ] Harden `Website/check-site.py` for link integrity, retired-term checks, and `Guides/omen_cards.json` consistency; capture and locally inspect desktop & mobile Playwright screenshots; pass `Website/check-site.py`, `Website/smoke-test.cjs`, and `python3 -B -W error -m unittest discover -s Scripts -v`.
