# Goal: OMEN-ENGINE-003 — Rules-Engine Refactor & Card-Authoring Streamlining

- **Goal ID:** `OMEN-ENGINE-003`
- **Status:** `Ready for Merge — Phase 2 Complete (2026-12-11)` (D1–D6 implemented and verified locally: 1,487/1,487 Server tests, 78/78 Python tests, 120/120 integration checks)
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

- **Non-negotiable invariants:** Preserve legacy `com.visitor` package names and stable set-qualified card IDs (`base.*` and `set2.*`), authoritative server legality, serialized `MatchExecutor` execution, AI rule parity, deterministic event/trigger ordering, Transform state preservation, and 100% existing gameplay behavior. Escalate material architectural trade-offs for user approval before broad migration.

## Acceptance Criteria

### Part A — Architecture & Layer Separation (Original `OMEN-ENGINE-003` Scope)
- [x] Map rules-layer dependencies and shared mutable state across `game/parts/`, `card/`, and `helpers/` (via `omen-scout`) and establish behavior-preserving extraction boundaries. *(Completed 2026-12-11 in `Guides/docs/RULES_ENGINE_GUIDE.md` §§1–3.)*
- [x] Separate turn progression, combat, effects/stack, unified event processing (`OMEN-EVENT-001`), and serialization from gameplay mutation. *(Extracted `EventStagingEngine`, `CombatEngine`, `TurnManager` as composed collaborators behind a thin `Game` facade; consolidated `Connections` into `Messaging`.)*
- [x] Simplify deep rules inheritance and trivial `CardDelegators`/`PlayerDelegators` wrappers while preserving deterministic ordering. *(Collapsed 17-class chain down to 8 cohesive layers: removed `Getters`, `Extractors`, `Putters`, `Checkers`, `HigherOrder`, `Connections`, `Combat`, `CardDelegators`, `PlayerDelegators`, `Turns`; introduced `ZoneAndLegality`.)*
- [x] Replace custom `Arraylist`/`Hashmap` wrappers and redundant `HelperFunctions`/`UUIDHelper`/`HigherOrder`/`Predicates`/`CounterMap` boilerplate with standard Java APIs where iteration/mutation semantics are preserved; consolidate `Putters`/`Checkers` and remove obsolete commented code. *(Replaced `Hashmap` & `UUIDHelper` across rules/card/draft packages, removed `HelperFunctions.runIf*`, fixed `Arraylist.forEach` defensive-snapshot iteration & removed `parallelStream()`, added dynamic `Predicates.*(Card)` overloads, bridged `CounterMap` via `KnowledgeCost`, stripped legacy commented code in `Game.java`/`Stack.java`.)*

### Part B — Streamlined, Correct-by-Construction Card Authoring (2026-12-10 Addition)
- [x] Audit recurring card-implementation boilerplate and historical bug classes across `Server/src/main/java/com/visitor/sets/base/` (targeting, additional costs, temporary vs. permanent modifiers, conditional/threshold checks, Transform definitions, generated-only/token creation, triggered/replacement registration, alternate-victory hooks, and `Guides/omen_cards.json` metadata parity). *(Completed 2026-12-11 across all cards in `Guides/docs/RULES_ENGINE_GUIDE.md` §4.)*
- [x] Design (with explicit user approval on key API choices) composable, type-safe card-authoring primitives/builders built directly on `OMEN-EVENT-001` typed events/replacements and `MatchStateInvariants` so new cards inherit legality, source lifetime, rollback, and serialization correctness automatically. *(User approved D1–D6; implemented `com.visitor.card.dsl`: `KnowledgeCost`, `Targets`, `Ability`, `TriggerDsl`, `Modifiers`, `Auras`, `TransformSupport` + `MultiTurnTransformTracker`, `VictoryHooks`, `Queries`, `Tokens`, plus `CardCatalogMetadataParityTest` covering all 272 cards.)*
- [x] Migrate card implementations cleanly to the streamlined API without changing approved card mechanics, and document the canonical new-card authoring pattern in `Guides/docs/RULES_ENGINE_GUIDE.md`. *(Migrated 76 cards across `base/` and `set2/`: 4 Transform Engine Assets, 5 Alternate-Victory cards, 3 continuous-aura cards, 3 targeting/cost cards, 2 token creators, plus 59 eager-`controller` capture cards across 80 sites; documented canonical authoring pattern in `Guides/docs/RULES_ENGINE_GUIDE.md` §7.)*

### Verification
- [x] Verify every extraction and migration locally with zero weakened assertions across full `Server/` (`mvn -B -o test`), `Scripts/` audits, `Client/` regressions, and `Scripts/run_backend_integration.py --port 0` (`120/120`).
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-engine-003` → `PASS | suite=server | tests=1487 | failures=0 | errors=0 | skipped=0 | elapsed=61.6s` (includes 17 new DSL/refactor tests + 2 strict 272-card `omen_cards.json` metadata parity tests)
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python --root /tmp/omen-wt/omen-engine-003` → `PASS | suite=python(test_*.py) | tests=78 | failures=0 | errors=0 | skipped=0 | elapsed=2.7s`
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration --root /tmp/omen-wt/omen-engine-003` → `PASS | suite=integration:full | checks=120 | failures=0 | elapsed=287.1s`

## Approved Design Decisions (`D1`–`D6` — Implemented 2026-12-11)

1. **D1 — `Game` Decomposition Pattern:** Thin backward-compatible `Game` facade over composed collaborators (`EventStagingEngine`, `CombatEngine`, `TurnManager`) + 8-layer hierarchy (down from 17).
2. **D2 — `EventStagingEngine` Extraction Order:** Extracted ~3,300L of `OMEN-EVENT-001` staging/suspension out of `Game.java` first.
3. **D3 — `helpers/` Replacement Scope:** Replaced `Hashmap`, `UUIDHelper`, and `HelperFunctions.runIf*`; fixed `Arraylist.forEach` snapshot iteration and removed `parallelStream()`; bridged `CounterMap` via `KnowledgeCost`.
4. **D4 — Card-Authoring DSL Shape:** Implemented Java-9 fluent builders (`com.visitor.card.dsl`: `KnowledgeCost`, `Targets`, `Ability`, `TriggerDsl`, `Modifiers`, `Auras`, `TransformSupport`, `VictoryHooks`, `Queries`, `Tokens`).
5. **D5 — `Guides/omen_cards.json` Metadata Parity Strategy:** Kept explicit Java constructors + added `CardCatalogMetadataParityTest` verifying all 272 cards (`base.*` + `set2.*`).
6. **D6 — Phase 2 Card Migration Rollout:** Migrated 76 cards cleanly in coherent vertical batches (Transform Engines, Alternate-Victory, Auras, Tokens, and all eager-`controller` targeting/cost cards across `base/` and `set2/`).
