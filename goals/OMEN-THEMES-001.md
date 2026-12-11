# Goal: OMEN-THEMES-001 — Client Visual Customization & Switchable Themes

- **Goal ID:** `OMEN-THEMES-001`
- **Status:** `Planned` (registered by user 2026-12-11; P3)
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

- [ ] `ThemeManager` & curated Dark Low Fantasy / 5-faction / High-Contrast theme presets implemented with live runtime switching and `user://settings.cfg` persistence.
- [ ] Appearance/Themes customization UI added to Options/Menu with live preview and zero layout or readability regressions (`xvfb-run -a` screenshots inspected locally).
- [ ] Pass `Scripts/client_asset_audit.py`, all `11/11` Client headless suites, `Scripts/run_backend_integration.py --port 0`, and `Scripts/` Python tests.
