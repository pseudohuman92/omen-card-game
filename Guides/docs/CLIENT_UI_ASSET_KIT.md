# OMEN — Client UI Asset Kit Specification (`OMEN-CLIENT-UI-KIT-001`)

**Status:** Approved & Phase 2 Complete (2026-12-11 — all 69 kit assets / 87 PNGs + 46 companion `.tres` `StyleBoxTexture` presets generated, inspected, and verified)  
**Target Directory:** `Client/assets/ui/kit/`  
**Downstream Consumer:** `OMEN-CLIENT-UI-001` (Godot 4.7 theme, HUD, menus, deckbuilder, modals, and mobile touch layout)  
**Visual Authority:** `Guides/OMEN_Visual_Aesthetic_Guidelines.md` (Section 3, Section 4, Section 7.3, Section 8, Section 10)

---

## 1. Phase 1 Audit of Existing `Client/assets/ui/` & Theme References

An inventory of `Client/assets/ui/`, `Client/src/Themes/`, and all `res://assets/ui/` references in `Client/src/` reveals four fragmented asset generations with significant visual, geometric, and compliance gaps:

### 1.1 Existing Asset Inventory

| Location | Count | Current State | Key Findings & Gaps |
|---|---:|---|---|
| `Client/assets/ui/library/` | 63 PNGs | Cropped transparent raster sheets from `OMEN_UI_Asset_Library.zip` (`buttons/`, `meters/`, `panels/`, `progress_bars/`, `rings/`, `symbols/`, `textures/`) | Arbitrary irregular dimensions (`255×43`, `201×49`, `201×34`, `268×65`, `219×114`, etc.). No uniform 9-slice grid; stretching produces uneven bevel distortion. Missing tabs, scrollbars, modals, input fields, dividers, and HUD status badges. |
| `Client/assets/ui/styles/` | 21 `.tres` | 20 `StyleBoxTexture` wrappers around `library/` PNGs + 1 `StyleBoxFlat` (`button_focus.tres`) | **Stale documentation & mismatched skins:** `omen_components/README.md` still describes these as `StyleBoxFlat`, but they actually wrap `library/` textures: `panel_standard.tres` stretches `library/buttons/black_transparent.png` (`201×49` button used as a panel); `panel_tooltip.tres` stretches `library/panels/red_panel_transparent.png` (red panel used as a neutral tooltip); `field_default.tres` reuses `black_transparent.png`; `button_primary_hover.tres` swaps to `red_wide_transparent.png` (colliding visually with Danger buttons). |
| `Client/assets/ui/kit/` | 4 PNGs + 1 `.tres` | Early seed used by `Client/src/GameBoard/InformationPanel.gd` | `surfaces/panels/ui_panel_standard.png` is oversized (`1024×768`) for a 9-slice panel. The three icons in `icons/png_64/` violate the mandatory `1:1` square icon invariant (`ui_icon_energy_64.png` is `42×64`, `ui_icon_health_64.png` is `56×46`, `ui_icon_study_64.png` is `52×53`). |
| `Client/assets/ui/cursors/` | 6 PNGs | `arrow`, `drag`, `forbidden`, `grab`, `point`, `target` (`35–48 × 48`, `pad=0`) | Cleanly trimmed and functional; keep out of scope for kit replacement. |
| `Client/assets/ui/omen_components/logo/` | 2 PNGs | `game_icon.png` (`1254×1254`, RGB), `omen_nav_logo.png` (`2172×724`, RGBA) | `omen_nav_logo.png` has `(21, 0, 96, 0)` transparent outer padding (flagged by `client_asset_audit.py`). Decorative logo — preserved outside `kit/`. |
| `Client/src/Themes/` | 12 `.tres` | `MainTheme.tres` + 11 auxiliary label/border styles | `MainTheme.tres` covers only `Button`, `Label`, `LineEdit`, `RichTextLabel`, `TextEdit`, `TooltipPanel`, `Panel`/`PanelContainer`. Missing theme skins for `TabContainer`/`TabBar`, `VScrollBar`/`HScrollBar`, `AcceptDialog`/`ConfirmationDialog`, `HSeparator`/`VSeparator`, and HUD counter badges. `PanelBorder.tres` references `library/panels/radar_transparent.png`; `PlayerDisplay.tres` references `library/textures/neutral_1_transparent.png`. |
| `Client/src/GameBoard/InformationPanel.gd` | Script | Match player HUD | Preloads `kit/surfaces/panels/ui_panel_standard.tres` and `kit/icons/png_64/ui_icon_%s_64.png` (`health`, `energy`, `study`), draws raw `draw_rect`/`draw_line` dividers, and hardcodes bright faction hex values (`#62c6ee`, `#78cb96`, `#c68ce1`, `#de7874`, `#e2c26f`) that diverge from `STYLE_TOKENS.md`. |

