# Goal: OMEN-SERVER-OBS-001 — Structured Server Logging, Health Endpoint & Graceful Shutdown

- **Goal ID:** `OMEN-SERVER-OBS-001`
- **Status:** `Planned` (Wave 5A/5B; P2 server operational reliability)
- **Priority:** `P2`
- **Branch:** `work/omen-server-obs-001`
- **Dependencies:** `OMEN-SERVER-001`
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/game/Draft.java`
  - `Server/src/main/java/com/visitor/game/Player.java`
  - `Server/src/main/java/com/visitor/game/parts/Turns.java`
  - `Server/src/main/java/com/visitor/card/Card.java`
  - `Server/src/main/java/com/visitor/helpers/HelperFunctions.java`
  - `Server/src/test/java/com/visitor/`
  - `goals/OMEN-SERVER-OBS-001.md`
- **Conflicts With (Serialize):** `OMEN-SERVER-001`, `OMEN-ENGINE-004`, `OMEN-EVENT-001` (shared `GameServer.java`/`Draft.java`/`Turns.java`/`Card.java`). Disjoint from `Client/`, `Website/`, `Guides/`, `.github/`.

## Scope & Standing Invariants

Replace all 35 raw `System.out`/`System.err`/`printStackTrace` calls in `Server/src/main/java/` with structured `java.util.logging` (including match/draft IDs), add a lightweight read-only `/health` JSON endpoint (readiness, active matches/drafts, uptime), and wire a `SIGTERM` graceful shutdown hook draining `MatchExecutor` and closing active WebSockets cleanly.

## Acceptance Criteria

- [ ] Zero `System.out`/`System.err`/`printStackTrace` calls remain in `Server/src/main/java/`.
- [ ] `/health` returns HTTP 200 with structured readiness JSON when Jetty is ready.
- [ ] Shutdown hook stops `MatchExecutor` and closes active WebSockets cleanly without hanging.
- [ ] Full impacted Server + Python + `Scripts/run_backend_integration.py --port 0` suites pass locally.
