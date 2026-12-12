# Goal: OMEN-CLIENT-POLISH-002 — Live Playtest Visual Polish, High-Contrast Iconography, Outer Borders & Pop-Out Parallax

- **Goal ID:** `OMEN-CLIENT-POLISH-002`
- **Status:** `Approved / Queued (Wave 12B — Parallel with BALANCE-003 & ALT-ART-STYLES-001)` (refined 2026-12-12 into a 100% Client-side visual slice; Server keepalive + `Void`→`Discard` + `Cantrip/Ritual` moved to `OMEN-NET-TERMINOLOGY-001`)
- **Priority:** `P1`
- **Branch:** `work/omen-client-polish-002`
- **Dependencies:** `OMEN-ART-005` (done), `OMEN-VISUAL-QA-001` (done), `OMEN-MODES-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` (parent `generate_image` for ornate neutral Essence frame, high-visibility Attack icon, and distinct high-contrast Keyword icons)
- **Declared Write Prefixes:**
  - `Client/assets/card-components/`
  - `Client/assets/shaders/`
  - `Client/src/Cards/`
  - `Client/src/GameBoard/`
  - `Client/src/GlobalScripts/`
  - `Client/src/Themes/`
  - `Client/tests/`
  - `Scripts/client_asset_audit.py`
  - `goals/OMEN-CLIENT-POLISH-002.md`
- **Conflicts With (Serialize):** Any goal editing `Client/src/{Cards,GameBoard,Themes}/` or `Client/assets/{card-components,shaders}/`. *(100% write-disjoint from `OMEN-BALANCE-003` and `OMEN-ALT-ART-STYLES-001`!)*

## Scope & Standing Invariants

Resolve all 15 pure-Client live-playtest visual, iconography, border, shader, and HUD polish items in one cohesive P1 vertical slice:

1. **Display Card Back for Battlefield Deck Pile (`Client/src/GameBoard/`):**
   - Render the player's/opponent's active **OMEN card back** visually on the battlefield Deck pile (with remaining card count cleanly overlaid).
2. **Enlarge Knowledge Cost Icons on Cards (`Client/src/Cards/`):**
   - Increase the size and clarity of Knowledge cost pip icons across `Card`, `CollectionCard`, `SquareCard`, and `CardPreview` so faction Knowledge costs are immediately readable without squinting.
3. **Redesign High-Contrast, Distinct Keyword Icons (`Client/assets/card-components/Icons/Keywords/`):**
   - Replace low-contrast / lookalike keyword icons with newly generated/designed **high-contrast, silhouette-distinct `128×128` RGBA PNGs** (unique bold shapes + clear accent contrast so every keyword — `Haste`, `Evasive`, `Vigilance`, `Trample`, `Shield`, `Drain`, `Deathtouch`/`Deadly`, `Defender`, `Reach`, `Decay`, `Unblockable`, `Shrapnel`, etc. — is unmistakably distinguishable even at small card scale).
4. **New High-Visibility Attack Icon (`Client/assets/card-components/Icons/`):**
   - Create and wire a bold, high-contrast **Attack icon** (`128×128` RGBA PNG) replacing the barely visible existing icon so unit Attack power reads effortlessly across hand, collection, and battlefield.
5. **Ornate Neutral Essence Cost Frame (`Client/assets/card-components/`):**
   - Regenerate the Essence cost medallion/frame as an **ornate, faction-neutral Dark Low Fantasy metallic/obsidian frame** (no longer plain or faction-colored) and wire it cleanly across `Card`, `CollectionCard`, `SquareCard`, `DecklistCard`, and `CardPreview`.
6. **Hand Card Studied Icon in Left Corner (`Client/src/Cards/`):**
   - Move the Studied icon on cards in hand (`Card.tscn` / `CardScript.gd`) to the **left corner** so it stays clearly visible when hand cards fan/overlap without colliding with the Essence cost.
7. **Suppress Redundant In-Text Keywords (`Client/src/Cards/`):**
   - In `CardScript.gd` / `CardPreview.gd`, omit printing any keyword in the keyword bar/list when that keyword already appears in the card's rules text (e.g., `Command`, `Transform`, `Retaliate`, etc. via word-boundary matching), keeping standalone keywords intact.
8. **Remove `'Auto:On'` Button & Enforce Always-On Autopass (`Client/src/GameBoard/` & `Client/src/GlobalScripts/`):**
   - Remove the `'Auto:On'` (`AutoPassButton`) toggle button from the game screen and remove/disable any Options toggle that lets players turn off smart autopass, keeping autopass always enabled across desktop and mobile.
