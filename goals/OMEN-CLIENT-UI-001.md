# Goal: OMEN-CLIENT-UI-001 — Comprehensive Game UI Audit & Coherent Interface Overhaul

- **Goal ID:** `OMEN-CLIENT-UI-001`
- **Status:** `In Progress — Design System Approval Gate` (Phase 1 Baseline Screenshot Audit complete 2026-12-11; awaiting explicit user sign-off on `Guides/docs/UI_AUDIT_AND_OVERHAUL.md` §5 before Phase 2)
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
  - `Client/assets/ui/`
  - `Client/tests/`
  - `Guides/docs/UI_AUDIT_AND_OVERHAUL.md`
  - `goals/OMEN-CLIENT-UI-001.md`
- **Deployment Triggers:** Modifying `Client/assets/**` triggers `.github/workflows/pages.yml` on merge to `main` — explicit user approval is required before merging any `Client/assets/**` changes.

## Scope & Standing Invariants

Conduct a comprehensive, screenshot-driven audit of every OMEN client screen and card variant, then overhaul themes, layouts, visual hierarchy, and UI components into one coherent contemporary dark-fantasy interface aligned with `Guides/OMEN_Visual_Aesthetic_Guidelines.md`.

- **Preserve approved behaviors:** Keep the approved resting hand half-height presentation (`Client/AGENTS.md`) unless explicitly changed by user ruling; preserve desktop + mobile touch controls (`OMEN-CLIENT-TOUCH-001`), persistent modal card preview (`OMEN-CLIENT-PREVIEW-001`), hidden default board popup (`OMEN-CLIENT-POPUP-001`), and supplied PNG canvas sizes/padding.
- **Real graphical evidence:** All audit and verification screenshots must be real `xvfb-run -a` Godot viewport captures backed by authoritative local server snapshots (never synthetic illustrations or desktop grabs) and inspected locally.

## Acceptance Criteria

- [x] **Phase 1 — Baseline Screenshot Audit:** Capture and locally inspect `xvfb-run -a` viewport screenshots across all client flows (Startup/Loading, Main Menu, Collection, Deck Builder, Draft, Draft Deck Builder, Game Board, Combat/Targeting, Selection/Discard Popups, Card Preview, Options/Pause, Tutorial) and all card variants (square, collection, deck-list, preview, ability, hand/board/discard); record concrete visual, spacing, contrast, typography, and consistency defects in `Guides/docs/UI_AUDIT_AND_OVERHAUL.md`.
- [ ] **Design System Approval Gate:** Present the unified UI design language (color palette, typography scale, panel/button/badge styles, spacing tokens) and any material layout/UX trade-offs for explicit user approval before mutating production UI.
- [ ] **Phase 2 — Coherent UI Overhaul:** Implement the approved unified theme and layout overhaul across `Client/src/Themes/`, shared card/UI helpers, and every client screen while preserving gameplay semantics and desktop/touch controls.
- [ ] **Post-Draft Deck Building (`Client/src/Draft/`, `Client/src/DeckBuilder/`):** Use the existing `DeckBuilder` scene after a draft is completed instead of the ad-hoc created scene right now, preserving draft pool constraints, submission flow, and `draft_builder` regressions.
- [ ] **Phase 3 — After-Screenshots, Regressions & Local Verification:** Capture and locally inspect matching after-overhaul `xvfb-run -a` viewport screenshots (plus short GIFs for key transitions), compare before/after captures with `Scripts/visual_compare.py`, pass `Scripts/client_asset_audit.py`, headless & graphical client regressions, and local backend integration (`--port 0`), and obtain explicit approval before merging to `main` if `Client/assets/**` changed.

## Phase 1 Progress & Local Verification (2026-12-11)

- **Inventory & Spec:** Audited all 15 `.tscn` client scenes, 12 `.tres` theme resources, `OMEN-CLIENT-UI-KIT-001` (87 PNGs + 47 `.tres`), `OMEN-ART-004` (56 Essence/text icons), and `DraftDeckBuilder` vs. `DeckBuilder`; documented findings, full wiring map, post-draft `DeckBuilder` replacement plan, and 6-point Design System Approval Gate in `Guides/docs/UI_AUDIT_AND_OVERHAUL.md`.
- **Real `xvfb-run -a` Captures Inspected Locally (`1920×1080`, Godot 4.7.2, saved in `/tmp/omen-ui-audit/`, uncommitted):**
  - `01_startup_loading.png`, `02_main_menu.png`, `03_deck_builder.png`, `04_draft.png`, `05_draft_deck_builder.png`, `06_game_board.png`, `07_card_preview_modal.png`, `08_selection_popup.png`, `09_options_pause.png`, `10_tutorial.png`, `11_card_variants_sheet.png` (11/11 inspected via `view_file`).
- **Commands Run:**
  - `godot --headless --editor --path Client --import --quit` → PASS (exit 0)
  - `xvfb-run -a -s "-screen 0 1920x1080x24" godot --path Client --windowed --resolution 1920x1080 /tmp/omen-ui-audit/capture_{audit,part2,part3,options}.tscn` → 11/11 PNGs captured @ `1920×1080`
  - `python3 -B -W error -m unittest discover -s Scripts -v` → **77/77 PASS** (13.058s)
- **Open Design Gate Decisions (in `Guides/docs/UI_AUDIT_AND_OVERHAUL.md` §5):**
  1. Unified palette & amber-gold vs. cyan Phase Bar accent.
  2. Main Menu 2-tier hierarchy + removal of legacy floating decals + top-right Options button.
  3. `InformationPanel` Player/Opponent accent rails + dynamic vs. static Debt badge.
  4. Selection/Discard popup centered modal proportions + explicit `Close` button.
  5. Post-draft `DeckBuilder` inline `−`/`+` steppers vs. click-only editing.
  6. `SquareCard` keyword-pill backing & `DecklistCard` faction accent/ellipsis (zero `Client/assets/**` trigger) vs. adding hybrid split-border PNGs.
