# OMEN DynamoDB Persistence Audit & Architecture Design (`OMEN-DB-001`)

**Status:** Phase 1 Complete — **Awaiting Explicit User Sign-Off on Design Decisions `D1`–`D4` before Phase 2 Implementation**
**Date:** 2026-12-11
**Scope:** Full read-only persistence audit of all in-memory and local-disk server/client state surfaces (`Server/src/main/java/com/visitor/server/`, `Server/src/main/java/com/visitor/game/`), alignment with `OMEN-SEC-001` (`D1`–`D5`) session identity, repository architecture, and DynamoDB schema/operational design gate.
**Base Revision:** `2ead17b2a3e1` (`work/omen-db-001`)

---

## 1. Executive Summary

Today, the OMEN Java server (`com.visitor.server.GameServer`) is **100% ephemeral in-memory** except for local-disk JSONL match replay files written by `MatchRecorder` under `match-logs/`. Player profiles do not exist server-side, saved decks and tutorial progress live solely in client-local Godot `user://` files (lost on browser cache clear or across devices), completed match history (`Game.history`) is discarded on `GameServer.removeGame(...)`, and the upcoming `OMEN-SEC-001` session tokens (`D1`) default to in-memory `SessionRegistry` storage that resets on every server restart.

This Phase 1 design introduces a **pluggable repository layer** (`com.visitor.persistence`) behind four focused interfaces — `ProfileRepository`, `DeckRepository`, `MatchLogRepository`, and `SessionRepository` — supporting:
- **`OMEN_DB_BACKEND=memory` (default):** Zero-dependency, 100% offline in-memory backend for local development, `mvn -B -o test`, and `Scripts/run_backend_integration.py --port 0`.
- **`OMEN_DB_BACKEND=dynamodb`:** Amazon DynamoDB backend via AWS SDK for Java v2 with optional `OMEN_DYNAMODB_ENDPOINT` override for DynamoDB Local, zero hardcoded credentials, non-blocking async match-log persistence off `MatchExecutor`, cached `/health` readiness reporting, and graceful `SIGTERM` drain/flush.

Per `AGENTS.md` §2 & §5, **no production code (`Server/`, `Client/`, `Scripts/`) or live AWS resources are modified in Phase 1**. Phase 2 implementation is gated on explicit user sign-off on **Design Decisions `D1`–`D4`** (§5).

---

## 2. Full Persistence Surface Inventory

### 2.1 Durable Persistent Entities (Target for `com.visitor.persistence`)