### 1.2 Summary of Required Upgrades
1. **Separate Primary Action from Danger:** `STYLE_TOKENS.md` currently assigns Ash red (`#B44743`) to primary actions, making primary buttons and danger/concede buttons visually ambiguous. The new kit promotes **muted industrial amber-gold (`#C8A24B`)** as the primary interactive accent and reserves **crimson (`#B8443E`)** strictly for danger/destructive actions and errors.
2. **True 9-Slice Geometry:** Every scalable surface, button, tab, input field, scrollbar, modal, tooltip, banner, and divider gets exact integer pixel dimensions and symmetric `texture_margin` / `content_margin` bounds designed for crisp 1–2 px machined bevels without corner stretching.
3. **Complete Control Coverage:** Add dedicated assets for tabs, vertical/horizontal scrollbars, modals/alert dialogs, neutral tooltips, text fields, dividers, HUD status/resource badges (`health`, `shield`, `essence`, `debt`, `study`, `turn/phase`), and 5 faction trim bars.
4. **Strict `1:1` Icon Compliance:** Deliver all UI icons at `256×256` master and `64×64` runtime (`1:1`, crisp outer border, zero transparent outer padding), fixing the three non-square `ui_icon_*_64.png` files in-place so `InformationPanel.gd` keeps working without breaking paths.

---

## 2. Unified Dark-Realism UI Palette & Typography Tokens

Aligned with `Guides/OMEN_Visual_Aesthetic_Guidelines.md` Section 7.3 (**dark brushed charcoal/slate steel**, subtle tactile grain, crisp 1–2 px bevels, zero neon glow-bloat, keeping card art as the highest-contrast focal element on screen).

### 2.1 Core Neutral & Interactive Tokens

| Role | Token | HEX | RGBA (Godot) | Usage |
|---|---|---|---|---|
| Deep canvas / backdrop | `bg.void` | `#0B0D0F` | `(0.043, 0.051, 0.059, 1.0)` | Screen void, modal scrim base (`#0B0D0FCC` at 80% alpha) |
| Primary viewport surface | `bg.base` | `#121619` | `(0.071, 0.086, 0.098, 1.0)` | Main board/menu backdrop |
| Inset / recessed well | `surface.inset` | `#101417` | `(0.063, 0.078, 0.090, 1.0)` | Text fields, scrollbar tracks, card slots, HUD stat wells |
| Standard panel | `surface.1` | `#1B2024` | `(0.106, 0.125, 0.141, 1.0)` | Default panels, secondary buttons, inactive tabs |
| Elevated surface | `surface.2` | `#242B30` | `(0.141, 0.169, 0.188, 1.0)` | Modals, tooltips, hover states, active tabs |
| Active / brushed steel | `surface.3` | `#30383E` | `(0.188, 0.220, 0.243, 1.0)` | Pressed neutral controls, scrollbar grabber hover |
| Hairline / subtle border | `border.subtle` | `#3D464D` | `(0.239, 0.275, 0.302, 1.0)` | Inner bevels, dividers, inactive borders |
| Machined steel edge | `border.strong` | `#636E77` | `(0.388, 0.431, 0.467, 1.0)` | Panel outer frames, button borders, active dividers |
| Specular top highlight | `border.highlight` | `#87939C` | `(0.529, 0.576, 0.612, 1.0)` | 1 px top-edge machined bevel highlight |
| Primary text | `text.primary` | `#EAE7E0` | `(0.918, 0.906, 0.878, 1.0)` | Headings, button labels, counters (contrast >= 13:1 on `surface.1`) |
| Secondary text | `text.secondary` | `#B2B8BC` | `(0.698, 0.722, 0.737, 1.0)` | Subtitles, metadata, rules copy (contrast >= 8:1 on `surface.1`) |
| Muted / disabled text | `text.muted` | `#747D84` | `(0.455, 0.490, 0.518, 1.0)` | Placeholders, disabled labels (contrast >= 4.5:1 on `bg.base`) |

### 2.2 Primary Accent, Danger & Semantic Status Tokens

| Role | Token | Default HEX | Hover HEX | Pressed HEX | Usage |
|---|---|---|---|---|---|
| **Primary accent (Amber-Gold)** | `accent.primary` | `#C8A24B` | `#DAB763` | `#A48234` | Primary CTAs (`Play`, `Confirm`, `End Turn`), active tab indicator, focus ring |
| **Primary surface fill** | `accent.primary.fill` | `#3A301A` | `#4C3F21` | `#2B2312` | Primary button brushed bronze-steel interior |
| **Danger / Destructive** | `accent.danger` | `#B8443E` | `#CF5751` | `#8F322D` | `Concede`, `Delete Deck`, alert modal header, lethal warnings |
| **Danger surface fill** | `accent.danger.fill` | `#381918` | `#4A211F` | `#291211` | Danger button brushed dark-crimson interior |
| **Success / Legal Target** | `state.success` | `#6E9E68` | `#82B37B` | — | Ready/valid target highlights, healing, deck valid |
| **Warning / Attention** | `state.warning` | `#CFA04A` | `#E0B462` | — | Turn timer low, non-blocking warnings, Shield (`{S}`) |
| **Error / Illegal** | `state.error` | `#C9524B` | `#DC6A63` | — | Validation errors, insufficient essence/knowledge |
| **Info / Essence** | `state.info` | `#5B9FC4` | `#73B4D8` | — | Essence counters, focus outlines on inputs, tooltips |
| **Debt** | `state.debt` | `#9C3546` | `#B54558` | — | Covenant-derived crimson-black wax-seal Debt counter |
| **Suppression** | `state.suppression` | `#7F8A93` | — | — | Cold grey-amber mechanical clamp/lock indicator |

### 2.3 Per-Faction UI Accent Tokens (All 5 Factions)

