# OMEN-EVENT-001 — Baseline inventory and migration gates

Status: **initial audit, not runtime migration** (archived in `Guides/archive/` for historical provenance). Repository baseline: `04a11dd12e35834aa1213f69689c590348fb1369d22d13351950eea9bdd2a9ad`. Source: [Unified Event Abilities Implementation Guide](../docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md). Search evidence below comes from GitHub code search of the named repository at audit time; counts are **matching files across the repository**, not call-site counts or an exhaustive pinned-tree census. Repeat against the publication revision before modifying code.

## First-pass migration inventory

| Search expression | Matching files | Initial production owners / examples | Audit implication |
| --- | ---: | --- | --- |
| `Event.` | 170 | `game/Event.java`, `game/parts/Events.java`, many `sets/base` classes | Positional legacy event payloads and direct event factories remain widespread. |
| `addEvent(` | 25 | `Events`, `Actions`, `ClientActions`, `Card`, `Player`, `Combat`, `Damagable`, `TransformCheckpointTransaction` | Inventory each emission and distinguish attempted from committed changes. |
| `processEvents(` | 17 | `Stack`, `Combat`, `Turns`, `Events`, `Actions` | Identify nested dispatch and explicit placement boundaries. |
| `addEventChecker(` | 119 | `Triggering`, `Card`, `Unit`, many card classes | Classify immediate bookkeeping versus actual triggered abilities. |
| `watchUntilTurnEnd(` | 3 | `Card`, `FrenziedMutation` | Preserve expiry and battlefield-generation ownership. |
| `receiveDamage(` | 11 | `Combat`, `Player`, `Card`, `Damagable` | Preserve shield absorption, actual damage and lethal checks. |
| `moveToZone(` | 19 | `Card`, several card classes | Direct zone changes may bypass future replacement coordinator. |
| `extractCard(` | 17 | `Extractors`, `Putters`, `Actions`, `Player`, `Studiable`, `ClientActions` | Track ownership, zone membership and atomic moves. |
| `putTo(` | 44 | `Putters`, `Actions`, `Card`, `Playable`, numerous card classes | Separate internal placement from replaceable game actions. |

Searches include tests, docs and nonproduction matches; the path lists are representative rather than a complete per-call classification. Before a production migration, perform a pinned-tree, call-site-level inventory of each family and record its existing semantics.

## Observed current behavior and baseline tests

- `Event` uses event kinds and positional payloads; `EventChecker` binds a predicate and callback to a card. `Triggering` snapshots intrinsic, external and temporary checkers, invokes callbacks in order, and expires turn-scoped checkers at turn end.
- `Events.processEvents()` processes a FIFO event batch, checking turn-player registered cards before opponent cards. It also settles provisional alternate-victory claims at their event checkpoint. This is **not** equivalent to post-commit stack-trigger placement.
- `Card.enterPlay()` and `leavePlay()` manage registration and deferred cleanup. `Actions.destroy()` queues death before removal. `Damagable.receiveDamage()` applies shield and Health effects before damage notification. `Actions.draw()` and `Player.draw()` require per-path inspection; do not assume every actual draw emits `Event.draw()`.
- Preserve the existing server regressions for `EffectOrderingTest`, `ZoneAndDeckRoutingTest`, `MatchSerializationTest`, and card integration tests. Prior server evidence 983/983 (run 48208040400 at 93991fc7) and integration 120/120 (run 48208039857 at 93991fc7) predate this goal and **do not verify a new event engine**.
- Latest CARDS-001 production revision may have pending CI; do not infer verification from the historical baselines.

## Contract questions before behavior-changing migration

1. Confirm exact granularity of draw, damage, zone change, and replacement-generated child attempts, including inherited applied-effect lineage.
2. Confirm replacement ordering when multiple effects apply, optional-decline consumption, affected-player choice, and deterministic no-affected-player fallback.
3. Confirm trigger capture and placement boundaries for cost payment, stack resolution, combat waves and nested events; distinguish current immediate lifecycle callbacks.
4. Confirm last-known source/controller snapshots, self-death, simultaneous exits, Transform replacement and reentry registrations.
5. Confirm redirection semantics for death/sacrifice, deck-out after prevented draws, and replacement/prevention versus shield and damage-survived facts.
6. Preserve nonrespondable alternate-victory settlement at the current event checkpoint; do not insert an ordinary priority window.

The guide supplies proposed defaults, but proposed timing/chooser policies must not be silently treated as approved gameplay changes. Record approved answers and regression expectations before migrating an event family.

## Next coherent implementation gate

Produce the complete pinned-tree call-site matrix and focused behavioral baselines, then implement typed immutable attempt/fact identities, source snapshots and an isolated coordinator **without rerouting production mutations** until rules choices are settled. When approved, migrate a coherent zone-change slice with a nonduplicating compatibility bridge, followed by damage, draws and trigger families. Do not retire the legacy path until all callers and client/AI/replay acceptance are verified. No protocol changes, client/website validation or deployment in this baseline batch.

## Verified typed foundation implementation batch

Added `com.visitor.game.events` isolated Java-9-compatible immutable event IDs, cause attribution, typed attempts and committed facts, last-known source snapshots, a match-owned ordered ability registration index, replacement lineage bookkeeping and an ordered fact frame. Twelve focused unit regressions cover identity, invalid input, immutable snapshots, registration order and lineage isolation. No existing gameplay method invokes this foundation yet; it cannot duplicate legacy triggers or change alternate-win checkpoints. Production routing and the exhaustive pinned-tree per-call inventory remain open pending approved contract decisions. Exact revision-matched server run 48210144214 passed 1000/1000, integration run 48210144055 passed 120/120 and catalogue run 48210143898 passed 257 records, 26 Transform pairs, zero missing/extra classes at 0399e420539c6057ef83e4f6e3ddddb5f2b69216056643d76ce9bdf3231e8ee2. This verifies isolated types, not production migration.

## Verified pure replacement and committed-outcome contracts

The second isolated foundation batch introduces `ReplacementResult` with explicit rewrite, prevent and ordered expand variants, and `CommittedOutcome` with defensive fact snapshots and explicit prevention status. Ten focused unit tests cover invalid inputs and immutable boundaries. These classes do **not** decide replacement order, mutate game state, place triggers or bridge legacy event emission. The existing search inventory is not a complete pinned-tree per-call classification; further audit is mandatory before routing production actions. Exact revision-matched server run 48210736082 passed 1010/1010, integration run 48210736006 passed 120/120 and catalogue run 48210735885 passed 257 records, 26 Transform pairs and zero missing/extra classes at 9b8afb8bf0d066c291de06b12187359ce582d4046490db3738c5a3ee93fcfe99. No production mutation routing was verified.