| Entity | Current State & Source Citations | Primary Access Patterns | Est. Item Size | Read / Write Frequency | Retention / TTL |
|---|---|---|---|---|---|
| **Player Profile** (`PlayerProfile`) | **Absent server-side.** `GameServer.playerConnections` (`GameServer.java:65`) keys sockets by raw `username`. Tutorial progress is client-local only (`Client/src/Tutorial/TutorialProgress.gd:7`, `user://tutorial_progress.cfg`). Aligns with `OMEN-SEC-001` `D1` server-assigned `sessionId` (UUID) + sanitized `displayName` (1–32 chars). | 1. `Get` by `playerId` on authenticated `/profiles` connect.<br>2. `Upsert` on first login or `displayName` update.<br>3. Atomic `Update` (`matchesPlayed`, `matchesWon`, `matchesLost`) on match completion.<br>4. `Update` `tutorialCompletedChapters` set + `tutorialComplete` flag on chapter/tutorial finish (`TutorialSession.java:92-136`). | **0.5 – 1.5 KB** | 1 read on login; 1 atomic write per completed match or tutorial chapter. | **No TTL** for registered/active profiles (optional 180-day sliding TTL for unlinked guest profiles if desired later). |
| **Saved Decks** (`SavedDeck`) | **Client-local only** (`Client/src/DeckBuilder/Buttons.gd:23`, `user://<name>.deck`). Submitted inline on every `JoinQueue` (`ClientMessages.proto:8-14`, validated by `Deck.validateConstructedDecklist`, capped at `<= 120` entries per `OMEN-SEC-001` `D5`). | 1. `Query` all decks by `playerId` on lobby/deck-builder load.<br>2. `Get` single deck by `(playerId, deckId)`.<br>3. `Put` (create/update) deck after server-side format/legality validation.<br>4. `Delete` by `(playerId, deckId)`. | **1 – 3 KB** (60–120 set-qualified card IDs e.g. `base.CardName`, metadata). | Low (lobby load + explicit DeckBuilder save/delete). | **No TTL** (follows owning profile lifecycle). |
| **Match Summary / History** (`MatchSummary`) | **Discarded on match end.** `Base.history` (`Base.java:33`) is populated during play and passed to `GameServer.removeGame(UUID gameID, Arraylist<String> history)` (`Messaging.java:526`, `GameServer.java:903-911`), which ignores `history`. Legacy stub `//static MetricsDb metricsDb` (`GameServer.java:64`). | 1. `Put` once post-match (async off `MatchExecutor`) with `matchId`, `gameType`, `matchSeed`, `startedAtEpochMs`, `endedAtEpochMs`, `turnCount`, `winnerPlayerId`, `endReason` (`GameEndReason`), players/seats/deck hashes, and replay pointer.<br>2. `Get` by `matchId`.<br>3. `Query` recent matches by `playerId` ordered by `endedAtEpochMs DESC` (limit 20–50). | **1.5 – 4 KB** per match summary (+ ~0.4 KB per player-index entry if separate). | 1 write per completed match; low-frequency history reads. | **180 days** (DynamoDB TTL `expiresAtEpochSec`), or **No TTL** for compact summaries. |
| **Match Replay Log** (`MatchReplayPayload`) | **Local disk only.** `MatchRecorder` (`MatchRecorder.java:28-198`) writes unredacted JSONL to `visitor.match.log.dir` (`match-logs/<utc>-<matchId>.jsonl`) synchronously on the `MatchExecutor` thread (`Messaging.java:517-518,537`, `Base.java:383,389`). Lost on EC2 instance rebuild; unindexed. | 1. `Put` once **after** terminal `gameEnd` settlement (async off `MatchExecutor`).<br>2. Rare `Get` by `matchId` for post-match replay viewer or bug diagnostics.<br>**Privacy Invariant:** Unredacted hands & ordered decks (`MatchRecorder.java:25-26`, `Guides/docs/MATCH_REPLAY_LOG.md:12`) MUST NEVER be persisted or readable while a match is in progress. | **1.5 – 6 MB raw JSONL** (~30–60 KB/snapshot × 40–100 snapshots); **150 – 600 KB Gzipped** (frequently **> 400 KB** DynamoDB item limit; see **`D2`**). | 1 write batch per completed recorded match; rare reads. | **30 days** DynamoDB TTL (`expiresAtEpochSec`). |
| **Auth / Session Records** (`SessionRecord`) | **Designed in `OMEN-SEC-001` `D1`–`D5`** (in-memory `SessionRegistry`). Server issues `256-bit` `SecureRandom` Base64URL `session_token` mapped to immutable `sessionId` (UUID), `displayName`, `createdAtEpochMs`, `lastActivityEpochMs`, `expiresAtEpochSec` (24h sliding TTL). | 1. `Get` by `tokenHash = SHA-256(session_token)` on WebSocket `Authenticate` handshake.<br>2. `Put` on new guest session creation.<br>3. Throttled `Update` sliding `expiresAtEpochSec` (at most once per 5 min per session to prevent write amplification).<br>4. `Delete` on explicit revocation/logout.<br>**Security Invariant:** Never store raw `session_token` at rest; key solely by `SHA-256(session_token)`. | **0.3 – 0.5 KB** | Moderate reads (socket connects/reconnects); low writes (creation + throttled touch). | **24 hours** sliding DynamoDB TTL (`expiresAtEpochSec`). |