Each faction receives a **restrained chromatic accent** (<= 15% of chrome area) paired with its **mandatory physical shape motif** from `Guides/OMEN_Visual_Aesthetic_Guidelines.md` Section 7.3 so faction identity passes the Grayscale & Blur Test:

| Faction | Accent HEX | Surface Tint HEX | High-Contrast Text HEX | Mandatory Physical Shape Motif (UI Trim & Badges) |
|---|---|---|---|---|
| **Parallax (Blue)** | `#5B9FC4` | `#16242E` | `#7CC0E4` | Thin chamfered glass-and-aluminium rails, millimeter reticle tick-marks at corners, cold cyan indicator pips |
| **Strain (Green)** | `#64A477` | `#17261D` | `#84C497` | Asymmetric hammered/corroded steel edge, subtle suture-rivet seams, matte mossy-olive patina |
| **Covenant (Purple)** | `#A87DC2` | `#241A2B` | `#C49CDC` | Narrow archival border, fine tarnished-silver corner clasps, deep plum & dried-crimson wax-seal pips |
| **Ash (Red)** | `#C4534B` | `#2B1817` | `#E07870` | Welded-plate corner brackets, chipped diagonal stencil ticks, scorched-iron edge wear |
| **Aegis (Yellow)** | `#C8A24B` | `#282214` | `#E2BE6A` | Heavy symmetric 45°/60° beveled composite frame, recessed hexagonal corner bolts, crisp amber status bars |

### 2.4 Typography & Accessibility Standards
- **Display / Headings / Buttons / Counters:** `Barlow Condensed SemiBold` (tracked +1 px buttons/counters, +2 px nav), sizes 18–40 px at 1920×1080.
- **Rules Text / Tooltips / Dialog Body:** `Barlow Regular` / `Bold` / `Italic`, sizes 14–17 px.
- **Touch & Legibility:** Minimum interactive control size `44×44 px` on mobile viewports; all text labels sit inside unobstructed dark steel center zones (`content_margin` strictly inside `texture_margin`) with >= 4.5:1 contrast.

---

## 3. Complete Asset Manifest (`Client/assets/ui/kit/`)

**Total Planned Assets:** **69 PNGs** across 7 categories (plus companion `.tres` `StyleBoxTexture` presets under `Client/assets/ui/kit/styles/` generated alongside the PNGs in Phase 2).

### 3.1 Generation Track Strategy
To guarantee both **pixel-perfect 9-slice scalability** and **grounded painterly dark-realism**:
- **Track 1 — Deterministic Procedural / Vector-to-PNG Chrome (46 PNGs):** Buttons, panels, modals, tooltips, fields, tabs, scrollbars, turn banners, faction trim bars, and dividers. Generated via a deterministic Python (`Pillow` + supersampled 2× anti-aliased vector geometry + tiled brushed-steel micro-grain) builder so every 9-slice corner, 1–2 px machined bevel, and stretchable center strip is 100% pixel-aligned with zero AI seam drift or asymmetric margins.
- **Track 2 — Parent `generate_image` Batches (23 PNGs):** The 5 tactile HUD counter badges (`128×128`) and 18 `1:1` UI icons (`256×256` masters + `64×64` runtime downsamples). Generated via parent `generate_image` in two composite grids with **8 px fully transparent gaps** per `Guides/OMEN_Visual_Aesthetic_Guidelines.md` Section 8, cropped individually, verified for crisp outer borders and zero transparent outer padding.

### 3.2 Category A: Buttons (`Client/assets/ui/kit/buttons/`) — 17 PNGs (Track 1)

All standard buttons use `256×64` canvas, 45° chamfered 6 px outer corners, 2 px machined steel border, brushed-graphite micro-grain, and symmetric 9-slice margins `L=16, T=16, R=16, B=16`, `content_margin = 18/10/18/10`, `axis_stretch = STRETCH (0)`.

