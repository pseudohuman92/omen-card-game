# Goal: OMEN-DECK-UX-001 — In-Game Deck Selection Screen, Example Decks & Deck Analytics

- **Goal ID:** `OMEN-DECK-UX-001`
- **Status:** `Completed (Ready for Merge — Wave 11C)` (split from `OMEN-CLIENT-UX-002` & promoted ahead of `OMEN-VISUAL-QA-001`, 2026-12-11)
- **Priority:** `P1`
- **Branch:** `work/omen-deck-ux-001`
- **Dependencies:** `OMEN-COHERENCE-001` (done), `OMEN-BO3-001` (done), `OMEN-RUNS-001` (done), `OMEN-UI-ASSETS-001`, `OMEN-ART-005`, `OMEN-TEXTLESS-VARIANTS-001`
- **Recommended Quota Track:** `Orchestrator (Pro)`
- **Declared Write Prefixes:**
  - `Client/src/DeckSelect/`
  - `Client/src/DeckBuilder/`
  - `Client/src/Draft/`
  - `Client/src/MainMenu/`
  - `Client/src/Runs/`
  - `Client/src/Social/`
  - `Client/src/GlobalScripts/`
  - `Client/src/GameBoard/SideboardOverlay.gd`
  - `Client/decks/`
  - `Client/export_presets.cfg`
  - `Client/tests/`
  - `goals/OMEN-DECK-UX-001.md`
- **Conflicts With (Serialize):** Any goal editing `Client/src/{DeckSelect,DeckBuilder,Draft,MainMenu,Runs,Social}/`, `Client/src/GameBoard/SideboardOverlay.gd`, `Client/decks/`, or `Client/export_presets.cfg`.

## Scope & Standing Invariants

Deliver a complete, browser- and mobile-friendly deck selection and deckbuilding UX using the `OMEN-UI-ASSETS-001` PNG/9-patch kit so `OMEN-VISUAL-QA-001` audits the final Deck Selection & DeckBuilder experience:
1. **Dedicated In-Game Deck Selection Screen (`Client/src/DeckSelect/`):** Replace all system/Godot `FileDialog` deck pickers across `MainMenu` (Play / Ranked / Bo3 / vs AI), `DeckBuilder` (Load Deck), `TournamentRuns`, and `PrivateLobbyPanel` with a cohesive Dark Low Fantasy Deck Selection Screen. Display local saved decks (`user://decks/`), bundled starter/example decks (`res://decks/*.deck`), and a clean cloud-deck provider hook (later populated by `OMEN-HISTORY-001`) as visual deck cards showing deck name, faction color pips/banner, main-deck & `# Sideboard` counts, format legality badge (Constructed Bo1/Bo3), quick search/faction filter, and quick actions (*Select*, *Edit*, *Duplicate*, *Delete*, plus Web/mobile-safe clipboard *Import / Export Decklist* fallback so Web/itch.io & mobile players never hit an OS file dialog).
2. **Export-Ready Example & Starter Decks (`Client/decks/*.deck`):** Create a curated library of **10–15 export-ready example decks** in `Client/decks/*.deck` (all 5 mono-faction starters + Set 2 dual-faction Borderland hybrid archetypes: Parallax/Aegis Control, Strain/Ash Aggro, Covenant/Strain Recursion, Parallax/Covenant Tempo, Ash/Aegis Midrange, etc.), each with a legal 45-card main deck and legal 15-card Bo3 `# Sideboard`, validated against `Deck.validateConstructedDecklist` & `Bo3SideboardValidator` and verified included in Godot exports (`*.deck`).
3. **Deck Analytics & Deep Search:** Essence-cost curve histogram, Knowledge-color pip bars, and Type breakdown across `DeckBuilder`, `Draft`, and `SideboardOverlay`; multi-facet search/filters (Set 1/Set 2, Keyword, Subtype, Essence cost, ATK/HP, `flavorText`), cost/color sorting in `SideboardOverlay`, and hover/right-click/long-press `CardPreview` on every deck-list row (`SideboardOverlay`, `TournamentRuns`, `Draft`).

## Acceptance Criteria

- [x] Dedicated in-game Deck Selection Screen replaces system `FileDialog` across `MainMenu`, `DeckBuilder`, `TournamentRuns`, and `PrivateLobbyPanel` (showing saved & bundled decks with legality/faction metadata and Web/mobile-safe clipboard import/export), verified via headless tests and `xvfb-run -a` screenshots.
- [x] All 10–15 bundled example/starter decks in `Client/decks/*.deck` pass Constructed Bo1/Bo3 server validation and are included for export (`*.deck`).
- [x] Essence-curve & color/type analytics, multi-facet search/filters, cost sorting, and universal deck-row `CardPreview` verified across `DeckBuilder`, `Draft`, `SideboardOverlay`, and `TournamentRuns`.
- [x] Pass full local verification (Client headless suites, Server deck validation tests, `xvfb-run -a` captures, and Python suites).

## Local Verification Log (2026-12-12)

- **Server Deck Validation:** `Deck.validateConstructedDeckWithSideboard` + `Bo3SideboardValidator.validateConstructedRegistration` against all 12 `Client/decks/*.deck` files (5 Set 1 mono-faction starters + 7 Set 2 dual-faction Borderland hybrids) -> **12/12 PASS** (each 45 Main / 15 SB).
- **Client `deck_ux` Suite:** `timeout 45s godot --headless --path Client res://tests/regression.tscn -- deck_ux` -> **33/33 PASS** (0 failures).
- **Client Impacted Suites (`goal_ctl.py verify OMEN-DECK-UX-001`):** `regression` (61/61), `menu_and_assets` (263/263), `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls` -> **11/11 PASS**.
- **Client Ops & Python Suites:** `OpsResilienceRegression.tscn` (4/4 PASS) + `run_quiet_tests.py python` (**98/98 PASS**, 0 failures).
- **Graphical `xvfb-run -a` Captures:** `timeout 45s xvfb-run -a godot --rendering-driver opengl3 --path Client res://tests/deck_ux_visual_check.tscn` -> `DECK_UX_VISUAL_OK`; inspected `deck_select_screen.png`, `deckbuilder_analytics_search.png`, and `sideboard_overlay_analytics.png` via `view_file` (1280×720, zero overlap, crisp contrast).