## Verified isolated coordinator and source-generation registry

New `EventCoordinator.ActionFrame` collects caller-supplied `CommittedOutcome` instances with prevalidated contiguous fact sequence and explicit closure; no game mutation or trigger dispatch occurs. Registry adds `unregisterSource(cardId,generation)` and immutable ordered `snapshotSource(cardId)`, retaining other incarnations. Twelve focused regressions cover these contracts. This is not the approved replacement selection/priority coordinator; do not wire to `Game` until contract decisions are approved. Exact revision-matched server run 48211605143 passed 1022/1022, integration run 48211605073 passed 120/120, catalogue run 48211605024 passed 257 records, 26 Transform pairs, zero missing/extra classes and 257 artwork matches at 6abdc3b47281e46d6aa332f4c9aa10bd73ae9495b1a0acd249f74c0a63ca228f. Production mutation routing remains unimplemented.

## Pinned-tree scope inventory — initial classification

At revision `f21ab96826239399769c03b7d8af4ca417dcc89c64fda88a69d366aa4fc3649b`, the GitHub recursive tree was complete (`truncated=false`), with 2,621 entries and 341 Java files under `Server/src/main/java`. Of those, 259 paths are card definitions under `sets/`. Core event/mutation ownership includes `game/Event.java`, `game/TransformCheckpointTransaction.java`, `game/parts/{Events,Actions,ClientActions,Combat,Extractors,Game,Putters,Stack,Turns}.java`, `game/Player.java`, `card/Card.java`, `card/containers/EventChecker.java` and `card/properties/{Damagable,Playable,Studiable,Triggering}.java`. This is a **complete pinned-tree path inventory**, not yet a complete per-call classification: search counts and representative owners cannot establish every call's semantics. The full per-call migration matrix remains open and must not be marked complete.

## Verified source controller rebind and duplicate attempt guard

Registry now supports generation-scoped `rebindController` with stable ability IDs, new registration order, and no changes to other incarnations. Isolated frames reject repeated outcome IDs after a successful record, retaining atomic failure behavior. Nine focused regressions added; exact revision-matched server run 48212412094 passed 1031/1031, integration 48212412220 passed 120/120, catalogue 48212412052 passed 257 records and 26 Transform pairs with zero missing/extra classes at f21bda08895fe7a20ce36c0dd4390f6f5e0b4413830a20ab3cda60be9bba4e48. Production routing and legacy event dispatch remain unchanged.

## Core call-site inventory, pinned to `d075c47727550df562d187ad1b7968e0e775562fb8d3709b0dc5903ac53f424c`

Reviewed 18 authoritative core Java files through GitHub at this revision. The following is a **line-level call-site census of matching source lines in these 18 files**, not a complete 342-file production inventory. It uses method names/factory calls as syntactic signals and does not claim that every occurrence has approved trigger timing.

| File | Matching source lines | Observed responsibilities |
| --- | ---: | --- |
| `game/Event.java` | 1 | Legacy draw event factory and other event constructors. |
| `game/Player.java` | 7 | Draw, direct damage, knowledge events, card extraction. |
| `game/TransformCheckpointTransaction.java` | 3 | Terminal-checkpoint Transform event emission. |
| `game/parts/Actions.java` | 19 | Draw, destroy/death, discard, possession, extraction and event checkpoints. |
| `game/parts/ClientActions.java` | 4 | Play, study, attack and card extraction. |
| `game/parts/Combat.java` | 7 | Attack event, damage application and first/ordinary wave event checkpoints. |
| `game/parts/Events.java` | 10 | Legacy enqueue, process and turn events. |
| `game/parts/Extractors.java` | 2 | Card extraction. |
| `game/parts/Game.java` | 4 | Setup draw, extraction and Transform events. |
| `game/parts/Putters.java` | 5 | Zone insertion and extraction. |
| `game/parts/Stack.java` | 2 | Stack/event processing boundaries. |
| `game/parts/Turns.java` | 2 | Turn/event boundary and draw. |
| `card/Card.java` | 17 | Entry, exit, zone move, intrinsic watchers, damage and healing. |
| `card/containers/EventChecker.java` | 0 | Factory/accept implementation; no counted target-call syntax. |
| `card/properties/Damagable.java` | 6 | Damage, shield, lethal, survived-damage events. |
| `card/properties/Playable.java` | 1 | Placement. |
| `card/properties/Studiable.java` | 1 | Extraction. |
| `card/properties/Triggering.java` | 1 | Registration. |

Total: **92 matching source lines**. Search regex was `Event.<factory>(`, `addEvent(`, `processEvents(`, `addEventChecker(`, `watchUntilTurnEnd(`, `receiveDamage(`, `moveToZone(`, `extractCard(`, `putTo(`, or `draw(`. This is **not** a semantic classification of the 259 card-definition files or every direct mutation. Before any production routing, complete the remaining per-call inventory, including the entire card set and direct writes, and approve the ordering/priority contract. Do not treat this scoped census as closure of the first acceptance criterion.

## Verified typed ability declarations and occurrence capture

New `EventAbility` and `EventAbilities` declarations provide typed replacement and triggered ability interfaces, source policies, read-only source lookup and immutable captured-trigger facts. Six isolated tests exercise occurrence snapshots and type contracts. These are definitions only, not live registrations or stack dispatch. Exact revision-matched server run 48213093095 passed 1037/1037, integration 48213093172 passed 120/120 and catalogue 48213093175 passed 257 records, 26 Transform pairs, zero missing/extra classes at c82ed37b3a2589cac3fea05a3d8bc24e18214e8fb64d0019f53f9a25768dc9a8. The first acceptance criterion remains open until the 342 production Java files and their direct mutation sites have been semantically classified.

## Approved mandatory replacement ordering (2026-12-09)

User explicitly selected deterministic automatic registration order (option C) for multiple applicable mandatory replacement effects. Re-evaluate applicability after each replacement and prevent repeat application in one lineage, including generated children. Optional replacement decisions and trigger timing remain unapproved. See authoritative implementation guide for the ruling. No production routing or replacement execution is claimed by this record.

## Verified mandatory replacement evaluator

The isolated `MandatoryReplacementResolver` implements the approved deterministic mandatory registration-order rule with applicability re-evaluation, once-per-lineage consumption and ordered expansion. Ten pure tests cover ordering, prevention and generated child lineage. This evaluator is not connected to gameplay, cannot commit mutations, and does not decide optional replacement policy or trigger timing. Exact revision-matched server run 48214804468 passed 1047/1047, integration run 48214804424 passed 120/120 and catalogue run 48214804532 passed 257 records, 26 Transform pairs, zero missing/extra classes at 2abcafd6f2bd004624193215e0c5320318cb275a87213bb8030853c446f5bfc9. Production routing remains unimplemented.