| Filename | Size (px) | 9-Slice (L/T/R/B) | Visual Treatment |
|---|---:|---|---|
| `ui_btn_primary_normal.png` | `256×64` | `16/16/16/16` | Dark bronze-graphite fill (`#3A301A`→`#2A2213`), 2 px muted amber-gold border (`#C8A24B`), 1 px top specular highlight |
| `ui_btn_primary_hover.png` | `256×64` | `16/16/16/16` | Lifted fill (`#4C3F21`→`#362C17`), bright amber-gold edge (`#DAB763`), crisp inner rim |
| `ui_btn_primary_pressed.png` | `256×64` | `16/16/16/16` | Recessed dark bronze (`#2B2312`), darkened top bevel shadow, subdued border (`#A48234`) |
| `ui_btn_primary_disabled.png` | `256×64` | `16/16/16/16` | Desaturated cool slate (`#1C2023`), muted border (`#3D464D`), low contrast |
| `ui_btn_secondary_normal.png` | `256×64` | `16/16/16/16` | Brushed graphite steel (`#1F252A`→`#171C20`), 2 px steel border (`#636E77`) |
| `ui_btn_secondary_hover.png` | `256×64` | `16/16/16/16` | Lifted slate (`#293137`→`#1F252A`), lightened steel edge (`#87939C`), subtle 2 px amber left-notch |
| `ui_btn_secondary_pressed.png` | `256×64` | `16/16/16/16` | Recessed charcoal (`#14181C`), inverted inner shadow, `#4E5860` border |
| `ui_btn_secondary_disabled.png` | `256×64` | `16/16/16/16` | Flat muted slate (`#171B1E`), `#343C42` border |
| `ui_btn_danger_normal.png` | `256×64` | `16/16/16/16` | Dark crimson-iron (`#381918`→`#271110`), 2 px crimson border (`#B8443E`), corner hazard ticks |
| `ui_btn_danger_hover.png` | `256×64` | `16/16/16/16` | Lifted crimson-iron (`#4A211F`→`#341716`), `#CF5751` border |
| `ui_btn_danger_pressed.png` | `256×64` | `16/16/16/16` | Recessed dark crimson (`#24100F`), `#8F322D` border, top inner shadow |
| `ui_btn_danger_disabled.png` | `256×64` | `16/16/16/16` | Desaturated ash-charcoal (`#1D191A`), `#473636` border |
| `ui_btn_ghost_normal.png` | `256×64` | `16/16/16/16` | Translucent smoked glass (`#14181C99`), 1 px subtle steel border (`#3D464D`) |
| `ui_btn_ghost_hover.png` | `256×64` | `16/16/16/16` | Lifted smoked glass (`#242B30CC`), 1 px strong steel border (`#636E77`) |
| `ui_btn_ghost_pressed.png` | `256×64` | `16/16/16/16` | Recessed dark glass (`#0E1215E6`), 1 px `#4E5860` border |
| `ui_btn_ghost_disabled.png` | `256×64` | `16/16/16/16` | Very faint frame (`#12161955`), 1 px `#2C3338` border |
| `ui_btn_focus_ring.png` | `256×64` | `16/16/16/16` | Transparent center, crisp 2 px outer amber-ivory focus outline (`#EAE7E0` + `#C8A24B` corner brackets) |

### 3.3 Category B: Panels, Card Slots, Modals, Dialogs, Tooltips & Fields (`Client/assets/ui/kit/surfaces/`) — 9 PNGs (Track 1)

| Filename | Size (px) | 9-Slice (L/T/R/B) | Content Margin | Visual Treatment |
|---|---:|---|---|---|
| `panels/ui_panel_standard.png` | `256×256` | `24/24/24/24` | `20/20/20/20` | **Replaces oversized 1024×768 seed in-place.** Brushed dark charcoal (`#1B2024F2`), 2 px machined steel border (`#636E77`), 45° chamfered corner plates with subtle recessed screws. |
| `panels/ui_panel_elevated.png` | `256×256` | `24/24/24/24` | `20/20/20/20` | Elevated slate surface (`#242B30FA`), crisp `#87939C` top highlight, subtle grounded dark outer rim (no blurry drop-shadow margins). |
| `panels/ui_panel_inset.png` | `256×256` | `16/16/16/16` | `12/12/12/12` | Recessed dark well (`#101417F0`), inverted 2 px inner bevel (`#0A0C0E` top/left, `#3D464D` bottom/right). |
| `panels/ui_panel_card_slot.png` | `256×256` | `20/20/20/20` | `14/14/14/14` | Deckbuilder / board / draft card container: translucent dark slate (`#121619CC`), chamfered corner L-brackets in `#636E77`, faint dashed inner hairline. |
| `modals/ui_panel_modal.png` | `320×256` | `28/52/28/28` | `24/56/24/24` | Standard dialog/modal frame with integrated 48 px brushed-steel header band, 2 px muted amber-gold top accent rail (`#C8A24B`), dark graphite body (`#181D21FA`). |
| `modals/ui_panel_dialog_alert.png` | `320×256` | `28/52/28/28` | `24/56/24/24` | Destructive/warning dialog frame with crimson top accent rail (`#B8443E`), diagonal hazard-notch corners on header band, dark graphite body. |
| `tooltips/ui_panel_tooltip.png` | `256×160` | `16/16/16/16` | `14/10/14/10` | **Replaces red tooltip panel.** Compact high-opacity obsidian-slate card (`#121619F5`), 1 px `#87939C` border + 2 px amber-gold left edge bar for instant rules legibility. |
| `fields/ui_field_default.png` | `256×64` | `14/14/14/14` | `14/10/14/10` | Recessed text input (`#101417`), 1 px `#4A545C` border, subtle top inner shadow. |
| `fields/ui_field_focus.png` | `256×64` | `14/14/14/14` | `14/10/14/10` | Focused text input (`#141A1E`), 2 px info-steel/amber focus border (`#5B9FC4` outer, `#87939C` inner). |

### 3.4 Category C: Tabs (`Client/assets/ui/kit/tabs/`) — 4 PNGs (Track 1)

| Filename | Size (px) | 9-Slice (L/T/R/B) | Content Margin | Visual Treatment |
|---|---:|---|---|---|
| `ui_tab_inactive.png` | `192×56` | `16/14/16/8` | `18/10/18/8` | Chamfered top-only corners, dark slate (`#161B1E`), 1 px `#3D464D` border, bottom seam line. |
| `ui_tab_hover.png` | `192×56` | `16/14/16/8` | `18/10/18/8` | Lifted slate (`#21272C`), `#636E77` border, faint amber top hairline. |
| `ui_tab_active.png` | `192×56` | `16/14/16/8` | `18/10/18/8` | Elevated surface (`#242B30`), bold 3 px amber-gold top indicator bar (`#C8A24B`), open bottom edge merging seamlessly into panel. |
| `ui_tab_disabled.png` | `192×56` | `16/14/16/8` | `18/10/18/8` | Low-contrast recessed tab (`#13171A`), `#2D3439` border. |