### 2.2 Ephemeral Runtime-Only State (Explicitly NOT Persisted to DynamoDB)

The following server state is strictly transient, bound to live JVM threads/sockets, and **must remain in-memory** to preserve `MatchExecutor` serialization and low-latency gameplay:

| Runtime Surface | Source Location | Rationale for Staying In-Memory |
|---|---|---|
| Live `Game` state, `MatchExecutor`, `PendingDecision`, `Clock`, `LiveEventCoordinator`, `Connections` | `GameServer.games` (`GameServer.java:66`), `Base.java:36-79`, `MatchExecutor.java:17-115` | Mutated at sub-millisecond cadence on a single dedicated owner thread (`MatchExecutor`); persisted only as `MatchSummary` + `MatchReplayPayload` upon terminal `gameEnd`. |
| Active `Draft` pods & booster packs | `GameServer.drafts` (`GameServer.java:67`), 30-min idle TTL (`GameServer.java:60`) | Short-lived interactive drafting state; evicts automatically via `evictAbandonedDrafts` (`GameServer.java:366-376`). |
| Active `TutorialSession` step cursor & scripted `Game` | `GameServer.tutorialSessions` / `tutorialEndpoints` (`GameServer.java:68-69`), `TutorialSession.java:14-57`, 15-min idle TTL | Ephemeral chapter session; only durable **chapter/tutorial completion flags** are persisted to `PlayerProfile`. |
| Matchmaking queues (`Bo1ConstructedQueue`, `P2DraftQueue`, `P2DraftGameQueue`) | `GameServer.java:71-73` | Tied directly to live WebSocket connections; cleared on disconnect (`GameServer.java:584-598`) and shutdown. |
| Active WebSocket `Session` handles & unused `chatLog` | `GameServer.playerConnections` (`GameServer.java:65,70`), `GeneralEndpoint.java:35` | Process-local TCP sockets; single-active-session takeover (`OMEN-SEC-001` `D3`) remains in-memory per JVM node. |
| Static card catalog (`HelperFunctions.getCollection()`) | `GeneralEndpoint.java:126` | Immutable compiled Java card definitions. |

---

## 3. Proposed Repository Abstraction & Runtime Architecture

All persistence code in Phase 2 will live under `Server/src/main/java/com/visitor/persistence/` with clean boundaries from `com.visitor.game` and `com.visitor.server`:

### 3.1 Repository Interfaces

```java
package com.visitor.persistence;

public interface ProfileRepository {
    Optional<PlayerProfile> findById(UUID playerId);
    PlayerProfile upsert(PlayerProfile profile);
    void recordMatchOutcome(UUID playerId, boolean won, long completedAtEpochMs);
    void markTutorialChapterCompleted(UUID playerId, String scenarioId, boolean tutorialComplete, long updatedAtEpochMs);
}

public interface DeckRepository {
    List<SavedDeck> listByPlayer(UUID playerId);
    Optional<SavedDeck> findById(UUID playerId, UUID deckId);
    SavedDeck save(SavedDeck deck);
    boolean delete(UUID playerId, UUID deckId);
}

public interface MatchLogRepository {
    void saveMatchSummary(MatchSummary summary);
    Optional<MatchSummary> findMatchSummary(UUID matchId);
    List<MatchSummary> listRecentMatchesForPlayer(UUID playerId, int limit);
    void saveReplay(UUID matchId, byte[] gzippedJsonl, long expiresAtEpochSec);
    Optional<byte[]> loadReplay(UUID matchId);
}

public interface SessionRepository {
    Optional<SessionRecord> findByTokenHash(String sha256HexToken);
    void save(SessionRecord record);
    void touchExpiration(String sha256HexToken, long lastActivityEpochMs, long expiresAtEpochSec);
    void revokeByTokenHash(String sha256HexToken);
}
```

### 3.2 Configuration & Zero-Hardcoded-Credentials Contract

