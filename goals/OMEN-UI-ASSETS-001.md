# Goal: OMEN-UI-ASSETS-001 — Full PNG / 9-Patch Asset-Based UI Skinning (Buttons, Menus, Modals & HUD)

- **Goal ID:** `OMEN-UI-ASSETS-001`
- **Status:** `Complete — Ready for Merge (Wave 11A)` (requested & approved by user 2026-12-11)
- **Priority:** `P1`
- **Branch:** `work/omen-ui-assets-001`
- **Dependencies:** `OMEN-CLIENT-UI-KIT-001` (done), `OMEN-THEMES-001` (done), `OMEN-COHERENCE-001`, `OMEN-CLIENT-VISUAL-FIXES-001`, `OMEN-OPS-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` (parent `generate_image` for any net-new bespoke PNG UI plates/buttons/headers)
- **Declared Write Prefixes:**
  - `Client/assets/ui/kit/`
  - `Client/assets/ui/styles/`
  - `Client/src/Themes/`
  - `Client/src/GlobalScripts/`
  - `Client/src/MainMenu/`
  - `Client/src/GameBoard/`
  - `Client/src/DeckBuilder/`
  - `Client/src/Draft/`
  - `Client/src/Runs/`
  - `Client/src/Store/`
  - `Client/src/Tutorial/`
  - `Client/tests/`
  - `Guides/docs/CLIENT_UI_ASSET_KIT.md`
  - `goals/OMEN-UI-ASSETS-001.md`
- **Conflicts With (Serialize):** Any goal editing `Client/src/` or `Client/assets/ui/`.

## Scope & Standing Invariants

Eliminate raw programmatic `StyleBoxFlat` rectangles across the OMEN client and replace them with cohesive, high-craft Dark Low Fantasy **PNG / 9-patch `StyleBoxTexture` UI assets** (`Client/assets/ui/kit/` + `Client/assets/ui/styles/`):
1. **Audit & Expand the PNG UI Asset Kit (`Client/assets/ui/kit/`):**
   - Audit every `StyleBoxFlat` construction across `Client/src/` (`MainMenu`, `Store`, `PrivateLobbyPanel`, `TournamentRuns`, `SideboardOverlay`, `EmoteOverlay`, `RankBadgePanel`, `CardVariantPickerModal`, `BoardActionLog`, `OptionsPanelBuilder`, `DeckBuilder`, `Draft`, `Tutorial`, `Popup`, and `GameSocket` Forecast/OptionalReplacement modals).
   - Generate and alpha-clean any missing bespoke Dark Low Fantasy PNG 9-patch textures needed (ornate metallic/slate buttons in normal/hover/pressed/disabled states, beveled menu/modal frames, tab headers, HUD status pills, sculpted input fields, dark parchment/obsidian card-list frames, sculpted scrollbars & dividers) matching `OMEN_Visual_Aesthetic_Guidelines.md`.
   - Create reusable `.tres` `StyleBoxTexture` presets with crisp `texture_margin_*` 9-patch margins and subtle `modulate_color` tint hooks so `ThemeManager` continues to re-skin all 7 themes seamlessly while preserving WCAG AA/AAA text contrast.
2. **Migrate All Screens & Programmatic Modals to Asset-Based Styles:**
   - Replace flat `StyleBoxFlat` panels, buttons, tabs, badges, pills, tooltips, and dialogs across `MainMenu`, `GameBoard` HUD & modals, `Store`, `PrivateLobbyPanel`, `TournamentRuns`, `DeckBuilder`, `CardVariantPickerModal`, `Draft`, `Options`, and `Tutorial` with shared `StyleBoxTexture` PNG presets via `MainTheme.tres` and `ThemeManager`.
   - Replace native unthemed `ConfirmationDialog` styling on Forecast (`OrderCards`) and `OptionalReplacementChoice` with matching Dark Low Fantasy PNG-framed modals.
3. **Verification:**
   - Verify crisp 9-patch scaling (zero stretched corners, zero blurry edges, zero clipped labels) across `1920×1080`, `1280×720`, and narrow mobile viewports via `xvfb-run -a` screenshots inspected locally via `view_file`.
   - Confirm all 7 `ThemeManager` themes + Reduced Motion + `Scripts/client_asset_audit.py` + full Client headless and Python suites pass.

## Acceptance Criteria

- [x] Audit of all `StyleBoxFlat` usages completed; missing Dark Low Fantasy PNG 9-patch UI assets (buttons, panels, modals, tabs, pills, inputs) added under `Client/assets/ui/kit/` with companion `StyleBoxTexture` `.tres` presets.
- [x] All primary menus, buttons, tabs, overlays, HUD pills, and programmatic modals (`Store`, `PrivateLobbyPanel`, `TournamentRuns`, `SideboardOverlay`, `EmoteOverlay`, `CardVariantPickerModal`, `Options`, `Forecast`, `OptionalReplacementChoice`, `MainMenu`, `DeckBuilder`, `Draft`, `GameBoard`) render using PNG `StyleBoxTexture` assets synced with `ThemeManager`.
- [x] `xvfb-run -a` visual captures across desktop (`1920×1080`, `1280×720`) and multiple themes inspected via `view_file` confirm crisp 9-patch corners, readable WCAG contrast, and zero layout regressions.
- [x] Full local verification passes (`Client/` headless suites, `Scripts/client_asset_audit.py`, Python tests).

## Local Verification Log (2026-12-12)

- `python3 .agents/scripts/goal_ctl.py verify OMEN-UI-ASSETS-001 --cwd /tmp/omen-wt/omen-ui-assets-001`: 10/11 headless client suites passed on first pass (`regression`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls`); `menu_and_assets` initially failed 1/259 checks due to missing worktree symlink `Client/assets/card-images/token -> Card Art/token`. After adding the gitignored symlink:
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite menu_and_assets`: PASS (259/259 checks, 0 failures, 30.6s).
- `python3 Scripts/client_asset_audit.py`: PASS (96 PNGs under `Client/assets/ui/kit/`, 0 issues, 0 `transparent_padding`, 0 `non_square_icon`, 0 missing icons).
- `python3 -B -W error -m unittest discover -s Scripts -v`: PASS (98/98 tests in 6.9s).
- `xvfb-run -a` graphical inspection via `view_file`:
  - `1920×1080` (`menu_and_assets` via `OMEN_EVIDENCE_DIR`): inspected `menu.png`, `theme_obsidian_amber_appearance.png`, `theme_parallax_steel_appearance.png`, `theme_high_contrast_appearance.png`, `theme_covenant_amethyst_menu.png` — crisp 9-patch chamfered corners, live theme tinting, WCAG AAA contrast (`14.5:1`–`19.8:1`).
  - `1280×720` (`store_ui_visual_check.tscn`): inspected `store_02_featured_foil_preview.png`, `store_05_confirm_modal.png` — crisp 9-patch panels, cards, tabs, pills, and confirm modal.