### 3.5 Category D: Scrollbars (`Client/assets/ui/kit/scrollbars/`) — 6 PNGs (Track 1)

| Filename | Size (px) | 9-Slice (L/T/R/B) | Visual Treatment |
|---|---:|---|---|
| `ui_scroll_track_v.png` | `20×128` | `6/10/6/10` | Recessed dark channel (`#0F1316`), 1 px `#2C343A` inner border |
| `ui_scroll_grabber_v_normal.png` | `20×96` | `6/10/6/10` | Brushed steel pill (`#465058`), 1 px `#636E77` edge, subtle center grip notches |
| `ui_scroll_grabber_v_hover.png` | `20×96` | `6/10/6/10` | Lifted steel pill (`#5E6B75`), `#87939C` highlight |
| `ui_scroll_grabber_v_pressed.png` | `20×96` | `6/10/6/10` | Amber-tinted steel grabber (`#C8A24B` border, `#4C3F21` core) |
| `ui_scroll_track_h.png` | `128×20` | `10/6/10/6` | Horizontal counterpart to `ui_scroll_track_v.png` |
| `ui_scroll_grabber_h_normal.png` | `96×20` | `10/6/10/6` | Horizontal counterpart to `ui_scroll_grabber_v_normal.png` |

### 3.6 Category E: Badges, Counters, Turn/Phase & Faction Trim (`Client/assets/ui/kit/badges/`) — 12 PNGs (5 Track 2 + 7 Track 1)

| Filename | Size (px) | 9-Slice (L/T/R/B) | Track | Visual Treatment |
|---|---:|---|---|---|
| `ui_badge_health.png` | `128×128` | None (`1:1` badge) | Track 2 | Dark forged-steel vitals medallion with crimson-rimmed bevel (`#B8443E`), clean dark center for bold health numeral |
| `ui_badge_shield.png` | `128×128` | None (`1:1` badge) | Track 2 | Aegis-derived crisp beveled hexagonal amber-gold shield frame (`#C8A24B`), dark translucent core for `{S}` value |
| `ui_badge_essence.png` | `128×128` | None (`1:1` badge) | Track 2 | Chamfered octagonal steel-and-cyan containment pod (`#5B9FC4`), dark numeric center for Essence (`X/Y`) |
| `ui_badge_debt.png` | `128×128` | None (`1:1` badge) | Track 2 | Covenant-derived stark crimson-black wax-seal / notched ledger medallion (`#9C3546`), dark center for Debt count |
| `ui_badge_study.png` | `128×128` | None (`1:1` badge) | Track 2 | Archival brass-and-slate circular seal (`#A8B568` / `#C8A24B`), dark center for remaining Study count |
| `ui_badge_turn_active.png` | `256×56` | `24/12/24/12` | Track 1 | Player active turn/phase banner: chamfered steel ribbon with 3 px amber-gold top/bottom accents (`#C8A24B`) |
| `ui_badge_turn_opponent.png` | `256×56` | `24/12/24/12` | Track 1 | Opponent turn/phase banner: muted dark charcoal ribbon with crimson-slate left/right edge ticks (`#8F322D`) |
| `ui_faction_bar_parallax.png` | `256×40` | `24/10/24/10` | Track 1 | Parallax accent trim: glass-aluminium rail, corner reticle notches, `#5B9FC4` pip strip |
| `ui_faction_bar_strain.png` | `256×40` | `24/10/24/10` | Track 1 | Strain accent trim: corroded matte steel rail, twin suture-rivet seams, `#64A477` olive strip |
| `ui_faction_bar_covenant.png` | `256×40` | `24/10/24/10` | Track 1 | Covenant accent trim: dark archival vellum/leather rail, tarnished silver corner clasps, `#A87DC2` trim |
| `ui_faction_bar_ash.png` | `256×40` | `24/10/24/10` | Track 1 | Ash accent trim: welded-plate corner brackets, diagonal stencil slashes, `#C4534B` alert bar |
| `ui_faction_bar_aegis.png` | `256×40` | `24/10/24/10` | Track 1 | Aegis accent trim: 45° heavy beveled composite rail, recessed hex corner bolts, `#C8A24B` amber bar |

### 3.7 Category F: Dividers (`Client/assets/ui/kit/dividers/`) — 3 PNGs (Track 1)

| Filename | Size (px) | 9-Slice (L/T/R/B) | Visual Treatment |
|---|---:|---|---|
| `ui_divider_h.png` | `256×12` | `32/4/32/4` | 2 px machined horizontal rule (`#636E77` top, `#0B0D0F` shadow) with tapered chamfered end-caps |
| `ui_divider_v.png` | `12×256` | `4/32/4/32` | 2 px vertical counterpart for HUD columns (`InformationPanel.gd`) |
| `ui_divider_ornate_h.png` | `320×20` | `48/6/48/6` | Section header divider with centered beveled steel diamond & subtle `#C8A24B` micro-inlay |

