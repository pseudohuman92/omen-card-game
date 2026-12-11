# Goal: OMEN-EVENT-001 — Unified Event Abilities & Replacement Effects

- **Goal ID:** `OMEN-EVENT-001`
- **Status:** `Ready to Merge` (all 7/7 acceptance criteria closed and verified locally)
- **Priority:** `P1`
- **Branch:** `work/omen-event-001`
- **Dependencies:** `OMEN-QA-001` (complete), `OMEN-PROTO-001` (complete)
- **Recommended Quota Track:** `Orchestrator` (Gemini 4 Neon Medium/High planner + Gemini 4 Hydrogen Medium executor; failover to Claude Opus 5.5 + Sonnet 5.5)
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/main/java/com/visitor/sets/`
  - `Server/src/main/proto/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/GameBoard/`
  - `Guides/docs/UNIFIED_EVENT_ABILITIES_`
  - `goals/OMEN-EVENT-001.md`
- **Conflicts With (Serialize):** `OMEN-ENGINE-004`, `OMEN-SERVER-OBS-001`, `OMEN-CLIENT-UI-001` (shared `Turns.java`/`Card.java`/`GameBoard/`).

## Authoritative Spec & Approved Rulings (2026-12-09 / 2026-12-10)

Authoritative guide: [Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md](../Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md). Call-site baseline: [Guides/archive/UNIFIED_EVENT_ABILITIES_CALLSITE_INVENTORY.md](../Guides/archive/UNIFIED_EVENT_ABILITIES_CALLSITE_INVENTORY.md) (604 mechanical matches; per-call semantic classification complete).

1. **Mandatory replacement order (Option C):** Deterministic ability-registration order, re-evaluating remaining applicability after each rewrite, once-per-lineage consumption.
2. **Optional replacements & preferences (Option A):** Ability controller chooses Apply/Decline (both consume for lineage); mandatory and optional share registration order; per-ability Auto-Yes / Auto-No / Ask Every Time scoped to current controller and battlefield incarnation (reset on control change, zone exit/reentry, Transform to new identity, copy); preference edits affect future decisions only.
3. **Child expansion & atomic failure (Option A):** Sequential depth-first generated children; pending optional child suspends entire parent; invalid later child aborts the whole parent without partial mutation/facts/outward effects.
4. **Declarative staged effects (Option A, 2026-12-10):** Stage ordered declarative operations against an isolated rules view before one match-owner commit; do not execute closures over live mutable `Game`/`Card` during staging or clone a shadow match.
5. **Consolidated defaults (2026-12-09):** Atomic simultaneous-event groups with explicit causal input order (damage before resulting deaths) and one trigger checkpoint; trigger placement at enclosing command/cost/combat-step/stack-item boundary onto LIFO stack (turn-player-first, then registration order); unified typed/legacy stack priority; suspend rather than invent Apply/Decline for unavailable controller; ability-controller choice when no affected player exists; pre-exit snapshots with once-per-incarnation cleanup for simultaneous deaths; nonrespondable alternate-victory settlement preserved.
6. **Optional-choice wire & display (2026-12-09 / 2026-12-10):** Dedicated protobuf request/response carrying stable decision/ability IDs, Apply/Decline, approved ability text, and short proposed-event summary captured at issuance for reconnect; reject live optional registrations without approved text.
7. **Deferred separately:** Crash consistency / disk-durable replay belongs to `OMEN-REPLAY-RECOVERY-001`, NOT `OMEN-EVENT-001`.

## Latest Checkpoint & Baseline

- **Implemented production slices:**
  - Complete semantic call-site classification recorded in `Guides/docs/UNIFIED_EVENT_ABILITIES_CALLSITE_CLASSIFICATION.md` (all `addEvent`, `processEvents`, `addEventChecker`/`watchUntilTurnEnd`, and draw/damage/zone mutation paths classified by event family and timing).
  - Full declarative staged match state (`StagedDamagePlan`, `StagedGamePlan`) and single match-owner commit boundary (`Game.beginStagedGamePlan` / `Game.commitStagedGamePlan`) across active/inactive zones (`Deck`, `Hand`, `Play`, `Discard_Pile`, `Stack`, `None`), combat/noncombat/Shield/Trample/Lifelink/Drain/Deadly/lethal/player damage, player resources, facts in explicit causal order, triggers, outbound messages, and terminal claims with whole-parent invalidation on child failure.
  - Match-owned `LiveEventCoordinator` wired into `Base`, `Events`, `Game`, `Actions`, `ClientActions`, `Combat`, `Stack`, `Turns`, `Player`, `Card`, `Damagable`, `TransformFormDefinition`, `TransformCheckpointTransaction`, and `MatchStateInvariants` — owning active replacements, optional preferences, unified card observer buckets, pending fact queue, buffered fact publication, terminal alternate-victory claim scopes, and deferred departure deregistration.
  - Expanded `TypedFacts` with strongly-typed immutable fact classes for all OMEN event families and introduced `TypedObserver` separating `LIFECYCLE_BOOKKEEPING`, `TRIGGER_AT_BOUNDARY`, and `STACK_ABILITY`.
  - Migrated all card classes in `Server/src/main/java/com/visitor/sets/` (including `MulticolorEffects`, intrinsic, externally granted, and turn-scoped observers) to `TypedObserver` and `TypedFacts`, preserving Transform rebinding and attachment/registration correctness.
  - Retired and deleted legacy `Event.java`, `EventChecker.java`, `Triggering.java`, `Events.processEvents`, `triggeringCards`, `eventQueue`, `toDeregister`, and all positional `event.data.get(...)` casts across production code.
  - Optional-choice protocol + Godot bindings + client Apply/Decline UI + AI response + reconnect/timeout/concession cancellation verified.
- **Open production gaps:** None (all 7/7 criteria closed).
- **Verified local results (2026-12-11, `work/omen-event-001`):**
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --compile-only`: `PASS | suite=server-compile`
  - `python3 .agents/scripts/goal_ctl.py verify OMEN-EVENT-001 --cwd /tmp/omen-wt/omen-event-001`: `PASS | suite=python(test_*.py) | tests=59 | failures=0 | errors=0 | skipped=0`; `PASS | suite=server | tests=1324 | failures=0 | errors=0 | skipped=0`; `VERIFY_COMPLETE | goal=OMEN-EVENT-001 | status=PASS`
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration`: `PASS | suite=integration:full | checks=120 | failures=0`

## Open Acceptance Criteria

- [x] Complete semantic classification of all `Event.*`, `addEvent`, `processEvents`, `addEventChecker`, `watchUntilTurnEnd`, draw, damage, and zone mutation paths (`Guides/docs/UNIFIED_EVENT_ABILITIES_CALLSITE_CLASSIFICATION.md`).
- [x] Implement full declarative staged `Game` state, commit boundary, and rollback across active/inactive zones, damage, resources, recorder, and outward messages (`StagedDamagePlan`, `StagedGamePlan`, `Game.beginStagedGamePlan`/`commitStagedGamePlan`).
- [x] Route every replaceable zone transition, damage application, and draw (including setup and generated children) through the coordinator, preserving Shield, Trample, Lifelink, death, sacrifice, deck-out, and lethal semantics (`LiveEventCoordinator`, `Game`, `Actions`, `Combat`, `Card`).
- [x] Migrate intrinsic, externally granted, and turn-scoped triggers by event family across the 134 card classes in `Server/src/main/java/com/visitor/sets/`; separate immediate lifecycle bookkeeping from stack triggers; preserve Transform and attachment/registration correctness.
- [x] Complete validated optional replacement choices through match executor, pending decisions, reconnect, timeout, and client/AI bindings.
- [x] Retire legacy `Event`, `EventChecker`, `Triggering`, `Events.processEvents`, positional casts, and redundant registries after full parity coverage.
- [x] Author/adapt consolidated real-engine regressions (`UnifiedEventEngineIntegrationTest`, 22 tests: no replacement, multiple/optional replacements, redirected/simultaneous death, prevented/shielded/partial/lethal damage, draw doubling/redirecting, nested triggers, priority boundaries) and pass full local server (1324/1324), Python (59/59), and standalone integration (120/120) acceptance.