9. **Restore Slight Rotation for Depleted Cards Without Neighbor Overlap (`Client/src/Cards/` & `Client/src/GameBoard/`):**
   - Signify depleted cards in play with a clear **slight center-pivoted rotation** (`~12°–15°`) while allocating rotated bounding-box slot width / padding so adjacent cards never overlap even when depleted side-by-side.
10. **High-Visibility Playable Card Border Glow (`Client/src/Cards/` & `Client/src/Themes/`):**
    - Replace the overly subtle playable-card border highlight with a bold, bright, high-contrast **luminous outline / outer glow** (e.g., vibrant electric cyan-white or bright radiant gold with wider border thickness & subtle pulse respecting Reduced Motion) so playable/activatable cards in hand and play pop unmistakably at a glance across all 5 factions and all 7 themes.
11. **Remove `'Knowledge'` Text from Player Info Displays (`Client/src/GameBoard/`):**
    - Remove the redundant `'Knowledge'` text label from player/opponent information panels (`InformationPanel.gd` / `EnergyDisplay` / `GameBoard.tscn`), letting the faction Knowledge pip icons and counts speak cleanly for themselves without cluttering the HUD.
12. **Rework 3D Parallax Effect to Make Foreground Objects Pop Outward (`Client/assets/shaders/card_parallax.gdshader` & `Client/src/Cards/ParallaxController.gd`):**
    - Eliminate the recessed, distorted look of the current 3D parallax shader. Rework `card_parallax.gdshader` and `ParallaxController.gd` so the card's focal/foreground subject **pops forward toward the viewer** (positive outward foreground layer parallax + crisp depth separation shadow behind the foreground subject + subtle specular rim light + clean overscan/UV clamping with zero edge warping or perspective distortion), keeping WebGL2 compatibility and Reduced-Motion fallback intact, verified visually via `xvfb-run -a` screenshots at neutral and tilted angles.
13. **Stretch Faction Card Border Assets to Act as True Outer Borders (`Client/src/Cards/` & `Client/assets/card-components/Borders/`):**
    - Fix faction/hybrid card border rendering across `Card`, `CollectionCard`, `SquareCard`, and `CardPreview` so the border PNGs (`TextureRect` / `NinePatchRect` anchors, `stretch_mode`, and transparent outer margin cropping if needed) stretch flush to the **outer perimeter of the card frame** instead of sitting inset inside the card artwork. Verify across portrait (`Card`, `CollectionCard`, `CardPreview`) and square (`SquareCard`) layouts via `xvfb-run -a` screenshots.
14. **Regenerate Card Text Box Background for Dark Low Fantasy Aesthetic Fit (`Client/assets/card-components/` & `Client/src/Cards/`):**
    - Regenerate the card rules-text box background texture (`generate_image`, preserving canvas dimensions & high text readability contrast) into a cohesive Dark Low Fantasy obsidian/parchment-etched panel with fine weathered metallic trim that harmonizes with the ornate neutral Essence frame and stretched faction borders across `Card`, `CollectionCard`, and `CardPreview`.
15. **Normalize Inline Text Faction Icon Sizes (`Client/assets/card-components/Icons/` & `Client/src/Cards/`):**
    - Inspect all faction/knowledge PNGs used inline in card rules text (`{G}`, `{B}`, `{R}`, `{Y}`, `{P}`, plus `{A}`, `{H}`, `{E}`, etc.) and BBCode `[img=...]` sizing in `CardScript.gd`/`CardPreview.gd`/`TextFormatter` so every faction icon has **identical pixel dimensions, uniform opaque glyph fill/padding, and consistent rendered inline height** across all 5 factions.

## Acceptance Criteria

- [ ] Enlarged Knowledge icons, uniform-sized inline text faction icons, newly generated high-contrast distinct Keyword icons, high-visibility Attack icon, ornate neutral Essence cost frame, regenerated Dark Low Fantasy card text background, flush-stretched outer faction card borders, and reworked pop-out 3D Parallax shader pass `Scripts/client_asset_audit.py` and look crisp and undistorted in `xvfb-run -a` screenshots.
- [ ] Active OMEN card back on battlefield Deck pile, left-corner Studied icon, redundant in-text keyword suppression, removed `'Auto:On'` button (always-on autopass), slight non-overlapping depleted card rotation, high-visibility playable card border glow, and removed `'Knowledge'` text on player info displays all pass headless regressions and `xvfb-run -a` inspection.
- [ ] Full local verification passes (Client `11/11` headless suites, `run_quiet_tests.py visual`, `client_asset_audit.py`, and Python suites).
