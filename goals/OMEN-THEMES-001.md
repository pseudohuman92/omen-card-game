# Goal: OMEN-THEMES-001 — Client Visual Customization & Switchable Themes

- **Goal ID:** `OMEN-THEMES-001`
- **Status:** `Ready for Merge` (implemented & verified locally 2026-12-11; P3)
- **Priority:** `P3`
- **Branch:** `work/omen-themes-001`
- **Dependencies:** `OMEN-CLIENT-UI-001` (done, `aed4f5b`), `OMEN-CLIENT-ANIM-001`, `OMEN-CLIENT-UX-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/CLIENT_THEMES_DESIGN.md`
  - `Client/src/Themes/`
  - `Client/src/GlobalScripts/`
  - `Client/src/MainMenu/`
  - `Client/src/GameBoard/`
  - `Client/tests/`
  - `goals/OMEN-THEMES-001.md`
- **Conflicts With (Serialize):** Any goal editing `Client/src/Themes/` or `Client/src/MainMenu/`.

## Scope & Standing Invariants

Design and implement a live client visual customization & theme system aligned with OMEN's Dark Low Fantasy aesthetic:
1. **Theme Registry & Live Switching (`Client/src/Themes/`, `GlobalScripts/`):** Create a centralized `ThemeManager` autoload/helper supporting multiple curated themes (Default Obsidian/Amber Dark Low Fantasy + 5 Faction-accented Themes: Parallax Cold Steel, Strain Overgrown Moss, Covenant Mortuary Amethyst, Ash Scorched Iron, Aegis Containment Amber + High-Contrast Accessibility theme), plus customizable board backdrop / card-back selection.
2. **Customization UI & Persistence:** Add a clean **Appearance / Themes** tab inside Options / Main Menu with live preview swatches, instant runtime theme switching across menus and active boards without restart, and persistence to `user://settings.cfg` (and optional sync to `OMEN-DB-001` profile preferences).
3. **Verification:** Verify WCAG readability/contrast across all themes, capture & locally inspect `xvfb-run -a` screenshots across multiple themes, and pass all Client headless suites (`11/11`), `Scripts/client_asset_audit.py`, and Python tests.

## Acceptance Criteria

- [x] `ThemeManager` & curated Dark Low Fantasy / 5-faction / High-Contrast theme presets implemented with live runtime switching and `user://settings.cfg` persistence.
- [x] Appearance/Themes customization UI added to Options/Menu with live preview and zero layout or readability regressions (`xvfb-run -a` screenshots inspected locally).
- [x] Pass `Scripts/client_asset_audit.py`, all `11/11` Client headless suites, `Scripts/run_backend_integration.py --port 0`, and `Scripts/` Python tests.

## Local Verification (2026-12-11)

- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite all --root /tmp/omen-wt/omen-themes-001`: **11/11 PASS** (including `menu_and_assets` 98/98 checks covering all 7 themes, WCAG contrast, live switching, MainMenu/OptionsOverlay sync, cosmetic SKU hooks, and `settings.cfg` persistence)
- `python3 Scripts/client_asset_audit.py`: **PASS** (exit 0)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python --root /tmp/omen-wt/omen-themes-001`: **78/78 PASS** (0 failures, 0 errors, 0 skipped)
- `python3 Scripts/run_backend_integration.py --root /tmp/omen-wt/omen-themes-001 --report /tmp/omen-themes-integration-report.json --port 0`: **120/120 PASS** (`import=passed, server=passed, failures=0`)
- `xvfb-run -a` visual inspection (`theme_obsidian_amber_appearance.png`, `theme_parallax_steel_appearance.png`, `theme_high_contrast_appearance.png`, `theme_covenant_amethyst_menu.png`): verified crisp WCAG AAA contrast (`14.5:1`–`19.8:1`), faction-true primary button accents, live swatch preview, and zero layout regressions.
