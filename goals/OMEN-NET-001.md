# Goal: OMEN-NET-001 — Network Resilience, Bounded Queues & Scalability

- **Goal ID:** `OMEN-NET-001`
- **Status:** `Done (Ready for Merge)` (Wave 7B/8B; P2 — verified locally on `work/omen-net-001`)
- **Priority:** `P2`
- **Branch:** `work/omen-net-001`
- **Dependencies:** `OMEN-QA-001`, `OMEN-SEC-001` (`e1f9131`), `OMEN-DB-001` (`87fe771`) — all done
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/NETWORK_RESILIENCE_BENCHMARK.md`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/game/MatchExecutor.java`
  - `Server/src/test/java/com/visitor/`
  - `goals/OMEN-NET-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/java/com/visitor/server/` or `MatchExecutor.java`. 100% disjoint from `OMEN-SET-001` (`Guides/omen_cards.json`, `Server/sets/`, `Card Art/`, `Client/`, `Website/`).

## Scope & Standing Invariants

Harden server concurrency, outbound transmission, bounded queueing, slow-client isolation, and resource reclamation under controlled concurrent-match load while preserving strict `MatchExecutor` single-threaded match determinism and `OMEN-SEC-001` auth/rate/frame guarantees:
1. **Bounded Action/Control Queues & Outbound Ordering (`Server/server/`, `MatchExecutor`):** Enforce explicit bounded capacities on per-match action/control queues and outbound per-session send queues, preserving strict FIFO outbound frame ordering while preventing unbounded memory growth from slow or stalled clients.
2. **Slow-Client Isolation & Resource Reclamation:** Ensure a slow/stalled WebSocket consumer cannot block `MatchExecutor` or stall the opponent's frames (non-blocking bounded outbound pump / timeout disconnect + clean resource reclamation when matches/drafts/tutorials end or disconnect).
3. **Controlled Load & Resilience Benchmark (`Guides/docs/NETWORK_RESILIENCE_BENCHMARK.md`):** Measure concurrent-match throughput, memory/thread-count stability, bounded-queue backpressure, slow-client disconnect recovery, and clean executor shutdown in deterministic offline JUnit tests (`NetworkResilienceTest.java`, fast `<15s` runtime).

## Acceptance Criteria

- [x] Bounded action/control & outbound per-session queues enforced with strict FIFO outbound ordering and slow-client isolation (cannot stall `MatchExecutor` or opponent).
- [x] Clean resource reclamation verified on disconnects, match completion, and `SIGTERM` shutdown with zero leaked match/draft/session threads.
- [x] Controlled concurrent-match load & resilience benchmark recorded in `Guides/docs/NETWORK_RESILIENCE_BENCHMARK.md` and covered by fast deterministic JUnit tests (`NetworkResilienceTest.java`).
- [x] Pass full local verification (`mvn -B -o test`, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).

## Verification & Benchmark Summary (2026-12-11)

- **Key Changes:**
  - `Server/src/main/java/com/visitor/game/MatchExecutor.java`: bounded action (`OMEN_MATCH_ACTION_QUEUE_CAPACITY`, default `256`) and control (`OMEN_MATCH_CONTROL_QUEUE_CAPACITY`, default `128`) queues with independent per-lane budgets (action floods cannot starve control tasks), deterministic `RejectedExecutionException` backpressure, and immediate `close()` wakeup.
  - `Server/src/main/java/com/visitor/server/OutboundFrameSender.java`: bounded per-session FIFO outbound sender (`OMEN_OUTBOUND_QUEUE_CAPACITY=128`, `OMEN_OUTBOUND_MAX_BYTES_PER_SESSION=4 MiB`), non-blocking O(1) `enqueue` from `MatchExecutor`, slow-consumer overflow auto-disconnect (`1013 TRY_AGAIN_LATER`), shared daemon dispatcher pool (`omen-outbound-*`) owned and terminated by `GameServer.shutdown(long)`.
  - Wired `OutboundFrameSender` across all 6 WebSocket endpoints (`GeneralEndpoint`, `GameEndpoint`, `AiEndpoint`, `AiVsAiEndpoint`, `DraftEndpoint`, `TutorialEndpoint`).
  - `Server/src/test/java/com/visitor/NetworkResilienceTest.java`: 8 deterministic tests (`~10.2s` JUnit runtime on 2 vCPUs).
  - `Guides/docs/NETWORK_RESILIENCE_BENCHMARK.md`: recorded full resilience & concurrent-load baseline (`20` live matches / `40` sessions / `200` FIFO frames in `513 ms` with `0` leaked threads; `3` simultaneous full 5-faction seeded AI matches / `673` commands in `9,243 ms` with `0` failures/stalls/leaks).
- **Local Verification:**
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-net-001` (`mvn -B -o test`): **1462/1462 PASS** (`0` failures, `0` errors, `0` skipped)
  - `python3 -B -W error -m unittest discover -s Scripts -v`: **77/77 PASS**
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration --root /tmp/omen-wt/omen-net-001`: **120/120 PASS** (`0` failures)
