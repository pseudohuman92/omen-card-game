# Goal: OMEN-ENGINE-001 — Rules-Engine Invariants

- **Goal ID:** `OMEN-ENGINE-001`
- **Status:** `Resumed` (explicit user direction; invariant implementation priority)
- **Priority:** `P1`
- **Branch:** `work/omen-engine-001`
- **Dependencies:** `OMEN-QA-001` (complete), `OMEN-CLIENT-003` (complete)
- **Recommended Quota Track:** `Orchestrator` (Gemini 4 Neon Medium planner + Gemini 4 Hydrogen Medium executor; failover to Claude Opus 5.5 + Sonnet 5.5)
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/test/java/com/visitor/game/`
  - `Server/src/test/java/com/visitor/server/`
  - `goals/OMEN-ENGINE-001.md`
- **Conflicts With (Serialize):** `OMEN-EVENT-001` (both mutate `Server/src/main/java/com/visitor/game/`).

## Scope & Latest Verified State

Historical invariant checklist and verified milestones (up to `a94476e2`, 158/158 server tests + subsequent resumed `Actions.drain` safety batch) are preserved in [GOALS_HISTORY.md](../GOALS_HISTORY.md).

- **Latest resumed invariant fix:** `Actions.drain` now guards missing targets, unknown player IDs, active Play zone, damageable targets, and positive drain amount before mutation, crediting only actual drained Health (covered by 3 real-engine regressions).
- **Important:** Do not claim global invariant closure until model-based invariants, rejected-command atomicity, unexpected exception consistency, and full local server/client/integration acceptance pass.

## Open Acceptance Criteria

- [ ] Audit and enforce remaining identity, zone, resource, initiative, exception, and terminal-state invariants from the authoritative `OMEN-ENGINE-001` checklist in [GOALS_HISTORY.md](../GOALS_HISTORY.md).
- [ ] Enforce rejected-command atomicity and unexpected-exception state consistency across match execution.
- [ ] Add model-based / property-oriented invariant tests covering multi-step legal & illegal command sequences without weakening existing assertions.
- [ ] Pass full local server (`mvn -B -o test`), relevant client headless/graphical, and local standalone integration (`Scripts/run_backend_integration.py --port 0`) verification before merging `work/omen-engine-001` to `main`.

## Next Coherent Batch

Audit remaining `Actions`/`Game`/`Combat` mutation entry points for missing pre-mutation validation and rejected-command atomicity, implement fixes in one coherent subsystem batch, then author consolidated invariant regressions and verify locally.
