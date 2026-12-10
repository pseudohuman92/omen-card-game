# Goal: OMEN-QA-003 — Interactive Client-Server Playtest & Error Remediation

- **Goal ID:** `OMEN-QA-003`
- **Status:** `Completed` (verified locally 2026-12-10; P1)
- **Priority:** `P1`
- **Branch:** `work/omen-qa-003`
- **Dependencies:** `OMEN-QA-001` (done), `OMEN-ENGINE-001` (done), `OMEN-CLIENT-004` (done)
- **Recommended Quota Track:** `Orchestrator (Neon Medium -> Hydrogen Medium)` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/`
  - `Client/tests/`
  - `goals/OMEN-QA-003.md`
- **Conflicts With (Serialize):** Any active goal editing `Server/` or `Client/` (`OMEN-CARDS-001`, `OMEN-EVENT-001`, `OMEN-QA-002`, `OMEN-CLIENT-UI-001`); run cleanly after active Server/Client branches land so fixes target current `main`.

## Scope & Standing Invariants

Exercise the real Godot client interactively against an isolated local OMEN rules engine (`mvn jetty:run` on ephemeral `--port 0`, rendered under `xvfb-run -a` with real viewport captures) across end-to-end player flows (login, collection, deck builder, draft, matchmaking/AI match, playing Units/Assets/Actions/Fast, targeting, combat, Transform, popups, card previews, reconnect, match completion), capture and diagnose every client GDScript/UI/runtime error and server exception/legality defect observed, fix confirmed defects in production code, and lock each fix with real-engine regressions.

- **Non-negotiable invariants:** Never use production services (`wss://omen.atalaymertileri.com`), never weaken existing assertions, preserve `Client/AGENTS.md` approved resting hand height and desktop/touch controls, inspect captured viewport frames locally before sign-off, and halt for explicit approval if any fix touches deployment-triggering paths (`Website/**`, `Guides/omen_cards.json`, `Client/assets/**`).

## Acceptance Criteria

- [x] Launch an isolated local rules engine (`--port 0`) and drive the real Godot 4.7.2 client (`xvfb-run -a`) interactively through full player flows: Startup/Login, Main Menu, Collection/Deck Builder, Draft, live Match vs. AI (opening hand/redraw, resource/Knowledge play, Units/Assets/Actions/Fast, targeting/combat/Shields/lethal, card previews, popups, options, reconnect, and match teardown).
- [x] Capture and inspect server logs, Godot runtime/script error logs, and real `xvfb-run -a` viewport screenshots at key gameplay checkpoints to inventory every client error, UI/interaction glitch, protocol mismatch, and server exception/state defect.
- [x] Fix all confirmed client and server defects in coherent production batches (escalating any material unresolved gameplay/UX design decisions before implementing dependent behavior).
- [x] Author consolidated server and client/integration regressions covering every discovered defect without weakening existing assertions.
- [x] Pass full local verification (`mvn -B -o test`, headless & `xvfb-run -a` client suites, `Scripts/run_backend_integration.py --port 0` `120/120`, and `python3 -B -W error -m unittest discover -s Scripts -v`) with zero unexpected server exceptions or Godot script errors.

## Defects Found & Fixed (2026-12-10)

1. **DeckBuilder/DraftDeckBuilder renamed-card ID mismatch (`ClassNotFoundException` / `Unknown card in decklist`):** 66 cards whose display name differs from their stable class ID (e.g. `Anatomy of the Dead` -> `base.DarkPhonebook`, `Shock Raiders` -> `base.BlitzRobbers`, `All or Nothing` -> `base.BorrowedVictory`, `Firing Line` -> `base.FireAtWill`, `Incendiary Strike` -> `base.FlameStrike`, `Cheap Shot` -> `base.Prick`) failed constructed match launch on the server and lost visuals in `DraftDeckBuilder`.
   - **Server fix:** Added cached canonical resolution (`HelperFunctions.resolveCardName`) supporting exact class names, case-insensitive class names, and display-name aliases, applied in `Deck` before `isGeneratedOnly()` and instantiation (preserving the 231-card `getCollection()` invariant).
   - **Client fix:** Added `CS.canonical_card_key()` / `CS.canonical_card_key_from_parts()` backed by `omen_cards.json` and wired it into `DeckBuilder/Buttons.gd` (save canonical IDs, load both canonical and legacy display-name `.deck` files) and `DraftDeckBuilder.gd`.
