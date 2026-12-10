# Unified event abilities: implementation guide

## Purpose and status

This is an implementation guide for replacing the engine's `Event` / `EventChecker` trigger path with one typed event infrastructure that supports both replacement effects and triggered abilities. It is a design and migration checklist, not a claim that the infrastructure already exists.

The shared infrastructure must give card definitions one way to declare an event ability and one registry for ability source lifetimes. Timing remains distinct:

```text
propose an attempt
  -> apply replacement and prevention abilities before mutation
  -> commit the resulting action and run required state checks
  -> capture immutable facts about what actually happened
  -> collect triggered abilities from those facts
  -> place pending triggers on the existing stack at a defined boundary
```

Keep activated abilities and continuously evaluated modifiers as separate rules concepts. They may share source identity and registry utilities, but neither is a replacement or a trigger.


## Approved consolidated ruling — simultaneous facts, trigger placement, stack and choice authority (2026-12-09)

The user explicitly approved all seven proposed EVENT-001 defaults together. These are binding gameplay rules, not speculative implementation choices:

1. **Simultaneous events:** Treat a simultaneous event group as one atomic parent operation with separately ordered immutable committed facts and a shared trigger-placement checkpoint. No intermediate child outcome is externally visible. Sequential replacement-generated children remain governed by the earlier approved depth-first ruling.
2. **Trigger placement:** Capture matching triggers at fact occurrence, then defer placement until the enclosing command (including cost payment), combat-damage step, or resolving stack item and its required state checks finish. Never resolve a trigger midway through its originating effect. Existing nonrespondable alternate-victory claims settle at their established terminal checkpoint, without a new priority window.
3. **Trigger ordering:** Collect triggers turn-player-first, then opponent, then ability registration order. Respect LIFO stack insertion so resolution order is deliberate and deterministic; preserve the ordinary Fast/stack priority protocol.
4. **Typed/legacy stack coexistence:** Use one unified priority and resolution order. A legacy card/ability representation may remain only as a compatibility adapter; two independent resolving stacks are not acceptable. Captured typed triggers retain their last-known source snapshots and require normal resolution-time validation.
5. **Unavailable optional-choice controller:** Suspend the entire parent staged transaction until an authorized controller response or an already-established terminal/timeout rule resolves the situation. Never silently apply, decline, or invent a new fallback; pending decision identity, source incarnation and controller authority remain mandatory.
6. **No affected player:** An optional replacement choice belongs to its registered ability's current controller. Mandatory replacements continue in deterministic registration order; do not fabricate an affected-player chooser.
7. **Simultaneous deaths/exits:** Capture the group's pre-exit source snapshots, then perform departure cleanup exactly once per departing battlefield incarnation. Preserve eligible self-death/last-known-source triggers and do not emit a death fact for a redirected or prevented departure.

These rulings preserve previously approved architecture A, whole-parent abort on nested failure, mixed mandatory/optional registration ordering, per-ability automatic preferences and lifecycle resets, future-only preference edits, sequential depth-first replacement children, and nonrespondable alternate victory. Crash consistency remains deferred. Implementation and verification are separate from this approval.

**Further user rulings (2026-12-09):** Within an atomic simultaneous group, publish immutable facts in the originating operation's explicit causal input order; damage facts precede the deaths they cause. This fact order does not replace the separately approved turn-player-first trigger collection order. Every group producer must supply an ordered input sequence rather than relying on unordered collection iteration. Optional replacement choices use dedicated server request and client response protobuf messages carrying the stable decision and ability IDs and an Apply/Decline answer. The server derives and validates the authorized controller from the pending match decision; it must not trust a controller claimed by the response. Preserve existing field numbers and regenerate both protocol consumers from the shared schema.

**Approved optional-choice display ruling (2026-12-10):** The server request must include the replacement ability's approved text and a short summary of the proposed event so the controller can identify what Apply or Decline means. Capture the ability text and proposed attempt with the issued decision; reconnect must show the same choice. Do not synthesize approved ability wording from a class name or an arbitrary fallback. A live optional replacement must provide its approved text when registered. Keep the decision and ability IDs and server-side controller validation unchanged.

## Approved ruling — isolated staged transaction architecture A (2026-12-09)

