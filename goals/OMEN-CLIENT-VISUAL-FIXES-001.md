# Goal: OMEN-CLIENT-VISUAL-FIXES-001 — Comprehensive Client Gameplay Visual & Presentation Fixes

- **Goal ID:** `OMEN-CLIENT-VISUAL-FIXES-001`
- **Status:** `COMPLETED` (all 20 items implemented and locally verified)
- **Priority:** `P1`
- **Branch:** `work/omen-client-visual-fixes-001`
- **Dependencies:** `OMEN-COHERENCE-001`
- **Recommended Quota Track:** `Orchestrator (Pro)`
- **Declared Write Prefixes:**
  - `Client/src/Cards/`
  - `Client/src/DeckBuilder/`
  - `Client/src/Draft/`
  - `Client/src/GameBoard/`
  - `Client/src/GlobalScripts/`
  - `Client/src/Startup/`
  - `Client/src/Themes/`
  - `Client/src/GameSocket.gd`
  - `Client/project.godot`
  - `Client/export_presets.cfg`
  - `Client/tests/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/test/java/com/visitor/`
  - `Guides/omen_cards.json`
  - `Scripts/artwork_audit.py`
  - `goals/OMEN-CLIENT-VISUAL-FIXES-001.md`
- **Conflicts With (Serialize):** Any goal editing `Client/src/`, `Client/project.godot`, `Server/src/main/java/com/visitor/{card,game}/`, or `Guides/omen_cards.json`.

## Scope & Standing Invariants

Resolve all 21 live-playtest Client visual, layout, DeckBuilder/Draft, Web text rendering, card border, animation, and art-caching defects in one cohesive vertical slice, verified via headless Godot tests, Server JUnit tests (where snapshot/state fidelity is needed), and `xvfb-run -a` screenshots inspected locally via `view_file`:

