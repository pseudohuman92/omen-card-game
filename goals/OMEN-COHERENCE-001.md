# Goal: OMEN-COHERENCE-001 — Cross-Feature Parity, Bugfixes & Theme/Touch/Audio Sync

- **Goal ID:** `OMEN-COHERENCE-001`
- **Status:** `Verified (Ready for Merge)` (verified locally 2026-12-12)
- **Priority:** `P1`
- **Branch:** `work/omen-coherence-001`
- **Dependencies:** `OMEN-EMOTES-001` (done), `OMEN-CARD-VARIANTS-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/store/`
  - `Server/src/main/java/com/visitor/persistence/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/DeckBuilder/`
  - `Client/src/Runs/`
  - `Client/src/GameBoard/`
  - `Client/src/MainMenu/`
  - `Client/src/Draft/`
  - `Client/src/GlobalScripts/`
  - `Client/src/Cards/`
  - `Client/src/Store/`
  - `Client/src/Tutorial/`
  - `Client/assets/card-components/Icons/`
  - `Client/tests/`
  - `goals/OMEN-COHERENCE-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/java/com/visitor/{game,server,store,persistence}/` or `Client/src/`.

## Scope & Standing Invariants

Close every verified cross-feature coherence defect discovered across Waves 7–9 plus live playtest feedback (2026-12-11):
1. **DeckBuilder Filters & Pagination:** Replace retired `Spell`/`Ritual`/`Cantrip` filters in `FilterButtons.gd` & `DeckBuilder.tscn` with `Action`, `Fast`, `Unit`, `Asset`, `Tome` and reset `coll.page = 0` on filter toggle.
2. **Runs × Bo3 & Draft Sideboard Parity:** Expose Bo3 toggle in `TournamentRuns.gd`, switch from legacy `CS.read_deck_file()` to `DeckSideboardFile.read_deck_file()` (so `# Sideboard` decks work in Constructed Runs), and fix `GameServer.java:2890,2894` to pass `draftPool - activeDeck` as Draft Run Bo3 sideboard instead of `Collections.emptyList()`.
3. **Missing `Shrapnel` Keyword Parity:** Add `Shrapnel` keyword icon under `Client/assets/card-components/Icons/`, wire `CardScript.gd` (`KEYWORD_ICON_ORDER`) and `CardPreview.gd` (`DESCRIPTIONS`) so `Scripts/client_asset_audit.py` reports `missing_keyword_icons: []`.
4. **Live Theme, Reduced-Motion, Touch & 720p Parity:** Register `SideboardOverlay`, `EmoteOverlay`, `RankBadgePanel`, `PopupLayer`, `ImportDeckLayer`, `CardPreview`, `DeckBuilder`, `Draft`, and `TournamentRuns` pills with `ThemeManager.apply_to_node`; wire `MotionTokens.animate_modal_open` on `SideboardOverlay` & `Tutorial`; clamp `SideboardOverlay` (`1180x760`) to viewport + `TouchInput.get_safe_insets()` + `TouchInput.attach_touch_scroll()`; fix `MainMenu/MenuLayout.gd` 720p vertical overflow; expose bundled `res://decks/*.deck` starters on desktop when `user://` has 0 decks.
5. **Audio Wiring & Missing Cues:** Wire `Client/assets/music/omen_dead_signal.ogg` to `BUS_MUSIC` looping playback synced to Options volume/mute; fix broken `SFX.play(&"ui_hover")` (`GameBoard.gd:930`); add SFX cues for Rank promotion/demotion, Run trophy/elimination, Bo3 transitions, and `Shrapnel` damage.
6. **Engine Determinism & ActionLog Parity:** Replace remaining 9 `parallelStream()` calls (`Messaging.java`, `ZoneAndLegality.java`) with deterministic sequential streams; make `Deck.isGeneratedOnly` set-agnostic (not `"base."`-only); add `OptionalReplacementChoice` to `MatchReplayVerifier`; extend `BoardActionLog.gd` to log Bo3 game/score transitions, Run record updates, and `Shrapnel`/`Lien`/`Lockdown`/`Displace` triggers.
7. **Card Essence Cost Readability Fix (user-requested 2026-12-11):** Significantly enlarge and increase contrast/legibility (larger font size, bold weight/outline/shadow, crisp backing container without clipping) of the Essence cost indicator across `Card`, `CollectionCard`, `SquareCard`, `DecklistCard`, and `CardPreview` so Essence costs are immediately readable at both `1920×1080` and `1280×720` in hand, play, collection, draft, and decklist views (`xvfb-run -a` visually verified).
8. **Guest Store Testing Balance (`999,999` Omen Shards, user-requested 2026-12-11):** Grant `999,999` starting Omen Shards to newly created guest sessions by default (configurable via `OMEN_GUEST_STARTING_SHARDS` / `-Domen.guestStartingShards=...`, defaulting to `999999`, while preserving deterministic unit tests that explicitly construct low-balance profiles to test insufficient-balance rejection) and align client preview/default formatting (`999,999 OMEN SHARDS`) so guests can test purchasing & equipping every item in the in-game Cosmetics Store immediately.

