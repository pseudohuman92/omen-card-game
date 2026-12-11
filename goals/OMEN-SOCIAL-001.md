# Goal: OMEN-SOCIAL-001 — Private Match Lobbies, Challenge Codes & Read-Only Spectator Mode

- **Goal ID:** `OMEN-SOCIAL-001`
- **Status:** `Verified (Ready for Merge)`
- **Priority:** `P3`
- **Branch:** `work/omen-social-001`
- **Dependencies:** `OMEN-SERVER-001` (done), `OMEN-PROTO-002` (done), `OMEN-REVEAL-001` (done)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/MainMenu/`
  - `Client/src/GameBoard/`
  - `Client/tests/`
  - `goals/OMEN-SOCIAL-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/server/`, or `Client/src/GameBoard/`.

## Scope & Standing Invariants

Add ephemeral private match lobbies by short room code (supporting Constructed Bo1/Bo3 and Draft) and read-only spectator mode with zero hidden-information leaks (`MatchStateInvariants.validatePerspectivePrivacy`):
1. **Private Lobbies (`GameServer` + Proto + `MainMenu`):** Create/join/cancel private rooms via short alphanumeric room code with format/Bo3/spectator-allowed settings, without entering public queues.
2. **Read-Only Spectator Mode (`Server` + `GameBoard`):** Allow spectators to join permitted live matches via room/match code; project strictly public + explicitly revealed card state (`MatchStateInvariants`), hiding both players' private hands/decks and blocking all gameplay inputs from spectator sockets.
3. **Verification:** Server unit & privacy tests, `protocol_schema.py --check`, Client headless + `xvfb-run -a` lobby/spectator captures, and `--port 0` integration.

## Acceptance Criteria

- [x] Two players can create and join a private Constructed (Bo1/Bo3) or Draft match via room code without touching public matchmaking queues.
- [x] Spectators receive live authoritative state updates with zero hidden-information leaks (`MatchStateInvariants`) and cannot submit match actions.
- [x] Additive protobuf messages added without tag reuse (`Scripts/protocol_schema.py --check` passes); Dark Low Fantasy Lobby & Spectator UI visually verified via `xvfb-run -a`.
- [x] Pass full local verification (`mvn -B -o test`, Client headless suites, `Scripts/run_backend_integration.py --port 0`, Python tests).

## Verification Log (2026-12-11)

- `python3 Scripts/protocol_schema.py --generate && python3 Scripts/protocol_schema.py --check` — PASS (`schema_rc=0`, `4/4` protocol tests).
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --test com.visitor.server.PrivateLobbyAndSpectatorTest --root /tmp/omen-wt/omen-social-001` — PASS (`22/22`, 0 failures, 0 errors).
- `python3 .agents/scripts/goal_ctl.py verify OMEN-SOCIAL-001 --cwd /tmp/omen-wt/omen-social-001` — PASS:
  - Protocol: `4/4` passed (`schema_rc=0`)
  - Server (`mvn -B -o test`): `1,601/1,601` passed (`0` failures, `0` errors, `0` skipped)
  - Client headless (all 11 suites): `regression`, `menu_and_assets` (176 checks incl. 45 `suite_social_lobby.gd` assertions, 0 failures), `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls` — all PASS
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python --root /tmp/omen-wt/omen-social-001` — PASS (`90/90`, 0 failures, 0 errors).
- `python3 Scripts/run_backend_integration.py --root /tmp/omen-wt/omen-social-001 --report /tmp/omen-social-integration-report.json --port 0 --scenario full` — PASS (`import=passed, server=passed, checks=146, failures=0`, including live `_private_lobby_and_spectator_smoke`).
- `xvfb-run -a godot --rendering-driver opengl3 --resolution 1920x1080 --path Client res://tests/social_ui_visual_check.tscn` — PASS (`OMEN_SOCIAL_VISUAL_CAPTURE_OK`); locally inspected all 5 captures (`social_main_menu.png`, `social_create_modal.png`, `social_waiting_room.png`, `social_spectate_tab.png`, `social_spectator_board.png`).

