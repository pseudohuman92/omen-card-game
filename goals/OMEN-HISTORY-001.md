# Goal: OMEN-HISTORY-001 — Cloud Decks, Player Profile Stats, Match History & Replay Viewer

- **Goal ID:** `OMEN-HISTORY-001`
- **Status:** `Approved / Queued (Wave 12E — P1 Cloud Decks, Profile Stats & Replays)` (approved by user 2026-12-11)
- **Priority:** `P1`
- **Branch:** `work/omen-history-001`
- **Dependencies:** `OMEN-DB-001` (done), `OMEN-BO3-001` (done), `OMEN-DECK-UX-001` (done), `OMEN-AUTH-UI-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/persistence/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/DeckBuilder/`
  - `Client/src/DeckSelect/`
  - `Client/src/Profile/`
  - `Client/src/Replay/`
  - `Client/src/MainMenu/`
  - `Client/src/GameBoard/`
  - `Client/tests/`
  - `goals/OMEN-HISTORY-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/` or `Server/src/main/java/com/visitor/{server,persistence}/`.

## Scope & Standing Invariants

Activate dormant `OMEN-DB-001` repositories (`DeckRepository`, `MatchLogRepository`, `PlayerProfileRecord` W/L counters) end-to-end:
1. **Per-Game Bo3 Replay Persistence:** Assign unique `matchId` per game inside `Bo3Series` linked by `seriesId`, calling `enqueueCompletedMatchLog` on every Bo3 game (zero lost Game 1/2 replays, zero orphan `.jsonl` files) and bounding `completedBo3Series`.
2. **Cloud Deck Sync:** Additive proto (`ListDecks`, `SaveDeck`, `DeleteDeck`) exposing `DeckRepository` (including 15-card Bo3 sideboards & card variants) inside `DeckBuilder` and `DeckSelect` (`OMEN-DECK-UX-001`) with seamless offline fallback.
3. **Player Profile, Match History & Interactive Replay Viewer:** Additive proto (`GetPlayerProfile`, `GetMatchHistory`, `GetMatchReplay`) + Dark Low Fantasy `Client/src/Profile/` (W/L stats, faction winrates, Run trophies, recent matches) and read-only `Client/src/Replay/` viewer (step-forward, turn jump, play/pause speed, fog-of-war perspective toggle).

## Acceptance Criteria

- [x] Cloud decks (with Bo3 sideboards) sync cleanly via `DeckRepository` across reconnects/devices with offline fallback.
- [x] Every Bo1 and Bo3 game persists its own unique replay + summary in `MatchLogRepository` and updates `PlayerProfileRecord` W/L counters accurately.
- [x] Profile, Match History, and Interactive Replay Viewer screens implemented and visually verified via `xvfb-run -a`.
- [x] Pass full Server, Protocol, Client, Integration (`--port 0`), and Python verification suites.

## Local Verification (2026-12-12)

- `python3 Scripts/protocol_schema.py --check` — PASS (5/5 GDScript bindings match authoritative `.proto`)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server` — PASS (`tests=1665, failures=0, errors=0, skipped=0`)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite all` — PASS (`11/11` suites including `suite_history_replay.gd`)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python` — PASS (`tests=120, failures=0, errors=0, skipped=0`)
- `python3 Scripts/run_backend_integration.py --root . --report /tmp/history001_int.json --port 0 --scenario full` — PASS (`checks=146, failures=0`)
- `xvfb-run -a -s "-screen 0 1920x1080x24" godot --path Client --resolution 1920x1080 res://tests/history_replay_visual_check.tscn` — PASS (`HISTORY_REPLAY_VISUAL_CHECK_PASS`; `/tmp/history_profile_check.png` & `/tmp/history_replay_check.png` inspected locally)