`PersistenceConfig` reads environment variables (with Java system-property fallbacks `-Domen.db.*` for unit tests):

| Env Var | System Property | Default | Purpose |
|---|---|---|---|
| `OMEN_DB_BACKEND` | `omen.db.backend` | `memory` | Selects `memory` (`InMemoryPersistenceProvider`) or `dynamodb` (`DynamoDbPersistenceProvider`). Guarantees offline local dev & `mvn -B -o test`. |
| `OMEN_DYNAMODB_ENDPOINT` | `omen.dynamodb.endpoint` | *(unset)* | Optional endpoint URI (e.g., `http://127.0.0.1:8000`) for DynamoDB Local / LocalStack testing. |
| `OMEN_DYNAMODB_REGION` / `AWS_REGION` | `omen.dynamodb.region` | `us-east-1` | AWS region for `DynamoDbClient`. |
| `OMEN_DYNAMODB_TABLE_PREFIX` | `omen.dynamodb.tablePrefix` | `omen_` | Prefix for domain tables (or single table name if `D1` Option B is chosen). |
| `OMEN_DB_MATCH_QUEUE_CAPACITY` | `omen.db.matchQueueCapacity` | `256` | Bounded queue capacity for `AsyncMatchLogWriter`. |
| `OMEN_DB_REPLAY_TTL_DAYS` | `omen.db.replayTtlDays` | `30` | TTL for stored replay payloads. |

- **Credentials:** Strictly uses AWS SDK v2 `DefaultCredentialsProvider.create()` (EC2 IMDSv2 IAM instance profile in production). Static dummy credentials are permitted **only** when `OMEN_DYNAMODB_ENDPOINT` targets loopback (`localhost` / `127.0.0.1`) during local testing. Zero secrets or AWS keys may ever be committed or logged.

### 3.3 Non-Blocking Match-Log Persistence, `SIGTERM` Drain & `/health` Readiness

1. **Zero `MatchExecutor` Blocking:**
   - During a live match, `MatchRecorder` continues writing its local crash-safe JSONL stream (or an in-memory bounded buffer when disk recording is disabled) without touching DynamoDB.
   - At terminal settlement (`Messaging.gameEnd(...)` -> `GameServer.removeGame(...)`, `Messaging.java:517-527`, `GameServer.java:903-911`), once `MatchRecorder.terminal(...)` and `MatchRecorder.close()` complete, `GameServer` constructs an immutable `MatchSummary` + replay reference and calls `asyncMatchLogWriter.enqueue(...)` in **O(1) non-blocking time**.
   - `AsyncMatchLogWriter` drains a bounded `LinkedBlockingQueue` (default 256 items) on a dedicated daemon worker thread (`omen-db-match-writer`), compresses/chunks the replay JSONL, writes `MatchSummary` + replay chunks to `MatchLogRepository`, and updates human participants' win/loss counters via `ProfileRepository.recordMatchOutcome(...)`.
   - If the queue is saturated or DynamoDB is transiently unreachable, `AsyncMatchLogWriter` logs a structured warning and drops/retries within bounded backoff — **never stalling `MatchExecutor` or active gameplay**.

2. **Graceful `SIGTERM` Drain (`GameServer.shutdown`, `ServerLifecycleListener.contextDestroyed`):**
   - `GameServer.shutdown(long timeoutMillis)` (`GameServer.java:176-269`) already closes sockets and awaits `MatchExecutor` + `Draft` termination before `deadlineNanos`.
   - Phase 2 extends `shutdown(timeoutMillis)` **immediately after** all `MatchExecutor` threads terminate:
     1. Signal `asyncMatchLogWriter.shutdownAndAwait(remainingNanos)` to flush all enqueued match summaries and replays within the remaining timeout budget.
     2. Record `flushedMatchLogs` and `pendingMatchLogs` in `GameServer.ShutdownReport` (`GameServer.java:315-346`).
     3. Close the `PersistenceProvider` (releasing `DynamoDbClient` HTTP connection pools).

