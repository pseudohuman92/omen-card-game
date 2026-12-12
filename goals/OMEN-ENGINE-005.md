# Goal: OMEN-ENGINE-005 — Full Set 2 & Set 1 Card DSL Migration & Legacy Container Retirement

- **Goal ID:** `OMEN-ENGINE-005`
- **Status:** `Approved / Queued (Wave 11A — Parallel with UI-ASSETS-001)` (approved by user 2026-12-11)
- **Priority:** `P3`
- **Branch:** `work/omen-engine-005`
- **Dependencies:** `OMEN-ENGINE-003` (done), `OMEN-INFRA-001`, `OMEN-OPS-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/sets/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/helpers/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/test/java/com/visitor/`
  - `goals/OMEN-ENGINE-005.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/java/com/visitor/{sets,card,game}/`.

## Scope & Standing Invariants

Migrate the remaining `66/67` Set 2 cards (and high-boilerplate Set 1 cards) onto the `com.visitor.card.dsl.*` declarative builder layer established in `OMEN-ENGINE-003` with 100% deterministic behavioral parity, resolve `Card.java:593` & `ActivatedAbility.java:185` TODOs, and retire legacy `Hashmap`, `UUIDHelper`, and dead `Draft.addLastCards()`.

## Acceptance Criteria

- [ ] All 67 `set2.*` cards (and targeted boilerplate `base.*` cards) migrated to `com.visitor.card.dsl.*` with zero gameplay or replay hash drift.
- [ ] Legacy `Hashmap`, `UUIDHelper`, dead `Draft.addLastCards()`, and flagged core TODOs retired cleanly.
- [ ] Pass full Server (`mvn -B -o test`) and `--port 0` Integration verification suites.