**User-approved architecture A:** The production event coordinator must evaluate and validate the complete parent operation, including sequential depth-first replacement-generated children, against a transactionally isolated staged match-state model. Do not mutate the authoritative live `Game`, publish committed facts, dispatch legacy events, send player-visible state changes, write replay records, or settle alternate-victory claims while staging. When every child and required state check succeeds, apply the validated change set to the authoritative match through a single match-owner-controlled commit boundary, publishing buffered facts and effects at their approved checkpoints. If any child fails, discard the staged transaction and all buffered effects; preserve the live match unchanged, including resources, zone membership, trigger registrations, pending decisions and terminal state. Manual optional decisions may suspend the entire staged operation and must retain controller authorization, source-incarnation and decision identity; future-only preference edits remain future-only. Preserve approved mixed registration order, nonrespondable alternate-victory checkpoints, existing ordinary Fast/stack timing, and deterministic replay. The staged representation must explicitly account for mutable cards, zones, clocks, randomness, serialization and externally observable effects before live routing. This ruling approves the architecture, **not** any unverified shallow copy, direct live mutation, partial publication or inferred gameplay semantics.

**Approved implementation approach (2026-12-10):** The user chose declarative staged effects for architecture A. Refactor event-affecting card and engine callbacks into typed operations evaluated against an isolated rules view. Stage nested children, costs, required state checks, fact/trigger captures, replay identities, messages and terminal effects in an ordered operation log; validate the complete parent before the match owner applies and publishes that log once. Existing closures over live `Game` and mutable `Card` objects must not execute while staging. A generic shadow match with cloned/rebound card callbacks is not the approved migration approach. This ruling chooses the callback architecture; the approved gameplay timing and whole-parent rollback rules above still govern its implementation. Existing restricted value snapshots do not by themselves satisfy this ruling.

## Approved ruling — atomic failure for replacement-generated children (2026-12-09)

**User-approved policy A:** Evaluate the entire parent operation, including generated children and nested descendants in approved sequential depth-first order, against transactionally isolated game state. Validate all child commits and required state checks before publishing any mutation to the authoritative match state. If a later child fails validation, abort the **entire** parent operation: no earlier sibling, ancestor, descendant, resource payment or triggered fact from that operation may remain committed. A pending optional child suspends the whole operation without publishing partial state. This policy does not permit skipping a failed child or silently re-evaluating it with new optional prompts; any retry must be a separately authorized legal command. Preserve mixed registration ordering, controller authority, future-only preference edits, source-incarnation validation, nonrespondable alternate-victory checkpoints and existing Fast/stack priority rules. Record transactional failure and cancellation in replay/serialization without exposing intermediate mutations. This ruling authorizes dependent implementation, not a claim that live atomic commits already exist.

## Read and inventory before editing

- Read `AGENTS.md`, `docs/MATCH_EXECUTION.md`, and the current `docs/RULES_ENGINE_GUIDE.md`. If a protocol change becomes necessary, read `src/main/proto/AGENTS.md` before editing the schema.
- Inspect `Event`, `EventChecker`, `Triggering`, `Events`, `Base`, `MatchExecutor`, `PendingDecision`, `Messaging`, `Stack`, `Actions`, `Combat`, `Card`, `Playable`, `Damagable`, `Player`, and `MatchRecorder`. Recheck them immediately before implementation: this guide describes the code at the time of writing.
- Inventory every `Event.*` factory, `addEvent`, `processEvents`, `addEventChecker`, `watchUntilTurnEnd`, direct `draw`, `receiveDamage`, `moveToZone`, `extractCard`, and `putTo` call. Record the intended event timing for each use. Do not assume all `EventChecker` callbacks are ordinary stack triggers; some currently perform immediate bookkeeping.
- Establish a baseline from the focused existing tests, especially `EffectOrderingTest`, `ZoneAndDeckRoutingTest`, `MatchSerializationTest`, and card integration tests. Keep a table of observed behavior and intentional changes. Do not use compilation success as proof that card behavior survived the migration.

Current hazards to account for:

