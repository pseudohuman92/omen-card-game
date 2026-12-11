# OMEN Network Resilience, Bounded Queues & Load Baseline (`OMEN-NET-001`)

**Date:** 2026-12-11  
**Target Host Profile:** Linux x86_64, 2 vCPUs (`nproc=2`), Java 21 (targeting Java 9 bytecode), Maven offline (`mvn -B -o test`)  
**Verification Suite:** [`NetworkResilienceTest.java`](../../Server/src/test/java/com/visitor/NetworkResilienceTest.java) (`8` deterministic JUnit tests, `~10.2s` JUnit runtime, `<15s` budget)

---

## 1. Architecture & Resilience Controls

### 1.1 Bounded `MatchExecutor` Action & Control Queues
`com.visitor.game.MatchExecutor` replaces unbounded `LinkedBlockingQueue` queues with explicit bounded queues and independent per-lane budgets:

| Setting | System Property | Environment Variable | Default |
|---|---|---|---|
| Action queue capacity | `omen.match.actionQueueCapacity` | `OMEN_MATCH_ACTION_QUEUE_CAPACITY` | `256` |
| Control queue capacity | `omen.match.controlQueueCapacity` | `OMEN_MATCH_CONTROL_QUEUE_CAPACITY` | `128` |

- **Deterministic Backpressure:** Overflowing either lane immediately completes the returned `CompletableFuture<Void>` exceptionally with `RejectedExecutionException` and increments `rejectedActions` / `rejectedControls` counters (logged at `WARNING` in `GameServer.observe(...)`).
- **Control-Lane Non-Starvation:** Because the underlying `ThreadPoolExecutor` queue capacity equals `actionQueueCapacity + controlQueueCapacity` and actions are capped independently by `pendingActions`, an action flood can never reject or starve control tasks (such as `CONCEDE`, pending decision responses, or disconnect cleanup).
- **Fast Shutdown Wakeup:** `MatchExecutor.close()` cancels any pending `await()` decision and offers a wake-up sentinel to `controls` so the worker exits in `<50ms` rather than waiting up to the `100ms` poll interval.

### 1.2 Bounded Per-Session FIFO `OutboundFrameSender` & Slow-Client Isolation
`com.visitor.server.OutboundFrameSender` is wired across all six WebSocket endpoints (`GeneralEndpoint`, `GameEndpoint`, `AiEndpoint`, `AiVsAiEndpoint`, `DraftEndpoint`, `TutorialEndpoint`):

| Setting | System Property | Environment Variable | Default |
|---|---|---|---|
| Outbound frame cap per session | `omen.outbound.queueCapacity` | `OMEN_OUTBOUND_QUEUE_CAPACITY` | `128` |
| Outbound byte cap per session | `omen.outbound.maxBytesPerSession` | `OMEN_OUTBOUND_MAX_BYTES_PER_SESSION` | `4194304` (4 MiB) |
| Shared dispatcher pool threads | `omen.outbound.dispatcherThreads` | `OMEN_OUTBOUND_DISPATCHER_THREADS` | `clamp(2 * vCPUs, 4, 32)` |

- **Non-Blocking O(1) Enqueue:** `MatchExecutor` enqueues serialized binary protobuf frames without ever blocking on `Session.getBasicRemote().sendBinary(...)`.
- **Strict FIFO Per-Connection Ordering:** At most one drain task executes per session at a time, eliminating concurrent `sendBinary` races while preserving exact frame ordering.
- **Slow-Client Isolation:** If a slow or stalled consumer causes its per-session queue to exceed `maxFrames` or `maxBytes`, `OutboundFrameSender` immediately drops the backlog and closes the slow socket with WebSocket status `1013` (`TRY_AGAIN_LATER`), triggering standard `@OnClose` disconnect cleanup while `MatchExecutor` and the healthy opponent proceed uninterrupted.
- **Zero Per-Session Threads & Graceful Shutdown:** `GameServer` owns a single bounded daemon `ThreadPoolExecutor` (`omen-outbound-*`, `allowCoreThreadTimeOut(true)`, 5s idle timeout) that is drained and terminated inside `GameServer.shutdown(long)` (`SIGTERM` / servlet teardown).

---

## 2. Controlled Load & Resilience Benchmark Results

Measured locally via `mvn -B -o test -Dtest=NetworkResilienceTest`:

| Benchmark / Scenario | Parameters | Measured Result | Status |
|---|---|---|---|
| **20 Concurrent Live Matches + 40 Outbound Senders** (`twentyConcurrentLiveMatchesWithOutboundSendersCompleteAndReclaimAllThreads`) | 20 simultaneous `Game` instances, 40 WebSocket sessions, 200 outbound frames (5 FIFO frames/seat) | **513 ms** (`39.0 matches/s`, `389.9 frames/s`), peak `20` `visitor-match-*` threads, **0** errors, **0** out-of-order frames, **0** leaked threads post-close | PASS |
| **Simultaneous Full Seeded AI-vs-AI Matches (All 5 Factions)** (`controlledConcurrentAiMatchLoadRunsCleanlyAndReclaimsAllMatchThreads`) | 3 simultaneous full matches (`Blue vs Green`, `Purple vs Red`, `Yellow vs Blue`), seeds `20261211..20261213`, full `MatchRecorder` JSONL snapshots | **9,243 ms** (`37` turns, `673` commands, `0.32 matches/s`, `72.8 commands/s` on 2 vCPUs), **0** failures, **0** stalls, **0** deadlocks, **0** leaked threads | PASS |
| **Burst Outbound FIFO Ordering** (`outboundFrameSenderPreservesStrictFifoOrderUnderBurstLoad`) | 200 back-to-back numbered binary frames on one session (`capacity=256`) | **200/200** delivered in exact `0..199` FIFO order, `0` overflows, `0` remaining queued frames | PASS |
| **Slow-Client Isolation & Overflow Disconnect** (`slowClientCannotBlockMatchExecutorOrHealthyOpponentAndDisconnectsOnOverflow`) | Slow consumer stalled inside `sendBinary` (`maxFrames=6`) + healthy opponent (`maxFrames=64`), 20-frame burst from `MatchExecutor` | `MatchExecutor` burst completed in `<500 ms`, healthy opponent received `20/20` frames in FIFO order, slow client disconnected with `1013` (`TRY_AGAIN_LATER`) | PASS |
| **Byte-Cap Backlog Protection** (`outboundFrameSenderByteCapDisconnectsOversizedBacklog`) | Stalled session with `maxFrames=100, maxBytes=1024`, 600 B frames | Overflow disconnect (`1013`) triggered deterministically on frame exceeding `1024` queued bytes | PASS |
| **MatchExecutor Action/Control Queue Bounds** (`matchExecutorEnforcesBoundedActionQueueWithoutStarvingControlLane`, `matchExecutorEnforcesBoundedControlQueueAndWakesFastOnClose`) | `actionQueueCapacity=4`, `controlQueueCapacity=3..4` | Deterministic `RejectedExecutionException` on overflow, control lane unstarved under saturated action queue, `close()` wakes `await()` in `<500 ms` | PASS |
| **Full Resource Reclamation on Disconnect & Shutdown** (`resourceReclamationLeavesZeroLeakedMatchDraftOrOutboundThreads`) | Active match + draft + WebSocket endpoint + outbound pool → disconnect + eviction + `GameServer.shutdown(3000)` | `allExecutorsTerminated=true`, `outboundExecutor.isTerminated()=true`, **0** leaked `visitor-match-*` or `omen-outbound-*` threads | PASS |