## Approved optional replacement choice (2026-12-09)

User selected controller Apply/Decline for applicable optional replacements. Decline consumes the ability for the event lineage, including generated children; Apply consumes and executes its replacement. Mandatory replacements retain approved deterministic registration order. Pending choices must be validated and must not partially commit gameplay. Relative optional/mandatory ordering, unavailable-controller fallback, trigger placement and simultaneous-event timing remain open for explicit rulings. This records design approval, not production implementation.

## Approved per-ability automatic optional replacement settings (2026-12-09)

User approved per-ability Auto-Yes, Auto-No, Ask Every Time, controller-only changes and revocation, with automatic decisions consuming the event lineage as manual decisions do. Persistence across control/zone/Transform/copy transitions and pending-decision edits remain unresolved; do not implement lifecycle-dependent storage or runtime routing before asking. See authoritative guide.

## Approved optional preference lifecycle A (2026-12-09)

Preferences are per ability, per controller and per battlefield incarnation; reset on control changes, battlefield departure/reentry, Transform into a new identity and copying. Copies start unset. The current controller alone may mutate an active preference. Pending-prompt edit behavior is not yet approved. See the authoritative guide; no production gameplay routing is claimed.

## Optional preference store foundation (verification pending)

Added match-owned `OptionalReplacementPreferences` for per-ability automatic choices with active registration and controller validation, explicit source reset, and stale generation/controller invalidation. Twelve isolated regressions cover preference changes, revocation, authorization, source expiry, Transform reset and copy noninheritance. Production lifecycle hooks and pending-prompt edits are not wired. Expected server 1059 is unverified.

## Approved pending-prompt edit policy A (2026-12-09)

Preference edits and revocation affect future optional replacement decisions only. Existing pending Apply/Decline prompts retain their original choice and must be answered independently; edits never auto-resolve or cancel them. Pending choices require separate validation at response/commit. See authoritative guide.

## Verified pending optional-decision snapshot contract

Added immutable `PendingOptionalReplacement` to preserve issued prompt identity, original preference and controller/source snapshot across later preference edits. Ten isolated regressions validate independent response identity and future-only edits. Live match pending-decision integration and terminal cancellation remain unimplemented. Exact revision-matched server run 48217443805 passed 1069/1069, integration 48217443817 passed 120/120 and catalogue 48217443982 passed 257 records, 26 Transform pairs, zero missing/extra classes at 59dc2ccfeb530a072b5ad0155738403ec8ba36e673333e41e795d78455238b42.

## Approved combined mandatory/optional replacement ordering (2026-12-09)

User selected one deterministic registration order for mandatory and optional replacement abilities. Mandatory applies automatically; optional uses controller Auto-Yes, Auto-No or Ask Every Time with a validated prompt. Both Apply and Decline consume lineage; applicability is recalculated. Trigger placement and simultaneous-event timing remain unresolved. See authoritative guide.

## Verified isolated mixed replacement evaluator

Added `MixedReplacementResolver` with combined mandatory/optional registration order, Auto-Yes/Auto-No and manual-choice suspension, plus validated continuation independent of later preference edits. Seven focused tests cover ordering, automation and invalid responses. This is not production gameplay routing; child expansion is explicitly unsupported pending dedicated lineage handling. Exact revision-matched server run 48218143230 passed 1076/1076, integration run 48218143067 passed 120/120 and catalogue run 48218143115 passed 257 records, 26 Transform pairs, zero missing/extra classes at 71a87a5368077d7052aa77ed076455bc58c0acd25eb7053603948e64ddf15cc5.

## Verified pending source incarnation validation

The isolated mixed resolver now snapshots the source at manual-choice suspension and validates original card ID, battlefield generation, zone and controller before accepting a response. Five focused regressions cover same-ID reentry, zone change, controller rebind and valid response. This closes an isolated stale-choice safety gap; live match executor integration remains open. Exact revision-matched server run 48218721151 passed 1081/1081, integration run 48218721226 passed 120/120 and catalogue run 48218721202 passed 257 records, 26 Transform pairs, zero missing/extra classes at 8216b28567922be244ba09e0e80d5a1044145f2749641b3a675258a937619a0d.

## Approved sequential replacement child continuation (2026-12-09)

User approved sequential generated-child resolution, depth-first nested descendants, whole-parent suspension for a pending child choice, and inherited consumed-effect lineage. No partial gameplay commits during a pending choice. Trigger placement and simultaneous-event grouping remain unresolved. See authoritative guide.

## Verified sequential child continuation foundation

New isolated `ReplacementChildContinuation` evaluates generated children in depth-first generated order, suspends the parent for pending optional choices and exposes committed attempts only after the entire operation completes. Eight focused regressions cover ordering, suspension, continuation, prevention and consumed-effect lineage. This is not live Game or MatchExecutor integration; external response validation is still required. Exact revision-matched server run 48219623545 passed 1089/1089, integration run 48219623564 passed 120/120 and catalogue run 48219623571 passed 257 records, 26 Transform pairs, zero missing/extra classes at 44706b58e0f63071c0d022bd2d97a0cdf36cc76166b9c45573dc4b88822ef26f.

## Child continuation lineage integrity (verification pending)

Confirmed isolated continuation accepted forged lineage roots, forgotten consumed effects and swapped pending attempt identities. Added validation of root continuity, monotonic consumed-effect sets and pending attempt identity before recording outcomes. Five regressions added. Projected server 1094 pending CI; real match-executor integration remains open.

## Pending evaluator and single-instance duplicate-resume guard (verification pending)

Reject evaluator-generated PENDING outcomes that forge lineage roots, discard consumed effects or change the attempt ID before suspension. A continuation instance rejects a second successful resume of the same suspended state, while invalid answers remain retryable. Seven isolated regressions cover these boundaries. This is an in-memory guard, not durable replay protection or live match-executor integration. Expected server 1101; revision-matched verification pending.

## Approved atomic generated-child commit policy A (2026-12-09)

The user approved all-or-nothing publication of the complete sequential depth-first child operation after validation in transactionally isolated state. A later invalid child aborts every earlier child mutation and fact, including costs; no partial salvage or implicit replay. Production match-executor integration and real-engine rollback tests remain outstanding. Previous pending-lineage batch passed server 1101/1101 (48220449884), integration 120/120 (48220449830) and catalogue 257 records (48220449847) at 075f6bc0d26c558aa181665ac09f3d59ce792051387178de25e383a89628bfa1.

## Current pinned core call-site audit — 21fa7e95 (partial, not exhaustive)