| Code | Present behavior | Migration requirement |
| --- | --- | --- |
| `Event` | Enum plus positional `Arraylist<Object>` payload, with a few side fields | Give each event kind typed immutable fields and explicit cause/source identity. |
| `Events.processEvents()` | FIFO batch; turn player's cards, then opponent's; nested processing can run inline | Separate collection, ordering, stack placement, and resolution; remove accidental recursion. |
| `EventChecker.accept()` | Runs its callback immediately unless `createAbility()` is set | Classify each callback as a trigger, a lifecycle rule, or an existing stack ability. |
| `Card.enterPlay()` / `leavePlay()` | Register on entry; defer deregistration on exit so the current event can still see the card | Capture source and zone snapshots at event time, then change registration at the correct commit point. |
| `Actions.destroy()` | Queues death before removing the card | Derive death from the completed move; retain last-known card data. |
| `Damagable.receiveDamage()` | Applies shield, health, lifelink, trample, lethal checks, then queues damage | Resolve replacements before mutation; report actual damage and survival after commit. |
| `Actions.draw()` / `Player.draw()` | Move cards directly; the normal path does not publish `Event.draw()` | Route actual draws through typed attempts and facts. |
| `Stack` | LIFO stack with pass-count behavior and explicit event processing | Keep its current response protocol initially; queue captured triggers at deliberate boundaries. |

## Approved ruling — mandatory replacement ordering (2026-12-09)

**User-approved option C:** When more than one applicable **mandatory** replacement effect could modify the same proposed event, apply them automatically in deterministic **ability registration order**. After each applied replacement, re-evaluate all remaining eligible effects against the rewritten event and current read-only pre-state. Each replacement ability may apply at most once to the event lineage, including replacement-created child attempts that inherit the consumed-effect set. No player-facing ordering prompt is required merely because multiple mandatory effects apply. Preserve stable registration order, ability IDs, replay determinism and the existing serialized match worker.

**Scope and unresolved decisions:** This ruling resolves the ordering of multiple mandatory replacements only. Optional replacement acceptance/decline, their interaction with automatic effects, trigger placement, simultaneous-event handling and other unspecified semantics remain subject to explicit user approval. Do not infer defaults for them. Preserve nonrespondable alternate-victory checkpoints and existing stack/priority behavior.

## Approved ruling — optional replacement acceptance (2026-12-09)

**User-approved option A:** When an optional replacement becomes applicable, the **controller of that replacement ability** chooses **Apply** or **Decline**. The choice must be validated against the currently applicable ability and proposed event before any dependent game-state mutation. A **Decline** consumes that ability for the current event lineage so it cannot be offered again for the same event or replacement-generated descendants. An **Apply** consumes the ability for the lineage and executes its approved replacement result. Re-evaluate applicability after each replacement. Preserve the previously approved deterministic registration order for mandatory replacements.

**Execution boundaries:** Use the authoritative match executor and pending-decision machinery for interactive choices, with the same legal options for human and AI controllers and correct reconnect, timeout, concession and terminal cancellation. Do not commit a partial action while a decision is pending. This ruling does not independently settle the ordering of optional prompts relative to mandatory replacements, trigger placement, simultaneous-event timing, or a fallback for an unavailable controller. Ask the user before implementing any behavior dependent on those unresolved details. Preserve nonrespondable alternate-victory checkpoints and existing priority rules.

## Approved ruling — per-ability automatic optional replacement preference (2026-12-09)

**User-approved scope A:** The **current controller** of the originating card may independently set, change, or revoke an automatic optional-replacement decision for **each optional replacement ability** on that card. The three settings are **Auto-Yes** (apply), **Auto-No** (decline), and **Ask Every Time** (no automation; use the already-approved controller Apply/Decline decision). Revocation returns the ability to Ask Every Time. Only the current controller may alter the preference. On each applicable event, the server must validate the current controller, active ability identity, applicability, and preference before resolving the decision; an automatic Apply or Decline consumes the ability for that event lineage exactly as the manual decision would. Mandatory replacement ordering remains deterministic registration order.

**Lifecycle design gate:** The user has not yet approved whether preferences persist through control changes, zone exits/reentry, Transform, copying or card identity changes, nor how simultaneous preference edits interact with a pending prompt. These are material gameplay/authority decisions. Ask for an explicit ruling **before implementing lifecycle-dependent storage, expiry, serialization, gameplay routing, or client/AI controls**. Independent data contracts and pure validation may be implemented without assuming those policies. Preserve nonrespondable alternate-victory checkpoints, no partial commits, and existing priority boundaries.

