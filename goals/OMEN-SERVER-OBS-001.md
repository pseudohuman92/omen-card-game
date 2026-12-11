# Goal: OMEN-SERVER-OBS-001 — Structured Server Logging, Health Endpoint & Graceful Shutdown

- **Goal ID:** `OMEN-SERVER-OBS-001`
- **Status:** `Ready for Merge` (verified locally on `work/omen-server-obs-001`; Wave 5A/5B P2 server operational reliability)
- **Priority:** `P2`
- **Branch:** `work/omen-server-obs-001`
- **Dependencies:** `OMEN-SERVER-001`
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/game/Draft.java`
  - `Server/src/main/java/com/visitor/game/Player.java`
  - `Server/src/main/java/com/visitor/game/parts/Game.java`
  - `Server/src/main/java/com/visitor/game/parts/Stack.java`
  - `Server/src/main/java/com/visitor/game/parts/Combat.java`
  - `Server/src/main/java/com/visitor/game/parts/Messaging.java`
  - `Server/src/main/java/com/visitor/game/parts/Turns.java`
  - `Server/src/main/java/com/visitor/card/Card.java`
  - `Server/src/main/java/com/visitor/helpers/HelperFunctions.java`
  - `Server/src/test/java/com/visitor/`
  - `goals/OMEN-SERVER-OBS-001.md`
- **Conflicts With (Serialize):** `OMEN-SERVER-001`, `OMEN-ENGINE-004`, `OMEN-EVENT-001` (shared `GameServer.java`/`Draft.java`/`Turns.java`/`Card.java`). Disjoint from `Client/`, `Website/`, `Guides/`, `.github/`.

## Scope & Standing Invariants

Replace all raw `System.out`/`System.err`/`printStackTrace` calls in `Server/src/main/java/` with structured `java.util.logging` (including match/draft IDs), add a lightweight read-only `/health` JSON endpoint (readiness, active matches/drafts, uptime), and wire a `SIGTERM` graceful shutdown hook draining `MatchExecutor` and closing active WebSockets cleanly.

## Acceptance Criteria

- [x] Zero `System.out`/`System.err`/`printStackTrace` calls remain in `Server/src/main/java/`.
- [x] `/health` returns HTTP 200 with structured readiness JSON when Jetty is ready.
- [x] Shutdown hook stops `MatchExecutor` and closes active WebSockets cleanly without hanging.
- [x] Full impacted Server + Python + `Scripts/run_backend_integration.py --port 0` suites pass locally.

## Implementation Summary

- **Structured `java.util.logging`:** Added `ServerLogging` (single-line UTC `StructuredFormatter`, `visitor.log.level` configuration, `java.util.logging.config.file` override support) and replaced all raw `System.out`/`System.err`/`printStackTrace`/static `out.println` calls across `Server/src/main/java/` with structured `Logger` calls carrying `matchId`/`draftId`/`player` context.
- **Read-Only `/health` Endpoint:** Added `@WebServlet("/health")` `HealthServlet` + pure `HealthHandler` returning HTTP 200 (`status="ok"`, `ready=true`) when ready and HTTP 503 (`status="shutting_down"`, `ready=false`) during shutdown, with `activeMatches`, `activeDrafts`, `activeConnections`, `uptimeSeconds`, `startedAtEpochMs`, and `Cache-Control: no-store`.
- **Graceful Shutdown & `SIGTERM` Hook:** Added `@WebListener` `ServerLifecycleListener`, `GameServer.installShutdownHook()` / `uninstallShutdownHook()` / `shutdown(timeoutMillis)` (`ShutdownReport`), synchronous `closeImmediately()` / `closeForShutdown()` WebSocket closure (`GOING_AWAY`), and `MatchExecutor` draining (`Game.awaitExecutorTermination`, `Draft.awaitExecutorTermination`).
- **Consolidated Regressions:** Added `ServerObservabilityTest` (7 tests covering zero raw logging source scan, formatter/level config, `/health` 200/503 JSON, blocked `MatchExecutor` draining + WebSocket closure, shutdown hook + `ServerLifecycleListener`, and `GOING_AWAY` close reasons).

## Local Verification

- `rg -n "System\.(out|err)|printStackTrace" Server/src/main/java/` -> **0 matches**
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-server-obs-001` -> **PASS** (`tests=1369`, `failures=0`, `errors=0`, `skipped=0`, `43.4s`)
- `python3 -B -W error -m unittest discover -s Scripts -v` -> **PASS** (`77 tests`, `OK`, `1.836s`)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration --root /tmp/omen-wt/omen-server-obs-001` -> **PASS** (`suite=integration:full`, `checks=120`, `failures=0`, `296.8s`)
- Live Jetty `/health` + `SIGTERM` smoke check (`mvn -B -o jetty:run` on ephemeral loopback port) -> **PASS** (`HTTP 200`, `status="ok"`, `ready=true`, `SIGTERM` clean exit in `0.92s`)