The GitHub recursive tree at `21fa7e95a96a94215cafdf7a9e9bd97b417851854e1174ec7a47810fe92c2077` contains 349 production Java files (90 outside `sets/`). The following named production files were read and matching source lines classified. This is a partial source-line census, **not** the required complete per-call inventory across all card classes; lines may contain more than one call and indirect calls remain to be traced.

| Owner | Matching source lines and current semantic boundary |
| --- | --- |
| `parts/Actions.java` | 29 direct draw; 41,170,198,236 extract; 68 sacrifice and 70 death queued around destroy; 85,96,109 discard; 139 immediate mobilize; 200,239 placement; 269,287 event flush. Audit pre/post-mutation ordering and costs. |
| `parts/Events.java` | 35,39,43 immediate debt/forecast facts; 50,57 enqueue and 54,66 process; 137,143 turn boundaries. Legacy FIFO and alternate-victory checkpoint ownership. |
| `game/Player.java` | 76–77 damage delegation; 149 knowledge event; 196,354 extraction. Setup draws are called from Game. |
| `card/properties/Damagable.java` | 130 blocker survived; 177 damage entry; 184 shield absorbed; 240 action kill; 246–247 health survived and actual damage fact. Do not conflate prevented damage and shield absorption. |
| `parts/ClientActions.java` | 66 extraction; 69 play-card event; 125 study; 184 attack. User-command authority and event checkpoint boundary. |
| `parts/Extractors.java` | 16,18 extraction delegates; must preserve zone identity and reject invalid participants. |
| `parts/Putters.java` | 27,38 extraction; 48,54,60 placements. Multiple overloads may bypass replaceable transition attempts. |
| `parts/Combat.java` | 60 attack; 75,90,146,158 event flush; 103,107 player/card damage. Combat wave and lethal boundaries. |
| `parts/Stack.java` | 17,33 event flush. Existing response and trigger placement boundary. |
| `parts/Turns.java` | 72 event flush. Turn checkpoint. |
| `parts/Game.java` | 117–118 setup draws; 147 extraction; 168 Transform event. Setup, Transform and terminal checkpoint semantics. |
| `card/Card.java` | 230 enter-play event; 243 temporary watcher; 266,272–273 zone change; 280–326 event-checker registrations; 333,337 zone helpers; 382–383 damage; 392 heal; 402 attack gain. Source generation and lifecycle bookkeeping. |
| `card/properties/Playable.java` | 103 placement. Distinguish casting cost/stack resolution from final zone mutation. |
| `game/MatchExecutor.java`, `game/PendingDecision.java` | No direct calls matching these legacy mutation/event patterns in inspected source; inspect executor ownership, pending response authorization and replay independently. |

**Remaining census:** inspect all 259 `sets/` classes plus remaining core production classes and classify every actual call by attempted action, mutation commit, fact emission, immediate bookkeeping, trigger registration, and terminal/stack boundary. Reconcile dynamic dispatch, direct `draw`/`putTo`/`extractCard` and the baseline's search-file counts before rerouting a production event family. The approved atomic child policy does not by itself supply a safe transaction implementation or protocol contract.

## Production atomicity architecture decision gate — 2026-12-09

The approved all-or-nothing failure *rule* does not choose the underlying transaction mechanism. At pinned `ddcea9bb2741ef673e2dc2b52532b03ed1f79607c71f0ed8fd6194423351d336`, `MatchExecutor` serializes match actions and services control replies during `await`; it does not expose state snapshot, rollback or atomic publication. `Game` extends `ClientActions` with mutable match-owned players/cards/stack; `Actions`, `Putters`, `Card` and `Damagable` mutate these objects directly, and `Events.processEvents` performs inline callbacks and alternate-win checkpoints. `Messaging.ask` sends a live pending prompt and `MatchRecorder` writes replay records immediately. Consequently, executing children against the live Game and rolling back on failure would risk externally visible prompts, events, replay entries, clocks and partial mutations. A staged transaction that validates every child before a single authoritative commit is required, but whether to introduce an isolated shadow Game/commit model or a reversible journal is a material architecture choice. Do not implement the dependent live transaction until the user selects the mechanism; continue the exhaustive call-site inventory and pure, nonmutating regression work independently. Neither option may alter approved event ordering, nonrespondable alternate-victory checkpoints or manual-only client verification.

**Census progress:** The pinned recursive tree contains 349 production Java files, including 259 card classes. The previously documented core call-site classification remains partial. A new direct GitHub connector scan of the first 12 sorted production files confirmed 20 matching legacy event/mutation expressions in `Card.java`, 10 in `Damagable.java`, one in `Playable.java` and one in `Studiable.java`; this is a pattern-match count, not a semantic call-site total. Exhaustive per-call inventory remains open and must not be claimed complete.

## Approved isolated staged transaction architecture A (2026-12-09)

The user selected architecture A. A transactionally isolated staged match-state model must validate the complete sequential depth-first operation before one match-owner-controlled commit; failure discards all staged mutations and buffered facts, replay and outward effects. No shallow aliasing of live Game, cards, zones or registries may masquerade as isolation. This resolves the prior architecture decision gate, but not the outstanding exhaustive per-call census, concrete state-model coverage, real-engine integration, rollback/replay acceptance or other material gameplay ambiguities.

## Isolated match-owner value staging foundation (verification pending)

Added `StagedMatchTransaction` with immutable defensive value snapshots, match-worker ownership checks, staged writes, buffered fact labels, validation-before-publication and one-shot close/abort. Six focused real `MatchExecutor` regressions exercise worker serialization, invalid later-child abort, no early publication, immutable snapshots and duplicate commit rejection. **This is not production Game integration:** the publisher interface requires a prevalidated nonthrowing atomic state swap, no arbitrary live mutations; no card/zone/damage/draw routing, replay buffering, prompt transport or full per-call census is claimed. The required complete Game state representation and event publication remain open. Expected server 1107; CI pending.

## Atomic immutable-root publication hardening (verification pending)

Revision `ca97fd1e` was verified by server 48221838667 (1107/1107), integration 48221838560 (120/120) and catalogue 48221838489 (257 records, 26 Transform pairs, 257 artwork matches). Added `StagedMatchTransaction.commitAtomic` for one indivisible `AtomicReference<Snapshot>` compare-and-set publication, validating before publication and rejecting stale roots, validation failure and repeated publication. Four focused MatchExecutor regressions added; expected server 1111. Existing callback publisher is explicitly deprecated and cannot guarantee rollback on partial callback failure. The atomic root currently represents only isolated integer values, not the complete live Game, event facts, replay or client messages. No production mutation family is routed yet.

## Pinned catalogue call-site audit, bounded batch 1 (2026-12-09)

