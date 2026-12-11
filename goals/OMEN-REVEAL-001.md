# Goal: OMEN-REVEAL-001 — Authoritative Revealed-Card Visibility & Privacy Semantics

- **Goal ID:** `OMEN-REVEAL-001`
- **Status:** `Ready for Merge` (Wave 5A; P1 — verified locally on `work/omen-reveal-001`)
- **Priority:** `P1`
- **Branch:** `work/omen-reveal-001`
- **Dependencies:** `OMEN-ENGINE-001` (done), `OMEN-PROTO-001` (done), `OMEN-PROTO-002` (done)
- **Recommended Quota Track:** `Orchestrator` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/GameBoard/`
  - `Client/tests/`
  - `goals/OMEN-REVEAL-001.md`
- **Conflicts With (Serialize):** `OMEN-PROTO-002`, `OMEN-PROTO-003`, `OMEN-EVENT-001`, `OMEN-CLIENT-UI-001`.

## Scope & Standing Invariants

Implement server-authoritative per-player revealed-card visibility state (tracking which hidden-zone cards are known to which players, clearing visibility on zone exit / shuffle / indistinguishable-copy ambiguity), serialize revealed opponent-hand cards safely without leaking unrevealed hidden information (`MatchStateInvariants.validatePerspectivePrivacy`), and render revealed opponent-hand cards cleanly in the Godot client.

## Acceptance Criteria

- [x] Server tracks authoritative per-player revealed-card state and clears visibility on shuffle, zone exit, or indistinguishable-copy ambiguity.
- [x] Perspective serialization exposes only authorized revealed cards and passes `MatchStateInvariants` privacy checks.
- [x] Godot client renders revealed opponent-hand cards cleanly without breaking resting hand layout or hidden card backs (inspected via `xvfb-run -a` captures).
- [x] Server, Client, Protocol, and `Scripts/run_backend_integration.py --port 0` suites pass locally.

## Local Verification (2026-12-11)

- **Server (`mvn -B -o test` via `goal_ctl.py verify OMEN-REVEAL-001`):** `1362/1362` passed (`0` failures, `0` errors, `0` skipped), including `RevealedCardVisibilityTest` (`18/18`), `MatchSerializationTest` (`21/21`), and `HiddenCardPromptTest` (`8/8`).
- **Protocol (`run_quiet_tests.py protocol`):** `4/4` passed (`schema_rc=0`; reused existing `Player.hand` + `Player.handSize` contract with zero proto tag churn).
- **Python (`run_quiet_tests.py python`):** `77/77` passed (`0` failures, `0` errors).
- **Client headless (`11/11` suites via `goal_ctl.py verify` + `run_quiet_tests.py client`):** `regression`, `menu_and_assets`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates` (`51/51` checks), `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls` — all passed (`11/11`).
- **Client graphical (`xvfb-run -a -s "-screen 0 1920x1080x24" godot --path Client --rendering-driver opengl3 res://tests/reveal_visual_check.tscn`):** Passed; locally inspected `Client/artifacts/reveal-opponent-hand.png` and `Client/artifacts/reveal-opponent-hand-preview.png` confirming upright revealed opponent-hand cards (nameplate, cost, knowledge icons, art) cleanly inside the half-height resting opponent hand strip alongside unrevealed 180-degree card backs and untouched half-height player resting hand.
- **Backend integration (`run_quiet_tests.py integration --scenario draft|ai|pvp`, `--port 0`):** `draft` `29/29` passed, `ai` `63/63` passed, `pvp` `32/32` passed (`124/124` checks, `0` failures).
