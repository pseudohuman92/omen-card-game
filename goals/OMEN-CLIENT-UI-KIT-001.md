# Goal: OMEN-CLIENT-UI-KIT-001 — Design & Create Client UI Asset Kit

- **Goal ID:** `OMEN-CLIENT-UI-KIT-001`
- **Status:** `In Progress` (Phase 1 audit & spec complete 2026-12-11 — **awaiting user approval** of `Guides/docs/CLIENT_UI_ASSET_KIT.md` before Phase 2 PNG generation; feeds into `OMEN-CLIENT-UI-001`)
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

- [x] Audit existing assets under `Client/assets/ui/` and deliver a concrete UI asset kit inventory & visual style specification in `Guides/docs/CLIENT_UI_ASSET_KIT.md` for user approval before generating the full kit.
- [ ] Generate and package all approved UI kit PNGs under `Client/assets/ui/kit/` with clean 9-slice bounds, `1:1` icon ratios, crisp outlines, and zero unintended transparent margins; inspect every PNG locally.
- [ ] Verify clean Godot import (`godot --headless --editor --path Client --import --quit`), `python3 -B -W error Scripts/client_asset_audit.py`, and `python3 -B -W error -m unittest discover -s Scripts -v`.

## Progress & Local Verification

- **Phase 1 Audit & Kit Spec (2026-12-11):** Audited `Client/assets/ui/` (63 `library/` PNGs, 21 `styles/` `.tres`, 4 seed `kit/` files, 6 cursors, 2 logos), `Client/src/Themes/`, and `Client/src/` references; delivered 69-asset manifest & deterministic generation runbook in `Guides/docs/CLIENT_UI_ASSET_KIT.md` (46 Track 1 procedural 9-slice chrome PNGs + 23 Track 2 parent `generate_image` badges & `1:1` icons in 2 transparent-gap batches).
- **Local Verification:** `python3 -B -W error -m unittest discover -s Scripts -v` → **77/77 OK** (`2.688s`).
- **Phase 2 Handoff:** Blocked solely on user sign-off of the 4 design decisions in `Guides/docs/CLIENT_UI_ASSET_KIT.md` Section 6 (amber-gold primary CTA vs. crimson danger, Track 1/Track 2 split, in-place `InformationPanel.gd` path fixes, 69-asset scope). Upon approval, execute Track 1 procedural chrome builder + Track 2 parent `generate_image` Batches 1–2, inspect every PNG, and run full Phase 2 verification.

