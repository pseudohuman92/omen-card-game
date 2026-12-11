# Goal: OMEN-RUNS-001 — 7-Win / 3-Loss Tournament Runs (Constructed & Draft)

- **Goal ID:** `OMEN-RUNS-001`
- **Status:** `Completed (Pending Merge — Wave 9B)` (rules approved by user 2026-12-11: **RUN-1B** allow editing Draft Run deck between matches using cards from the same 40-card drafted pool; Constructed Run deck stays locked)
- **Priority:** `P2`
- **Branch:** `work/omen-runs-001`
- **Dependencies:** `OMEN-SEC-001`, `OMEN-DB-001`, `OMEN-RANK-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/TOURNAMENT_RUNS_DESIGN.md`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/persistence/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/MainMenu/`
  - `Client/src/Draft/`
  - `Client/src/DeckBuilder/`
  - `Client/src/Runs/`
  - `Client/tests/`
  - `Scripts/test_impact.py`
  - `Scripts/test_test_impact.py`
  - `goals/OMEN-RUNS-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/server/`, or `Server/src/main/java/com/visitor/persistence/`.

## Scope & Standing Invariants

Implement persistent, server-authoritative **7-Win or 3-Loss Tournament Runs** for both **Constructed** and **Draft** play:
1. **Run Lifecycle & Persistence (`Server/` + `OMEN-DB-001`):**
   - **Constructed Run:** Player submits a legal Constructed deck (≥45 cards, ≤3 copies, valid set legality); deck locks for the duration of the run.
   - **Draft Run (`RUN-1B`):** Player completes a 40-card draft and builds a 30–40 card deck via `DeckBuilder` draft mode; between-match active deck edits are allowed strictly from that same immutable 40-card drafted pool (rejected while queued or in-match).
   - Track `wins` (0–7), `losses` (0–3), `status` (`ACTIVE`, `COMPLETED_TROPHY`, `ELIMINATED`, `RESIGNED`), `activeDeck`, `draftPool`, and `matchIds` durably via `OMEN-DB-001` (`InMemory` + `DynamoDB` `<prefix>runs` table with optimistic version checks) so players can log out and resume their active run later.
   - Run ends automatically at **7 wins** (Trophy) or **3 losses** (Eliminated), or on explicit **Resign Run**.
2. **Record-Based Run Matchmaking (`GameServer`):**
   - Match active Constructed Run players against Constructed Run players (and Draft Run vs. Draft Run), prioritizing identical or near-identical `(wins - losses)` record and widening smoothly over wait time.
   - Authoritative server updates run W/L atomically on match end (preventing duplicate result recording or active-run deck tampering).
3. **Additive Protocol & Client Run Tracker UI (`Proto` + `Client/`):**
   - Add additive protobuf messages (`StartRun`, `QueueRunMatch`, `CancelRunQueue`, `ResignRun`, `GetActiveRuns`, `UpdateDraftRunDeck`, `RunStateUpdate`, `ActiveRunsResponse`, `LoginResponse.activeRuns`, `NewGame.runId`/`runFormat`, `GameEnd.runUpdate` — never reuse tags; regenerate GDScript via `Scripts/protocol_schema.py --generate`).
   - Build a Dark Low Fantasy **Tournament Run** screen (`Client/src/Runs/`, linked from `MainMenu` and post-draft `DeckBuilder`) showing 7-win / 3-loss pip indicators, locked/editable deck list, `Play Next Match`, `Edit Draft Deck` & `Resign Run` actions, and a Trophy / Elimination completion summary modal (`xvfb-run -a` verified).

## Acceptance Criteria

- [x] Server-authoritative 7-win / 3-loss run lifecycle for Constructed & Draft persisted via `OMEN-DB-001` (resume across reconnects, automatic termination at 7W or 3L, early resign, record-based matchmaking).
- [x] Additive protobuf messages added without tag reuse (`Scripts/protocol_schema.py --check` passes).
- [x] Godot Run Tracker & Trophy/Elimination summary UI implemented and visually verified via `xvfb-run -a` captures inspected locally.
- [x] Pass full local verification (`mvn -B -o test`, `Client/` headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).

## Verification Summary (2026-12-11)

- `python3 .agents/scripts/goal_ctl.py verify OMEN-RUNS-001 --cwd /tmp/omen-wt/omen-runs-001`:
  - `python(test_*.py)` — **78 / 78 PASS** (0 failures, 0 errors, 0 skipped)
  - `protocol` (`Scripts/protocol_schema.py --check` + `test_protocol_schema.py`) — **4 / 4 PASS** (`schema_rc=0`, zero tag reuse, GDScript bindings synced)
  - `server` (`mvn -B -o test`) — **1,520 / 1,520 PASS** (0 failures, 0 errors, 0 skipped; incl. 22 new `TournamentRunsTest` tests covering Constructed/Draft lifecycles, `RUN-1B` edits, matchmaking, atomic idempotent settlement, reconnect/restart resume, wire bounds, and DynamoDB optimistic locking)
  - `client` (headless, all 11 suites) — **11 / 11 PASS** (incl. `suite_tournament_runs.gd` and post-draft `StartDraftRun` assertions)
  - `integration:full` (`Scripts/run_backend_integration.py --port 0`) — **130 / 130 PASS** (0 failures; incl. 10 live Jetty + Godot WebSocket `_tournament_run_smoke` assertions)
- `OMEN_RUNS_SHOTS_DIR=/tmp/omen-runs-screenshots timeout 45s xvfb-run -a -s "-screen 0 1920x1080x24" godot --path Client --rendering-driver opengl3 res://tests/runs_ui_visual_check.tscn` — **PASS** (`main_menu_runs_button.png`, `runs_constructed_active.png`, `runs_draft_active_run1b.png`, `runs_trophy_modal.png`, `runs_eliminated_modal.png` visually inspected locally: Dark Low Fantasy styling, faction accent bars & cost badges, 7W/3L pips, zero clipping/overlap)
