# Goal: OMEN-SOCIAL-001 — Private Match Lobbies, Challenge Codes & Read-Only Spectator Mode

- **Goal ID:** `OMEN-SOCIAL-001`
- **Status:** `Approved / Queued (Wave 9B)`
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

- [ ] Two players can create and join a private Constructed (Bo1/Bo3) or Draft match via room code without touching public matchmaking queues.
- [ ] Spectators receive live authoritative state updates with zero hidden-information leaks (`MatchStateInvariants`) and cannot submit match actions.
- [ ] Additive protobuf messages added without tag reuse (`Scripts/protocol_schema.py --check` passes); Dark Low Fantasy Lobby & Spectator UI visually verified via `xvfb-run -a`.
- [ ] Pass full local verification (`mvn -B -o test`, Client headless suites, `Scripts/run_backend_integration.py --port 0`, Python tests).
