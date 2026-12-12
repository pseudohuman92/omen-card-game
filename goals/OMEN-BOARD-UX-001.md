# Goal: OMEN-BOARD-UX-001 — Play-Area `x N` Card Stacking, Void Viewer, Post-Game Summary & Onboarding

- **Goal ID:** `OMEN-BOARD-UX-001`
- **Status:** `Verified Locally — Ready for Merge` (2026-12-12)
- **Priority:** `P1`
- **Branch:** `work/omen-board-ux-001`
- **Dependencies:** `OMEN-COHERENCE-001` (done), `OMEN-UI-ASSETS-001`, `OMEN-DECK-UX-001`
- **Recommended Quota Track:** `Orchestrator (Pro)`
- **Declared Write Prefixes:**
  - `Client/src/Cards/`
  - `Client/src/GameBoard/`
  - `Client/src/MainMenu/`
  - `Client/src/Tutorial/`
  - `Client/src/GlobalScripts/`
  - `Client/tests/`
  - `goals/OMEN-BOARD-UX-001.md`
- **Conflicts With (Serialize):** Any goal editing `Client/src/{Cards,GameBoard,MainMenu,Tutorial}/`.

## Scope & Standing Invariants

Elevate core in-match playability, post-match flow, and onboarding using the `OMEN-UI-ASSETS-001` PNG/9-patch kit right before the comprehensive `OMEN-VISUAL-QA-001` screenshot audit:
1. **Play-Area Identical Card Stacking (`x N` Indicator):** Automatically collapse identical cards in the player/opponent play areas (matching card ID/variant, depleted/ready state, ATK/HP/damage/shield/counters/keywords/status, and attacking/blocking/targetable state) into a single `SquareCard` visual with a crisp, high-contrast **`x N`** count badge (e.g., `x 3`), automatically splitting a copy out whenever its state diverges (depleted, damaged, buffed, attacking/blocking, or individually selected/targeted) while keeping clicks, activations, combat assignment, and targeting 100% accurate.
2. **In-Match Void/Purged & Zone Viewer:** Clickable Void/Purged pile viewer, deck-remaining count/summary badge, and count/sort controls in `Popup.gd`.
3. **Interactive Post-Game Summary & Rematch:** Replace mouse-inert `AiVsAiResult` (`"Press Escape for options"`) with a touch-friendly Dark Low Fantasy Post-Match Summary modal (turns, damage, cards played, rank/run delta, Rematch / Play Next / Return to Menu buttons).
4. **Tutorial Completion Badge & Onboarding Funnel:** Add Tutorial completion badge on `MainMenu` and a guided post-tutorial CTA (*Play vs AI* / *Open Deck Builder* / *Try Ranked*).
5. **Slower Default Card Movement Animation Speed:** Tune default card movement / travel animation durations (`BoardAnimations.gd` / `MotionTokens.gd` / `GameBoard.gd`) to be noticeably slower, more deliberate, and easier to read during play/draw/discard/attack transitions (preserving Reduced Motion instant/short overrides and any user speed preference).
6. **Fix Mobile Autopass:** Diagnose and fix Autopass on mobile / touch viewports (`GameBoard.gd` / touch input / `InputEventScreenTouch` / Web mobile tap handling / pass-button toggle state) so tapping/toggling Autopass works reliably on mobile devices and Web touchscreens, covered by automated touch/mobile regression tests.
7. **Larger Player Hand on Mobile:** Scale up the local player's hand cards, touch hitboxes, and fan container height on compact/mobile viewports (`HandFan.gd` / `BoardZones.gd` / `GameBoard.gd`) so cards in hand are comfortably readable and easy to tap/drag on phones and small touchscreens without clipping off-screen or obstructing the battlefield play area.

## Acceptance Criteria

- [x] Identical cards in the play area collapse cleanly into a single `SquareCard` with a legible `x N` badge, split automatically on any state divergence, and preserve all targeting/activation/combat interactions (verified via headless tests and `xvfb-run -a` screenshots).
- [x] Interactive Post-Game Summary modal and clickable Void/Purged zone viewer pass headless & `xvfb-run -a` desktop/mobile inspection.
- [x] Default card movement animation speed is slowed down for readable pacing (with Reduced Motion preserved), Autopass toggles & functions reliably on mobile/touch input, and the player hand renders noticeably larger and touch-friendly on mobile viewports (verified via headless tests and mobile `xvfb-run -a` captures).
- [x] Tutorial completion badge & onboarding CTA pass full local verification (Client headless suites, `xvfb-run -a` captures, and Python suites).

## Verification Log (2026-12-12)

- `timeout 45s godot --headless --path Client res://tests/regression.tscn -- board_ux` — PASS (`34` checks, `0` failures).
- `python3 .agents/scripts/goal_ctl.py verify OMEN-BOARD-UX-001 --cwd /tmp/omen-wt/omen-board-ux-001` — PASS across all 11 Client headless suites (`regression`, `menu_and_assets`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls` [179/179], `draft_builder`, `touch_controls` [99/99 incl. `suite_board_ux`]) + `integration:full` (`146/146`, `0` failures).
- `timeout 45s xvfb-run -a godot --rendering-driver opengl3 --path Client --windowed --resolution 1920x1080 res://tests/board_ux_visual_check.tscn` — PASS (`OMEN_BOARD_UX_VISUAL_OK`); all 5 desktop (`1920x1080`) & mobile (`960x540`) PNG captures visually inspected (`x 3` / `x 2` stacking badges, Void/Purged viewer with sort/count toolbar, Post-Game Summary modal with stats/rank/run delta & buttons, larger mobile PlayerHand, and MainMenu `COMPLETE ✓` Tutorial badge).
