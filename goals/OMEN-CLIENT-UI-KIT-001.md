# Goal: OMEN-CLIENT-UI-KIT-001 — Design & Create Client UI Asset Kit

- **Goal ID:** `OMEN-CLIENT-UI-KIT-001`
- **Status:** `Done (Ready for Merge)` (Phase 2 complete 2026-12-11 — all 69 kit assets / 87 PNGs + 46 companion `.tres` presets generated, visually inspected, and verified; ready for `OMEN-CLIENT-UI-001`)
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
- [x] Generate and package all approved UI kit PNGs under `Client/assets/ui/kit/` with clean 9-slice bounds, `1:1` icon ratios, crisp outlines, and zero unintended transparent margins; inspect every PNG locally.
- [x] Verify clean Godot import (`godot --headless --editor --path Client --import --quit`), `python3 -B -W error Scripts/client_asset_audit.py`, and `python3 -B -W error -m unittest discover -s Scripts -v`.

## Progress & Local Verification

- **Phase 1 Audit & Kit Spec (2026-12-11):** Audited `Client/assets/ui/`, `Client/src/Themes/`, and `Client/src/` references; delivered 69-asset manifest & deterministic generation runbook in `Guides/docs/CLIENT_UI_ASSET_KIT.md`. All 4 design decisions approved by user.
- **Phase 2 Asset Delivery (2026-12-11):**
  - **Track 1 (Procedural 9-Slice Chrome):** Generated 46 PNGs at 2× supersampling (LANCZOS downscale) across `buttons/` (17), `surfaces/` (9, replacing `surfaces/panels/ui_panel_standard.png` in-place @ `256×256` and updating `ui_panel_standard.tres` margins to `24/24/24/24` & content `20/20/20/20`), `tabs/` (4), `scrollbars/` (6), `badges/` (2 turn banners + 5 faction trim bars with Section 2.3 corner hardware), and `dividers/` (3), plus 46 companion `StyleBoxTexture` `.tres` presets under `Client/assets/ui/kit/styles/`.
  - **Track 2 (Tactile Badges & `1:1` Icons):** Extracted 23 assets from parent-generated Batches 1–2 with flood-fill `#FFFFFF` removal and anti-aliased dark-fringe de-matting (zero white halo): 5 HUD counter badges (`128×128`) in `badges/` + 18 `1:1` icons in both `icons/png_256/` (`256×256`) and `icons/png_64/` (`64×64`, fixing `health`/`energy`/`study` in-place). Total: **69 unique assets (87 PNGs + 47 `.tres` files)**.
  - **Visual Inspection:** Rendered and visually inspected both Track 1 chrome and Track 2 badge/icon contact sheets on dark backgrounds (`/tmp/omen-ui-kit-verify/`).
- **Local Verification (2026-12-11):**
  - `python3 -B -W error Scripts/client_asset_audit.py` → **87/87 kit PNGs clean** (`0` `transparent_padding`, `0` `non_square_icon`, `0` `empty_alpha`, `0` `decode_failed`).
  - `godot --headless --editor --path Client --import --quit` → **PASS** (exit 0).
  - `python3 .agents/scripts/goal_ctl.py verify OMEN-CLIENT-UI-KIT-001 --cwd /tmp/omen-wt/omen-client-ui-kit-001` → **PASS**: `python(test_*.py)` **77/77** (5.7s) + **11/11** Godot headless suites (`regression`, `menu_and_assets`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls`).