## Approved ruling — optional preference lifecycle reset (2026-12-09)

**User-approved lifecycle A:** Each optional replacement ability's Auto-Yes/Auto-No preference is scoped to the **current controller and current battlefield incarnation** of its originating card. A change of controller, battlefield departure/reentry, Transform into a new card identity, or copying resets the preference to **Ask Every Time**. Copies never inherit automation settings. Re-registration must not restore a previous incarnation's preference. Only the current controller may set, change or revoke an active ability preference, and every mutation must validate current source identity, generation, controller and ability registration before updating server state. The approved controller Apply/Decline policy and deterministic mandatory replacement ordering remain unchanged.

**Separate unresolved decision:** If a manual optional-replacement decision is already pending while the controller edits the preference, the interaction (whether the edit affects the in-flight prompt) remains unapproved. Do not implement that interaction until the user decides. Existing terminal checkpoint and no-partial-commit semantics remain authoritative.

## Approved ruling — edits while an optional decision is pending (2026-12-09)

**User-approved policy A:** A change or revocation of an optional replacement ability's Auto-Yes/Auto-No preference affects **future optional replacement decisions only**. If an Apply/Decline prompt has already been issued, that pending prompt retains its original decision identity, legal Apply/Decline options and response path; the preference edit does **not** resolve, cancel, reinterpret or automatically answer that prompt. The pending response must still be validated against the original decision and current match/terminal authorization before committing any action. The preference update is separately authorized to the current controller and must not partially mutate the pending event.

**Implementation boundary:** Capture the decision's policy at issuance and keep its pending choice immutable; subsequent preference edits may update the per-ability store but cannot retroactively change the captured decision. Preserve controller-only mutation, lifecycle-A reset rules, mandatory deterministic ordering and nonrespondable alternate-victory checkpoints. No new response window or gameplay mutation may be introduced at a terminal checkpoint.

## Approved ruling — mixed mandatory and optional replacement ordering (2026-12-09)

**User-approved option A:** Mandatory and optional replacement abilities share **one deterministic ability-registration order**. At each step, find the earliest currently applicable, unconsumed ability in that order. Mandatory effects apply automatically. Optional effects use their originating card's current controller's per-ability **Auto-Yes**, **Auto-No**, or **Ask Every Time** setting: Auto-Yes applies, Auto-No declines, and Ask Every Time requires the controller's validated Apply/Decline response. Apply or Decline consumes that ability for the event lineage, including generated descendants. Re-evaluate all remaining applicable abilities after each rewrite or decision. Preserve the approved controller-only preference lifecycle reset and future-only pending-prompt edit semantics.

**Safety:** No partial gameplay mutation while a manual optional choice is pending. The match executor remains authoritative; pending decisions must validate ability identity, controller and event attempt. Do not introduce new response windows at nonrespondable alternate-victory checkpoints. Trigger placement and simultaneous-event timing remain separate unresolved decisions; request user rulings before dependent behavior.

## Approved ruling — sequential replacement-generated child attempts (2026-12-09)

**User-approved option A:** Replacement-generated child attempts are processed **sequentially in their generated order**. Each child inherits its parent's consumed replacement-effect lineage, and an ability already applied or declined for that lineage cannot be applied again to that child. Finish resolving one child (including any nested descendants) before advancing to its next sibling. If a child requires an optional controller Apply/Decline decision, **suspend the entire parent operation** until the existing pending choice is answered and validated, then resume that child before moving on. Preserve approved combined deterministic mandatory/optional registration order and per-ability automation.

**Commit boundary:** No partial gameplay commits while a generated child's decision is pending. The isolated coordinator may calculate immutable results and suspend continuation, but production gameplay commits must obey the match executor's atomicity, terminal-state and nonrespondable alternate-victory checkpoint rules. The separate question of how simultaneous game events are grouped and when triggers enter the stack remains unresolved and must be asked before dependent implementation.



## Approved ruling — enclosing-boundary trigger placement (2026-12-09)

