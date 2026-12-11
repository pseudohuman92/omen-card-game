# OMEN — Client UI Audit & Coherent Overhaul Plan (`OMEN-CLIENT-UI-001`)

**Status:** Phase 2 & Phase 3 Complete — All 6 Option A Design System Rulings Implemented & Locally Verified (2026-12-11).  
**Audit Date:** 2026-12-11 (Rebased onto `origin/main` `fbeb327`)  
**Visual Authority:** `Guides/OMEN_Visual_Aesthetic_Guidelines.md` (Dark Low Fantasy), `Guides/docs/CLIENT_UI_ASSET_KIT.md` (`OMEN-CLIENT-UI-KIT-001`), `Client/AGENTS.md`  
**Graphical Evidence:** 11 before-overhaul (`/tmp/omen-ui-audit/`) and 10 matching after-overhaul (`/tmp/omen-ui-after/`) `1920×1080` Godot 4.7.2 `xvfb-run -a` viewport captures inspected locally (temporary artifacts, not committed).

---

## 1. Complete Client Inventory

### 1.1 Client Scenes (`Client/src/` — 15 `.tscn` files)

| Category | Scene Path | Current Theme / Chrome | Role |
|---|---|---|---|
| Startup | `Client/src/Startup/CardArtLoading.tscn` | `MainTheme.tres` + legacy `panel_standard.tres` | Initial card-art sync progress screen |
| Main Menu | `Client/src/MainMenu/MainMenu.tscn` | `MainTheme.tres` + legacy `city_wide_transparent.png` / `radar_transparent.png` decals | Primary navigation & queue entry |
| Deck Builder / Collection | `Client/src/DeckBuilder/DeckBuilder.tscn` | `MainTheme.tres` + legacy `button_ghost_*` / `button_primary_*` | Collection browser + constructed deck editor |
| Draft | `Client/src/Draft/Draft.tscn` | `MainTheme.tres` + legacy `panel_standard.tres` + `button_secondary_*` | 20-round / 40-pick draft table |
| Post-Draft (Ad-Hoc) | `Client/src/Draft/DraftDeckBuilder.tscn` | `MainTheme.tres` + legacy `panel_standard.tres` + `button_secondary_*` | **To be retired** — replaced by `DeckBuilder.tscn` in draft mode |
| Game Board | `Client/src/GameBoard/GameBoard.tscn` | `MainTheme.tres`, `PlayerDisplay.tres`, legacy `red_panel_transparent.png`, `cracked_glass_transparent.png`, `bookmark_transparent.png` | Live match board, HUD, Popups, OptionsOverlay |
| Board Subscenes | `EnergyDisplay.tscn`, `KnowledgeDisplay.tscn`, `Stack.tscn` | `MainTheme.tres`, `PanelBorder.tres` (`radar_transparent.png`), legacy `button_secondary_*` / `button_ghost_*` | Resource strips & stack overlay |
| Tutorial | `Client/src/Tutorial/Tutorial.tscn` | `MainTheme.tres` + hardcoded `radar_transparent.png` & `red_panel_transparent.png` | 9-chapter interactive Learn-to-Play flow |
| Card Variants (5) | `Card.tscn`, `SquareCard.tscn`, `CollectionCard.tscn`, `DecklistCard.tscn`, `AbilityCard.tscn` | `MainTheme.tres`, `Border.tres`, `AbilityBox.tres`, `AbilityBoxShort.tres`, `StatNumbers.tres`, `CardKnoweldgeSettings.tres` | Shared card presentation across all zones |

### 1.2 Theme Resources (`Client/src/Themes/` — 12 `.tres` files)

- **`MainTheme.tres`:** Covers `Button`, `Label`, `LineEdit`, `RichTextLabel`, `TextEdit`, `TooltipLabel`, `TooltipPanel`, `Panel`, `PanelContainer`. Currently points 100% to legacy `res://assets/ui/styles/*.tres` (which wrap distorted `library/` textures: `black_transparent.png` used as both panels and input fields, `red_panel_transparent.png` used as tooltips, `red_wide_transparent.png` used as primary hover). **Completely missing** theme definitions for `TabContainer`/`TabBar`, `VScrollBar`/`HScrollBar`, `HSlider`, `ProgressBar`, `HSeparator`/`VSeparator`, `AcceptDialog`/`ConfirmationDialog`, and `PopupMenu`.
- **Auxiliary `.tres`:** `PanelBorder.tres` (uses legacy `radar_transparent.png`), `PlayerDisplay.tres` (uses legacy `neutral_1_transparent.png`), `Border.tres`, `AbilityBox.tres`, `AbilityBoxShort.tres`, `KnowledgeLabel.tres`, `CardKnoweldgeSettings.tres`, `EnergyDisplayNumbers.tres`, `KnowledgeDisplayNumbers.tres`, `MessageLabelSettings.tres`, `StatNumbers.tres`.