### 3.8 Category G: `1:1` UI Icons (`Client/assets/ui/kit/icons/`) — 18 Icons (Track 2)

Every icon is delivered at `256×256` in `icons/png_256/ui_icon_<name>_256.png` AND downsampled cleanly with Lanczos to `64×64` in `icons/png_64/ui_icon_<name>_64.png` (preserving existing `InformationPanel.gd` runtime paths `ui_icon_{health,energy,study}_64.png` while fixing their broken non-square aspect ratios to exact `64×64`). **Mandatory rules:** exact `1:1` ratio, crisp distinguishable outer dark-steel rim/outline, zero transparent outer margins.

| Icon Key | Runtime Path (`64×64`) | Motif & Role |
|---|---|---|
| `health` | `icons/png_64/ui_icon_health_64.png` | Grounded anatomical/armoured crimson heart-core inside beveled steel rim (Player/Unit Health) |
| `energy` | `icons/png_64/ui_icon_energy_64.png` | Faceted cold-cyan crystalline/industrial conduit spark inside beveled steel rim (Essence; keeps `energy` key for `InformationPanel.gd` compatibility) |
| `study` | `icons/png_64/ui_icon_study_64.png` | Open bound archival ledger / tactical dossier with muted amber-olive bookmark inside steel rim (Study action) |
| `shield` | `icons/png_64/ui_icon_shield_64.png` | Aegis beveled hexagonal riot-shield emblem in industrial amber-gold & dark titanium (Shield `{S}`) |
| `debt` | `icons/png_64/ui_icon_debt_64.png` | Covenant cracked crimson wax-seal stamped with tally/scale mark (Debt counter) |
| `suppression` | `icons/png_64/ui_icon_suppression_64.png` | Heavy cold grey-amber mechanical clamp / padlock bar (Suppressed state) |
| `deck` | `icons/png_64/ui_icon_deck_64.png` | Stacked chamfered steel-edged card deck silhouette (Library / Deck zone) |
| `discard` | `icons/png_64/ui_icon_discard_64.png` | Cracked/stacked fallen cards over dark archival tray (Discard pile) |
| `void` | `icons/png_64/ui_icon_void_64.png` | Fractured obsidian ring / dark eclipse aperture (Void / Exiled zone) |
| `settings` | `icons/png_64/ui_icon_settings_64.png` | Precision machined 8-tooth industrial steel gear (Options / Settings) |
| `sound_on` | `icons/png_64/ui_icon_sound_on_64.png` | Industrial speaker housing with two crisp acoustic arc bars (Audio enabled) |
| `sound_off` | `icons/png_64/ui_icon_sound_off_64.png` | Industrial speaker housing with stark crimson diagonal slash (Audio muted) |
| `info` | `icons/png_64/ui_icon_info_64.png` | Beveled steel circle with clean condensed `i` glyph (Rules / Card info) |
| `close` | `icons/png_64/ui_icon_close_64.png` | Bold machined brushed-steel `X` with dark rim (Close modal/panel) |
| `back` | `icons/png_64/ui_icon_back_64.png` | Sharp chamfered left-pointing chevron arrow in brushed steel (Navigate back) |
| `filter` | `icons/png_64/ui_icon_filter_64.png` | Geometric industrial funnel / sieve icon (Deckbuilder filter) |
| `search` | `icons/png_64/ui_icon_search_64.png` | Precision optical lens magnifier in brushed aluminium (Deckbuilder search) |
| `confirm` | `icons/png_64/ui_icon_confirm_64.png` | Crisp amber-gold machined checkmark inside dark beveled rim (Confirm / Ready) |

---

## 4. Phase 2 Deterministic Art-Direction Prompts & Generation Runbook

Once the user approves this specification, Phase 2 executes in **two deterministic tracks** with zero guesswork:

### 4.1 Track 1 — Procedural Chrome Builder (46 PNGs + Companion `.tres`)
Run a self-contained Pillow script (executed locally; zero external API variance) that renders all 46 nine-slice PNGs at 2× supersampling and downscales via `Image.Resampling.LANCZOS`:
- Uses the exact HEX tokens from Section 2.
- Applies subtle directional brushed-graphite noise (±3% luminance, tileable across the stretchable center region so 9-slice stretching never creates visible seams).
- Draws crisp 1–2 px machined bevels, 45° chamfered corners, and each faction's exact Section 2.3 corner hardware.
- Verifies `alpha.getbbox() == (0, 0, w, h)` (zero transparent outer margins) on every output PNG.
- Emits companion `StyleBoxTexture` `.tres` files under `Client/assets/ui/kit/styles/` with the exact `texture_margin_*` and `content_margin_*` values from Section 3.

### 4.2 Track 2 — Parent `generate_image` Prompts (23 Tactile Assets in 2 Batches)

Per `Guides/OMEN_Visual_Aesthetic_Guidelines.md` Section 8, generate Track 2 assets in **two composite sheets with 8 px fully transparent gaps**, crop each cell individually, trim to exact `1:1` visible outer-border bounds (zero transparent outer padding), visually inspect every PNG individually, and export both `256×256` and `64×64` (icons) or `128×128` (badges).