2. **Unhandled `IllegalArgumentException` on `JOINQUEUE` in `GeneralEndpoint.java`:** Invalid decklists previously threw uncaught exceptions and left the client hanging until timeout. `GeneralEndpoint.handleMessage` now catches `IllegalArgumentException` and closes the profile session cleanly with `CloseCodes.VIOLATED_POLICY`.
3. **`GameBoard.gd` & `MainContainer.gd` connection-error UX:** Fixed misleading hardcoded `"and the AI vs AI queue."` startup timeout copy, ensured `LoadingPanel` is re-shown if `GS.connection_error` is set mid-match, routed Escape/Back directly to `MainMenu` on fatal `connection_error`, and prevented Escape on `MainMenu` from reloading `MainMenu.tscn`.
4. **`CardArtDownloader.gd` stuck progress bar on `MainMenu`:** Local-only completion emitted `finished` directly without updating `last_total`/`last_completed`, leaving `"Checking card art..."` stuck at 0% on return to `MainMenu` (confirmed visually before fix in `19_after_teardown.png`). Routed all emissions through `_report_progress`/`_report_finished`.
5. **`Popup.gd` vertical clipping of Discard Pile cards:** `CardArea` top spacer and footer `HBoxContainer` both had `SIZE_EXPAND_FILL`, shrinking `ScrollContainer` to ~1/3 height and clipping `Explosive Shot` in half (confirmed visually before fix in `17_match_discard_popup.png`). Collapsed top spacer and set footer to `SIZE_FILL` so `ScrollContainer` expands cleanly.
6. **`CardScript.gd` exclusive-window error & `DraftDeckBuilder.gd` label clipping:** Made `CS.show_error()` non-exclusive with deferred `popup_centered()` so deck errors inside `FileDialog` do not trigger Godot's exclusive-child window error, and added `TextServer.OVERRUN_TRIM_ELLIPSIS` to `DraftDeckBuilder` deck rows.

## Inspected `xvfb-run -a` Viewport Captures (`/tmp/omen-qa-003-captures/`, not committed)

- Inspected locally via `view_file`: `01_main_menu.png`, `02_no_saved_decks.png`, `03_deck_builder.png`, `04_deck_builder_preview.png`, `05_draft_offer.png`, `06_draft_preview.png`, `07_draft_deck_builder.png` (before & after fix), `08_draft_match_board.png`, `09_match_failed_to_start.png` / `09_match_redraw.png`, `11_match_main_before.png`, `12_match_card_preview.png`, `13_match_options.png`, `14_match_after_study.png`, `15_match_board_play.png`, `16_match_combat.png`, `17_match_discard_popup.png` (before & after fix), `18_match_result.png` (`VICTORY` terminal screen), `19_after_teardown.png` (before & after fix).

## Local Verification Evidence (2026-12-10)

- Interactive `xvfb-run -a` playtest against isolated local Jetty (`--port 0`): `31/31 PASS`, `0` Godot script errors, `0` server exceptions.
- `python3 -B -W error -m unittest discover -s Scripts -v`: `66/66 PASS`.
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-qa-003`: `1287/1287 PASS` (`0` failures, `0` errors, `0` skipped).
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --root /tmp/omen-wt/omen-qa-003 --suite all`: `11/11 PASS` (headless).
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --root /tmp/omen-wt/omen-qa-003 --suite all --graphical`: `11/11 PASS` (`xvfb-run -a`).
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration --root /tmp/omen-wt/omen-qa-003 --scenario full`: `120/120 PASS` (`--port 0`).