At `997eb77323fc2daa172636d48a621f747b8182eddc2e52cb9a984d25fd08cf66`, the recursive Git tree is complete (`truncated=false`), with **350** production Java files: 91 core/non-sets and 259 under `sets/` (including `MulticolorEffects`). The previously stated 349-file count predates `StagedMatchTransaction` and must not be treated as the current denominator. The first 10 sorted `sets/` files were retrieved and scanned for legacy event/mutation expressions, with the following line-level results:

| File | Lines / semantic classification |
| --- | --- |
| `sets/MulticolorEffects.java` | 63, 67 `addEventChecker`: shared external trigger registration; classify callback timing before migration. |
| `base/ASoulforASoul.java` | No matching expression; inspect indirect effects during final census. |
| `base/AbsoluteDominion.java` | 21, 24, 27 `addEventChecker`: Turn_Start/Turn_End registrations; trigger versus immediate bookkeeping review required. |
| `base/AbsoluteUnderstanding.java` | 21 `game.draw`: direct card draw; typed draw attempt and deck-out checkpoint required. |
| `base/AcceleratedLearning.java` | 16 `game.draw`: direct card draw; same draw/deck-out migration boundary. |
| `base/AcceleratedMutation.java` | No matching expression; indirect effects remain to inspect. |
| `base/AcceleratedWarhead.java` | No matching expression; indirect effects remain to inspect. |
| `base/AdaptiveBulwark.java` | 23 `addEventChecker`: card-owned trigger registration. |
| `base/AdvancedCognitiveTheory.java` | 15 `game.putTo`: creates a new card directly in Hand; generated-card ownership and replaceable zone entry require classification. |
| `base/AegisCommander.java` | 23 `addEventChecker`: Turn_End trigger registration. |

This is 10/259 `sets/` files inspected in the new pinned batch, **not** a complete semantic inventory. Full production migration remains blocked on classifying all direct and indirect mutation paths and safely representing the full Game state; no live routing is claimed.

## Match-owned isolated event root (verification pending)

`Base` now owns a private atomic immutable event value root and exposes protected owner-only staging dependencies; `Game` begins and publishes isolated value transactions through the existing `MatchExecutor` owner. Eight real-Game regressions verify worker authorization, all-or-nothing value validation, duplicate/stale publication, abort, immutable snapshots and per-match isolation. Expected server 1119. This is **not** a full Game transaction or live replacement routing: card/zone/health/stack state, outbound messages, terminal claims and replay are not included in this value root. No existing gameplay mutation path is rerouted. The 350-file census remains incomplete.

## Real Game isolated typed operation bridge (verification pending)

Added `Game.executeStagedEvent`, which submits a complete isolated typed-value operation through the actual `MatchExecutor`, stages caller-provided ordered value changes, validates before atomic immutable-root publication and aborts on staging/validation failure. Seven new real-Game regressions cover sequential visibility, later-child failure, validation failure, worker serialization, rejected input and validation count (expected server 1126). This **does not** route legacy Game mutation methods, real card zones, damage, draws, event facts, replay or external messages. No claim of full Game transactionality is made. Previously verified `1116aeee` server 1119/1119 (48222755043), integration 120/120 (48222755118), catalogue 257 records (48222755086).

## Pinned sets semantic audit — bounded batch 3

At `1116aeee42625ae9210f7460ad2b26f71b2409efe1e9739eab0f3a65578d1014`, reviewed sorted `sets/` entries 26–45 inclusive (20 files), continuing earlier entries 1–25. Direct matching call sites: `BallisticTheory:14 putTo` generated Hand; `BarrierEngineer:22 addEventChecker` Enter_Play; `BarrierRecyclingSystem:20 addEventChecker` Shield_Damage_Absorbed and `29 draw`; `Bioinformatics:15 putTo` generated Hand; `BiologicalFortification:15 putTo` generated Hand; `BlitzRobbers:34,35 addEventChecker` combat-damage callbacks with `34 draw`; `BloodPrice:28 addEventChecker` turn start and `29 draw`; `Bloodrunner:21 addEventChecker` self-death; `CalculatedAssault:32 draw`. The remaining files in this batch (`Banish`, `Barracks`, `BastionEvolution`, `BloodAmmunition`, `BloodfireDemolitionist`, `BoneAltar`, `Bonebreaker`, `BorrowedVictory`, `CalculatedErasure`, `CarrionFeeder`, `CarrionMutator`) had no matches under the defined pattern; indirect mutation paths still require inspection. Census is now 45/259 sets files, not a complete 350-file semantic audit.

## Isolated card zone/health transaction model (verification pending)

Added immutable `StagedCardState` card identity/controller/zone/health values and match-owner-controlled `Game.beginCardStaging`, `initializeCardStaging`, `publishCardStaging`. Seven real Game tests cover staged sequential damage+move, later invalid child preserving original state, validation failure, stale and duplicate publication, worker authority and immutable snapshots. Expected server 1133. This is a **separate isolated value model**, not a live `Card` clone: legacy cards, zone collections, damage modifiers, replacement dispatch, replay and client messages are not yet routed through it. No claim of full gameplay rollback. Prior `1cb91a` passed server 1126/1126 (48223184744), integration 120/120 (48223184608), catalogue 257 records (48223184697).

## Pinned sets audit — batch 4 (files 66–85)

At `1cb91a065430352634c17651a41cb4f19b4a7de6135ccfc1c28ee0d43d30efd9`, scanned the next 20 sorted `sets/` files. Matches: `DefenseNetwork:21` turn-start checker; `DefensiveCalculation:33` draw; `DeploymentTruck:30` self-death checker; `DirectedEvolution:36` draw; `DirectorateHeadquarters:21,24` turn-start/end checkers and `23` draw; `DiscardedSpecimen:21` turn-end checker; `DoomsdayArsenal:21` attack checker; `DoomsdayCultist:27` self-death and `29` enter-play checker; `EconomyofSouls:18` sacrifice checker; `EmergencyResupply:25` draw; `EncyclopediaofMutations:15` generated Hand insertion; `EnergyConversion:19` conditional draw. No direct matching expressions in `Deathbringer`, `DeathfedGrowth`, `DestructiveLeadership`, `Disassemble`, `Drone`, `Dropship`, `EmergencyOverdrive`, `EndlessSkies`; indirect mutation analysis still required. Pinned sorted sets census 85/259, total production 350 files; not exhaustive.

## Typed card attempts in isolated Game card root (verification pending)

`StagedCardState.apply` accepts typed `MoveCard` and `DealDamage` for staged zone and health values. Move checks affected-player/controller ownership; unsupported attempts fail closed. Three real Game tests cover atomic typed move+damage, controller rejection and unsupported DrawOne rejection. Expected server 1136. This does not mutate live `Card`, player zone collections, shield/damage mechanics, event facts or replay, so real gameplay migration remains open.

