# Goal: OMEN-CLIENT-TOUCH-001 — Mobile Touchscreen Support

- **Goal ID:** `OMEN-CLIENT-TOUCH-001`
- **Status:** `Active` (authorized by user 2026-12-10; P2)
- **Priority:** `P2`
- **Branch:** `work/omen-client-touch-001`
- **Dependencies:** None
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5` (`subagent: inherit`)
- **Declared Write Prefixes:**
  - `Client/project.godot`
  - `Client/src/Cards/`
  - `Client/src/GameBoard/`
  - `Client/src/DeckBuilder/`
  - `Client/src/Draft/Draft.gd`
  - `Client/src/Draft/DraftDeckBuilder.gd`
  - `Client/src/Draft/Draft.tscn`
  - `Client/src/Draft/DraftDeckBuilder.tscn`
  - `Client/src/MainMenu/`
  - `Client/tests/suite_touch_controls.gd`
  - `Client/tests/suite_card_ui_controls.gd`
  - `Client/tests/regression.gd`
  - `Scripts/test_impact.py`
  - `Scripts/test_test_impact.py`
  - `goals/OMEN-CLIENT-TOUCH-001.md`
- **Parallelism:** Disjoint from `OMEN-CLIENT-004` (`Client/src/GlobalScripts/`, `*Socket.gd`), `OMEN-ART-QA-002` (art audit scripts), and Server goals (`OMEN-ENGINE-001`, `OMEN-CARDS-001`).

## Scope & Acceptance Criteria

Add mobile touchscreen input support in the Godot 4.7.2 client while preserving existing desktop mouse, keyboard, and gamepad behavior, resting-hand half-height layout (`Client/AGENTS.md`), and zero duplicate mouse/touch dispatch:

- [ ] Audit client interactions for mouse-only hover, click, drag, drop, targeting, card inspection, and scrolling across `Cards/`, `GameBoard/`, `DeckBuilder/`, `Draft/`, and `MainMenu/`.
- [ ] Implement touch tap, drag, long-press/inspection, and gesture handling where appropriate, with reliable cancellation and release behavior.
- [ ] Ensure mobile-friendly hit targets, responsive layouts, safe-area handling, and on-screen interaction feedback (preserving approved resting hand half-height layout and existing desktop UI).
- [ ] Preserve desktop controls and prevent duplicate mouse/touch input dispatch.
- [ ] Author consolidated touch-focused regressions (`Client/tests/suite_touch_controls.gd`, wired in `regression.gd` and `Scripts/test_impact.py` + `Scripts/test_test_impact.py`), pass all local headless & `xvfb-run -a` graphical client regressions and Python impact tests, and report honestly whether real mobile device/emulator verification remains open externally.
