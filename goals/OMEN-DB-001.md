# Goal: OMEN-DB-001 — DynamoDB Persistence for Profiles, Match Logs & Persistent Data

- **Goal ID:** `OMEN-DB-001`
- **Status:** `In Progress — Phase 2` (user approved all 4 recommendations `D1`–`D4` Option A 2026-12-11: 4 separate On-Demand domain tables, Gzipped 256 KB binary chunked replays w/ 30d TTL + `ReplayBlobStore` seam, AWS SDK v2 `dynamodb` + `url-connection-client` w/ `memory` offline default, sync profile/deck/session + bounded `AsyncMatchLogWriter` flushed on `SIGTERM`)
- **Priority:** `P2`
- **Branch:** `work/omen-db-001`
- **Dependencies:** `OMEN-ENGINE-002` (done, `ed1b81f`), `OMEN-SERVER-OBS-001` (done, `b6d5350`), `OMEN-SEC-001` (player identity & session model)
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

## Phase 1 Summary & User Sign-Off Gate (`D1`–`D4`)

Delivered [`Guides/docs/DYNAMODB_PERSISTENCE_DESIGN.md`](../Guides/docs/DYNAMODB_PERSISTENCE_DESIGN.md) (read-only audit; zero `Server/`, `Client/`, `Scripts/`, or live AWS edits):
- **Audited Persistent Surfaces:** `PlayerProfile` (incl. tutorial chapter completion & match stats), `SavedDeck` (currently client-local `user://*.deck`), `MatchSummary` (currently discarded in `GameServer.removeGame`), `MatchReplayPayload` (`MatchRecorder` local JSONL, 1.5–6 MB raw / 150–600 KB Gzipped), and `SessionRecord` (`OMEN-SEC-001` `D1` 256-bit tokens keyed by `SHA-256` hash, 24h TTL), separated from ephemeral runtime state (`Game`/`MatchExecutor`, `Draft`, active `TutorialSession`, queues, sockets).
- **Design Decisions Escalated for Explicit User Approval before Phase 2:**
  - **D1 — Table Topology:** Recommend **Option A** — Separate domain tables (`omen_profiles`, `omen_decks`, `omen_matches`, `omen_sessions`, `PAY_PER_REQUEST`) vs. Option B (single-table `omen_data`).
  - **D2 — Match Replay Size (>400 KB):** Recommend **Option A** — DynamoDB `MatchSummary` + Gzip native Binary (`B`) 256 KB chunked items (30d TTL) + pluggable `ReplayBlobStore` seam vs. Option B (mandatory S3 offload) or Option C (summary-only / local disk).
  - **D3 — AWS SDK & Offline Testing:** Recommend **Option A** — AWS SDK v2 (`software.amazon.awssdk:dynamodb` + `url-connection-client`) + `OMEN_DB_BACKEND=memory` default + constructor-injected `DynamoDbClient` for offline unit tests + `OMEN_DYNAMODB_ENDPOINT` for DynamoDB Local vs. Option B (`dynamodb-enhanced`) or Option C (raw SigV4).
  - **D4 — Write Path & Consistency:** Recommend **Option A** — Hybrid synchronous writes for profile/deck/session mutations + bounded `AsyncMatchLogWriter` off `MatchExecutor` drained/flushed on `SIGTERM` vs. Option B (synchronous all-around) or Option C (write-behind everywhere).

## Acceptance Criteria

- [x] **Phase 1:** Deliver `Guides/docs/DYNAMODB_PERSISTENCE_DESIGN.md` auditing all persistent data surfaces and escalating table schema, replay-size handling, SDK/offline mode, and write-path decisions for explicit user sign-off.
- [ ] **Phase 2:** Implement repository abstraction (`ProfileRepository`, `DeckRepository`, `MatchLogRepository`, `SessionRepository`) with both offline `InMemory` default and AWS SDK v2 DynamoDB backend (configurable via environment variables; zero hardcoded credentials).
- [ ] Wire non-blocking match-log persistence and graceful shutdown flush without regressing `MatchExecutor` serialization or `/health`.
- [ ] Pass full local verification (`mvn -B -o test`, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests) with zero live AWS dependencies.

## Local Verification Log

- **Phase 1 (2026-12-11):** `python3 -B -W error -m unittest discover -s Scripts -v` — `77/77` passed (1.995s).
