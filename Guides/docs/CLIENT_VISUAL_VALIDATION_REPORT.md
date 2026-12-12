# Client Visual Validation Report (`OMEN-VISUAL-QA-001`)

**Date:** 2026-12-12  
**Engine:** Godot 4.7.2 (`--rendering-driver opengl3` under `xvfb-run -a`, Mesa `llvmpipe`)  
**Capture Harness:** [`Client/tests/comprehensive_visual_audit.tscn`](../../Client/tests/comprehensive_visual_audit.tscn) + [`Client/tests/comprehensive_visual_audit.gd`](../../Client/tests/comprehensive_visual_audit.gd)  
**Perceptual Diff Gate:** [`Scripts/visual_compare.py`](../../Scripts/visual_compare.py) + `.agents/skills/omen-verify/scripts/run_quiet_tests.py visual`

## 1. Summary

Every major OMEN client screen, decision dialog, modal, card variant/foil treatment, theme, and responsive viewport (`1920×1080`, `1280×720`, compact mobile `960×540`) was rendered deterministically under `xvfb-run -a`, captured to 22 high-resolution PNG screenshots, and visually inspected end-to-end.

During inspection, **6 visual/layout defects** (3 P0, 2 P1, 1 P2) plus **1 asset-staging symlink bug** were discovered, fixed directly in `Client/src/` and `run_quiet_tests.py`, re-captured, and visually re-verified until all **22 / 22** checkpoints passed with zero visual regressions and zero GDScript errors.

## 2. Discovered Defects & Verified Remediations

| ID | Severity | Screen / File | Defect Observed (Before) | Root Cause & Fix (After) | Verdict |
| --- | --- | --- | --- | --- | --- |
| `VQA-01` | **P0** | `MainMenu` (`1920×1080`) · `Client/src/MainMenu/MainMenu.gd` | Top-right `1250 SHARDS` pill overlapped `ACCOUNT` button (`1250 SHARACCOUNT`) on initial 1920×1080 render. | `_apply_safe_area()` positioned `OptionsButton` and `MainMenuShardBadge` without explicitly anchoring/positioning `MainMenuAccountButton`. Added explicit `PRESET_TOP_RIGHT` anchoring and non-overlapping offsets (`ACCOUNT` `-572..-404`, `SHARDS` `-392..-174`, `OPTIONS` `-162..-24`). | **PASS (Verified)** |
| `VQA-02` | **P0** | `ForecastModal` (`1920×1080`) · `Client/src/GameBoard/ForecastModal.gd` | Cards inside `TOP OF DECK` and `BOTTOM OF DECK` rendered as blown-up white/grey gradient blobs filling the container. | `_build_card_slot()` computed `fit_scale = CARD_DISPLAY_SIZE.x / maxf(1.0, view.size.x)` before layout ran (`view.size.x == 0`), scaling cards by **148×**. Replaced with explicit `custom_minimum_size = CARD_DISPLAY_SIZE`, `size = CARD_DISPLAY_SIZE`, `scale = Vector2.ONE`. | **PASS (Verified)** |
| `VQA-03` | **P0** | `Void/Purged Popup` (`1920×1080`) · `Client/src/GameBoard/PopupCards.gd` | Cards in the Void viewer stacked vertically in a single column with 80% overlap, obscuring earlier cards. | `_discard_column_count()` capped columns by `ceili(count / MAX_DISCARD_ROWS_PER_COLUMN)` (yielding `1` column for ≤5 cards). Updated to `mini(count, columns_that_fit)` so cards display cleanly side-by-side before cascading vertically. | **PASS (Verified)** |
| `VQA-04` | **P1** | `PostGameSummary` (`1920×1080`) · `Client/src/GameBoard/PostGameSummary.gd` | Modal panel stretched vertically across the full `1080px` viewport height with ~500px of empty dark void below action buttons. | `AUTOWRAP_WORD_SMART` labels evaluated at `width = 0` before layout inflated `get_combined_minimum_size().y`. Set explicit `custom_minimum_size.x = 540` on header, reset anchors/grow directions cleanly via `set_anchors_and_offsets_preset(PRESET_TOP_LEFT)`, and bounded modal height compactly (`clampf(..., 320, 600)`). | **PASS (Verified)** |
| `VQA-05` | **P1** | `DeckBuilder` (`1920×1080`) · `Client/src/DeckBuilder/DeckBuilder.tscn` | Right-sidebar `DecklistScroll` was crushed to ~44px (only 1 card row visible) below `DeckAnalyticsPanel` and 6 tall stacked buttons. | Added `custom_minimum_size = Vector2(0, 170)` on `DecklistScroll` and tightened sidebar button heights (`36–38px`, `separation = 5`), exposing 3.5–5 decklist rows cleanly alongside the Essence Curve analytics panel. | **PASS (Verified)** |
| `VQA-06` | **P2** | `EmoteOverlay` (`1920×1080`) · `Client/src/GameBoard/EmoteOverlay.gd` | Local player emote medallion (`YOU · SALUTE`) touched the left edge of the open 6-slot `EMOTES` tray. | Increased horizontal gap from `12px` to `20px` when tray and local popup are open simultaneously. | **PASS (Verified)** |
| `VQA-07` | **P1** | Asset Staging · `.agents/skills/omen-verify/scripts/run_quiet_tests.py` | Relative `Path('.')` caused `stage_client_assets_zero_copy()` to create broken relative symlinks for `Client/assets/card-images/*`, rendering black card art in worktrees. | Resolved `root = root.resolve()` and `(root / "Card Art" / sub).resolve()` and repaired dangling symlinks automatically. | **PASS (Verified)** |