### 1.3 Completed Upstream Asset Kits Ready to Wire

1. **`OMEN-CLIENT-UI-KIT-001` (`Client/assets/ui/kit/` — 87 PNGs + 47 `.tres`):**
   - `buttons/` (17 PNGs): `primary`, `secondary`, `danger`, `ghost` × 4 states + `focus_ring` (`256×64`, 9-slice `16/16/16/16`).
   - `surfaces/` (9 PNGs): `ui_panel_standard` (`256×256`, already in-place), `ui_panel_elevated`, `ui_panel_inset`, `ui_panel_card_slot`, `ui_panel_modal`, `ui_panel_dialog_alert`, `ui_panel_tooltip`, `ui_field_default`, `ui_field_focus`.
   - `tabs/` (4 PNGs): `active`, `inactive`, `hover`, `disabled`.
   - `scrollbars/` (6 PNGs): vertical & horizontal track + grabber states.
   - `badges/` (12 PNGs): 5 HUD counter medallions (`health`, `shield`, `essence`, `debt`, `study` @ `128×128`) + 2 turn banners (`turn_active`, `turn_opponent`) + 5 faction trim bars (`parallax`, `strain`, `covenant`, `ash`, `aegis` with Section 2.3 physical hardware).
   - `dividers/` (3 PNGs): `ui_divider_h`, `ui_divider_v`, `ui_divider_ornate_h`.
   - `icons/` (36 PNGs = 18 icons @ `256×256` & `64×64`): `health`, `energy`, `study`, `shield`, `debt`, `suppression`, `deck`, `discard`, `void`, `settings`, `sound_on`, `sound_off`, `info`, `close`, `back`, `filter`, `search`, `confirm`.
   - `styles/` (46 companion `StyleBoxTexture` `.tres` presets) + `surfaces/panels/ui_panel_standard.tres` = **47 `.tres` ready to bind directly**.
2. **`OMEN-ART-004` (`Client/assets/card-components/Icons/` — 56 Essence/text icons):**
   - `EssenceCost/` (`0.png`–`10.png`, `X.png` — 12 PNGs), `Numbers/Colorless/` (`0.png`–`20.png`, `X.png` — 22 PNGs), `Text/Colorless/` (`0.png`–`20.png`, `X.png` — 22 PNGs).
   - Already referenced by `CardScript.gd` and verified crisp in real renders (`03_deck_builder.png`, `04_draft.png`, `07_card_preview_modal.png`, `11_card_variants_sheet.png`).

---

## 2. Per-Screen & Per-Card-Variant Baseline Audit Findings

All findings below are verified from local inspection of `1920×1080` `xvfb-run -a` captures in `/tmp/omen-ui-audit/`.

### 2.1 Standing Approved Behaviors (Preserved Unchanged)
- **Resting Hand Half-Height (`Client/AGENTS.md`):** Bottom resting hand in `06_game_board.png` intentionally occupies half card height; do not expand to full height.
- **Persistent Modal Card Preview (`OMEN-CLIENT-PREVIEW-001`):** Right-click / long-press opens persistent full-screen inspection modal (`07_card_preview_modal.png`).
- **Hidden Default Board Popup (`OMEN-CLIENT-POPUP-001`):** Board popup stays hidden until discard/selection activates (`06_game_board.png`).
- **Desktop + Mobile Touch Controls (`OMEN-CLIENT-TOUCH-001`):** Preserve `44×44 px` minimum touch targets, safe-area insets, swipe paging, and long-press rings.
- **Supplied PNG Canvas Sizes/Padding:** Preserve all imported art canvas sizes and margins.

### 2.2 Per-Screen Defect Matrix