3. **`GET /health` Readiness (`HealthHandler.java:17-47`):**
   - `PersistenceProvider.isHealthy()` returns `true` unconditionally for `memory` and performs a **TTL-cached** (e.g., 30-second background/lazy cache) lightweight `DescribeTable` / reachability check for `dynamodb` so `GET /health` never blocks on synchronous DynamoDB RPCs per probe.
   - `HealthHandler.buildHealthJson(...)` adds two non-sensitive fields: `"persistenceBackend":"memory|dynamodb"` and `"persistenceReady":true|false` (respecting `OMEN-SEC-001` `SEC-13`: zero table ARNs, endpoints, regions, or AWS account IDs exposed).
   - `GameServer.isReady()` requires `!isShuttingDown() && persistenceProvider.isHealthy()`.

---

## 4. Candidate DynamoDB Key Schema (Recommended Option A Topology)

If **D1 Option A (Separate Domain Tables)** and **D2 Option A (Gzip Binary Chunked Replays)** are approved:

| Table (`<prefix>` default `omen_`) | Partition Key (`PK`) | Sort Key (`SK`) | GSIs | TTL Attribute | Notes |
|---|---|---|---|---|---|
| `omen_profiles` | `playerId` (`S`, UUID) | *(none)* | *(none)* | *(none)* | Atomic `ADD matchesPlayed :one` / `ADD matchesWon :win` + `ADD tutorialCompletedChapters :set`. |
| `omen_decks` | `playerId` (`S`, UUID) | `deckId` (`S`, UUID) | *(none)* | *(none)* | `Query(playerId)` lists all decks for a player in one call. |
| `omen_matches` | `matchId` (`S`, UUID) | `recordType` (`S`: `SUMMARY` or `REPLAY#0001..NNNN`) | `GSI1`: `playerId` (`S`) / `endedAtEpochMs` (`N`) *(via 1–2 lightweight `PLAYER#<playerId>` index items or dedicated `omen_player_matches` table — see note)* | `expiresAtEpochSec` (`N`) | Summary item (`SK=SUMMARY`, ~2 KB, 180d TTL); Replay chunks (`SK=REPLAY#0001..`, `<= 256 KB` `B` binary, 30d TTL). Player-history lookup items (`PK=PLAYER#<playerId>`, `SK=MATCH#<endedAtMs>#<matchId>`) avoid GSI duplication and support `Query(ScanIndexForward=false, Limit=20)` directly on `omen_matches`! |
| `omen_sessions` | `tokenHash` (`S`, SHA-256 hex) | *(none)* | *(none)* | `expiresAtEpochSec` (`N`) | 24h sliding TTL; stores `sessionId`, `displayName`, `createdAtEpochMs`, `lastActivityEpochMs`. Never stores raw bearer token. |

> **Billing Mode:** All tables use DynamoDB **On-Demand (`PAY_PER_REQUEST`)** capacity — zero idle provisioned cost, zero capacity-planning risk for bursty playtests, and identical unit cost whether split into 4 domain tables or 1 single table.

---

## 5. Mandatory DynamoDB Design Decisions (`D1`–`D4`) — Awaiting User Sign-Off

Per `AGENTS.md` §2 (Mandatory Escalation of Unresolved Design Decisions), **Phase 2 (`Server/pom.xml`, `Server/src/main/java/com/visitor/persistence/`, `Server/src/main/java/com/visitor/server/`) is gated on explicit user approval of `D1`–`D4`**:

### D1 — Table Topology
- **Ambiguity:** Should OMEN store profiles, decks, match summaries/replays, and sessions in separate domain tables or a single overloaded DynamoDB table?
- **Options:**
  1. **Option A (Recommended) — Separate Domain Tables (`omen_profiles`, `omen_decks`, `omen_matches`, `omen_sessions`):**
     - **Pros:** Clean 1:1 mapping to the 4 repositories; independent TTL policies (24h sessions, 30d replays, 180d summaries, permanent profiles/decks); independent backup/PITR, IAM least-privilege, and CloudWatch alarms; straightforward schema evolution and console inspection; **zero extra cost** under DynamoDB On-Demand (`PAY_PER_REQUEST`).
     - **Cons:** 4 tables to provision via IaC (trivial in CloudFormation/Terraform); fetching profile + decks on login takes 2 small parallel calls instead of 1 `Query`.
  2. **Option B — Single-Table Design (`omen_data` with overloaded `PK`/`SK` + `GSI1PK`/`GSI1SK`):**
     - **Pros:** Only 1 table to provision; can fetch `PROFILE` + `DECK#*` in a single `Query`.
     - **Cons:** Couples TTL, PITR, backup retention, and IAM policies across unrelated domains; harder to inspect/debug; higher risk of accidental key-prefix collisions or GSI hot partitions.
- **Recommendation:** **Option A** (Separate Domain Tables under On-Demand billing).

### D2 — Match Replay Log Storage (>400 KB DynamoDB Item Limit)
- **Ambiguity:** `MatchRecorder` writes full `GameStateP` + both ordered decks on every snapshot (`MatchRecorder.java:149-154`), yielding **1.5–6 MB raw JSONL** (~**150–600 KB Gzipped**) per match. Single-item DynamoDB puts will fail whenever a match exceeds DynamoDB's hard **400 KB** item limit.
- **Options:**
  1. **Option A (Recommended) — DynamoDB Match Summary + Gzip Binary Chunked Replay Items (256 KB binary chunks, 30-day TTL) + Pluggable `ReplayBlobStore` Seam:**
     - **Pros:** Stores Gzipped JSONL in native DynamoDB Binary (`B`) attributes (avoiding +33% Base64 overhead) split into `<= 256 KB` chunks (`SK = REPLAY#0001..NNNN`, capped at e.g. 8 chunks = 2 MB compressed ≈ 16–20 MB raw JSONL). Works 100% inside DynamoDB with **zero S3 bucket or extra AWS SDK dependency** in Phase 2, and leaves a clean `ReplayBlobStore` interface to offload oversized replays to S3 later without changing `MatchLogRepository` callers.
     - **Cons:** Multi-item write/read (2–4 WCUs/RCUs per match replay); very long pathological matches above the 8-chunk cap truncate or omit the replay payload while still persisting `MatchSummary`.
  2. **Option B — DynamoDB Match Summary + S3 Object Pointer (`s3://.../replays/<matchId>.jsonl.gz`) for All/Oversized Replays:**
     - **Pros:** Lowest per-GB storage cost at scale; no item-size ceiling.
     - **Cons:** Adds a second AWS service (`software.amazon.awssdk:s3`), S3 bucket + lifecycle policy + IAM permissions, and cross-service consistency handling (orphan S3 objects if DynamoDB write fails).
  3. **Option C — DynamoDB Match Summary Only (Keep Replay JSONL on Local EC2 Disk):**
     - **Pros:** Simplest implementation; zero chunking.
     - **Cons:** Replays remain ephemeral on EC2 rebuild/replacement and unqueryable across instances.
- **Recommendation:** **Option A** (Gzip Binary chunked DynamoDB items with 30-day TTL and a pluggable `ReplayBlobStore` seam for future S3 offload).

