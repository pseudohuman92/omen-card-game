# Goal: OMEN-CLIENT-UI-KIT-001 — Design & Create Client UI Asset Kit

- **Goal ID:** `OMEN-CLIENT-UI-KIT-001`
- **Status:** `Planned` (registered by user 2026-12-10; P2; feeds into `OMEN-CLIENT-UI-001`)
- **Priority:** `P2`
- **Branch:** `work/omen-client-ui-kit-001`
- **Dependencies:** `OMEN-CLIENT-HYGIENE-001` (done, `b0fcc69`), `OMEN-ART-GUIDE-001` (distinct faction visual identities)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5` (parent `generate_image` required for PNG asset generation)
- **Declared Write Prefixes:**
  - `Client/assets/ui/kit/`
  - `Guides/docs/CLIENT_UI_ASSET_KIT.md`
  - `goals/OMEN-CLIENT-UI-KIT-001.md`
- **Parallelism:** Disjoint from `Server/`, `Website/`, `Card Art/`, `.github/`; serialize with `OMEN-CLIENT-UI-001` (which consumes `Client/assets/ui/kit/`).

## Scope & Standing Invariants

Design and create a cohesive, production-ready **UI asset kit** for the Godot client under `Client/assets/ui/kit/` aligned with `Guides/OMEN_Visual_Aesthetic_Guidelines.md` (contemporary dark-realism, brushed graphite/steel, weathered industrial accents, muted amber/gold highlights, strong contrast & legibility across desktop and mobile touch viewports):
1. **Design Specification (`Guides/docs/CLIENT_UI_ASSET_KIT.md`):** Define the unified palette, 9-slice panel borders, button states (normal/hover/pressed/disabled/primary/danger), tabs, modals/dialogs, tooltips, scrollbars, badges/counters (health, shield, essence, debt, turn/phase indicators), dividers, and icons — with a user approval gate before mass asset generation.
2. **Asset Generation & Packaging (`Client/assets/ui/kit/`):** Generate, crop, and package all approved PNG assets (exact 9-slice margins, `1:1` icons with clear outer borders and zero unused transparent outer margins per `Guides/OMEN_Visual_Aesthetic_Guidelines.md`), visually inspecting every asset individually.

## Acceptance Criteria

- [ ] Audit existing assets under `Client/assets/ui/` and deliver a concrete UI asset kit inventory & visual style specification in `Guides/docs/CLIENT_UI_ASSET_KIT.md` for user approval before generating the full kit.
- [ ] Generate and package all approved UI kit PNGs under `Client/assets/ui/kit/` with clean 9-slice bounds, `1:1` icon ratios, crisp outlines, and zero unintended transparent margins; inspect every PNG locally.
- [ ] Verify clean Godot import (`godot --headless --editor --path Client --import --quit`), `python3 -B -W error Scripts/client_asset_audit.py`, and `python3 -B -W error -m unittest discover -s Scripts -v`.