| Capture | Screen | Concrete Visual, Layout, Contrast & Consistency Defects |
|---|---|---|
| `01_startup_loading.png` | **Startup / Loading** (`CardArtLoading.tscn`) | 1. Center panel uses legacy `panel_standard.tres` (`201×49` `black_transparent.png` stretched vertically), producing repetitive vertical rivet-stripe distortion.<br>2. `ProgressBar` is unstyled Godot default (flat grey track, thin light-blue border).<br>3. Subtitles (`Checking card art...`, `Reading card database...`) lack hierarchy separation from heading. |
| `02_main_menu.png` | **Main Menu** (`MainMenu.tscn`) | 1. Two disconnected legacy decals (`city_wide_transparent.png` left, `radar_transparent.png` right) float asymmetrically in empty space with mismatched sizes and aspect ratios.<br>2. All 7 navigation buttons (`DECK BUILDER`, `LEARN TO PLAY`, `DRAFT`, `DRAFT VS AI`, `JOIN QUEUE`, `SOLITAIRE`, `AI VS AI`) share identical red-tinted hexagonal `button_primary_default.tres` chrome — zero primary vs. secondary visual hierarchy.<br>3. Center container stretches `black_transparent.png` rivet grid.<br>4. No Audio/Options shortcut accessible from the Main Menu. |
| `03_deck_builder.png` | **Collection & Deck Builder** (`DeckBuilder.tscn`) | 1. `DeckName` and `Search` inputs use stretched `black_transparent.png`, looking like static riveted banners rather than recessed editable fields (`ui_field_default.tres`).<br>2. Action bar mixes clipped hexagonal `Save Deck` / `Load Deck` buttons with nearly invisible flat `New Deck` / `Main Menu` ghost buttons.<br>3. No visible deck card-count / legality indicator (`24 / 40` or `30–40`) in the sidebar.<br>4. Pagination `<` / `>` arrows float on far margins with no page counter (`Page 1 / N`).<br>5. Long card names in `DecklistCard` (e.g. `Experimental Breakthrough`) touch/crowd the right border with no ellipsis padding. |
| `04_draft.png` | **Draft Table** (`Draft.tscn`) | 1. Both main panels stretch `black_transparent.png` rivet grid across large areas.<br>2. Candidate card buttons wrap `Card.tscn` in `button_secondary_default.tres`, stretching a `201×49` hexagonal button into a `284×394` vertical rectangle.<br>3. `YOUR PICKS` right sidebar lists raw unstyled text (`1 × A Soulfor A Soul`, `1 × Artof War` with camelCase spacing bugs) instead of structured cost/faction rows or `DecklistCard` items, with raw unstyled `HSeparator` lines. |
| `05_draft_deck_builder.png` | **Post-Draft Deck Builder** (`DraftDeckBuilder.tscn` — Ad-Hoc) | 1. Massive ~450 px wasted empty void inside the right half of `DRAFTED COLLECTION` (fixed 5-column cap doesn't fill wide panel).<br>2. `−` and `+` buttons squish hexagonal button texture into `44×44` diamond artifacts.<br>3. Raw unstyled Godot default grey scrollbar.<br>4. Missing search bar, faction/type filters, and `DecklistCard` rows present in `DeckBuilder.tscn` — confirms full replacement with `DeckBuilder.tscn` in draft mode. |
| `06_game_board.png` | **Game Board & HUD** (`GameBoard.tscn`, `InformationPanel.gd`, `Stack.tscn`) | 1. `InformationPanel.gd` applies flat bright `modulate` tints (`#d45c5e`, `#5dd6e8`, `#c9d479`) over full-color painterly `ui_icon_*_64.png` icons, muddying their steel rims; draws raw `#0b1118e8` rectangles and bright `#368fbb` cyan left bars that make Player and Opponent panels identical in hue and clash with `#C8A24B` amber-gold.<br>2. Hardcoded bright faction hexes (`#62c6ee`, `#78cb96`, `#c68ce1`, `#de7874`, `#e2c26f`) diverge from kit tokens (`CLIENT_UI_ASSET_KIT.md` §2.3).<br>3. No Covenant **Debt** indicator slot on `InformationPanel` (despite `ui_badge_debt` / `ui_icon_debt_64` existing in the kit).<br>4. Phase bar (`MAIN 1` … `MAIN 2`) and turn-direction arrow use bright neon cyan instead of muted amber-gold (`#C8A24B`) active / crimson-slate opponent states.<br>5. Top-right `MENU` button uses legacy hexagonal secondary chrome and crowds the opponent deck/discard frame. |
| `07_card_preview_modal.png` | **Card Preview Modal** (`CardPreview.gd`) | 1. `KEYWORD ABILITIES` tooltip panel renders with a jarring thin pink-red border (`panel_tooltip.tres` / hardcoded red accent) instead of neutral `ui_panel_tooltip.tres` (`#121619F5` + `#87939C` + 2 px `#C8A24B` left bar).<br>2. `CLOSE` button uses legacy dark-red hexagonal `button_primary_default.tres` instead of `ui_btn_secondary_*` + `ui_icon_close_64.png`. |
| `08_selection_popup.png` | **Selection / Discard Popup** (`Popup.gd`) | 1. Dialog fills ~98% of the `1920×1080` viewport (`16 px` outer margin), leaving a huge empty dark box with an off-palette warm-tan `#9b8271` 3 px rounded border.<br>2. Header stretches `radar_transparent.png` to `800×72`, distorting radar rings into flat ovals.<br>3. No explicit `Close` button in top-right when browsing discard pile (relies on clicking a tiny 16 px backdrop edge). |
| `09_options_pause.png` | **Options / Pause Modal** (`OptionsMenu.gd` / `GameBoard.tscn`) | 1. Clashing legacy texture mashup: outer frame stretches torn red-bordered `red_panel_transparent.png` while `OPTIONS` title stretches blue-white `cracked_glass_transparent.png`.<br>2. `SOUND EFFECTS` `HSlider` is raw unstyled Godot default grey.<br>3. `RESUME MATCH` and `RETURN TO MAIN MENU` share identical `button_secondary_*` styling with zero primary vs. exit/danger hierarchy. |
| `10_tutorial.png` | **Tutorial** (`Tutorial.tscn` / `Tutorial.gd`) | 1. Coach panel stacks three clashing legacy assets: `panel_standard.tres` (rivet stripes), `radar_transparent.png` header, and `red_panel_transparent.png` (`YOUR NEXT MOVE` prompt box — using red danger chrome for routine tutorial guidance).<br>2. `0 / 45 STEPS COMPLETE` renders in small bright lime-green text with no visual progress bar.<br>3. Long bright-yellow pointer arrow cuts straight across the opponent hand and board. |

### 2.3 Per-Card-Variant Defect Matrix (`11_card_variants_sheet.png`)

| Card Variant | Findings & Defects |
|---|---|
| **`Card.tscn` (Full Card)** | `OMEN-ART-004` `EssenceCost` (`1`–`5`) and inline `{B}` / `{A}` / `{H}` icons render crisply. **Defects:** (a) Dual-faction hybrid cards (e.g. `Ashen Reclaimer`, Purple+Red) fall back to a flat dark neutral border rather than a clean architectural dual-faction split frame (`OMEN_Visual_Aesthetic_Guidelines.md` §7.3); (b) dense rules text (`Alpha Predator`, `Assassin`, `Shock Raiders`) shrinks tightly inside `AbilityBox.tres` with minimal vertical breathing room. |
| **`SquareCard.tscn` (Board Unit/Asset)** | Art, cost, and Attack/Health/Shield badges read clearly. **Defects:** (a) Right-edge numbered keyword numerals (`1` next to Killer/Transform/Deadly/Blitz icons) sit directly over busy card art with no dark pill backing, hurting legibility on dark/detailed art; (b) depleted units (`Ashen Reclaimer` in `06_game_board.png`) lack a strong high-contrast depleted/tapped visual treatment (e.g. subtle rotation/desaturation + suppression clamp badge when suppressed). |
| **`CollectionCard.tscn` (Collection Grid)** | Matches `Card.tscn` geometry cleanly; inherits the same hybrid border fallback and long-text density. In Draft mode, will need a subtle drafted-pool copy counter overlay (`2 / 2` or `0 / 2`) in the bottom corner or below tile. |
| **`DecklistCard.tscn` (Decklist Row)** | `EssenceCost` icons render cleanly. **Defects:** (a) Dark faction background tints (`Blue`, `Green`, `Purple`, `Red`) have very low visual separation from each other and from the dark sidebar; (b) uses plain `Border.tres` instead of subtle `ui_faction_bar_*` left/right trim or `ui_panel_inset.tres`; (c) long card names (`Experimental Breakthrough` in `03_deck_builder.png`) lack right-side padding and ellipsis truncation (`OVERRUN_TRIM_ELLIPSIS`). |
| **`AbilityCard.tscn` (Stack / Choice)** | Uses legacy `Border.tres` and `AbilityBox.tres` without a distinct activated/triggered header pill or `ui_panel_elevated.tres` rim; inherits `MainTheme.tres` updates cleanly once themed. |

---

## 3. Asset Wiring Plan (`OMEN-CLIENT-UI-KIT-001` & `OMEN-ART-004`)

### 3.1 `MainTheme.tres` Overhaul (Global Propagation)
Rebind `Client/src/Themes/MainTheme.tres` from legacy `res://assets/ui/styles/` to `res://assets/ui/kit/styles/`:
- `Button` (default = secondary steel; primary/danger/ghost exposed as Theme Type Variations `PrimaryButton`, `DangerButton`, `GhostButton`) → `ui_btn_{primary,secondary,danger,ghost}_{normal,hover,pressed,disabled}.tres` + `ui_btn_focus_ring.tres`.
- `Panel` / `PanelContainer` → `ui_panel_standard.tres` (plus Type Variations `ElevatedPanel`, `InsetPanel`, `CardSlotPanel`, `ModalPanel`, `AlertModalPanel`).
- `LineEdit` / `TextEdit` → `ui_field_default.tres`, `ui_field_focus.tres`.
- `TooltipPanel` → `ui_panel_tooltip.tres` (eliminating the red tooltip panel globally).
- **Newly added Theme control types:**
  - `TabContainer` / `TabBar` → `ui_tab_{active,inactive,hover,disabled}.tres`
  - `VScrollBar` / `HScrollBar` → `ui_scroll_track_{v,h}.tres`, `ui_scroll_grabber_{v,h}_*.tres`
  - `HSeparator` / `VSeparator` → `ui_divider_h.tres`, `ui_divider_v.tres`
  - `ProgressBar` → `ui_panel_inset.tres` background + `#C8A24B` amber-gold fill `StyleBoxFlat`
  - `HSlider` → dark `#101417` recessed track, `#C8A24B` fill highlight, machined steel grabber
  - `AcceptDialog` / `ConfirmationDialog` → `ui_panel_modal.tres`

### 3.2 Per-Screen Kit Wiring
- **`CardArtLoading.tscn`:** `ui_panel_elevated.tres` card, `ui_divider_ornate_h.tres`, themed amber-gold `ProgressBar`.
- **`MainMenu.tscn`:** Remove disconnected `city_wide_transparent.png` & `radar_transparent.png` decals; frame center nav in `ui_panel_elevated.tres` with `ui_divider_ornate_h.tres`; group primary play CTAs (`PrimaryButton`) vs. utility/secondary modes (`SecondaryButton` / `GhostButton`); add `Options` icon button (`ui_icon_settings_64.png`).
- **`DeckBuilder.tscn`:** `ui_panel_standard.tres` / `ui_panel_inset.tres` containers, `ui_field_default.tres` for `DeckName` & `Search` (with `ui_icon_search_64.png` / `ui_icon_filter_64.png`), `PrimaryButton` for `Save Deck` (or `Submit Draft Deck` in draft mode), `SecondaryButton` for `Load`/`New`, `GhostButton` + `ui_icon_back_64.png` for `Main Menu`, deck-count badge + page counter (`Page X / Y`).
- **`Draft.tscn`:** `ui_panel_standard.tres` panels, `ui_panel_card_slot.tres` candidate frames (replacing stretched hexagonal `button_secondary_*`), `ui_divider_h.tres`, structured `DecklistCard` rows in `YOUR PICKS` (fixing camelCase display names via canonical card lookup).
- **`GameBoard.tscn` + `InformationPanel.gd` + `Stack.tscn`:**
  - `InformationPanel.gd`: Remove flat `modulate` tints on `ui_icon_{health,energy,study}_64.png` (render at `Color.WHITE`); replace `#368fbb` cyan bars with `#C8A24B` amber-gold (player) vs. `#8F322D` muted crimson-slate (opponent) turn/role accents; adopt exact Section 2.3 faction high-contrast text tokens (`#7CC0E4`, `#84C497`, `#C49CDC`, `#E07870`, `#E2BE6A`); add optional compact **Debt** badge (`ui_icon_debt_64.png` + `#9C3546` pill) when Debt > 0; replace raw `draw_line` with kit-aligned subtle dividers.
  - Phase bar & turn indicator: Active phase highlighted in muted amber-gold (`#C8A24B` on `#3A301A` fill) with `ui_badge_turn_active` / `ui_badge_turn_opponent` styling; `MENU` button with `ui_icon_settings_64.png`.
  - `PanelBorder.tres` & `PlayerDisplay.tres`: Migrate off legacy `radar_transparent.png` / `neutral_1_transparent.png` to `ui_panel_inset.tres` / `ui_panel_standard.tres`.
- **`CardPreview.gd`:** Rebind keyword tooltip panel to `ui_panel_tooltip.tres` (neutral dark obsidian + `#C8A24B` left bar) and `CLOSE` button to `SecondaryButton` + `ui_icon_close_64.png`.
- **`Popup.gd`:** Replace full-viewport tan-bordered box with centered proportional `ui_panel_modal.tres` (clamped ~80–86% viewport width/height), remove stretched `radar_transparent.png` banner, add explicit `Close` (`ui_icon_close_64.png`) button when browsing discard.
- **`OptionsMenu.gd` / `GameBoard.tscn`:** Replace `red_panel_transparent.png` + `cracked_glass_transparent.png` with `ui_panel_modal.tres`; style `HSlider` + `ui_icon_sound_on_64.png` / `ui_icon_sound_off_64.png`; style `RESUME MATCH` as `PrimaryButton` and `RETURN TO MAIN MENU` as `DangerButton`.
- **`Tutorial.gd`:** Replace `panel_standard.tres` + `radar_transparent.png` + `red_panel_transparent.png` with `ui_panel_elevated.tres` + `ui_panel_inset.tres` (amber-gold `#C8A24B` left border for `YOUR NEXT MOVE`); add themed `ProgressBar` for chapter/step progress.
- **`OMEN-ART-004` Verification:** Keep `CardScript.gd`'s existing `EssenceCost/`, `Numbers/Colorless/`, and `Text/Colorless/` bindings; add subtle dark backing pill behind `SquareCard` right-edge keyword numerals and ellipsis clipping on `DecklistCard`.

---

## 4. Plan: Replacing `DraftDeckBuilder` with `DeckBuilder.tscn`

Currently, `Draft.gd` transitions on draft completion to `res://src/Draft/DraftDeckBuilder.tscn` — an ad-hoc 342-line duplicate scene missing search, faction/type filters, `CollectionCard` / `DecklistCard` reuse, and proper responsive grid fill (`05_draft_deck_builder.png`).

### 4.1 Unified `DeckBuilder` Draft Mode Architecture
1. **Mode Flag in `GS` (`GameState.gd`) / `DeckBuilder.gd`:**
   - Add `GS.deckbuilder_mode := "constructed"` (values: `"constructed"` | `"draft"`). When `Draft.gd` completes a draft (populating `GS.draft_id`, `GS.draft_pool_decklist`, `GS.draft_pool_cards`, `GS.draft_is_ai`), it sets `GS.deckbuilder_mode = "draft"` and changes scene to `res://src/DeckBuilder/DeckBuilder.tscn`.
2. **Pool & Copy-Cap Enforcement (Authoritative Parity):**
   - In `"draft"` mode, `DeckBuilder.gd` parses `GS.draft_pool_decklist` (`"qty;set.CardId"`) into `_draft_pool: Dictionary` (key → max drafted copies) and initializes `GS.collection` strictly to the unique drafted cards (recovering missing card visuals via `socket.get_collection()` filtered to `_draft_pool.keys()`, preserving reconnect resilience).
   - Pre-populates `GS.decklist` with all drafted copies (starting at 40/40 playable, matching existing UX and `suite_draft_builder.gd`).
   - `CollectionCard._add_to_deck()` checks `max_copies = draft_pool[key]` in draft mode (instead of constructed's fixed `3`) so drafted copy caps can never be exceeded, and shows a compact `in_deck / pool` counter badge per card tile.
   - `Decklist.gd` / `DecklistCard.gd` in draft mode displays `in_deck / pool` (with `−` / `+` steppers or click-to-remove + click-collection-to-add) and preserves row order/identity on quantity edits, with `OVERRUN_TRIM_ELLIPSIS` on long names.
3. **Sidebar Controls & Submission Flow:**
   - Constructed mode shows `DeckName` (`LineEdit`), `Save Deck`, `Load Deck`, `New Deck`, `Main Menu`.
   - Draft mode hides `Save`/`Load`/`New`, displays a read-only `"DRAFT DECK (X / 30–40)"` status header + inline error label, enables **`Submit Deck`** (`PrimaryButton`) iff `30 <= deck_size <= 40`, and on submit serializes `["qty;canonical_key", ...]` via `CS.canonical_card_key()`, sets `GS.game_decklist` and `GS.queue_type` (`AI_DRAFT_GAME` / `P2_DRAFT_GAME`), and transitions to `res://src/GameBoard/GameBoard.tscn`.
   - Keep `Search` and all faction/type `FilterButtons` active in draft mode so players can filter their 40-card drafted pool by color, type, or keyword!
4. **Regression & Cleanup Plan:**
   - Adapt `Client/tests/suite_draft_builder.gd` to instantiate `DeckBuilder.tscn` in `"draft"` mode and preserve **every single existing assertion** (starts at 40 playable, cannot exceed drafted copies, cannot go negative, row reuse/identity/order preserved, disabled below 30, enabled at 30, ellipsis overrun, canonical renamed-card mapping `Shock Raiders` → `base.BlitzRobbers`, `VisualEvidence` capture).
   - Remove obsolete `Client/src/Draft/DraftDeckBuilder.tscn` and `Client/src/Draft/DraftDeckBuilder.gd` once `DeckBuilder` draft mode passes all regressions cleanly.

---

## 5. Design System Approval Gate (Awaiting Explicit User Sign-Off)

Before Phase 2 mutates any production file under `Client/src/`, please review and approve (or adjust) these **6 concrete design decisions**:

1. **Unified Dark Low Fantasy Palette & Control Hierarchy (`CLIENT_UI_ASSET_KIT.md` §2):**
   - **Proposal:** Standardize all screens on dark brushed charcoal/graphite (`#0B0D0F` void, `#121619` base, `#1B2024` standard panel, `#242B30` elevated, `#101417` inset fields), machined steel borders (`#3D464D` / `#636E77` / `#87939C`), **muted industrial amber-gold (`#C8A24B`)** for all primary CTAs / active tabs / active turn-phase highlights, and **crimson (`#B8443E`)** strictly for destructive/exit/danger actions (`Return to Main Menu`, `Concede`, alert modals). Typography: `Barlow Condensed SemiBold` (18–40 px headings/buttons/counters) + `Barlow Regular/Bold/Italic` (14–17 px rules/body/tooltips); spacing scale `4 / 8 / 12 / 16 / 24 px`.
   - **Options:** **(A — Recommended)** Adopt the approved `OMEN-CLIENT-UI-KIT-001` palette & hierarchy wholesale across all screens; **(B)** Keep cyan (`#5B9FC4`) for the GameBoard Phase Bar / turn arrow while using amber-gold (`#C8A24B`) for menus/buttons.

2. **Main Menu Layout & Visual Hierarchy (`02_main_menu.png`):**
   - **Proposal:** Remove the two asymmetrical floating legacy decals (`city_wide_transparent.png`, `radar_transparent.png`), house navigation in a clean `ui_panel_elevated.tres` card with a clear 2-tier hierarchy (`PrimaryButton` for Play modes: `Join Queue`, `Solitaire`, `Draft`, `Draft vs AI`; `SecondaryButton` for `Deck Builder`, `Learn to Play`; `GhostButton` for `AI vs AI`), and add a compact top-right **Options / Audio** button (`ui_icon_settings_64.png`).
   - **Options:** **(A — Recommended)** Single centered two-tier card + top-right Options button (clean on both 16:9 desktop and mobile touch); **(B)** Keep all 7 buttons in a flat uniform list without Options shortcut.

3. **Game Board `InformationPanel` & Debt Indicator (`06_game_board.png`):**
   - **Proposal:** Remove flat icon `modulate` tints so painterly `OMEN-CLIENT-UI-KIT-001` icons render at full fidelity; distinguish Player (`#C8A24B` amber-gold left rail) vs. Opponent (`#8F322D` muted crimson-slate left rail); adopt the exact Section 2.3 faction text colors; and dynamically display a compact **Debt** badge (`ui_icon_debt_64.png` + `#9C3546` pill) whenever a player has Debt > 0.
   - **Options:** **(A — Recommended)** Amber Player / Crimson-Slate Opponent rails + dynamic Debt badge when > 0; **(B)** Always reserve a static Debt column even when Debt == 0.

4. **Selection / Discard Popup Proportions & Close Affordance (`08_selection_popup.png`):**
   - **Proposal:** Replace the 98%-viewport tan-bordered rectangle with a centered `ui_panel_modal.tres` dialog (~82% width × ~78% height on desktop, safe-area clamped on mobile) with an explicit top-right `Close` (`×`) button when browsing the discard pile, and keep backdrop-click dismissal intact.
   - **Options:** **(A — Recommended)** Centered modal proportions + explicit `Close` button; **(B)** Keep full-bleed viewport dialog with only updated `ui_panel_modal.tres` skin.

5. **Post-Draft `DeckBuilder` Quantity Editing UX (`DeckBuilder.tscn` in Draft Mode):**
   - **Proposal:** Reuse `DeckBuilder.tscn` with search, faction/type filters, `CollectionCard` (`in_deck / pool` badge on each tile), and `DecklistCard` rows in the sidebar.
   - **Options:** **(A — Recommended)** Click collection card to add (+1 up to pool cap) + click `DecklistCard` row to remove (−1), matching Constructed `DeckBuilder` muscle memory, plus compact `−` / `+` steppers on each `DecklistCard` row in draft mode so players can also adjust directly in the list without hunting through pages; **(B)** Pure Constructed click-to-add / click-to-remove only (no inline `−`/`+` steppers).

6. **Card Variant Polish (`11_card_variants_sheet.png`):**
   - **Proposal:** (a) Add a subtle dark translucent pill backing behind `SquareCard` right-edge keyword numerals so `1`/`2` values remain legible over bright/detailed art; (b) add `OVERRUN_TRIM_ELLIPSIS` + subtle faction left-accent bar on `DecklistCard` rows for instant faction scanning; (c) keep `OMEN-ART-004` EssenceCost/inline icons as-is.
   - **Options:** **(A — Recommended)** Apply both `SquareCard` keyword-pill backing and `DecklistCard` faction accent + ellipsis (zero new PNG assets needed; zero `Client/assets/**` deploy trigger); **(B)** Also introduce split dual-faction border PNGs for hybrid cards in `Client/assets/card-components/Borders/` (triggers `pages.yml` deploy review and requires new border assets).

---

## 6. Approved Rulings & Phase 3 After-Overhaul Visual Verification (2026-12-11)

- **User Sign-Off (2026-12-10):** Option A approved for all 6 decisions above (`#C8A24B` amber-gold primary/active accent incl. Phase Bar, `#B8443E` crimson danger/exit actions, Main Menu 2-tier elevated card + Options/Audio modal, `InformationPanel` untinted icons + amber/crimson rails + dynamic Debt badge, centered modal `Popup` + explicit `Close` button, unified `DeckBuilder` draft mode with inline `−`/`+` steppers, `SquareCard` keyword numeral pills + `DecklistCard` faction accent/ellipsis, zero `Client/assets/**` edits).
- **After-Overhaul Inspection (`/tmp/omen-ui-after/`, 10/10 `1920×1080` captures inspected locally via `view_file`):**
  - `01_startup_loading.png`: Clean elevated brushed-steel panel, ornate divider, amber-gold progress bar, clear heading/subtitle contrast.
  - `02_main_menu.png`: Legacy floating decals removed; centered 2-tier Play (`PrimaryButton`) vs. Utility (`Button`/`GhostButton`) hierarchy with ornate divider and top-right `OPTIONS` gear button.
  - `03_deck_builder.png`: Kit sidebar panel, recessed `DeckName`/`Search` fields, deck-count badge, faction left-accented `DecklistCard` rows with ellipsis clipping, `Page 1 / 1` counter, and clear button hierarchy.
  - `04_draft.png`: Kit `ui_panel_card_slot` frames around candidate cards (no stretched hexagons) and structured faction-accented `YOUR PICKS` rows with canonical display names.
  - `05_draft_deck_builder.png`: Unified `DeckBuilder.tscn` in draft mode; initial inspection caught `DraftPoolBadge` stretching inside `AspectRatioContainer` — fixed by parenting under `CardImage` (`TextureRect`), verified crisp `2 / 2` bottom-right corner pills + `12 / 30–40 cards` counter + 44×44 `−`/`+` steppers + search/filters.
  - `06_game_board.png`: Amber-gold `MAIN 1` phase chip and turn triangle, untinted painterly HUD icons, amber Player / crimson-slate Opponent rails, dynamic `DEBT 2` badge, resting half-height hand preserved, and dark translucent pills behind `SquareCard` numbered keyword values.
  - `07_card_preview_modal.png`: Neutral obsidian `KEYWORD ABILITIES` tooltip (`ui_panel_tooltip.tres`) and steel `CLOSE` button with `×` icon.
  - `08_selection_popup.png`: Centered `ui_panel_modal.tres` (~82%×78%) with clean inset header and explicit top-right `CLOSE` button.
  - `09_options_pause.png`: `ui_panel_modal.tres`, inset `OPTIONS` title, sound icon + amber `HSlider`, amber `RESUME MATCH` (`PrimaryButton`) vs. crimson `RETURN TO MAIN MENU` (`DangerButton`).
  - `10_tutorial.png`: Elevated brushed-steel coach card, inset header, amber-gold left-accented `YOUR NEXT MOVE` box, and themed step `ProgressBar`.

