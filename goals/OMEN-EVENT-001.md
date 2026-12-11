# Goal: OMEN-EVENT-001 — Unified Event Abilities & Replacement Effects

- **Goal ID:** `OMEN-EVENT-001`
- **Status:** `Active` (P1 foundational; approved rulings recorded, production routing partial)
- **Priority:** `P1`
- **Branch:** `work/omen-event-001`
- **Dependencies:** `OMEN-QA-001` (complete), `OMEN-PROTO-001` (complete)
- **Recommended Quota Track:** `Orchestrator` (Gemini 4 Neon Medium/High planner + Gemini 4 Hydrogen Medium executor; failover to Claude Opus 5.5 + Sonnet 5.5)
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/card/`
  - `Server/src/main/proto/`
  - `Server/src/test/java/com/visitor/game/`
  - `Client/src/proto/`
  - `Client/src/GameBoard/`
  - `Guides/docs/UNIFIED_EVENT_ABILITIES_`
  - `goals/OMEN-EVENT-001.md`
- **Conflicts With (Serialize):** `OMEN-ENGINE-004`, `OMEN-SERVER-OBS-001`, `OMEN-CLIENT-UI-001` (shared `Turns.java`/`Card.java`/`GameBoard/`).

## Authoritative Spec & Approved Rulings (2026-12-09 / 2026-12-10)

Authoritative guide: [Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md](../Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md). Call-site baseline: [Guides/archive/UNIFIED_EVENT_ABILITIES_CALLSITE_INVENTORY.md](../Guides/archive/UNIFIED_EVENT_ABILITIES_CALLSITE_INVENTORY.md) (604 mechanical matches; per-call semantic classification still open).

1. **Mandatory replacement order (Option C):** Deterministic ability-registration order, re-evaluating remaining applicability after each rewrite, once-per-lineage consumption.
2. **Optional replacements & preferences (Option A):** Ability controller chooses Apply/Decline (both consume for lineage); mandatory and optional share registration order; per-ability Auto-Yes / Auto-No / Ask Every Time scoped to current controller and battlefield incarnation (reset on control change, zone exit/reentry, Transform to new identity, copy); preference edits affect future decisions only.
3. **Child expansion & atomic failure (Option A):** Sequential depth-first generated children; pending optional child suspends entire parent; invalid later child aborts the whole parent without partial mutation/facts/outward effects.
4. **Declarative staged effects (Option A, 2026-12-10):** Stage ordered declarative operations against an isolated rules view before one match-owner commit; do not execute closures over live mutable `Game`/`Card` during staging or clone a shadow match.
5. **Consolidated defaults (2026-12-09):** Atomic simultaneous-event groups with explicit causal input order (damage before resulting deaths) and one trigger checkpoint; trigger placement at enclosing command/cost/combat-step/stack-item boundary onto LIFO stack (turn-player-first, then registration order); unified typed/legacy stack priority; suspend rather than invent Apply/Decline for unavailable controller; ability-controller choice when no affected player exists; pre-exit snapshots with once-per-incarnation cleanup for simultaneous deaths; nonrespondable alternate-victory settlement preserved.
6. **Optional-choice wire & display (2026-12-09 / 2026-12-10):** Dedicated protobuf request/response carrying stable decision/ability IDs, Apply/Decline, approved ability text, and short proposed-event summary captured at issuance for reconnect; reject live optional registrations without approved text.
7. **Deferred separately:** Crash consistency / disk-durable replay belongs to `OMEN-REPLAY-RECOVERY-001`, NOT `OMEN-EVENT-001`.

## Latest Checkpoint & Baseline

- **Implemented production slices:** Optional-choice protocol + Godot bindings + client Apply/Decline UI + AI response; detached declarative inactive-zone staging (`Deck`/`Hand`/`Discard` moves, single/bulk/random discard, deck top/bottom reorder, opening hands, generated Hand creation `Actions.draw(player, newCard)`); declarative restricted noncombat/nonlethal card-damage staging; restricted nonterminal Trample dual-outbox rollback.
- **Open production gaps:** Whole-`Game` declarative staged commit/rollback across `Play`/`Stack`, lethal/combat damage, Trample/Lifelink/Drain, dynamic modifiers, player damage, resource/terminal/recorder buffering, per-call semantic classification of the 604 call sites, card-observer migration, and legacy retirement.
- **Last local server baseline (not acceptance):** `mvn test` ran 1223 tests: 2 failures / 11 errors (`GameInactiveZoneTransactionTest` stale zero-setup-fact & synthetic off-board source fixtures; `EffectOrderingTest.explicitlyStackedTriggersAreCreatedInOrderAndResolveLastInFirstOut` expecting 3 stack items after one priority pair). Review and adapt stale fixture assumptions in consolidated test phase without weakening gameplay assertions.

## Open Acceptance Criteria

- [ ] Complete semantic classification of all `Event.*`, `addEvent`, `processEvents`, `addEventChecker`, `watchUntilTurnEnd`, draw, damage, and zone mutation paths.
- [ ] Implement full declarative staged `Game` state, commit boundary, and rollback across active/inactive zones, damage, resources, recorder, and outward messages.
- [ ] Route every replaceable zone transition, damage application, and draw (including setup and generated children) through the coordinator, preserving Shield, Trample, Lifelink, death, sacrifice, deck-out, and lethal semantics.
- [ ] Migrate intrinsic, externally granted, and turn-scoped triggers by event family; separate immediate lifecycle bookkeeping from stack triggers; preserve Transform and attachment/registration correctness.
- [ ] Complete validated optional replacement choices through match executor, pending decisions, reconnect, timeout, and client/AI bindings.
- [ ] Retire legacy `Event`, `EventChecker`, `Triggering`, `Events.processEvents`, positional casts, and redundant registries after full parity coverage.
- [ ] Author/adapt consolidated real-engine regressions (no replacement, multiple/optional replacements, redirected/simultaneous death, prevented/shielded/partial/lethal damage, draw doubling/redirecting, nested triggers, priority boundaries) and pass full local server, client, and standalone integration acceptance.
