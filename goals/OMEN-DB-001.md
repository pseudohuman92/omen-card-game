# Goal: OMEN-DB-001 — DynamoDB Persistence for Profiles, Match Logs & Persistent Data

- **Goal ID:** `OMEN-DB-001`
- **Status:** `Done — Ready for Merge` (2026-12-11; Phase 1 design + Phase 2 implementation complete, all `D1`–`D4` Option A implemented & verified offline)
- **Priority:** `P2`
- **Branch:** `work/omen-db-001`
- **Dependencies:** `OMEN-ENGINE-002` (done, `ed1b81f`), `OMEN-SERVER-OBS-001` (done, `b6d5350`), `OMEN-SEC-001` (done, `fcca3ca`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/DYNAMODB_PERSISTENCE_DESIGN.md`
  - `Server/pom.xml` *(Phase 2 only)*
  - `Server/src/main/java/com/visitor/persistence/` *(Phase 2 only)*
  - `Server/src/main/java/com/visitor/server/` *(Phase 2 only)*
  - `Server/src/test/java/com/visitor/` *(Phase 2 only)*
  - `goals/OMEN-DB-001.md`
- **Conflicts With (Serialize in Phase 2):** Any goal editing `Server/pom.xml` or `Server/src/main/java/com/visitor/server/` (`OMEN-SEC-001`, `OMEN-NET-001`, `OMEN-INFRA-001`).
- **Hard AWS Safety Boundary (`AGENTS.md` §5):** NEVER alter live AWS/IAM/firewall resources, create cloud tables, or expose credentials/secrets. All local development and automated testing MUST work offline with a clean `InMemory` / local-endpoint fallback (`OMEN_DB_BACKEND=memory|dynamodb`, `OMEN_DYNAMODB_ENDPOINT` for local testing).

## Scope & Standing Invariants

Add pluggable Amazon DynamoDB persistence for OMEN user profiles, saved decks, match logs (`MatchReplayLog` / match summaries), session/auth records, and other persistent server state behind a clean repository abstraction:
1. **Phase 1 — Persistence Audit & DynamoDB Schema Design Gate (`Guides/docs/DYNAMODB_PERSISTENCE_DESIGN.md`):**
   - Audit every currently ephemeral/in-memory server state surface (profiles, saved decks, tutorial progress, match history & `MatchRecorder` replay logs, session tokens from `OMEN-SEC-001`).
   - Escalate concrete design decisions with options & recommendations before adding dependencies or mutating `Server/`:
     1. **Table Topology:** Single-table design (`PK`/`SK` + GSIs) vs. separate domain tables (`omen_profiles`, `omen_decks`, `omen_matches`, `omen_sessions`).
     2. **Match Replay Log Storage (>400 KB DynamoDB item limit):** Gzipped/chunked DynamoDB items with TTL vs. metadata in DynamoDB + optional S3/blob pointer for full replay payloads.
     3. **SDK & Offline Mode:** AWS SDK for Java v2 (`software.amazon.awssdk:dynamodb`) with `OMEN_DB_BACKEND=memory` default for offline local tests/dev and `OMEN_DYNAMODB_ENDPOINT` override for DynamoDB Local.
     4. **Write Path & Latency:** Async non-blocking match-log persistence off `MatchExecutor` thread vs. synchronous writes on profile/deck mutations.
2. **Phase 2 (Post-Approval):** Implement repository interfaces, `InMemory` default implementation, DynamoDB implementation, server wiring (including `/health` DB readiness & graceful flush on `SIGTERM`), and comprehensive unit/mocked-client tests without requiring live AWS credentials.

## Phase 1 Summary & Approved Rulings (`D1`–`D4` Option A, 2026-12-11)

Delivered [`Guides/docs/DYNAMODB_PERSISTENCE_DESIGN.md`](../Guides/docs/DYNAMODB_PERSISTENCE_DESIGN.md) and implemented all four user-approved decisions in Phase 2:
- **D1 (Option A):** 4 separate On-Demand domain tables (`<prefix>profiles`, `<prefix>decks`, `<prefix>matches`, `<prefix>sessions`, configurable `OMEN_DYNAMODB_TABLE_PREFIX`, default `omen_`).
- **D2 (Option A):** DynamoDB `MatchSummary` (`SK=SUMMARY`, 180d TTL + `PLAYER#<id>`/`MATCH#<endedAtMs>#<matchId>` descending history index) + Gzipped native Binary (`B`) `<= 256 KB` chunked replay items (`SK=REPLAY#0001..NNNN`, 30d TTL) + pluggable `ReplayBlobStore` seam (`DynamoDbReplayBlobStore`).
- **D3 (Option A):** AWS SDK for Java v2 (`software.amazon.awssdk:dynamodb:2.29.52` + `url-connection-client`) + `OMEN_DB_BACKEND=memory` offline default + constructor-injected `DynamoDbClient` & `OMEN_DYNAMODB_ENDPOINT` override + zero hardcoded credentials (`DefaultCredentialsProvider`; loopback-only local credentials).
- **D4 (Option A):** Synchronous writes for profile/deck/session mutations (with 5-min throttled session TTL touch & restart hydration in `SessionRegistry`) + bounded non-blocking `AsyncMatchLogWriter` off `MatchExecutor` drained/flushed on `SIGTERM` in `GameServer.shutdown(...)` + TTL-cached non-sensitive `/health` readiness (`persistenceBackend`, `persistenceReady`, `degraded` on DB outage).

## Acceptance Criteria

- [x] **Phase 1:** Deliver `Guides/docs/DYNAMODB_PERSISTENCE_DESIGN.md` auditing all persistent data surfaces and escalating table schema, replay-size handling, SDK/offline mode, and write-path decisions for explicit user sign-off.
- [x] **Phase 2:** Implement repository abstraction (`ProfileRepository`, `DeckRepository`, `MatchLogRepository`, `SessionRepository`, `ReplayBlobStore`) with both offline `InMemory` default and AWS SDK v2 DynamoDB backend (configurable via environment variables; zero hardcoded credentials).
- [x] Wire non-blocking match-log persistence and graceful shutdown flush without regressing `MatchExecutor` serialization or `/health`.
- [x] Pass full local verification (`mvn -B -o test`, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests) with zero live AWS dependencies.

## Local Verification Log

- **Phase 1 (2026-12-11):** `python3 -B -W error -m unittest discover -s Scripts -v` — `77/77` passed (1.995s).
- **Phase 2 (2026-12-11):**
  - `mvn -B -o test -Dtest=DynamoDbPersistenceTest,ServerObservabilityTest,EndpointSecurityAndAuthTest` — `38/38` passed (22/22 `DynamoDbPersistenceTest`, 9/9 `EndpointSecurityAndAuthTest`, 7/7 `ServerObservabilityTest`).
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-db-001` (`mvn -B -o test`, strictly offline) — `1454/1454` passed, 0 failures, 0 errors, 0 skipped (133.8s).
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration --root /tmp/omen-wt/omen-db-001` (`--port 0`) — `120/120` checks passed, 0 failures (314.6s).
  - `python3 -B -W error -m unittest discover -s Scripts -v` — `77/77` passed (8.051s).