**User-approved option A:** Capture typed triggers exclusively from committed event facts, accumulating them through the enclosing command, cost payment or stack-item resolution, including nested events. Place the collected triggers on the existing stack only at the enclosing boundary, in deterministic turn-player-first, then ability-registration order. Explicitly account for LIFO placement versus resolution order. Do not resolve triggers inline or open priority windows inside nested event processing. Preserve ordinary Fast-card priority and nonrespondable alternate-victory settlement at its existing checkpoint. A failed parent operation discards its captured triggers. This approval does not decide unrelated simultaneous-event grouping or change source-lifetime and terminal semantics.

## Rules contract to settle and encode in tests

Write these decisions down before migrating a card family. Do not let container iteration or method call placement decide rules implicitly.

1. **Event identity and granularity.** A proposed `DrawOne` is one event. A request to draw N cards is an ordered series of N attempts unless a rule explicitly targets a batch. Damage to each target is its own attempt. A replacement-created child carries its parent's cause and applied-effect lineage; a new action caused by an ability starts a new lineage.
2. **Observed facts.** A trigger observes a committed fact, never an uncommitted proposal. A prevented draw produces no `CardDrawn`. A fully shield-absorbed hit produces no `DamageDealt` and satisfies neither “dealt damage” nor “survives damage.” If useful for replay, shield consumption or prevention may have separate facts that damage-dealt triggers cannot match.
3. **Death.** Define `Died` from the actual play-to-discard move with the appropriate death cause. A move redirected elsewhere, or prevented entirely, emits no `Died`. Preserve a distinct sacrifice cause/fact where cards distinguish sacrifice from ordinary death.
4. **Source lifetime.** An entering card can see its own enter event, and an exiting card can see its own death when its text says so. For simultaneous exits, use the pre-event source snapshot; for entries, use the post-entry state and any explicit incoming-card abilities. A card's abilities remain individually identifiable across zone changes and re-entry.
5. **Trigger timing.** Card triggers capture when their fact occurs and wait until the current command, cost payment, or stack item reaches its trigger-placement boundary. They do not resolve inside a card effect merely because a nested `processEvents()` was called. Move turn-reset and other engine bookkeeping into lifecycle/state rules instead of putting it on the stack.
6. **Ordering.** Preserve the existing turn-player-first, then opponent, card/ability registration order as the initial collection policy. Because stack insertion is LIFO, test the *resolution* order separately. Document any deliberate switch to player-selected or APNAP ordering before implementing it.
7. **Replacement choice.** One applicable mandatory replacement needs no prompt. Multiple applicable mandatory effects use the approved deterministic registration order (see ruling above); optional effects use the approved controller Apply/Decline choice (see ruling above); their relative ordering against mandatory replacements remains unresolved. Use stable ability IDs; validate a response against the pending choice. Re-evaluate applicability after every rewrite. Define a deterministic policy for cases with no affected player.
8. **Deck exhaustion.** Preserve the game's chosen deck-out rule explicitly. Evaluate it against actual draw attempts after replacement processing; a prevented or redirected draw must not cause a deck-out result merely because `draw()` was called.

## Target model

Put typed event data and the coordinator under a focused package such as `com.visitor.game.events`; card-facing ability declarations can live under `com.visitor.card.abilities` or the existing properties layout. Names can change, but keep the following boundaries.

```java
// API sketch, compatible with the project's Java 9 target.
interface Attempt {
    EventId id();
    EventId parentId();
    Cause cause();
    UUID affectedPlayer();
}

interface Fact {
    EventId id();
    Cause cause();
}

interface EventAbility {
    AbilityId id();
    SourceRef source();
    ZonePolicy activeIn();
}

interface ReplacementAbility<A extends Attempt> extends EventAbility {
    Class<A> attemptType();
    boolean applies(A attempt, RulesView before);
    ReplacementResult replace(A attempt, RulesView before);
}

interface TriggeredAbility<F extends Fact> extends EventAbility {
    Class<F> factType();
    boolean matches(F fact, EventSnapshot atOccurrence);
    PendingTrigger capture(F fact, EventSnapshot atOccurrence);
}
```