1. **Persistent Studied Icon Across Turn Changes:** Keep the studied icon visible on cards that have already been studied across turn boundaries so it clearly indicates the card cannot be studied again (verify both Server snapshot projection of studied state and Client `CardScript.gd`/`Card.gd` badge rendering).
2. **Player Hand Reordering:** Add smooth client-side hand reordering capability for the local player (drag-to-reorder within the hand container while preserving drag-to-play / drag-to-study / click-to-target behavior and preserving custom hand order across non-destructive board refreshes).
3. **Fix Hover Display Bleed-Through of Underlying Essence Cost:** Fix z-order / layering / clipping on card hover zoom & `CardPreview` so the Essence cost badge of the card underneath is never visible through or on top of the hovered card display.
4. **Fix Initial `SquareCard` Layout Glitch on Entering Play:** Fix `SquareCard` layout/sizing/anchor initialization when a card first enters play so it renders with exact final geometry immediately on the first frame without requiring a subsequent refresh.
5. **Prevent Depleted Card Rotation Overlap:** Adjust play-zone spacing / slot width / pivot padding when a card is depleted (rotated) so rotated depleted cards never overlap neighboring cards in play.
6. **Fix Token Card Art Display:** Fix token artwork resolution (`Card Art/token/` + `CardScript.gd` / `CardArtDownloader.gd` / bundled `res://assets/card-images/token/`) so all generated tokens (`Bat`, `Insect`, `Zombie`, etc.) display their actual card art instead of missing/placeholder art.
7. **Content-Hashed Card Art Cache Invalidation & Re-Download:** Add a deterministic cache-versioning mechanism (e.g., `pixel_sha256` / art hash or manifest version in `omen_cards.json` / local `user://card-art/` metadata) so `CardArtDownloader.gd` automatically detects and re-downloads updated card art even when an older PNG with the same filename is already cached locally.
8. **Magic Arena-Style Forecast Modal:** Replace the basic text-list Forecast `ConfirmationDialog` in `GameSocket.gd` with a dedicated, Dark Low Fantasy visual **Forecast Modal** similar to Magic Arena's Scry window — displaying actual full card previews (with hover zoom) and intuitive drag-and-drop / click zones for **Top of Deck (ordered)** and **Bottom of Deck (ordered)**, plus a clear `Confirm` button and zero cancel-softlock risk.
9. **Compact Single-Cell Animated Phase Display on Left of Playfield:** Replace the multi-cell phase bar with a compact **single-cell phase indicator** showing only the current phase, positioned cleanly on the **left side of the playfield**, with a crisp phase-transition animation (respecting Reduced Motion).
10. **Shrink-to-Fit Left Message Label:** Fix the message/prompt label on the left side of the board so its panel shrinks vertically to fit the actual message content instead of stretching all the way to the bottom of the screen.
11. **Restrict Damage Movement Animation to Combat & Killer Damage Only:** Ensure card lunge/collision damage movement animations (`BoardDamagePresentation.gd` / `GameBoard.gd`) trigger **only** for combat damage and `Killer` damage — never when a card's non-combat / non-Killer ability or Action deals damage.
12. **Increase Debt Visibility on Player Information Panel:** Make the `Debt` counter on the player/opponent information panel markedly more prominent and unmistakable (clear icon/badge, larger high-contrast typography, accent highlight when `Debt > 0`).
13. **Per-Hit Minus Health Damage Popups:** Fix floating minus-health damage indicators when a player takes multiple hits so each hit displays its **individual damage amount** rather than repeating the cumulative total damage on every hit.
14. **Remove `+` and `-` Buttons from DeckBuilder Deck Cards:** Remove the `+` and `-` buttons from cards in the deck list in `DeckBuilder` (`DecklistCard` / deck panel) so deck entries stay clean and uncluttered (preserving click/right-click removal and adding copies from the collection grid cleanly).
15. **Move DeckBuilder Filter Buttons to Single Top Row & Dim Pressed State:** Move the filter buttons in `DeckBuilder` (`FilterButtons.gd` / `DeckBuilder.tscn`) from the right side to a **single horizontal row at the top of the collection area**, and visually **dim** pressed/toggled filter buttons (lower opacity/darker modulation) instead of drawing a border around them.
16. **Draft Collection Shows Only Cards Not Yet in Deck:** In Draft deckbuilding (`Draft.gd` / Draft collection view), display only the remaining drafted pool cards that are **not** currently in the active deck (subtracting already-added copies so adding a copy removes it from the remaining pool view and removing a copy returns it cleanly).
17. **Fix Web Client Text Rendering Quality:** Audit and fix blurry/jagged/poorly-hinted text rendering in Godot's WebGL2 / Web export (`Client/project.godot`, `Client/export_presets.cfg`, `Client/src/Themes/MainTheme.tres`, font `.import` settings: enable proper MSDF / `font_oversampling` / `subpixel_positioning` / `hidpi` / `canvas_items` stretch & crisp font hinting compatible with Godot 4.7.2 WebGL2 Compatibility renderer) so UI labels, card names, and rules text render crisply in browser/itch.io builds.
18. **Enable Existing Faction Card Borders (`Client/assets/card-components/Borders/`):** Activate and properly layer the existing faction card border PNGs (`Aegis.png`, `Ash.png`, `Covenant.png`, `Factionless.png`, `Parallax.png`, `Strain.png` in `CardScript.gd` `set_card_frame()` / `SHOW_CARD_IMAGE_BORDERS`) on cards based on their faction across hand, collection, draft, and preview views, ensuring clean alignment with artwork, nameplates, Essence cost badges, stats, and legal-action highlights (`OMEN-ART-005` will later add the 10 dual-color hybrid border PNGs on top of this active frame layer).
19. **Smart Subject-Aware `SquareCard` Art Cropping:** Compute and apply per-card focal-point / subject-saliency crop windows (generated deterministically from each card's PNG via image saliency/contrast/upper-subject weighting and stored cleanly in `omen_cards.json` or a bundled art focal manifest, with graceful fallback) so `SquareCard` displays the most important portion (face/silhouette/focal subject) of every card's artwork rather than a fixed static crop.
20. **Larger Collection Cards (Fewer Cards Per Page):** Reduce the number of cards displayed per page in the Collection / DeckBuilder grid (e.g., fewer columns/rows per page such as `4×2` = 8 cards instead of dense cramped rows) and enlarge each `CollectionCard` so card art, Essence costs, names, and rules text are effortlessly readable without hovering.

## Acceptance Criteria

- [x] Studied icon persists across turn changes; hand reordering works smoothly without breaking play/study/targeting; hover preview never shows underlying card Essence costs; `SquareCard` renders accurately on first frame in play with subject-aware focal art cropping; depleted rotated cards never overlap adjacent cards.
- [x] Tokens render their actual card art; `CardArtDownloader.gd` detects stale cached art by content hash/manifest and re-downloads updated art cleanly.
- [x] Arena-style visual Forecast modal (with real card views + Top/Bottom ordering), single-cell animated left-side Phase display, shrink-to-fit left Message label, prominent `Debt` indicator, Combat/Killer-only damage movement animation, and per-hit individual player damage popups all work cleanly and respect Reduced Motion.
- [x] DeckBuilder deck cards have no `+`/`-` buttons; filter buttons sit in a single row at the top of the collection area and dim when pressed; Collection shows fewer, larger cards per page; Draft collection shows only remaining cards not in the deck; Web client font/HiDPI/MSDF rendering settings are fixed; existing faction card `Borders/` render cleanly on cards by faction.
- [x] All 20 fixes are covered by automated Godot headless tests (plus Server JUnit tests where applicable) and verified via `xvfb-run -a` screenshots inspected locally via `view_file`; full local verification passes (`mvn -B -o test`, Client headless suites, `Scripts/client_asset_audit.py`, `Scripts/artwork_audit.py --strict`, Python tests).

## Local Verification
- `python3 .agents/scripts/goal_ctl.py verify OMEN-CLIENT-VISUAL-FIXES-001 --cwd /tmp/omen-wt/omen-client-visual-fixes-001`:
  - `python(test_*.py)`: 97/97 PASS (0 failures, 0 errors)
  - `server` (`mvn -B -o test`, incl. `StudiedPersistenceRegressionTest`): 1612/1612 PASS (0 failures, 0 errors)
  - `client` (all 11 Godot headless suites incl. `suite_visual_fixes.gd`): 11/11 PASS (1,133 checks, 0 failures)
- `python3 Scripts/run_backend_integration.py --root . --report /tmp/int_rerun.json --port 0 --scenario full`: 146/146 PASS (0 failures)
- `python3 Scripts/artwork_audit.py --strict` & `python3 Scripts/client_asset_audit.py`: PASS
- `xvfb-run -a -s "-screen 0 1920x1080x24" godot --rendering-driver opengl3 --path Client res://tests/visual_fixes_visual_check.tscn`: captured and visually verified `board_visual_fixes.png`, `forecast_modal.png`, and `deckbuilder_visual_fixes.png`.
