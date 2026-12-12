# Goal: OMEN-UI-ASSETS-001 — Full PNG / 9-Patch Asset-Based UI Skinning (Buttons, Menus, Modals & HUD)

- **Goal ID:** `OMEN-UI-ASSETS-001`
- **Status:** `Approved / Queued (Wave 11A — Parallel with ENGINE-005)` (requested & approved by user 2026-12-11)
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

- [ ] Audit of all `StyleBoxFlat` usages completed; missing Dark Low Fantasy PNG 9-patch UI assets (buttons, panels, modals, tabs, pills, inputs) added under `Client/assets/ui/kit/` with companion `StyleBoxTexture` `.tres` presets.
- [ ] All primary menus, buttons, tabs, overlays, HUD pills, and programmatic modals (`Store`, `PrivateLobbyPanel`, `TournamentRuns`, `SideboardOverlay`, `EmoteOverlay`, `CardVariantPickerModal`, `Options`, `Forecast`, `OptionalReplacementChoice`, `MainMenu`, `DeckBuilder`, `Draft`, `GameBoard`) render using PNG `StyleBoxTexture` assets synced with `ThemeManager`.
- [ ] `xvfb-run -a` visual captures across desktop (`1920×1080`, `1280×720`) and multiple themes inspected via `view_file` confirm crisp 9-patch corners, readable WCAG contrast, and zero layout regressions.
- [ ] Full local verification passes (`Client/` headless suites, `Scripts/client_asset_audit.py`, Python tests).