#### Batch 1 Prompt — 4×4 Composite Grid (5 HUD Counter Badges + 11 Core/Zone UI Icons)
> **Prompt:**  
> Create a 4×4 grid of 16 square (1:1) dark-realism video game UI badges and icons on a **fully transparent background**, separated by **exact 8 px fully transparent gaps** with zero grid lines, zero text, zero numbers, and zero drop shadows outside each piece's crisp outer border. Aesthetic: contemporary dark-realism, brushed gunmetal and weathered steel, tactile painterly finish, strong silhouette readability at 64×64 px, **no neon glow-bloat, no medieval fantasy filigree**. Every piece must have a **clearly defined, crisp dark-steel outer rim/border** touching all four edges of its square cell.  
> **Row 1 (Empty-center HUD counter medallions — dark clean interior for numeric overlay):**  
> (1,1) Health counter badge: heavy beveled gunmetal medallion with subtle crimson (`#B8443E`) rim inlay and clean dark charcoal center.  
> (1,2) Shield counter badge: Aegis-style symmetrical 45-degree beveled hexagonal industrial amber-gold (`#C8A24B`) and dark titanium shield frame with clean dark center.  
> (1,3) Essence counter badge: chamfered octagonal brushed-steel containment pod with restrained cold cyan (`#5B9FC4`) edge ticks and clean dark center.  
> (1,4) Debt counter badge: Covenant-style notched dark obsidian and crimson-plum (`#9C3546`) wax-seal ledger medallion with clean dark center.  
> **Row 2 (1 HUD badge + 3 core stat icons):**  
> (2,1) Study counter badge: archival tarnished-brass and dark slate circular seal (`#A8B568` trim) with clean dark center.  
> (2,2) Health icon: grounded crimson-iron anatomical heart emblem inside crisp beveled steel circular rim.  
> (2,3) Essence icon: faceted cold cyan-blue industrial crystal/conduit spark inside crisp beveled steel rim.  
> (2,4) Study icon: open bound dark-leather archival ledger with muted amber-olive bookmark inside crisp steel rim.  
> **Row 3 (3 status icons + 1 zone icon):**  
> (3,1) Shield icon: monolithic beveled hexagonal riot-shield emblem in matte titanium and industrial amber-gold (`#C8A24B`) with crisp dark outline.  
> (3,2) Debt icon: Covenant cracked deep-crimson wax seal stamped with a minimalist balance-tally mark, crisp dark rim.  
> (3,3) Suppression icon: heavy cold grey-amber mechanical clamp / industrial lock bar, crisp dark rim.  
> (3,4) Deck icon: neat stack of chamfered dark-steel-edged cards viewed slightly angled, crisp outer outline.  
> **Row 4 (Zone & utility icons):**  
> (4,1) Discard icon: cracked/scattered fallen cards resting in a dark steel tray, crisp outer outline.  
> (4,2) Void icon: fractured obsidian ring / dark eclipse aperture with subtle ash-violet rim, crisp outer outline.  
> (4,3) Settings icon: precision machined 8-tooth brushed-steel industrial gear, crisp dark outer rim.  
> (4,4) Confirm icon: bold machined muted amber-gold (`#C8A24B`) checkmark framed inside a dark chamfered steel square rim.

#### Batch 2 Prompt — 4×2 Composite Grid (7 Navigation & Control UI Icons + 1 Blank Cell)
> **Prompt:**  
> Create a 4×2 grid of 7 square (1:1) dark-realism video game UI control icons (leaving cell (2,4) completely blank/transparent) on a **fully transparent background**, separated by **exact 8 px fully transparent gaps** with zero grid lines, zero text, and zero drop shadows outside each icon's crisp outer border. Aesthetic: contemporary dark-realism, brushed steel, cool graphite, muted amber-gold (`#C8A24B`) and crimson (`#B8443E`) accents only where specified, high-contrast silhouette legible at 64×64 px, **crisp dark outer rim touching the square bounds of each cell**.  
> **Row 1:**  
> (1,1) Sound On icon: industrial brushed-steel speaker cone with two crisp ivory-steel acoustic arc bars.  
> (1,2) Sound Off icon: matching industrial brushed-steel speaker cone crossed by a stark crimson (`#B8443E`) diagonal slash.  
> (1,3) Info icon: beveled circular brushed-steel disc with a clean high-contrast condensed ivory `i` symbol.  
> (1,4) Close icon: bold machined brushed-steel `X` with subtle chamfered facets and crisp dark outline.  
> **Row 2:**  
> (2,1) Back icon: sharp chamfered left-pointing brushed-steel chevron arrow with crisp dark outline.  
> (2,2) Filter icon: geometric machined steel funnel/sieve emblem with crisp dark outline.  
> (2,3) Search icon: precision Parallax-style brushed-aluminium optical magnifying lens with subtle cyan glass glint and crisp dark outline.  
> (2,4) Completely blank transparent cell.

---

## 5. Phase 2 Verification & Acceptance Checklist

After generating and packaging all 69 PNGs under `Client/assets/ui/kit/`:
1. **Individual Visual Inspection:** Inspect every cropped PNG from Track 1 and Track 2 individually (confirming zero neighboring artifacts, zero transparent outer margins, exact `1:1` icon ratios, crisp outer borders, and clean 9-slice alignment).
2. **Automated Audit:** Run `python3 -B -W error Scripts/client_asset_audit.py` and verify zero `transparent_padding`, zero `empty_alpha`, zero `decode_failed`, and zero `non_square_icon` issues for every asset under `Client/assets/ui/kit/`.
3. **Godot Headless Import:** Run `godot --headless --editor --path Client --import --quit` with zero errors.
4. **Scripts Unit Tests:** Run `python3 -B -W error -m unittest discover -s Scripts -v` with 100% pass.