## Pinned sets audit — batch 5 (files 86–105)

At `ba5bc47803b1f72d607e9788dae9f015a4abad863a46cd07c4b127d70b33c44c`, 20 additional sorted `sets/` files were inspected. Direct matches: `EternalSpawn:31` self-death checker and `32` generated-card draw; `EvolutionaryCrucible:21` turn-end checker and `26` draw; `EvolutionaryIncubator:27` damage checker and `36` turn-end checker; `EvolutionaryInsight:24` draw; `EvolutionaryOverseer:22` attack-gain checker, `29` Transform checker and `38` draw; `ExperimentalBreakthrough:18,20` draw; `ExperimentalDrone:25` Forecast checker and `38` draw; `FallenGuardian:27` checker; `FleshboundColossus:18` turn-start checker; `ForbiddenAutopsy:33` draw. No matching direct calls in `EternalLaw`, `ExperimentalSerum`, `ExplosiveShot`, `FeralAssault`, `FireAtWill`, `FlameStrike`, `FlameSweep`, `FleshHarvester`, `ForbiddenResurrection`, `Fortress`; indirect effects still require classification. Pinned sets audit 105/259; total production 351 Java files, not exhaustive.

## Real match-worker typed card operation bridge (verification pending)

`Game.executeStagedCardAttempts` copies an ordered list of typed attempts before queueing, then applies each to the isolated card-state transaction on the real match worker, validates and publishes once or aborts on any failure. Six real Game tests cover move/damage success, later invalid move abort, unsupported draw, failed validation, serial execution and invalid list. Expected server 1142. This is **not** live Card/zone/damage engine routing or replay publication; no legacy mutation path changed.

## Pinned sets audit — batch 6 (files 106–125)

At `e8e01f9e2aeab6b15d8ca10461c9ad70fc4f93915328a83d251f6164d297f908`, inspected the next 20 sorted `sets/` files. Direct matches: `FrenziedMutation:34` turn-scoped watcher; `FuneralRites:15` generated Hand insertion; `FuneralSentinel:27` checker; `GeneticMemory:26` zone move; `GraveRetrieval:25,31` discard-to-Hand moves; `GravefrontRecruiter:23` Death checker; `GreaterSacrifice:33` draw; `HitTeam:31` attack checker and `35` combat-damage checker; `ImprovisedDemolitions:15` generated Hand insertion; `InfernalAccountant:25,28` Debt_Incurred/Debt_Repaid checkers; `InfernalContract:13` draw; `InsurgentCommander:22` Enter_Play checker. Other scanned files had no direct pattern match, but indirect mutation analysis remains open. Pinned sets audit 125/259; total production 351 Java files.

## Typed batch duplicate attempt identity (verification pending)

`Game.executeStagedCardAttempts` now rejects repeated `EventId` values within a single queued typed card batch before executing, with one real Game regression. This is **not** persistent replay protection across batches or reconnects; authoritative legacy Game mutation, replay and external-effect routing remain outstanding. Expected server 1143.

## Pinned sets audit — batch 7 (files 126–145)

At `3b555f91327de82c0cb19f072835956fff7b69dba7a95592cdfd888975b404ea`, scanned 20 more sorted `sets/` classes. Direct matches: `KeeperoftheDead:23,24` turn-start/death checker and `35` discard-to-Hand move; `KnowledgeHarvester:22,24` turn-start and Knowledge_Gained checkers; `LastCredit:15` draw; `LastingTribute:46` draw; `LivingEcosystem:20` death checker; `LogisticsCoordinator:23,26` Enter_Play and Mobilized checkers; `MutationCatalyst:19,20` turn-start and damage checkers. Other scanned classes had no matching direct expression, but indirect mutation analysis remains open. Pinned sets census 145/259; total production 351 Java files, not exhaustive.

## Match-owned typed card replay identity gate (verification pending)

`Game` now tracks successful isolated typed card attempt IDs across batches on its match worker; a repeated committed ID is rejected before staging. Failed staging or validation does not consume identity. Two real Game regressions added (expected server 1145). This is volatile, match-instance-local state and **not** persisted replay protection, nor live gameplay event routing. Do not treat it as a production idempotency guarantee.

## Pinned sets audit — batch 8 (files 146–165)

At `fa443733676f4f9c84b41677d7d3e2796e467ebf0d2da15177b845562ce8f057`, scanned 20 sorted `sets/` files. Direct matches: `Necrobiology:15` generated Hand insertion; `Necropainter:35,45` sacrifice/death checkers; `NecroticInquiry:27` discard-to-Hand move and `31` draw; `NeuralAnalyst:23,33` Knowledge_Gained checkers; `NeuralAscendant:19` turn-start, `20,23` knowledge checkers and `22` draw; `NeuralCollective:21` play checker; `NotoriousRaiders:18` combat-damage checker and `20` draw; `OccultSciences:15` generated Hand insertion; `OracleofSingularity:22` turn-start and `23` knowledge checker; `OverclockedRaider:29` checker; `PactAscendant:22` debt checker; `PactKeeper:21,27` debt incurred/repaid checkers; `ParallaxEntity:22` draw. Remaining scanned classes had no matching direct expression; indirect effects remain open. Pinned sets audit 165/259, production 351 Java files.

## Pinned sets audit — batch 9 (files 166–185)

At `c87f10836db01749fc104768192866bfb3b745b2471ceb334670cece1e9e02dd`, scanned the next 20 sorted `sets/` classes. Direct matches: `PatientZero:21` Health_Damage_Survived checker; `PitbornBruiser:17` damage checker; `PredictiveDefense:15` generated Hand insertion; `PredictiveDrone:19` turn-start checker; `Prefire:27` play checker; `PrinciplesofPrediction:16` placement in Play; `ProbabilityEngine:23,27` Forecast_Completed and Turn_End checkers; `ProtectiveEngineering:15` generated Hand insertion. Other 12 files had no matching direct pattern; indirect effect and invocation classification remain outstanding. Pinned sets audit 185/259, 351 production Java files total. This is a source-expression census, not a complete semantic inventory.

## Live mutation routing safety gate

`Game.executeStagedCardAttempts` publishes only `StagedCardState.Snapshot` values. `Actions`, `Putters`, `Card`, `Damagable`, `Events` and `Messaging` still mutate or expose live game state, trigger callbacks, emit messages and replay entries. A value-only card snapshot cannot serve as an authoritative transaction for these operations; wiring live damage or zone changes to it without a full isolated state model would violate approved whole-parent atomicity. Before routing production calls, implement complete state ownership for card incarnations, player zone collections, modifiers, shields, trigger registries, stack, pending prompts, RNG and terminal checkpoints, plus buffered outward effects and durable replay. No production mutation reroute is claimed in this audit.

