# Goal: OMEN-CLIENT-POLISH-002 — Live Playtest Polish, High-Contrast Iconography, Discard/Action Parity & Idle Keepalive

- **Goal ID:** `OMEN-CLIENT-POLISH-002`
- **Status:** `Approved / Queued (Wave 12B — Next after MODES-001)` (requested & approved by user 2026-12-12, incl. explicit terminology ruling: rename `Void` → `Discard`)
- **Priority:** `P1`
- **Branch:** `work/omen-client-polish-002`
- **Dependencies:** `OMEN-ART-005` (done), `OMEN-VISUAL-QA-001` (done), `OMEN-MODES-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` (parent `generate_image` for ornate neutral Essence frame, high-visibility Attack icon, and distinct high-contrast Keyword icons)
- **Declared Write Prefixes:**
  - `Guides/OMEN_Rules_Reference.md`
  - `Guides/OMEN_Card_Text_Conventions.md`
  - `Guides/omen_cards.json`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/sets/`
  - `Server/src/test/java/com/visitor/`
  - `Client/assets/card-components/`
  - `Client/assets/shaders/`
  - `Client/src/Cards/`
  - `Client/src/GameBoard/`
  - `Client/src/GlobalScripts/`
  - `Client/src/Tutorial/`
  - `Client/src/GameSocket.gd`
  - `Client/tests/`
  - `Scripts/client_asset_audit.py`
  - `goals/OMEN-CLIENT-POLISH-002.md`
- **Conflicts With (Serialize):** Any goal editing `Client/src/{Cards,GameBoard}/`, `Client/assets/{card-components,shaders}/`, `Server/src/main/java/com/visitor/{server,card,game}/`, or `Guides/omen_cards.json`.

## Scope & Standing Invariants

Resolve all 15 live-playtest visual, iconography, shader, terminology, and connection-stability items in one cohesive P1 vertical slice:

1. **Prevent WebSocket Disconnection Due to Idleness (`Server/` + `Client/`):**
   - Implement periodic WebSocket heartbeat/ping-pong keepalive across `GeneralEndpoint`, `GameEndpoint`, `DraftEndpoint`, `SpectatorEndpoint`, `SocketTransport.gd`, `GameSocket.gd`, and `RankedProfileSocket.gd`, plus generous Jetty idle-timeout configuration (`setMaxIdleTimeout`), ensuring idle clients in menus, DeckBuilder, Draft, or long turns never disconnect from Jetty or reverse-proxy idle timeouts.
2. **Rename `Void` → `Discard` & Display Card Back for Deck (User Ruling 2026-12-12):**
   - Rename user-facing `"Void"` zone labels, pile headers, tabs, action log strings, tooltips, and card/rules text (`Guides/OMEN_Rules_Reference.md`, `Guides/OMEN_Card_Text_Conventions.md`, `Guides/omen_cards.json`, `Server/` card text, `Client/src/` `DiscardPile.gd`, `Popup.gd`, `BoardActionLog.gd`, `GameBoard.gd`, `Tutorial`) to **`"Discard"`** (preserving wire/proto compatibility cleanly).
   - Render the player's/opponent's active **OMEN card back** visually on the battlefield Deck pile (with remaining card count cleanly overlaid).
3. **Eliminate Legacy `'Cantrip Spell'` & `'Ritual Spell'` Discrepancies:**
   - Audit and fix every remaining `'Cantrip Spell'` / `'Ritual Spell'` string across `Server/` (`Card.java`, card classes, subtypes/type display), `Guides/omen_cards.json`, and `Client/src/` (`CardScript.gd`, `CardPreview.gd`, type badges/nameplates) so all cards display canonical **`Fast Action`** / **`Action`** terminology, guarded by an automated regression test.
4. **Enlarge Knowledge Cost Icons on Cards (`Client/src/Cards/`):**
   - Increase the size and clarity of Knowledge cost pip icons across `Card`, `CollectionCard`, `SquareCard`, and `CardPreview` so faction Knowledge costs are immediately readable without squinting.
5. **Redesign High-Contrast, Distinct Keyword Icons (`Client/assets/card-components/Icons/Keywords/`):**
   - Replace low-contrast / lookalike keyword icons with newly generated/designed **high-contrast, silhouette-distinct `128×128` RGBA PNGs** (unique bold shapes + clear accent contrast so every keyword — `Haste`, `Evasive`, `Vigilance`, `Trample`, `Shield`, `Drain`, `Deathtouch`/`Deadly`, `Defender`, `Reach`, `Decay`, `Unblockable`, `Shrapnel`, etc. — is unmistakably distinguishable even at small card scale).
6. **New High-Visibility Attack Icon (`Client/assets/card-components/Icons/`):**
   - Create and wire a bold, high-contrast **Attack icon** (`128×128` RGBA PNG) replacing the barely visible existing icon so unit Attack power reads effortlessly across hand, collection, and battlefield.
7. **Ornate Neutral Essence Cost Frame (`Client/assets/card-components/`):**
   - Regenerate the Essence cost medallion/frame as an **ornate, faction-neutral Dark Low Fantasy metallic/obsidian frame** (no longer plain or faction-colored) and wire it cleanly across `Card`, `CollectionCard`, `SquareCard`, `DecklistCard`, and `CardPreview`.
8. **Hand Card Studied Icon in Left Corner (`Client/src/Cards/`):**
   - Move the Studied icon on cards in hand (`Card.tscn` / `CardScript.gd`) to the **left corner** so it stays clearly visible when hand cards fan/overlap without colliding with the Essence cost.
9. **Suppress Redundant In-Text Keywords (`Client/src/Cards/`):**
   - In `CardScript.gd` / `CardPreview.gd`, omit printing any keyword in the keyword bar/list when that keyword already appears in the card's rules text (e.g., `Command`, `Transform`, `Retaliate`, etc. via word-boundary matching), keeping standalone keywords intact.
10. **Remove `'Auto:On'` Button & Enforce Always-On Autopass (`Client/src/GameBoard/` & `Client/src/GlobalScripts/`):**
    - Remove the `'Auto:On'` (`AutoPassButton`) toggle button from the game screen and remove/disable any Options toggle that lets players turn off smart autopass, keeping autopass always enabled across desktop and mobile.
11. **Restore Slight Rotation for Depleted Cards Without Neighbor Overlap (`Client/src/Cards/` & `Client/src/GameBoard/`):**
    - Signify depleted cards in play with a clear **slight center-pivoted rotation** (`~12°–15°`) while allocating rotated bounding-box slot width / padding so adjacent cards never overlap even when depleted side-by-side.
12. **High-Visibility Playable Card Border Glow (`Client/src/Cards/` & `Client/src/Themes/`):**
    - Replace the overly subtle playable-card border highlight with a bold, bright, high-contrast **luminous outline / outer glow** (e.g., vibrant electric cyan-white or bright radiant gold with wider border thickness & subtle pulse respecting Reduced Motion) so playable/activatable cards in hand and play pop unmistakably at a glance across all 5 factions and all 7 themes.
13. **Remove `'Knowledge'` Text from Player Info Displays (`Client/src/GameBoard/`):**
    - Remove the redundant `'Knowledge'` text label from player/opponent information panels (`InformationPanel.gd` / `EnergyDisplay` / `GameBoard.tscn`), letting the faction Knowledge pip icons and counts speak cleanly for themselves without cluttering the HUD.
14. **Rework 3D Parallax Effect to Make Foreground Objects Pop Outward (`Client/assets/shaders/card_parallax.gdshader` & `Client/src/Cards/ParallaxController.gd`):**
    - Eliminate the recessed, distorted look of the current 3D parallax shader. Rework `card_parallax.gdshader` and `ParallaxController.gd` so the card's focal/foreground subject **pops forward toward the viewer** (positive outward foreground layer parallax + crisp depth separation shadow behind the foreground subject + subtle specular rim light + clean overscan/UV clamping with zero edge warping or perspective distortion), keeping WebGL2 compatibility and Reduced-Motion fallback intact, verified visually via `xvfb-run -a` screenshots at neutral and tilted angles.
15. **Stretch Faction Card Border Assets to Act as True Outer Borders (`Client/src/Cards/` & `Client/assets/card-components/Borders/`):**
    - Fix faction/hybrid card border rendering across `Card`, `CollectionCard`, `SquareCard`, and `CardPreview` so the border PNGs (`TextureRect` / `NinePatchRect` anchors, `stretch_mode`, and transparent outer margin cropping if needed) stretch flush to the **outer perimeter of the card frame** instead of sitting inset inside the card artwork. Verify across portrait (`Card`, `CollectionCard`, `CardPreview`) and square (`SquareCard`) layouts via `xvfb-run -a` screenshots.

## Acceptance Criteria

- [ ] Idle WebSocket keepalive prevents spurious idle disconnects across all endpoints (covered by JUnit + headless socket tests).
- [ ] User-facing `"Void"` is renamed to `"Discard"` across UI, rules/card text, and logs; battlefield Deck pile displays the active OMEN card back; zero `'Cantrip Spell'` or `'Ritual Spell'` strings remain anywhere in Server, JSON, or Client (guarded by tests).
- [ ] Enlarged Knowledge icons, newly generated high-contrast distinct Keyword icons, high-visibility Attack icon, ornate neutral Essence cost frame, flush-stretched outer faction card borders, and reworked pop-out 3D Parallax shader pass `Scripts/client_asset_audit.py` and look crisp and undistorted in `xvfb-run -a` screenshots.
- [ ] Left-corner Studied icon, redundant in-text keyword suppression, removed `'Auto:On'` button (always-on autopass), slight non-overlapping depleted card rotation, high-visibility playable card border glow, and removed `'Knowledge'` text on player info displays all pass headless regressions and `xvfb-run -a` inspection.
- [ ] Full local verification passes (`Server` Maven, Client `11/11` headless suites, `integration:full` `--port 0`, `client_asset_audit.py`, `artwork_audit.py --strict`, and Python suites).