Use final immutable classes or builders instead of Java records or sealed types: Maven currently targets Java 9. `RulesView` must expose read-only values, not mutable `Card` or collection references that an applicability predicate can modify. `EventSnapshot` should contain just the necessary before/after fields and last-known source information, not a live reference as the sole source of truth.

Each attempt needs a stable ID, optional parent/root IDs, cause (action, source card/ability, combat or cost context), subject, affected player, and typed proposed values. Each fact needs the final values, source and target IDs, controller/zone snapshots where relevant, and a sequence number within its action frame. Add specific types rather than a new generic `Object` payload. Start with `MoveCardAttempt`/`CardMoved`, `DealDamageAttempt`/`DamageDealt`, and `DrawOneAttempt`/`CardDrawn`. Add turn, attack, play, study, discard, knowledge, sacrifice, and transform facts as their old events are migrated.

`ReplacementResult` should have explicit **rewrite**, **prevent**, and **expand into ordered children** variants. A replacement describes work; it does not mutate the game. An `Outcome` returned to the caller reports what committed, including final destination, actual damage, or drawn card IDs. This allows the calling rule to decide subsequent work without guessing from the original request.

`AbilityRegistry` stores ability definitions plus active *registrations*, indexed by event type and source. A registration has source card ID, controller, zone policy, registration order, and a generation/incarnation ID for a new battlefield entry. Register and remove only on the match worker. Support temporary registrations with explicit expiry (turn end, source leaves, or another duration) so `watchUntilTurnEnd` has a direct replacement. A card moving between controllers must update its active controller and ordering consistently. An incoming card's entry replacement must be discoverable before it is registered as a battlefield permanent.

`PendingTrigger` is an immutable instance of a matched ability, separate from its reusable definition. Capture its controller, source ID and last-known source data, triggering fact, and any choices or targets required when it is put on the stack. Recheck targets and other resolution-time conditions when it resolves. An ability whose source has left play must not lose its already captured trigger. Adapt `AbilityCard` as needed so it can represent that instance without depending on a live mutable card for all its data.

## Coordinator and timing

Implement a single `EventEngine` (or equivalent focused rules service) owned by `Game`. Its mutating entry point must be called on the match worker or during pre-publication game construction. It should follow this shape:

```text
perform(attempt, actionFrame):
  assert serialized match ownership
  inspect applicable active replacements against a read-only pre-state view
  choose one according to the rules; ask the player before committing if needed
  apply its structured result; mark that ability applied to this lineage
  repeat on the rewritten attempt or each ordered child
  commit each final attempt through the sole mutation path
  run required state checks; add resulting attempts to the same action frame
  freeze facts and match triggers against their occurrence snapshots
  return the committed outcome to the caller

at the action frame's trigger-placement boundary:
  order captured triggers explicitly
  add them to the existing stack; open the normal response window
```

The coordinator can be re-entered by an ordered card effect on the *same* worker, but it must not dispatch a newly found trigger in the middle of an unresolved ability. Commit effects in their established registration order so a later effect can read an earlier effect's state change. Collect triggered abilities as each fact occurs; defer their stack placement to the boundary. Define boundaries for costs, spell/ability resolution, combat-damage steps, and turn transitions before wiring them in.

Treat a play or activation and its cost payment as one command for trigger placement: costs may commit immediately, but their triggers wait until the action has finished entering the stack. A resolving stack item likewise finishes all of its ordered effects and required state checks before its captured triggers are placed. Give facts a stable chronological sequence within the frame; for example, damage is recorded before a death it causes, even though both triggers wait for the boundary. Test any changed order against the legacy card set.

For each replacement lineage, store the IDs of effects already used or declined. Children created by **replacing** an event inherit that set, preventing a draw doubler from endlessly replacing its own generated draws. A distinct event caused later by a trigger or card effect starts with an empty set. Include a high diagnostic iteration limit that raises an error containing event and ability IDs; never silently stop applying an effect.

Validate every replacement result against the event type's invariants before committing it: amounts cannot become negative, card/source identity must remain meaningful, and a redirect must name a legal destination or recipient. An applicable effect must make a defined change or be consumed as an explicit decline; repeatedly returning an unchanged attempt must not create a loop.