## 3. Complete 22-Screen Visual Capture Matrix

| # | Checkpoint PNG | Viewport | Scope Verified | Final Verdict |
| --- | --- | --- | --- | --- |
| 01 | `01_main_menu_1920x1080.png` | `1920×1080` | `MainMenu`, Rank badge, `1250 SHARDS`, `ACCOUNT`, `OPTIONS`, `COMPLETE ✓` Tutorial badge, Runs badge, Bo1/Bo3 toggle | **PASS** |
| 02 | `02_main_menu_1280x720.png` | `1280×720` | Responsive `MainMenu` fit, zero overflow, crisp 9-patch buttons | **PASS** |
| 03 | `03_main_menu_mobile_960x540.png` | `960×540` | Compact mobile `MainMenu` legibility & non-overlapping top bar | **PASS** |
| 04 | `04_deck_select_overlay.png` | `1920×1080` | `DeckSelectOverlay` starter/hybrid deck cards, filter bar, legality pills, Edit/Dup/Copy actions | **PASS** |
| 05 | `05_deck_builder_desktop.png` | `1920×1080` | `DeckBuilder` 4×2 collection with full art, dimmed top filters, Essence Curve analytics, 4+ visible decklist rows | **PASS** |
| 06 | `06_deck_builder_variant_picker.png` | `1920×1080` | `CardVariantPickerModal` with `Directorate Apex Rig` Bastion Sovereign Alt-Art + Etched Gold foil + Textless/Parallax toggles | **PASS** |
| 07 | `07_draft_screen.png` | `1920×1080` | `Draft` 3 candidate cards with full art, Pick Timer (`32s`), Essence Curve analytics, Your Picks list | **PASS** |
| 08 | `08_gameboard_desktop_1920x1080.png` | `1920×1080` | `GameBoard` with enlarged `CardPreview` (`ALT ART` pill, hybrid border, `Shrapnel 2` keyword callout), `DEBT` badges | **PASS** |
| 09 | `09_gameboard_1280x720.png` | `1280×720` | `GameBoard` with `x3` / `x2` play-area stacking, depleted split, left-side single-cell `MAIN 1` phase, shrink-to-fit message, Action Log open | **PASS** |
| 10 | `10_gameboard_mobile_960x540.png` | `960×540` | Compact mobile `GameBoard` with enlarged hand, `AUTO: ON` Auto-Pass toggle, `DEBT` badges, stacking | **PASS** |
| 11 | `11_modal_forecast.png` | `1920×1080` | `ForecastModal` Top/Bottom deck zones with full-art cards, `#1`/`#2` order badges, reorder buttons, Confirm Order | **PASS** |
| 12 | `12_modal_void_purged.png` | `1920×1080` | `Void/Purged Popup` side-by-side full-art cards, Void/Purged tabs, sort dropdown, count badge | **PASS** |
| 13 | `13_modal_emote_overlay.png` | `1920×1080` | `EmoteOverlay` 6-slot tray + active local (`YOU · SALUTE`) & opponent (`OPPONENT · THINKING`) medallions with clean spacing | **PASS** |
| 14 | `14_modal_post_game_summary.png` | `1920×1080` | `PostGameSummary` vertically centered compact modal with stats tiles, rank promotion delta, Tournament Run progress, Rematch/Next/Menu | **PASS** |
| 15 | `15_modal_sideboard_overlay.png` | `1920×1080` | `SideboardOverlay` Bo3 Game 2 header, timer, Essence Curve analytics strip, Cost/Color/Name sort bar, Main & Sideboard lists | **PASS** |
| 16 | `16_store_featured.png` | `1920×1080` | `Store` Featured tab with full alt-art/foil thumbnails, live Etched Gold preview, Gilded Ledger theme swatch, Ash Ember card back | **PASS** |
| 17 | `17_tournament_runs.png` | `1920×1080` | `TournamentRuns` Constructed 5W–1L active run, I–VII victory progress, elimination strikes, locked decklist | **PASS** |
| 18 | `18_modal_private_lobby.png` | `1920×1080` | `PrivateLobbyPanel` Waiting Room with copyable `K7M - 4PX` code, Bo3 & Spectator flags, status banner | **PASS** |
| 19 | `19_modal_account_panel.png` | `1920×1080` | `AccountPanel` guest status, display name, upgrade/sign-in inputs, revoke/logout controls | **PASS** |
| 20 | `20_modal_options.png` | `1920×1080` | `Options` modal Audio & UX / Appearance tabs, sliders, Reduced Motion selector, toggle switches | **PASS** |
| 21 | `21_theme_parallax_steel.png` | `1280×720` | `ThemeManager` spot check: `parallax_steel` theme on `MainMenu` | **PASS** |
| 22 | `22_theme_high_contrast.png` | `1280×720` | `ThemeManager` spot check: `high_contrast` WCAG AAA theme on `MainMenu` | **PASS** |

## 4. Automated Perceptual-Diff Gate & Maintenance

- **Run visual validation gate locally:**
  ```sh
  python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py visual
  ```
- **Compare against or update a golden baseline directory:**
  ```sh
  python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py visual --golden-dir /tmp/omen-visual-golden --update-golden
  python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py visual --golden-dir /tmp/omen-visual-golden --diff-dir /tmp/omen-visual-diffs
  ```
- **Retired legacy harness:** Orphaned `Client/tests/todo_screenshots.gd` and `Client/tests/todo_screenshots.tscn` have been removed and superseded by `Client/tests/comprehensive_visual_audit.tscn`.