### D3 — AWS SDK & Offline Testing Strategy
- **Ambiguity:** Which AWS DynamoDB client library should `Server/pom.xml` adopt, and how do we keep `mvn -B -o test` and local integration tests 100% offline with zero live AWS dependencies?
- **Options:**
  1. **Option A (Recommended) — AWS SDK for Java v2 (`software.amazon.awssdk:dynamodb` + lightweight `url-connection-client`) + `OMEN_DB_BACKEND=memory` Default + Injectable `DynamoDbClient` for Unit Tests:**
     - **Pros:** Active, AWS-supported v2 SDK (compatible with `Server/pom.xml`'s Java 9 target); `url-connection-client` avoids heavy Netty/Apache transitive bloat in the WAR; `OMEN_DB_BACKEND=memory` default guarantees 100% offline `mvn -B -o test` and `Scripts/run_backend_integration.py --port 0`; constructor-injected `DynamoDbClient` enables deterministic offline unit tests verifying exact request shapes, chunking/reassembly, TTLs, and failure handling, plus `OMEN_DYNAMODB_ENDPOINT` support for DynamoDB Local.
     - **Cons:** Adds AWS SDK v2 JARs to the Maven local cache/WAR (~8–12 MB).
  2. **Option B — AWS SDK v2 Enhanced Client (`dynamodb-enhanced`) with Bean Annotations:**
     - **Pros:** Less manual `AttributeValue` mapping.
     - **Cons:** Extra dependency/reflection overhead; awkward fit for binary replay chunking and atomic counter `UpdateExpression`s.
  3. **Option C — Custom SigV4 HTTP Client (No AWS SDK):**
     - **Pros:** Zero external dependencies.
     - **Cons:** Must hand-roll SigV4 signing, IMDSv2 credential refresh, retries, and DynamoDB wire marshalling — high security and reliability risk.
- **Recommendation:** **Option A** (AWS SDK v2 `dynamodb` + `url-connection-client`, `memory` default, injectable `DynamoDbClient`).

### D4 — Write Path, Consistency & Shutdown Semantics
- **Ambiguity:** Should persistence writes run synchronously on caller threads or asynchronously off-thread, especially for `MatchExecutor` terminal settlement?
- **Options:**
  1. **Option A (Recommended) — Hybrid: Synchronous Writes for Profile/Deck/Session Mutations + Bounded Async Writer (`AsyncMatchLogWriter`) for Match Summaries/Replays Flushed on `SIGTERM`:**
     - **Pros:** Profile, deck, and session mutations occur on WebSocket profile/auth threads and require immediate read-after-write consistency (e.g., save deck -> immediately queue; issue token -> immediately connect to `/games`). Match summaries and replay chunks are triggered on `MatchExecutor` (`Messaging.gameEnd`), where offloading to a bounded async queue guarantees **zero `MatchExecutor` stalls** during DynamoDB latency/throttling, while `GameServer.shutdown()` drains pending writes on `SIGTERM`.
     - **Cons:** Small window of potential match-log loss on hard `SIGKILL` / power loss (acceptable for match telemetry; local `MatchRecorder` file still exists on disk until drained).
  2. **Option B — Synchronous Writes Everywhere (Including Match End on `MatchExecutor`):**
     - **Pros:** No async queue or drain logic.
     - **Cons:** Directly blocks `MatchExecutor` cleanup on DynamoDB network/retry latency; transient AWS errors delay match teardown and can cascade under load.
  3. **Option C — Fully Asynchronous Write-Behind Cache for All Entities:**
     - **Pros:** Lowest foreground latency.
     - **Cons:** Breaks read-after-write consistency for deck saves and session auth; risks data loss and complex reconciliation.
- **Recommendation:** **Option A** (Hybrid synchronous profile/deck/session + bounded async match-log writer drained on `SIGTERM`).

---

## 6. Recommended Sign-Off Summary

Approving **Option A for `D1`–`D4`** unblocks Phase 2 to deliver:
1. `com.visitor.persistence` repository interfaces, `InMemory` default backend, and AWS SDK v2 DynamoDB backend (4 domain tables, On-Demand, Gzip binary chunked replays with 30d TTL, SHA-256 hashed session tokens).
2. Non-blocking `AsyncMatchLogWriter` wired into `GameServer` + graceful `SIGTERM` drain in `GameServer.shutdown(...)` + cached persistence readiness in `HealthHandler`.
3. Full offline verification (`mvn -B -o test`, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python suite) with zero live AWS dependencies or credentials.