---

## 6. Design Decisions — Approved & Executed (2026-12-11)

All 4 design decisions were approved by the user and executed in Phase 2:
1. **Primary Accent Shift (Amber-Gold vs. Ash Red):** **Approved & Implemented.** Muted industrial amber-gold (`#C8A24B`) drives primary CTAs, active tabs, and focus outlines; crimson (`#B8443E`) is reserved strictly for danger/destructive actions and alerts.
2. **Hybrid Generation Split (Track 1 Procedural Chrome + Track 2 `generate_image` Icons/Badges):** **Approved & Implemented.** All 46 nine-slice chrome PNGs + 46 companion `.tres` presets under `Client/assets/ui/kit/styles/` were rendered deterministically at 2× supersampling with LANCZOS downscale; all 23 tactile HUD badges (`128×128`) and `1:1` UI icons (`256×256` + `64×64`) were extracted from the 2 composite sheets with anti-aliased dark-fringe de-matting and zero white halo.
3. **Backward-Compatible `InformationPanel.gd` Paths:** **Approved & Implemented.** `kit/surfaces/panels/ui_panel_standard.png` (`256×256`, `ui_panel_standard.tres` updated to `24/24/24/24` / `20/20/20/20`) and `kit/icons/png_64/ui_icon_{health,energy,study}_64.png` (`64×64` strict `1:1`) were replaced in-place.
4. **Asset Scope (69 Unique Assets / 87 PNGs + 46 `.tres` Styles):** **Approved & Delivered.** 17 buttons, 9 surfaces, 4 tabs, 6 scrollbars, 12 badges/banners/faction bars, 3 dividers, and 18 `1:1` icons (`256×256` & `64×64`), all verified with 0 `transparent_padding`, 0 `non_square_icon`, 0 `empty_alpha`, and 0 `decode_failed`.

---

## 7. Phase 3 Full Asset-Based UI Skinning (`OMEN-UI-ASSETS-001`, 2026-12-11)

Eliminated programmatic `StyleBoxFlat` UI rectangles across `MainTheme.tres`, `ThemeManager.gd`, and all client screens/modals/HUD overlays:

### 7.1 Nine New 9-Patch PNG Kit Assets (`Client/assets/ui/kit/`)
Added 9 supersampled 2× brushed-steel chamfered 9-patch PNGs + 9 companion `StyleBoxTexture` `.tres` presets under `Client/assets/ui/kit/styles/` (bringing the kit to **78 unique assets / 96 PNGs + 55 `.tres` styles**):
- **HUD Pills & Compact Badges:** `badges/ui_pill_dark.png` (`160×44`, `14/12/14/12`), `badges/ui_pill_accent.png` (`160×44`, `14/12/14/12`, tint-ready), `badges/ui_badge_compact.png` (`96×40`, `10/8/10/8`).
- **Popup, Highlight & Scrim Surfaces:** `surfaces/panels/ui_panel_popup.png` (`192×192`, `16/16/16/16`), `surfaces/panels/ui_panel_highlight.png` (`192×192`, `16/16/16/16`, tint-ready), `surfaces/panels/ui_panel_scrim.png` (`128×128`, `8/8/8/8`).
- **Sliders & Progress Bars:** `scrollbars/ui_slider_track.png` (`128×16`, `8/4/8/4`), `scrollbars/ui_slider_fill.png` (`128×16`, `8/4/8/4`), `scrollbars/ui_progress_fill.png` (`128×24`, `8/6/8/6`).

### 7.2 Legacy `Client/assets/ui/styles/` & `ThemeManager` Integration
- **Legacy `Client/assets/ui/styles/*.tres` (21 files):** Re-targeted from irregular `library/` textures (and `button_focus.tres` `StyleBoxFlat`) to crisp `Client/assets/ui/kit/` 9-patch PNGs.
- **`MainTheme.tres` & `ThemeManager.gd`:** Replaced all remaining `StyleBoxFlat` subresources (`HSlider`, `ProgressBar`, `PopupMenu`, `PrimaryButton` in faction themes, and `high_contrast` controls) with `modulate_color`-tinted PNG `StyleBoxTexture` presets across all 7 themes while preserving WCAG AA/AAA contrast. Added `ThemeManager.make_textured_panel`, `make_textured_pill`, `make_textured_button`, and `tint_panel_override`, plus `Window` (`ConfirmationDialog`/`AcceptDialog`) theming in `ThemeManager.apply_to_tree`.
- **Migrated Screens & Programmatic Modals:** `MainMenu`, `AccountPanel`, `PrivateLobbyPanel`, `Store`, `TournamentRuns`, `OptionsPanelBuilder`, `MotionTokens`, `DeckBuilderCollectionCard`, `CardVariantPickerModal` (wired to live `O.theme_changed`), `Draft`, `GameBoard`, `ActionLogDrawer`, `BoardPhasePresentation`, `EmoteOverlay`, `ForecastModal`, `InformationPanel`, `Popup`, `SideboardOverlay`, and `CardScript` keyword overflow badge.

