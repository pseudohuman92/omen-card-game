# Goal: OMEN-NET-001 — Network Resilience, Bounded Queues & Scalability

- **Goal ID:** `OMEN-NET-001`
- **Status:** `In Progress` (Wave 7B/8B; P2 — unblocked by `OMEN-SEC-001` & `OMEN-DB-001`)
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

- [ ] Bounded action/control & outbound per-session queues enforced with strict FIFO outbound ordering and slow-client isolation (cannot stall `MatchExecutor` or opponent).
- [ ] Clean resource reclamation verified on disconnects, match completion, and `SIGTERM` shutdown with zero leaked match/draft/session threads.
- [ ] Controlled concurrent-match load & resilience benchmark recorded in `Guides/docs/NETWORK_RESILIENCE_BENCHMARK.md` and covered by fast deterministic JUnit tests (`NetworkResilienceTest.java`).
- [ ] Pass full local verification (`mvn -B -o test`, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).
