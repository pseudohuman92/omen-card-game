# Goal: OMEN-ENGINE-003 — Rules-Engine Refactor & Card-Authoring Streamlining

- **Goal ID:** `OMEN-ENGINE-003`
- **Status:** `Approved / Queued (Phase 2 starts right after OMEN-BALANCE-002/LORE-006/SET-001 merge)` (user approved all 6 recommendations `D1`–`D6` 2026-12-11: thin `Game` facade, `EventStagingEngine` first, replace `Hashmap`/`UUIDHelper`/`HelperFunctions.runIf*`/`Arraylist` + bridge `CounterMap`, fluent Java-9 builders, explicit constructors + `omen_cards.json` parity test, phased vertical card migration batches)
- **Priority:** `P2`
- **Branch:** `work/omen-engine-003`
- **Dependencies:** `OMEN-QA-001` (done), `OMEN-ENGINE-001` (done), `OMEN-EVENT-001`, `OMEN-CARDS-001` (prefer `OMEN-ENGINE-002` replay safeguard first)
- **Recommended Quota Track:** `Orchestrator (Neon Medium -> Hydrogen Medium)` / `Claude Opus 5.5 -> Sonnet 5.5` (`omen-scout` `model: flash` for layer & card-boilerplate audit)
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/main/java/com/visitor/helpers/`
  - `Server/src/main/java/com/visitor/sets/`
  - `Server/src/test/java/com/visitor/`
  - `Guides/docs/RULES_ENGINE_GUIDE.md`
  - `goals/OMEN-ENGINE-003.md`
- **Conflicts With (Serialize):** All other `Server/` goals (`OMEN-EVENT-001`, `OMEN-CARDS-001`, `OMEN-ENGINE-002`, `OMEN-PROTO-002`, `OMEN-REVEAL-001`).

## Scope & Standing Invariants

Refactor the entire OMEN rules engine to eliminate deep inheritance/boilerplate, separate concerns cleanly, and provide composable, correctness-by-construction card-authoring primitives so implementing new cards accurately is fast and low-error.

- **Non-negotiable invariants:** Preserve legacy `com.visitor` package names and stable set-qualified card IDs (`base.*`), authoritative server legality, serialized `MatchExecutor` execution, AI rule parity, deterministic event/trigger ordering, Transform state preservation, and 100% existing gameplay behavior. Escalate material architectural trade-offs for user approval before broad migration.

## Acceptance Criteria

### Part A — Architecture & Layer Separation (Original `OMEN-ENGINE-003` Scope)
- [ ] Map rules-layer dependencies and shared mutable state across `game/parts/`, `card/`, and `helpers/` (via `omen-scout`) and establish behavior-preserving extraction boundaries.
- [ ] Separate turn progression, combat, effects/stack, unified event processing (`OMEN-EVENT-001`), and serialization from gameplay mutation.
- [ ] Simplify deep rules inheritance and trivial `CardDelegators`/`PlayerDelegators` wrappers while preserving deterministic ordering.
- [ ] Replace custom `Arraylist`/`Hashmap` wrappers and redundant `HelperFunctions`/`UUIDHelper`/`HigherOrder`/`Predicates`/`CounterMap` boilerplate with standard Java APIs where iteration/mutation semantics are preserved; consolidate `Putters`/`Checkers` and remove obsolete commented code.

### Part B — Streamlined, Correct-by-Construction Card Authoring (2026-12-10 Addition)
- [ ] Audit recurring card-implementation boilerplate and historical bug classes across `Server/src/main/java/com/visitor/sets/base/` (targeting, additional costs, temporary vs. permanent modifiers, conditional/threshold checks, Transform definitions, generated-only/token creation, triggered/replacement registration, alternate-victory hooks, and `Guides/omen_cards.json` metadata parity).
- [ ] Design (with explicit user approval on key API choices) composable, type-safe card-authoring primitives/builders built directly on `OMEN-EVENT-001` typed events/replacements and `MatchStateInvariants` so new cards inherit legality, source lifetime, rollback, and serialization correctness automatically.
- [ ] Migrate card implementations cleanly to the streamlined API without changing approved card mechanics, and document the canonical new-card authoring pattern in `Guides/docs/RULES_ENGINE_GUIDE.md`.

### Verification
- [ ] Verify every extraction and migration locally with zero weakened assertions across full `Server/` (`mvn -B -o test`), `Scripts/` audits, `Client/` regressions, and `Scripts/run_backend_integration.py --port 0` (`120/120`).
