# Goal: OMEN-CLIENT-UI-001 — Comprehensive Game UI Audit & Coherent Interface Overhaul

- **Goal ID:** `OMEN-CLIENT-UI-001`
- **Status:** `Ready for Merge` (Phase 1, Design Approval Gate, Phase 2 Overhaul, Post-Draft `DeckBuilder` Unification, and Phase 3 Local Verification + After-Screenshots complete 2026-12-11)
- **Priority:** `P2`
- **Branch:** `work/omen-client-ui-001`
- **Dependencies:** `OMEN-CLIENT-HYGIENE-001` (done, `b0fcc69`), `OMEN-CLIENT-UI-KIT-001` (done), `OMEN-ART-004` (done)
- **Recommended Quota Track:** `Orchestrator (Neon Medium -> Hydrogen Medium)` / `Claude Sonnet 5.5` (`omen-scout` `model: flash` for scene/theme inventory)
- **Declared Write Prefixes:**
  - `Client/src/Themes/`
  - `Client/src/MainMenu/`
  - `Client/src/GameBoard/`
  - `Client/src/Cards/`
  - `Client/src/DeckBuilder/`
  - `Client/src/Draft/`
  - `Client/src/Tutorial/`
  - `Client/src/Startup/`
  - `Client/assets/ui/` (untouched — zero deploy triggers)
  - `Client/tests/`
  - `Guides/docs/UI_AUDIT_AND_OVERHAUL.md`
  - `goals/OMEN-CLIENT-UI-001.md`
- **Deployment Triggers:** None touched (`Client/assets/**` untouched).

## Scope & Standing Invariants

Conduct a comprehensive, screenshot-driven audit of every OMEN client screen and card variant, then overhaul themes, layouts, visual hierarchy, and UI components into one coherent contemporary dark-fantasy interface aligned with `Guides/OMEN_Visual_Aesthetic_Guidelines.md`.

- **Preserve approved behaviors:** Keep the approved resting hand half-height presentation (`Client/AGENTS.md`), `OMEN-REVEAL-001` revealed opponent-hand rendering, desktop + mobile touch controls (`OMEN-CLIENT-TOUCH-001`), persistent modal card preview (`OMEN-CLIENT-PREVIEW-001`), hidden default board popup (`OMEN-CLIENT-POPUP-001`), and supplied PNG canvas sizes/padding.
- **Real graphical evidence:** All audit and verification screenshots are real `xvfb-run -a` Godot viewport captures inspected locally.

## Acceptance Criteria

- [x] **Phase 1 — Baseline Screenshot Audit:** Captured and locally inspected 11 `xvfb-run -a` viewport screenshots across all client flows and card variants; documented concrete defects and wiring plan in `Guides/docs/UI_AUDIT_AND_OVERHAUL.md`.
- [x] **Design System Approval Gate:** User approved Option A for all 6 design decisions in `Guides/docs/UI_AUDIT_AND_OVERHAUL.md` §5 (2026-12-10).
- [x] **Phase 2 — Coherent UI Overhaul:** Implemented unified `OMEN-CLIENT-UI-KIT-001` theme (`MainTheme.tres`, `PanelBorder.tres`, `PlayerDisplay.tres`) and screen/card-variant overhauls across `CardArtLoading`, `MainMenu` (+ Options/Audio modal), `DeckBuilder`, `Draft`, `GameBoard` (`InformationPanel` amber/crimson rails + dynamic Debt badge, amber Phase Bar & turn triangle, `Stack`, `OptionsOverlay`, centered `Popup` with `Close` button), `CardPreview`, `Tutorial` (+ `ProgressBar`), `Card` (keyword numeral pills), `CollectionCard` (draft pool corner badge), and `DecklistCard` (faction left-accent + ellipsis + 44×44 draft steppers).
- [x] **Post-Draft Deck Building (`Client/src/Draft/`, `Client/src/DeckBuilder/`):** Unified `DeckBuilder.tscn` / `DeckBuilder.gd` to handle completed draft pools with search/filters, `in_deck / pool` badges, inline `−`/`+` steppers with row reuse, and authoritative submission; removed obsolete `DraftDeckBuilder.tscn`/`.gd` after adapting `suite_draft_builder.gd` and `suite_touch_controls.gd` with zero weakened assertions.
- [x] **Phase 3 — After-Screenshots, Regressions & Local Verification:** Captured and locally inspected 10 matching after-overhaul `1920×1080` `xvfb-run -a` screenshots in `/tmp/omen-ui-after/` (caught and fixed `DraftPoolBadge` container-stretch on `CollectionCard` during inspection), passed `client_asset_audit.py`, 77/77 Python unittests, 11/11 Client headless suites, and 120/120 local backend integration checks (`--port 0`).

## Phase 2 & Phase 3 Local Verification (2026-12-11)

- **After-Overhaul `xvfb-run -a` Captures Inspected Locally (`1920×1080`, Godot 4.7.2, `/tmp/omen-ui-after/`, uncommitted):**
  - `01_startup_loading.png`, `02_main_menu.png`, `03_deck_builder.png`, `04_draft.png`, `05_draft_deck_builder.png`, `06_game_board.png`, `07_card_preview_modal.png`, `08_selection_popup.png`, `09_options_pause.png`, `10_tutorial.png` (10/10 inspected via `view_file`; fixed `CollectionCard` `DraftPoolBadge` parenting to `CardImage` so the `2 / 2` badge renders as a compact corner pill).
- **Commands & Results:**
  - `godot --headless --editor --path Client --import --quit` → PASS (exit 0)
  - `python3 Scripts/client_asset_audit.py` → PASS (exit 0)
  - `python3 -B -W error -m unittest discover -s Scripts -v` → **77/77 PASS** (2.073s)
  - All 11 Client headless suites via `run_quiet_tests.py client --suite <name>`:
    - `menu_and_assets`, `deck_collection`, `draft_builder`, `touch_controls`, `card_ui_controls`, `socket_transport`, `incremental_updates`, `zone_movement`, `sound_effects`, `tutorial_flow`, `regression` → **11/11 PASS**
  - `run_quiet_tests.py integration` (`--port 0`) → **PASS (120/120 checks, 0 failures, 85.7s)**