When several mandatory replacement effects apply, use the approved deterministic registration order and re-evaluate after each rewrite. For an applicable optional replacement, its ability controller chooses Apply or Decline using `PendingDecision`/`MatchExecutor.await()` through `Messaging`, subject to the unresolved optional-versus-mandatory ordering and unavailable-controller decisions. Prompt before any mutation for that attempt. Normal actions must remain queued while the worker waits; only control messages can answer, reconnect, or end the match. An optional decline consumes that ability for this lineage. Revalidate the selected ability ID and current applicability before applying it. For mandatory automatic slices, implement no new client prompt initially. Once interactive choices are needed, update the shared protobuf submodule and the client together; preserve existing field tags and give AI the same legal choice set.

Define the choice-policy interface in the core slice and exercise it with a test chooser. Mandatory multi-replacement ordering is approved as automatic registration order. Production must still refuse an optional-choice case until the approved controller choice is implemented and any dependent ordering decisions are settled. If a match ends while a choice is pending, cancel the attempt without committing a partial event.

## Commit and fact details

### Zone changes

Route `Card.moveToZone`, destruction, resolution placement, return-to-hand, donation, discard, and other direct extraction/insertion paths through one move operation. Perform departure cleanup only after the final replacement result is known; do it exactly once. Capture pre-exit ability registrations and card state before cleanup, then apply the actual move and register post-entry abilities before capturing an enter fact. An “enter depleted” replacement must set that state before enter triggers inspect the card. Derive `Died` or `Sacrificed` from the committed move and cause, rather than queueing a death notification in advance.

### Damage

Propose `DealDamageAttempt` before `Damagable.receiveDamage` changes shield or health. Resolve external replacements/prevention, then apply the existing damage calculation in a dedicated committer. Report the actual amount dealt after shield and other mitigation. Capture whether the target survived *at damage settlement*; a later state change must not rewrite that fact. Preserve and test current interactions among shield regeneration, temporary health, trample, lifelink, drain, deadly damage, lethal checks, and combat credit. Trample spillover is a separate replaceable attempt with its own ID. Keep zero-damage/prevented hits out of `DamageDealt` triggers, per the established shield ruling.

### Draws

Turn `draw(player, count)` into an ordered series of `DrawOneAttempt`s. Keep generated cards placed in hand distinct from drawing from the deck. A draw replacement that changes one draw into two should expand into two child attempts carrying its applied-effect lineage; another distinct doubler may still affect those children. Emit one `CardDrawn` for each card actually drawn. Define and test the moment of deck exhaustion against the final attempts. Explicitly handle opening hands and redraws, which currently call `Player.draw` directly.

### Other event families

Publish typed facts for turn start/end, attack declarations, play, study, knowledge gained, discard, sacrifice, and transform at the point each action becomes true. Avoid treating a request or selection as an accomplished event. Keep registration-order semantics for existing card effects. Rule-maintenance actions, such as clearing once-per-turn state, belong in the turn lifecycle or a reusable duration policy rather than an incidental card trigger.

## Example ability declarations

Use a small typed builder only if it reduces boilerplate without hiding event timing. These are behavior sketches, not existing APIs:

```java
// Asset: "If you would draw a card, draw two cards instead."
abilities.replace(DrawOneAttempt.class)
    .whileSourceIn(Play)
    .when((draw, view) -> draw.playerId().equals(controller))
    .with((draw, view) -> expand(draw.child(), draw.child()));

// Unit: "When this unit dies, create a copy in your hand."
abilities.trigger(Died.class)
    .when((death, snapshot) -> death.cardId().equals(getId()))
    .capture((death, snapshot) -> pendingTrigger(
        snapshot.sourceController(),
        () -> game.createCardInHand(snapshot.sourceController(), cardDefinitionId)));
```

For a damage trigger such as `CommandCenter`, match `DamageDealt.actualAmount() > 0` and the target's shield/controller snapshot. For a “survives damage” trigger such as `RegenerativeChamber`, match the committed `survived` field. Both remain false for a fully shield-absorbed hit. A “would die, exile instead” ability rewrites `MoveCardAttempt` from play-to-discard to play-to-exile, so no `Died` fact is created.

## Incremental work plan and gates

