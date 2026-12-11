# OMEN Client Visual Customization & Switchable Themes (`OMEN-THEMES-001`)

This document defines the OMEN client theme system, curated Dark Low Fantasy & faction-accented palettes, WCAG readability standards, live runtime switching architecture, and future `OMEN-STORE-001` cosmetic unlock integration hooks.

## 1. Curated Theme Presets (7 Built-In)

All 7 built-in themes live in `Client/src/Themes/ThemeManager.gd` and preserve OMEN's Dark Low Fantasy aesthetic (`Guides/OMEN_Visual_Aesthetic_Guidelines.md`) while guaranteeing WCAG 2.1 readability (`>= 4.5:1` AA for all presets; `>= 7.0:1` AAA for High-Contrast Accessibility).

| Theme ID | Display Name | Aesthetic Direction | Surface BG | Accent | Border | Primary Text | Contrast (Text / Surface) | WCAG Tier |
|---|---|---|---|---|---|---|---|---|
| `obsidian_amber` | **Obsidian & Amber (Default)** | Dark Low Fantasy signature slate & tarnished brass | `#131619` | `#C8A24B` | `#5A4C30` | `#E8E6E0` | `14.5:1` | AAA (AA target) |
| `parallax_steel` | **Parallax Cold Steel** | Clinical glass, steel navy & crisp telemetry cyan | `#0F1821` | `#4EC5E0` | `#3D6E8A` | `#E8F3FA` | `16.0:1` | AAA (AA target) |
| `strain_moss` | **Strain Overgrown Moss** | Damp concrete, verdigris copper & olive moss | `#121B15` | `#6BB87A` | `#446E4E` | `#EAF2E8` | `15.4:1` | AAA (AA target) |
| `covenant_amethyst` | **Covenant Mortuary Amethyst** | Obsidian void, bruised plum & tarnished silver | `#17121E` | `#A87AD6` | `#674C82` | `#F0EAF7` | `15.2:1` | AAA (AA target) |
| `ash_iron` | **Ash Scorched Iron** | Soot brick, rusted steel & molten crimson ember | `#1C1212` | `#DF6450` | `#824239` | `#F7ECE9` | `15.1:1` | AAA (AA target) |
| `aegis_containment` | **Aegis Containment Amber** | Brutalist concrete, gunmetal & industrial amber | `#17181B` | `#E6B33D` | `#856B2D` | `#F5F2E8` | `15.8:1` | AAA (AA target) |
| `high_contrast` | **High-Contrast Accessibility** | Pure dark flat surfaces, 2–3px crisp borders, maximum legibility | `#080A0C` | `#FFE066` | `#E6EEF5` | `#FFFFFF` | `19.8:1` | **AAA** |

### Board Backdrop Styles (5 Built-In)
- `theme_matched` — **Theme Matched** (Default; derives menu/board background tint and veil from active theme)
- `slate_vault` — **Slate Vault** (`#283645` cool obsidian slate)
- `brutalist_concrete` — **Brutalist Concrete** (`#46453F` architectural concrete)
- `canal_mist` — **Canal Mist** (`#243D34` humid industrial verdigris)
- `mortuary_stone` — **Mortuary Stone** (`#382847` deep plum-black stone)

### Card-Back Accent Presets (6 Built-In)
- `theme_matched` — **Theme Matched** (Default; blends active theme tint & accent)
- `obsidian_gold` — **Obsidian Gold** (`#C8A24B`)
- `parallax_cyan` — **Parallax Cyan** (`#4EC5E0`)
- `strain_verdigris` — **Strain Verdigris** (`#6BB87A`)
- `covenant_amethyst` — **Covenant Amethyst** (`#A87AD6`)
- `ash_ember` — **Ash Ember** (`#DF6450`)

## 2. Live Runtime Switching Architecture

1. **Centralized Registry & Builder (`Client/src/Themes/ThemeManager.gd`):**
   - `ThemeManager.get_theme(theme_id)` caches derived `Theme` resources per `theme_id` without mutating `res://src/Themes/MainTheme.tres`.
   - Default `obsidian_amber` returns `MainTheme.tres` unmodified (zero visual regression).
   - The 5 faction themes clone `MainTheme.tres`, modulate `StyleBoxTexture` panels/buttons/tabs/dividers with faction-calibrated tints, update `StyleBoxFlat` sliders/progress bars/popups, and apply WCAG-verified text/caret/selection colors.
   - `high_contrast` replaces textured panels/buttons/inputs/tabs with crisp `StyleBoxFlat` containers featuring near-black `#080A0C` surfaces and 2–3px `#E6EEF5` / `#FFE066` borders for WCAG AAA readability.
   - `ThemeManager.apply_to_tree(tree, theme_id, backdrop_id, card_back_id)` updates all active scene roots (`MainMenu`, `GameBoard`, `DeckBuilder`), HUD layers (`BoardHudLayer`, `OptionsOverlay`, `MenuOptionsOverlay`), backgrounds (`TableBG`, `BackgroundVeil`, `BoardBackground`), scene-overridden panels (`MenuFrame`, `OptionsPanel`, `SelectionMessageArea`, `BoardActionLogPanel`), and deck card-back tints (`PlayerDeck`, `OpponentDeck`) immediately without restart.
2. **State & Persistence (`Client/src/GlobalScripts/Options.gd` — Autoload `O`):**
   - Persists `theme_id`, `board_backdrop_id`, and `card_back_accent_id` under `[appearance]` in `user://settings.cfg` alongside `[audio]`, `[motion]`, and `[ux]`.
   - Emits `O.theme_changed(theme_id)` and `O.settings_changed` on every update so `MainMenu` and in-match `OptionsOverlay` stay strictly synchronized.
   - Newly loaded scenes call `O.apply_current_theme(self)` in `MainContainer._ready()`, `MainMenu._ready()`, `GameBoard._apply_reference_board_composition()`, and `OptionsMenu._ready()`.
3. **Shared Appearance UI (`Client/src/GlobalScripts/OptionsPanelBuilder.gd`):**
   - Adds a 2-tab switcher (`AUDIO & UX` | `APPEARANCE`) to both `MainMenu` and in-match `OptionsOverlay` while preserving all touch target sizes (`>= 44px`).
   - Provides a `ThemePresetOption` dropdown, 7 one-click live swatch buttons (`ThemeSwatchGrid`), a live palette preview card with WCAG contrast badge (`ThemePreviewCard`), `BoardBackdropOption`, `CardBackAccentOption`, and `ResetAppearanceButton`.

## 3. Future `OMEN-STORE-001` Cosmetic Unlock Hooks

`ThemeManager` exposes lightweight registration & gating hooks so future storefront/entitlement flows (`OMEN-STORE-001` / `OMEN-DB-001` profile preferences) can add premium themes, backdrops, or card backs without refactoring the UI or persistence layer:
- `ThemeManager.register_custom_theme(theme_id, palette_dict)`: registers additional palettes dynamically (with optional `"unlock_sku"` field) and invalidates cached `Theme` entries.
- `ThemeManager.register_unlocked_sku(sku)`: grants entitlement for SKU-gated themes when profile entitlements load from the server.
- `ThemeManager.is_theme_unlocked(theme_id)` & `ThemeManager.sanitize_theme_id(theme_id)`: automatically falls back to `obsidian_amber` if a persisted theme SKU is no longer unlocked.
