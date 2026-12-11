# Goal: OMEN-CLIENT-UI-001 — Comprehensive Game UI Audit & Coherent Interface Overhaul

- **Goal ID:** `OMEN-CLIENT-UI-001`
- **Status:** `Planned` (registered by user 2026-12-10; queue after active `OMEN-CLIENT-004` and `OMEN-CLIENT-TOUCH-001` land to avoid `Client/` merge conflicts)
- **Priority:** `P2`
- **Branch:** `work/omen-client-ui-001`
- **Dependencies:** `OMEN-CLIENT-003` (complete), `OMEN-CLIENT-004`, `OMEN-CLIENT-TOUCH-001`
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

- [ ] **Phase 1 — Baseline Screenshot Audit:** Capture and locally inspect `xvfb-run -a` viewport screenshots across all client flows (Startup/Loading, Main Menu, Collection, Deck Builder, Draft, Draft Deck Builder, Game Board, Combat/Targeting, Selection/Discard Popups, Card Preview, Options/Pause, Tutorial) and all card variants (square, collection, deck-list, preview, ability, hand/board/discard); record concrete visual, spacing, contrast, typography, and consistency defects in `Guides/docs/UI_AUDIT_AND_OVERHAUL.md`.
- [ ] **Design System Approval Gate:** Present the unified UI design language (color palette, typography scale, panel/button/badge styles, spacing tokens) and any material layout/UX trade-offs for explicit user approval before mutating production UI.
- [ ] **Phase 2 — Coherent UI Overhaul:** Implement the approved unified theme and layout overhaul across `Client/src/Themes/`, shared card/UI helpers, and every client screen while preserving gameplay semantics and desktop/touch controls.
- [ ] **Post-Draft Deck Building (`Client/src/Draft/`, `Client/src/DeckBuilder/`):** Use the existing `DeckBuilder` scene after a draft is completed instead of the ad-hoc created scene right now, preserving draft pool constraints, submission flow, and `draft_builder` regressions.
- [ ] **Phase 3 — After-Screenshots, Regressions & Local Verification:** Capture and locally inspect matching after-overhaul `xvfb-run -a` viewport screenshots (plus short GIFs for key transitions), compare before/after captures with `Scripts/visual_compare.py`, pass `Scripts/client_asset_audit.py`, headless & graphical client regressions, and local backend integration (`--port 0`), and obtain explicit approval before merging to `main` if `Client/assets/**` changed.