## Pinned sets direct-expression census completed — files 186–259 (2026-12-09)

At `c8b4ad0522b23d52a39dd5c4c4a3f6c707c2b591252fc20e6f22954002381e56`, all remaining 74 sorted `sets/` Java files were retrieved in bounded GitHub connector batches and scanned for direct legacy event, zone, damage, draw and registration expressions. This completes **259/259 file-level direct-expression inspection**, not the exhaustive per-call semantic inventory: indirect helper calls, dynamic dispatch, overloaded methods and all 92 non-sets production Java files still require full semantic classification.

- Files 186–205: `QuantumReactor:20,23,24` trigger registrations and `29` draw; `RapidRegenerator:22` Health_Healed; `RavenousVampire:32` damage checker; `RealityArchitect:26` Play_Card; `RealityShaper:22` Enter_Play; `Reanimator:28` death; `RecklessMercenary:21` combat damage; `RecycledBiomass:40` draw; `RegenerativeChamber:24,26` turn-start/damage; `ResearchLaboratory:24,26` turn-start/knowledge; `Ressurrector:33` death; `RitesofRuin:14` generated Hand insertion. Other files in this range had no direct pattern match.
- Files 206–225: `ScriptureoftheDeparted:16` placement into Play; `SecurityOfficer:33,40` shield-absorption and blocker-survival checkers; `ShieldedSkirmisher:30` checker; `SingularityProtocol:25` Play_Card; `SoulArchivist:27,29` turn-start/death and `44` return to Hand; `SoulBroker:15` draw; `SoulPainter:18,24` death/sacrifice; `SoulResearchFacility:28` draw; `SpoilsofWar:23` draw; `Stormtrooper:30` self-death; `StrategicReinforcements:32` draw. Others had no direct match.
- Files 226–245: `SurvivaloftheFittest:35` draw by selected IDs; `SymbioticColony:17` heal checker; `TacticalDataRunner:30` checker; `TacticalGenius:36` Attack; `TheBloodworks:23,25,31` turn-start/death/sacrifice; `TheEndlessFuneral:21` sacrifice; `TheFinalEvolution:19,25` Transform/turn-end; `TheForbiddenTestament:14` generated Hand insertion; `TheGreatOffering:22,33` sacrifice/turn-end; `TheIronCitadel:21` turn-start; `ThePerfectOrganism:20` death; `ThePrimeOrganism:22,30` Enter_Play/turn-end; `TheProgenitor:24` damage; `TheTheoryofEverything:18,21` turn-start/end; `TheUnhallowed:30` draw and `32` sacrifice; `TotalWar:21,30,36` attack/death/turn-end. Others had no direct match.
- Files 246–259: `UnstableChimera:20` turn-end; `UrbanWarfareManual:16` placement into Play; `Vampireling:32` self-death; `VanguardCaptain:30` checker; `VeteranHitTeam:18` attack; `WarStrategist:22` attack; `WeaponsDevelopmentFacility:23,30` damage/turn-end; `ZombieAmalgam:32` self-death. Others had no direct match.

**Unresolved:** Existing legacy `Game` mutations and event callbacks remain outside isolated card-value staging. Do not equate direct-expression census completion with full semantic or transactional coverage, nor claim production rollback or durable replay. The user-approved isolated staging architecture and all-or-nothing child failure rule remain binding.

## Core-owner and indirect semantic routing inspection — pinned `ea0970bb9bea` (2026-12-09)

This is a **source-level semantic inspection of ten critical non-sets owners**, not closure of the complete 92-non-sets / 259-sets indirect and dynamic-dispatch census. GitHub's complete pinned tree contains 92 production Java files outside `sets/`; all 259 `sets/` files had previously received a direct-expression scan. Line references below are 1-based in the pinned sources. No runtime migration is implied.

| Authoritative owner / source lines | Observed live mutation and indirect path | Transaction requirement / risk |
| --- | --- | --- |
| `parts/Actions.java:26-32,36-51` | Count draw delegates to `Player.draw` then checks deck exhaustion; selected-card draw extracts then directly inserts into hand; generated-card draw inserts without an extraction. | Stage deck order, hand membership, card zone, generated identity and deck-out terminal checkpoint together; no outward draw fact for a prevented draw. |
| `game/Player.java:69-74,76-81,85-103` | `draw` extracts from deck and mutates hand/zone; `receiveDamage` delegates to `Damagable` and may end game; `discard` and `discardAll` mutate lists and card zone directly. | Include player-owned containers, health and terminal state in one isolated root. |
| `parts/Actions.java:55-73` | `destroyWithCombatCredit` emits sacrifice/death and increments unit-death count **before** `Card.destroy` moves the card. | Capture last-known source and death cause; stage death counters, event facts, card departure and trigger lifetime atomically. |
| `parts/Putters.java:13-42,48-65` | Deck-top/bottom placement invokes `leavePlay`, extracts and reinserts; generic `putTo` directly mutates zone/list and restores discard health. | Stage registration, continuous-health/lethal checks, deck order and discard health restoration; do not replace generic insertion alone. |
| `parts/Extractors.java:16-28,30-52` | Extraction searches player containers and stack, then sets `Zone.None`; helper methods can extract multiple cards and copies. | An intermediate `None` must never escape a failed operation or be observed as a committed transition. |
| `card/Card.java:230-273,332-337` | `enterPlay` dispatches immediately, `leavePlay` manages registrations and attachments, `moveToZone` composes extraction and insertion; `destroy` delegates to move. | Snapshot battlefield incarnation and attachment/trigger registration, including reentrant callbacks, before committing. |
| `card/properties/Damagable.java:177-248` | Shield consumption and event, trample recursion, health mutation, lifelink/drain, deadly/lethal destruction and damage facts occur interleaved. | Stage shield, actual damage, secondary trample target, healing, death, and facts as a single validated lineage; buffer callbacks and messages. |
| `parts/Combat.java:60-158` | Attack event and multiple `processEvents` checkpoints bracket combat waves; damage delegates to player/card receivers. | Preserve existing first/ordinary-wave checkpoints and battlefield generation validation. |
| `parts/Events.java:50-66,137-143` | `addEvent` may process immediately; turn start/end dispatch uses this path. | Separate lifecycle bookkeeping from delayed stack triggers without duplicating legacy dispatch. |
| `parts/Messaging.java:223,247` | Match snapshots are recorded during outward messaging; `MatchRecorder` flushes JSONL actions/snapshots. | Buffer serialization/replay/outward effects until validated commit; a write-ahead or atomic durable record contract must precede claims of crash-safe replay. |