## Acceptance Criteria

- [x] `DeckBuilder` filters cleanly by `Action`/`Fast`/`Unit`/`Asset`/`Tome` with pagination reset; `TournamentRuns` supports Bo3 + `# Sideboard` decks + Draft Run `draftPool - activeDeck` sideboard.
- [x] `Shrapnel` icon & tooltip wired (`client_asset_audit.py` has `missing_keyword_icons: []`).
- [x] All Wave 8–9 screens respond live to `ThemeManager`, Reduced Motion, 720p/safe-area clamping, touch scrolling, and desktop starter-deck access (`xvfb-run -a` verified).
- [x] Essence cost badges across `Card`, `CollectionCard`, `SquareCard`, `DecklistCard`, and `CardPreview` are noticeably larger, crisp, and effortlessly legible (`xvfb-run -a` inspected at `1920×1080` and `1280×720`).
- [x] New guest sessions start with `999,999` Omen Shards (configurable via `OMEN_GUEST_STARTING_SHARDS`) so guests can purchase and equip any Cosmetics Store item; unit & integration tests cover both the `999,999` guest default and explicit insufficient-balance rejection.
- [x] `omen_dead_signal.ogg` loops cleanly on `BUS_MUSIC`; `ui_hover` & Rank/Run/Bo3/Shrapnel SFX cues play cleanly.
- [x] Zero `parallelStream()` calls remain in `Server/src/main/java/`; `Deck.isGeneratedOnly` set-agnostic; `BoardActionLog` covers Bo3/Runs/new keywords; full local verification passes.

## Local Verification Log (2026-12-12)

- `python3 .agents/scripts/goal_ctl.py verify OMEN-COHERENCE-001 --cwd /tmp/omen-wt/omen-coherence-001` → **PASS** (`VERIFY_COMPLETE | goal=OMEN-COHERENCE-001 | status=PASS`):
  - `server`: `1611` tests, `0` failures, `0` errors, `0` skipped
  - `client:regression`, `menu_and_assets` (incl. `suite_coherence.gd`, `248/248`), `deck_collection` (`132/132`), `socket_transport`, `sound_effects` (`219/219`), `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls` (`135/135`), `draft_builder`, `touch_controls`: all **PASS**
  - `integration:full`: `146` checks, `0` failures
- `godot --headless --path Client res://tests/regression.tscn -- menu_and_assets && godot --headless --path Client res://tests/regression.tscn` → `248/248` & `61/61` **PASS** (post ActionLog Debt/Suppression/Run-update polish)
- `python3 Scripts/client_asset_audit.py` → `"missing_keyword_icons": []`, `"missing_type_icons": []`
- `OMEN_VISUAL_OUT_DIR=/tmp/omen-coherence-visuals xvfb-run -a godot --path Client --rendering-driver opengl3 res://tests/coherence_visual_check.tscn` → `OMEN_COHERENCE_VISUAL_OK`; visually inspected `cards_1920x1080.png`, `cards_1280x720.png`, `preview_shrapnel_1920x1080.png`, `mainmenu_1280x720.png`, `deckbuilder_1280x720.png`, `store_1280x720.png`, and `runs_1280x720.png`
- `rg -n "parallelStream" Server/src/main/java/` → `0` matches
- **Deployment Trigger Touched:** `Client/assets/card-components/Icons/Keywords/shrapnel.png` (static WebGL/client asset)