1. **Contract and baseline.** Inventory old event consumers and direct mutation paths. Add tests for existing order, self-death, entering triggers, shielded damage, draw/deck-out, and the card examples above. Record expected intentional changes to inline-trigger timing.
2. **Typed core and compatibility bridge.** Add IDs, attempts, facts, source snapshots, registry, coordinator, and action-frame boundaries. The temporary bridge may turn committed facts into legacy `Event`s for unmigrated cards. It must never publish both legacy and new notifications to the same ability. Verify a no-replacement attempt has the same committed result as the old path.
3. **One zone-change slice.** Route destruction and one ordinary move through the coordinator. Implement an automatic “would die, exile instead” test ability. Verify one cleanup, final zone, self-death behavior, and no death fact when redirected. Extend routing to every zone mutation before claiming zone replacements are complete.
4. **Damage slice.** Move damage application behind typed attempts, preserving its existing calculation and combat sequencing. Verify prevention, partial replacement, shield absorption, lethal damage, trample, lifelink, and post-damage triggers.
5. **Draw slice.** Route normal and setup draws. Verify one draw, N draws, two doublers, another replacement on a generated child, empty deck, and each actual `CardDrawn` trigger.
6. **Trigger migration.** Convert `EventChecker` call sites by event family. Move immediate card bookkeeping to explicit lifecycle or once-per-turn state. Keep the current `AbilityCard`/stack presentation where appropriate. Test each converted card's behavior, not just event matching.
7. **Interactive choices.** Add the choice prompt, server validation, protocol/client handling, and AI policy when a real card requires them. Exercise reconnect, timeout, concession, and a response arriving immediately after prompt send.
8. **Retirement.** Remove all remaining legacy event emission and bridge calls. Delete `Event`, `EventChecker`, `Triggering`, `Events.processEvents`, `eventQueue`, `triggeringCards`, and deferred deregistration only after searches and tests prove no callers remain. Update rules documentation and match replay recording to include final facts and replacement decisions as needed.

Keep each slice reviewable and reversible. Do not change the wire protocol or stack priority semantics as an incidental side effect of the first server-only slices.

## Verification matrix

| Scenario | Required result |
| --- | --- |
| No applicable replacement | Same committed action and trigger result as the agreed baseline. |
| Two replacements of one event | Rules-defined choice; each ability applies at most once to that event lineage. |
| Replacement expands an event | Ordered children, inherited applied IDs, independent facts for actual results. |
| Optional replacement declined | Original event continues; declined effect is not offered again for that lineage. |
| Destroy redirected to exile | Card leaves play once; no `Died`; relevant leave-play cleanup still occurs. |
| Self-death / simultaneous deaths | Source's last-known information and eligible triggers survive deregistration. |
| Fully absorbed or prevented damage | No `DamageDealt`; no dealt-damage or survived-damage trigger. |
| Partial damage and lethal damage | Facts report actual amount, survival, cause, and killer before trigger collection. |
| Draw replaced or redirected | Only actual deck draws emit `CardDrawn`; deck-out follows final attempts. |
| Trigger caused by a resolving ability | Captured during resolution, placed at the defined boundary, then resolved through priority. |
| Pending replacement decision | No partial commit; match worker stays authoritative; timeout/reconnect remains safe. |
| Client/AI choice | Same legal options and validated stable ability IDs for both. |

Use focused unit tests for coordinator mechanics and integration tests for real cards and combat. Run the relevant Maven suite after each slice and a full suite before retiring the old path. Review match logs or an AI-versus-AI match for event ordering and serialization once all event families are routed. Avoid changing replay format silently: if the replay needs decisions or facts for fidelity, version its stored representation.

## Completion criteria

- Every mutation that a replacement may affect enters through a typed attempt; no direct path silently bypasses the coordinator.
- Trigger matching uses committed immutable facts and captured source snapshots; no positional `Event.data` casts remain.
- Source registration, expiry, control changes, entry, exit, and simultaneous events have explicit behavior and tests.
- Replacement order, optional decisions, trigger collection, and stack insertion order are documented and deterministic under the chosen rules.
- Existing cards have been audited and migrated, with deliberate handling of formerly inline callbacks.
- Server, AI, client protocol (if used), match logging, and tests agree on the observable event outcomes.