**Critical dependency graph:** `Actions.draw -> Player.draw -> Deck.extractFromTop`; `Actions.destroy -> Card.destroy -> Card.moveToZone -> Extractors.extractCard + Putters.putTo`; `Combat.dealDamage -> Player/Card.receiveDamage -> Damagable.receiveDamage -> game.destroy / game.dealDamage / game.gainHealth / game.heal / Events.addEvent`; `Messaging -> MatchRecorder.snapshot -> live Game serialization`. These indirect edges demonstrate why a typed value-root CAS cannot safely be treated as authoritative gameplay publication.

**Next required inspection:** remaining 82 non-sets owners (including `Deck`, `Stack`, `ClientActions`, `TransformCheckpointTransaction`, `Triggering`, `MatchExecutor`, `PendingDecision`, `MatchRecorder` and server endpoints), all dynamic dispatch and mutable container aliases, then per-call semantics across the sets helpers. Preserve the approved isolated staged architecture, depth-first child ordering, no partial effects, nonrespondable alternate victory and ordinary Fast priority. The full production routing gate remains **open**.

**Revision-matched CI:** `ea0970bb9bea` server run `48232548954` passed 1149/1149 and integration `48232548970` passed 120/120, confirmed against independently retrieved `runner-reports` JSON. Catalogue workflow `48225274651` and its independently retrieved report passed at earlier `02c9186e` (257 records, 26 Transform pairs, 257 artwork matches); no catalogue run at `ea0970bb9bea` was found. These results do not verify live transactional routing.


## Non-sets production direct-expression sweep — pinned `fe70d1567158` (2026-12-09)

The complete GitHub recursive tree was retrieved and all **92/92 non-sets production Java files** were fetched individually at this revision. A source-line direct-expression sweep searched `Event.*(`, `addEvent(`, `processEvents(`, `addEventChecker(`, `watchUntilTurnEnd(`, `receiveDamage(`, `moveToZone(`, `extractCard(`, `putTo(`, `draw(`, and `destroy(`. This is a **direct-expression sweep, not a complete semantic classification of every indirect call, inherited dispatch, mutable alias or generated effect**. The earlier 259/259 sets direct-expression sweep is separate. The repository currently has 351 production Java files: 259 sets and 92 non-sets.

Direct-expression hits in notable owners (1-based line numbers at pinned revision):

| Owner | Matching source lines | Interpretation / follow-up |
| --- | --- | --- |
| `card/Card.java` | 230,234,243,261,266,272,273,280,281,295,302,326,332,333,337,382,383,392,402 | Entry/exit, watchers, card zone transfer, damage and legacy events; inspect indirect registration and attachment mutations. |
| `card/properties/Damagable.java` | 130,177,184,189,240,242,246,247,572,619,643 | Damage/shield, destruction and callbacks; direct-field writes and secondary effects are not exhaustively counted. |
| `card/properties/Playable.java` | 103 | Placement and resource semantics via indirect helpers. |
| `card/properties/Studiable.java` | 46 | Extraction and study effects. |
| `card/properties/Triggering.java` | 79 | Registration; lifecycle, expiry and dispatch are mostly indirect. |
| `game/Player.java` | 69,76,77,114,149,196,354 | Player draw/damage/extraction; direct list and health mutation also present. |
| `game/TransformCheckpointTransaction.java` | 22,64,119 | Transform event emission and callback lifecycle. |
| `game/parts/Actions.java` | 26,29,36,41,47,55,68,70,72,76,85,96,109,139,170,182,190,198,200,236,239,265,268,269,285,286,287 | Draw, discard, death, ownership and nested event checkpoints. |
| `game/parts/ClientActions.java` | 66,69,125,184 | Accepted play/study/attack dispatch; payment/stack behavior requires indirect tracing. |
| `game/parts/Combat.java` | 60,75,90,103,107,146,158 | Attack and damage waves, nested event checkpoints. |
| `game/parts/Events.java` | 35,39,43,50,54,57,58,66,137,143 | Legacy queue and dispatch. |
| `game/parts/Extractors.java` | 16,18 | Removal; hidden helper and stack-list mutations. |
| `game/parts/Game.java` | 245,246,275,296 | Setup/Transform direct signals; typed staging is a separate isolated root. |
| `game/parts/Putters.java` | 17,27,38,48,54,60 | Zone insertions and lethal checks. |
| `game/parts/Stack.java` | 17,33 | Resolution and event processing boundaries. |
| `game/parts/Turns.java` | 72,100 | Turn checkpoint and draw. |

Other non-sets owners were fetched and had no matching direct-expression lines under this narrow search, including `Deck`, `MatchExecutor`, `PendingDecision`, `MatchRecorder`, `Messaging`, `Base`, `EventFoundation`, `MixedReplacementResolver`, `StagedCardState`, `StagedMatchTransaction`, `GameServer` and the endpoint classes. **Zero syntactic hits is not evidence of no mutation or no event ownership**: for example `Deck.extractFromTop`, `MatchRecorder.snapshot`, `Messaging`'s snapshot calls and `Base`'s replay/action bookkeeping are consequential indirect paths.

**Remaining gate:** Classify all indirect calls and state writes across these 92 owners and the 259 sets classes, with actual lifecycle/trigger semantics, source identity, nested checkpoints and replay/message behavior. Do not claim the full 351-file semantic inventory or live transactionality from this direct-expression coverage. Before live routing, implement a complete isolated state adapter covering card mutable fields, player zone/deck order, clocks/randomness, trigger registrations, terminal state and replay/outward buffers; ensure failure can discard all effects without modifying the authoritative Game. The current isolated typed card-value root is insufficient.

**Revision-matched catalogue:** `48297026838` passed at `fe70d1567158`; independently retrieved `runner-reports` confirms 257 records, 26 Transform pairs, 257 artwork matches, zero missing/extra classes. No server/integration workflow for the documentation-only `fe70d156` revision was observed; latest verified server/integration evidence remains `ea0970bb9bea` (1149/1149 and 120/120).

## Typed-child failure isolation hardening (new CI pending)

At the isolated card-value staging boundary, a caller could previously catch a failed later `apply` and still publish earlier staged changes. The staging model now invalidates the transaction after any failed typed `apply`, rejecting preview, subsequent application and publication while permitting explicit abort. Two real-Game regressions cover a caught stale-zone child and an unsupported draw child. This closes a narrow value-root safety hole, not the live mutable Game transaction, durable replay, or buffered effects. Catalogue `48297423496` passed at preceding `c4663c00`; server/integration evidence for the new implementation remains pending.
