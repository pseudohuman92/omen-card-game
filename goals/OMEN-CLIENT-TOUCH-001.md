# Goal: OMEN-CLIENT-TOUCH-001 — Mobile Touchscreen Controls & Responsive Touch UX

- **Goal ID:** `OMEN-CLIENT-TOUCH-001`
- **Status:** `Verified (Automated) / Pending External Device Check` (code + 65/65 automated headless/graphical/integration tests merged to `main` 2026-12-10; only external physical mobile/Android check remains, gated on `OMEN-MOBILE-EXPORT-001`; does not block `OMEN-CLIENT-UI-001`)
- **Priority:** `P2`
- **Branch:** `work/omen-client-touch-001`
- **Dependencies:** None
- **Declared Write Prefixes:**
  - `Client/project.godot`
  - `Client/src/Cards/`
  - `Client/src/GameBoard/`
  - `Client/src/DeckBuilder/`
  - `Client/src/Draft/`
  - `Client/src/MainMenu/`
  - `Client/tests/regression.gd`
  - `Client/tests/suite_touch_controls.gd`
  - `Scripts/test_impact.py`
  - `Scripts/test_test_impact.py`
  - `goals/OMEN-CLIENT-TOUCH-001.md`
- **Serializes With:** `OMEN-CLIENT-UI-001` (shared `Client/src/GameBoard/` layout files)

## Scope

Add comprehensive, reliable mobile touchscreen controls to the Godot 4 client across match play, targeting/combat, card inspection, deck building, drafting, popups, and menus, while strictly preserving desktop mouse, keyboard, and gamepad interactions and the approved resting hand presentation (`Client/AGENTS.md`).

## Acceptance Criteria

- [x] Audit client interactions across `Cards/`, `GameBoard/`, `DeckBuilder/`, `Draft/`, and `MainMenu/` for mouse-only hover, click, drag, drop, targeting, card inspection, and scrolling assumptions.
- [x] Implement cohesive touchscreen controls:
  - [x] Tap-to-select/activate on cards, targets, combat units, player avatars/info panels, knowledge choices, discard piles, deck count peek, tutorial targets, and buttons.
  - [x] Touch drag-and-drop for playing/studying hand cards (`PlayContainer` and `PlayerInformationPanel`) and drag-to-block from legal blockers to attackers, with reliable drop-zone highlight feedback and clean cancellation (release in hand/outside, OS `canceled`, second finger, focus loss).
  - [x] Long-press (~0.42s with progress ring feedback) card inspection opening the existing persistent `CardPreview` modal across `Card`, `CollectionCard`, `DecklistCard`, `AbilityCard`, `Draft`, and `DraftDeckBuilder`, suppressing accidental taps/picks/adds on finger release.
  - [x] Smooth touch scrolling (`TouchScrollHelper`) across scrollable zones (`PlayerHand` horizontal overflow with upward play-drag escape, battlefield unit/asset areas, `Stack`, `Popup`, `CardPreview` keyword tooltips, `DeckBuilder` `DecklistScroll`, `Draft` `DeckScroll`, `DraftDeckBuilder` `CollectionScroll` & `DeckScroll`) plus horizontal touch swipe pagination in `DeckBuilder/Collection`.
- [x] Ensure mobile-friendly hit targets (>= 44px across knowledge hit areas `66x44`, `Stack.tscn` action/`XSelector` buttons, `BoardOptionsButton`, `OptionsMenu` SFX slider + dimmer tap, `DecklistCard` rows, `DeckBuilder` Back/pagination/action buttons, `DraftDeckBuilder` `44x44` `−`/`+` buttons, `CardPreview` `CLOSE` button, Android `NOTIFICATION_WM_GO_BACK_REQUEST` navigation) and safe-area inset handling (`DisplayServer.get_display_safe_area()`), strictly preserving desktop layout/controls and the approved half-height resting hand (`viewport_size.y * card_height * 0.5`).
- [x] Prevent duplicate mouse+touch input dispatch via explicit `Client/project.godot` `[input_devices]` (`emulate_mouse_from_touch=true`, `emulate_touch_from_mouse=false`), `InputEvent.DEVICE_ID_EMULATION` filtering in all custom input handlers, and touch drag guards in `Card._get_drag_data()`.
- [x] Add automated client regressions (`Client/tests/suite_touch_controls.gd`, wired into `Client/tests/regression.gd`, `Scripts/test_impact.py`, and `Scripts/test_test_impact.py`) and verify under headless Godot and `xvfb-run -a` graphical captures with local visual inspection.
- [ ] Manual verification on a physical mobile touchscreen device or Android emulator (no Android emulator system image or attached `adb` device is available in this sandbox).

## Local Verification Evidence

- `godot --headless --path Client tests/regression.tscn -- touch_controls`: **65/65 passed, 0 failures** (0 script errors)
- `OMEN_EVIDENCE_DIR=/tmp/omen-wt/omen-client-touch-001-shots xvfb-run -a godot --path Client tests/regression.tscn -- touch_controls`: **65/65 passed, 0 failures**; locally inspected all 6 viewport captures (`touch_board_menu.png`, `touch_board_safe_area.png`, `touch_drag_play.png`, `touch_card_preview.png`, `touch_deckbuilder.png`, `touch_draft_builder.png`)
- `xvfb-run -a godot --path Client tests/regression.tscn -- card_ui_controls`: **77/77 passed, 0 failures**
- `godot --headless --path Client tests/regression.tscn -- incremental_updates`: **41/41 passed, 0 failures**
- `xvfb-run -a godot --path Client tests/regression.tscn -- draft_builder`: **12/12 passed, 0 failures**
- `godot --headless --path Client tests/sound_effects.tscn`: **44/44 passed, 0 failures**
- `python3 -B -m unittest discover -s Scripts -v`: **56/56 passed, 0 failures**
- **Rebased on `origin/main` (`67d522a`, 2026-12-10, after `OMEN-ENGINE-001` & `OMEN-CLIENT-004`):**
  - `python3 -B -W error -m unittest discover -s Scripts -v`: **61/61 PASS, 0 failures, 0 warnings**
  - `run_quiet_tests.py client --suite regression --import-first`: **PASS (100%, 0 failures)**
  - `godot --headless --path Client tests/regression.tscn -- touch_controls`: **65/65 PASS, 0 failures**
  - `xvfb-run -a godot --audio-driver Dummy --path Client tests/regression.tscn -- touch_controls`: **65/65 PASS, 0 failures**
  - `run_quiet_tests.py client --suite card_ui_controls`: **PASS (77/77, 0 failures)**
  - `run_quiet_tests.py integration --scenario full`: **PASS (`120/120` checks, 0 failures)**
  - Pre-existing offline `8da7bdb` `GameBoard.gd` combat-timing failures in `zone_movement` (37/39) and `tutorial_flow` Step 43 remain unrelated to `OMEN-CLIENT-TOUCH-001`.
