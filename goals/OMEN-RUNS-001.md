# Goal: OMEN-RUNS-001 — 7-Win / 3-Loss Tournament Runs (Constructed & Draft)

- **Goal ID:** `OMEN-RUNS-001`
- **Status:** `Approved / Queued (Wave 9A)` (rules approved by user 2026-12-11: **RUN-1B** allow editing Draft Run deck between matches using cards from the same 40-card drafted pool; Constructed Run deck stays locked)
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
  - `goals/OMEN-RUNS-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/server/`, or `Server/src/main/java/com/visitor/persistence/`.

## Scope & Standing Invariants

Implement persistent, server-authoritative **7-Win or 3-Loss Tournament Runs** for both **Constructed** and **Draft** play:
1. **Run Lifecycle & Persistence (`Server/` + `OMEN-DB-001`):**
   - **Constructed Run:** Player submits a legal Constructed deck (≥45 cards, ≤3 copies, valid set legality); deck locks for the duration of the run.
   - **Draft Run:** Player completes a draft and builds a 30–40 card deck via `DeckBuilder` draft mode; deck locks for the duration of the run (optionally allowing between-match edits from the same drafted pool if desired — preserve pool legality).
   - Track `wins` (0–7), `losses` (0–3), `status` (`ACTIVE`, `COMPLETED_TROPHY`, `ELIMINATED`, `RESIGNED`), `lockedDeck`, and `matchIds` durably via `OMEN-DB-001` so players can log out and resume their active run later.
   - Run ends automatically at **7 wins** (Trophy) or **3 losses** (Eliminated), or on explicit **Resign Run**.
2. **Record-Based Run Matchmaking (`GameServer`):**
   - Match active Constructed Run players against Constructed Run players (and Draft Run vs. Draft Run), prioritizing identical or near-identical `(wins - losses)` record and widening smoothly over wait time.
   - Authoritative server updates run W/L atomically on match end (preventing duplicate result recording or active-run deck tampering).
3. **Additive Protocol & Client Run Tracker UI (`Proto` + `Client/`):**
   - Add additive protobuf messages (`StartRun`, `QueueRunMatch`, `ResignRun`, `GetActiveRuns`, `RunStateUpdate` — never reuse tags; regenerate GDScript via `Scripts/protocol_schema.py --generate`).
   - Build a Dark Low Fantasy **Tournament Run** screen (`Client/src/Runs/`, linked from `MainMenu` and post-draft `DeckBuilder`) showing 7-win / 3-loss pip indicators, locked deck list, `Play Next Match` & `Resign Run` actions, and a Trophy / Elimination completion summary modal (`xvfb-run -a` verified).

## Acceptance Criteria

- [ ] Server-authoritative 7-win / 3-loss run lifecycle for Constructed & Draft persisted via `OMEN-DB-001` (resume across reconnects, automatic termination at 7W or 3L, early resign, record-based matchmaking).
- [ ] Additive protobuf messages added without tag reuse (`Scripts/protocol_schema.py --check` passes).
- [ ] Godot Run Tracker & Trophy/Elimination summary UI implemented and visually verified via `xvfb-run -a` captures inspected locally.
- [ ] Pass full local verification (`mvn -B -o test`, `Client/` headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).
