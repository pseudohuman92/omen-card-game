# OMEN Rules Engine Architecture, Refactor Blueprint & Card-Authoring Guide

> **Document Status:** `OMEN-ENGINE-003` Phase 2 Complete (D1–D6 implemented on `work/omen-engine-003`, 272 cards across `sets/base` [205] and `sets/set2` [67]).
> **Companion Specs:** [`OMEN_Implementation_Guide.md`](../Implementation/OMEN_Implementation_Guide.md), [`MATCH_EXECUTION.md`](MATCH_EXECUTION.md), [`MATCH_REPLAY_LOG.md`](MATCH_REPLAY_LOG.md), and [`UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md`](UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md).
> **Non-Negotiable Invariants:** Preserve `com.visitor.*` package names and `base.*`/`set2.*` card IDs, server-authoritative legality via `MatchExecutor`, AI rule parity, deterministic turn-player-first event/trigger ordering, Transform state preservation, `MatchStateInvariants`, `OMEN-ENGINE-002` seeded replay determinism, and 100% existing approved gameplay semantics.

---

## 1. Current Repository & Package Inventory

The OMEN rules engine is a Java 9 Maven WAR project (`com.ccg:Visitor`, Protobuf `4.27.2`, Jetty `9.4.36`). Current main-source footprint across the audited rules packages:

| Package (`Server/src/main/java/com/visitor/...`) | Files | Lines | Primary Responsibility |
| --- | ---: | ---: | --- |
| `game/parts/` | 20 | 8,061 | 17-class `Game` inheritance chain (6,824L) + 3 standalone collaborators (`MatchRecorder`, `MatchReplayVerifier`, `MatchStateInvariants` = 1,237L) |
| `game/events/` | 31 | 3,926 | `OMEN-EVENT-001` typed facts, attempts, observers, replacement sessions, staged transaction/damage/zone plans |
| `game/` | 18 | 3,186 | `Player`, `Deck`, `MatchExecutor`, `MatchRng`, `PendingDecision`, `AiStrategy`, `Draft`, `Transform*` |
| `card/` | 1 | 1,205 | `Card` base model (31 fields, 147 methods) |
| `card/properties/` | 6 | 1,515 | `Damagable` (682L), `Playable` (399L), `Activatable` (212L), `Attachable` (116L), `Studiable` (99L), `Targetable` (13L) |
| `card/containers/` | 5 | 573 | `ActivatedAbility` (271L), `Effect` (182L), `AbilityCard` (54L), `TargetSelections` (45L), `Damage` (26L) |
| `card/types/` | 8 | 239 | `Unit`, `Asset`, `Spell`, `Ritual`, `Cantrip`, `Tome`, `Attachment` (0 base cards), `Junk` (0 base cards) |
| `helpers/` | 6 | 682 | `HelperFunctions` (210L), `Predicates` (161L), `Arraylist` (100L), `UUIDHelper` (89L), `CounterMap` (68L), `Hashmap` (60L) |
| `sets/base/` | 257 | 8,780 | Concrete card definitions (median 33L, average 35.1L, max 101L) |
| `sets/token/` | 1 | 89 | `UnitToken` static token factories |

---

## 2. Rules-Layer Dependency Map & Shared Mutable State

### 2.1 The 17-Class `Game` Inheritance Chain

All match state, zone mutation, legality checking, event dispatch, stack resolution, combat, transport messaging, and `OMEN-EVENT-001` staging currently live on a single object via 17 linear inheritance steps:

```text
Base (342L, 33 fields)
  └─ Getters (258L, 15 methods — all 1-liners)
       └─ Extractors (59L, 6 methods)
            └─ Putters (141L, 12 methods)
                 └─ Checkers (108L, 17 methods — 15 1-liners)
                      └─ HigherOrder (66L, 6 methods — 5 1-liners)
                           └─ Connections (49L, 5 methods)
                                └─ Messaging (514L, 27 methods, 1 field)
                                     └─ Events (122L, 16 methods — 13 1-liners)
                                          └─ Stack (283L, 14 methods, 5 fields)
                                               └─ Combat (248L, 11 methods, 1 field)
                                                    └─ CardDelegators (91L, 10 methods)
                                                         └─ PlayerDelegators (107L, 20 methods)
                                                              └─ Actions (496L, 32 methods)
                                                                   └─ Turns (132L, 5 methods)
                                                                        └─ ClientActions (243L, 14 methods)
                                                                             └─ Game (3,585L, 46 fields, 70 methods)
```

### 2.2 Critical Architectural Findings

1. **`Game.java` God-Subclass Hotspot (3,585 lines, 46 fields):**
   During `OMEN-EVENT-001`, live staging (`beginStagedGamePlan`, `commitStagedGamePlan`), atomic draw/zone/damage/trample/death pipelines (`transferDrawChildrenAtomically`, `dealNonlethalCardDamageAtomically`, `dealNonterminalTrampleAtomically`, `publishDeathObservation`), and suspended optional-replacement state (`pendingDamageParent`, `pendingZoneParent`, `pendingDrawOperation`, `pendingOptionalReplacementSessions`) were added directly onto `Game.java` (~3,100 lines, 46 fields). `Game.java` also holds 302 lines of commented-out legacy code.
2. **Unrestricted Shared Mutable State in `Base.java` (33 fields):**
   Package-private and `public` fields (`players`, `connections`, `activePlayer`, `turnPlayer`, `stack`, `currentlyResolving`, `phase`, `turnCount`, `passCount`, `ended`, `winnerId`, `pendingDecision`, `pendingTransforms`, `liveEventCoordinator`, `eventStagingRoot`, `stagedCards`, `unitDeathsThisTurn`, `attacksThisTurn`, `healthLostThisTurn`, `debtDue`, `matchRng`, `matchRecorder`) are mutated freely by all 16 subclasses without encapsulation boundaries.
3. **Transport & Serialization Coupled into Gameplay Inheritance:**
   `Connections` (socket registry) and `Messaging` (Protobuf snapshot building, outbound message buffering, `lastMessages` cache) sit in the *middle* of the inheritance chain — **below** `Events`, `Stack`, `Combat`, `Actions`, `Turns`, and `ClientActions`. Every rules method therefore inherits transport state and can trigger network I/O directly.
4. **Trivial Delegator & Utility Layers:**
   - `CardDelegators` (91L, 10 methods) and `PlayerDelegators` (107L, 20 methods) are thin forwarding wrappers (`getCard(id).addShield(...)`, `getPlayer(id).gainHealth(...)`) that inflate the inheritance hierarchy without owning state or invariants.
   - `Putters` (141L) mixes zone insertion with `checkLethalUnits()` and `addKnowledge(...)`, while `Checkers` (108L) mixes zone queries with timing legality (`canPlaySlow`, `canPlayFast`, `canStudy`, `canAttack`, `canBlock`).
   - `HigherOrder` (66L, 6 methods) provides 5 trivial lambda wrappers (`forEachInZone`, `countInZone`, `runIfInZone`, `runIfHasKnowledge`, `runIfInPlay`).
5. **`Card.java` Bloat (1,205 lines, 31 fields, 147 methods):**
   `Card` maintains **6 overlapping keyword structures** (`keywords`, `turnlyKeywords`, `intrinsicKeywords`, `turnlyIntrinsicKeywords`, `numberedKeywords`, `intrinsicNumberedKeywords`, `turnlyNumberedKeywords`) alongside public mutable fields (`name`, `text`, `types`, `subtypes`, `knowledge`, `controller`, `zone`, `attachments`), Transform state, and protobuf serialization (`toCardMessage`).
6. **`helpers/` Audit & Iteration/Concurrency Traps:**

| Helper Class | Main Refs (Files) | Test Refs (Files) | Findings & Risks |
| --- | ---: | ---: | --- |
| `Hashmap` | 26 (4) | 0 (0) | Thin `LinkedHashMap` wrapper; **45% commented-out code** (27/59L). Safe to replace directly with `LinkedHashMap`. |
| `UUIDHelper` | 11 (5) | 0 (0) | 6 trivial stream/loop utilities. Safe to inline or replace with standard Java streams. |
| `HelperFunctions` | 20 (7) | 61 (14) | Mixes trivial `runIf`/`runIfNotNull` wrappers with card factory (`createCard`, `getCollection`, `resolveCardName`) and `zoneToSelectFromType`. Split out `CardCatalog`/`CardFactory`; retire `runIf*`. |
| `Arraylist` | 375 (48) | 212 (31) | **Two hidden traps:** (a) `@Override forEach` uses an index loop `for (int i = 0; i < size(); i++)` instead of `ArrayList.forEach`, silently tolerating mutation during iteration (and risking skipped elements on removal); (b) `transform()` and `transformToStringList()` use `parallelStream()`, risking thread-safety violations inside `MatchExecutor`. `Deck extends Arraylist<Card>` also couples deck storage to this wrapper. |
| `Predicates` | 246 (104) | 21 (6) | Heavily used by cards, but forces eager `UUID controller` capture (`Predicates.isAllyUnit(controller)`) and returns `Predicate<Targetable>`, forcing 25 cards to write manual `instanceof Card` casts. |
| `CounterMap` | 553 (245) | 169 (41) | `LinkedHashMap<Key, Integer>` used in 220 card constructors for knowledge costs and in `Card` for counters/numbered keywords. Replacing directly across 245 files is high-churn unless absorbed via a typed `KnowledgeCost` / `CounterStore` API. |

7. **Obsolete Commented-Out Code Hotspots:**
   `Game.java` (302 commented lines), `Card.java` (65L), `Playable.java` (48L), `Stack.java` (41L), `Messaging.java` (33L), `Actions.java` (31L), `Damagable.java` (30L), `Hashmap.java` (27L), `Attachable.java` (21L).

---

## 3. Behavior-Preserving Extraction Boundaries

To eliminate deep inheritance and separate concerns **without** breaking `com.visitor.*` callers, `MatchExecutor` serialization, or `OMEN-ENGINE-002` seeded replay logs, decompose the 17-class chain into explicit collaborators owned by a thin `Game` facade:

```text
                        ┌─────────────────────────────────────────┐
                        │   Game (Thin Public Facade / Coordinator)│
                        │   Owns MatchExecutor & MatchRng          │
                        └───────────────────┬─────────────────────┘
         ┌──────────────┬───────────────────┼───────────────────┬──────────────┐
         ▼              ▼                   ▼                   ▼              ▼
  ┌─────────────┐ ┌──────────────┐  ┌───────────────┐  ┌──────────────┐ ┌──────────────┐
  │ MatchState  │ │ EventStaging │  │ StackEngine & │  │ TurnManager  │ │ MatchIO /    │
  │ & ZoneStore │ │ Engine       │  │ CombatEngine  │  │ & Legality   │ │ SnapshotView │
  │ (Base,      │ │ (Game.java   │  │ (Stack,       │  │ (Turns,      │ │ (Connections,│
  │  Getters,   │ │  L1–L3300    │  │  Combat,      │  │  Checkers,   │ │  Messaging,  │
  │  Extractors,│ │  staging &   │  │  Actions)     │  │  ClientAct.) │ │  MatchRec.)  │
  │  Putters)   │ │  suspensions)│  │               │  │              │ │              │
  └─────────────┘ └──────────────┘  └───────────────┘  └──────────────┘ └──────────────┘
```

### Extraction Boundary Contracts

1. **`EventStagingEngine` (`com.visitor.game.events`):** Extracts the ~3,100 lines of `StagedGamePlan`, `StagedCardState`, `PendingOptionalReplacement`, and suspended draw/zone/damage/trample/death commit machinery from `Game.java`. `Game` delegates to it; `MatchExecutor` thread-ownership checks remain intact.
2. **`MatchState` & `ZoneStore` (`com.visitor.game.parts`):** Encapsulates players, zones, turn counters, debt, and `Base`/`Getters`/`Extractors`/`Putters` mutations. Enforces `Card.zone` ↔ container consistency and provides typed `List<Card>` queries alongside `Targetable` queries.
3. **`LegalityEngine` (`com.visitor.game.parts`):** Consolidates `Checkers` and `ClientActions` pre-mutation validation so every client and AI command passes through one authoritative validation gate before state mutation.
4. **`StackEngine`, `CombatEngine`, `TurnManager` (`com.visitor.game.parts`):** Stateless or narrowly-scoped services receiving `MatchState`, `EventStagingEngine`, and `MatchRng`. Preserves exact phase state machine (`REDRAW → BEGIN → MAIN_BEFORE → ATTACK → ATTACK_PLAY → BLOCK → BLOCK_PLAY → MAIN_AFTER → END`) and turn-start ordering (Aegis Asset Transform → resource/Shield refresh → Debt → normal draw → other start-of-turn abilities).
5. **`SnapshotSerializer` & `MatchTransport` (`com.visitor.game.parts`):** Extracts `Connections` and `Messaging` out of the rules hierarchy so rules execution produces pure state transitions and emits snapshots/prompts through an explicit transport interface. `MatchRecorder` and `MatchReplayVerifier` attach cleanly at this boundary without coupling to rules internals.
6. **`Card` Keyword & Property Consolidation (`com.visitor.card`):** Consolidate `Card`'s 6 keyword fields into a single `KeywordSet` value object distinguishing intrinsic vs. granted and permanent vs. turnly keywords; isolate `CardFactory`/`CardCatalog` out of `HelperFunctions`.

---

## 4. Card-Authoring Audit Across `sets/base/` (257 Cards)

Auditing all 257 card classes (`101 Unit`, `50 Asset`, `37 Ritual`, `32 Cantrip`, `36 Tome`, `1 Spell` [`ForbiddenResurrection`], `0 Attachment`, `0 Junk`) reveals nine recurring boilerplate and bug-prone patterns:

| Pattern / Bug Class | Affected Cards | Concrete Evidence & Failure Mode |
| --- | ---: | --- |
| **1. Eager `controller` capture in targeting** | **61** | `ASoulforASoul` and 60 others pass `Predicates.isAllyUnit(controller)` directly to `playable.addTarget*` in the constructor. If a card's `controller` changes before play/activation, the captured UUID is stale. |
| **2. Manual `zone == Base.Zone.Play` observer guards** | **121** | Nearly every `TypedObserver.on(...)` card repeats `zone == Base.Zone.Play && event.isPlayersTurn(controller)` manually; omitting it causes off-battlefield triggers to fire. |
| **3. Opaque boolean flags (`isCost`, `turnly`, `depleting`)** | **70+** | `addTargetSingleUnit(..., true)` vs `false` (`ASoulforASoul`), `addAttackAndHealth(id, 2, 0, true)` (`turnly`), `addAbility(..., false)` — impossible to audit at a glance without checking parameter order. |
| **4. Manual `instanceof Card` casts on `getAllFrom`** | **25** | `getAllFrom(...)` returns `Arraylist<Targetable>`, forcing `AbsoluteDominion`, `AegisCommander`, and 23 others to write `candidate instanceof Card && ((Card) candidate).hasType(...)`. |
| **5. Copy-pasted multi-turn Transform Engine state machine** | **4** | `AltarofAscension`, `EvolutionaryIncubator`, `ProbabilityEngine`, and `WeaponsDevelopmentFacility` duplicate **45 identical lines** (`bankedTurns`, `unbankedTurn`, `trackedController`, `checkControllerContinuity`, `recordQualifiedTurn`, `discardUnbankedCurrentTurn`, `evaluateTurnEndTransform`, `leavePlay`). Also 26 manual `enqueuePendingTransform(new PendingTransform(this, "base.X", "base.Y"))` calls with raw string IDs. |
| **6. Duplicate alternate-victory predicates** | **5** | `AbsoluteDominion`, `TheFinalEvolution`, `TheGreatOffering`, `TheTheoryofEverything`, and `TotalWar` repeat their win predicate in both `TypedObserver.on(...)` and `claimBattlefieldVictory(() -> ...)`. |
| **7. Bespoke `getContinuous*` aura overrides** | **14** | `AegisCommander`, `AegisHighCommander`, `DirectorateHeadquarters`, etc. override `getContinuousAttackBonusFor` / `HealthBonusFor` and re-scan the entire battlefield per query with duplicated `Command N` logic. |
| **8. Token / generated-only creation boilerplate** | **31 gen / 7 tok** | 31 generated-only cards set flags manually; 7 token creators invoke `UnitToken.Bat_1_1(game, controller).resolve()` directly rather than through a uniform `game.createToken(...)` / DSL primitive. |
| **9. `Guides/omen_cards.json` metadata duplication** | **257** | Every card constructor hardcodes name, essence cost, `new CounterMap<>(...)` (220 cards), rules text, stats, subtypes, and keywords — duplicating `omen_cards.json`. Example drift: `GravefrontRecruiter.java` has display name `"Gravefront Summoner"`. |

---

## 5. Proposed Composable Card-Authoring DSL (Built on `OMEN-EVENT-001`)

The proposed DSL layers **zero-magic, type-safe Java 9 builders** directly over `OMEN-EVENT-001` (`TypedObserver`, `TypedFacts`, `TypedAttempts`, `SourcePolicy`) and `MatchStateInvariants`:

### 5.1 Core Primitives (`com.visitor.card.dsl`)

1. **`KnowledgeCost`:** Compact value builder (`KnowledgeCost.of(RED, 1, PURPLE, 2)` or `KnowledgeCost.purple(2)`) bridging cleanly to `CounterMap<Knowledge>` during migration.
2. **`TargetQuery` (Dynamic, Controller-Aware, Typed):**
   - Evaluates `card.controller` at legality-check and resolution time (eliminating the 61-card eager-capture bug).
   - Separates `.asCost()` from `.asEffect()` explicitly (eliminating opaque `boolean isCost`).
   - Provides typed battlefield/zone filters: `Targets.allyUnit()`, `Targets.enemyUnit()`, `Targets.otherAllyUnit()`, `Targets.unitOrPlayer()`, `Targets.readyAllyUnits()`.
3. **`TriggerDsl` (Auto-Scoped over `TypedObserver`):**
   - `onMyTurnStart(Runnable)`, `onMyTurnEnd(Runnable)`, `onWhen(Class<F>, BiPredicate<Card, F>, Consumer<F>)` — automatically enforces `zone == Base.Zone.Play` (`SourcePolicy.WHILE_IN_PLAY`) and dynamic `controller` matching, with `.unlessTransformed()` and `.asStackAbility(text)` modifiers.
4. **`Modifiers` (Explicit Duration):**
   - `Modifiers.buff(id, +1, +1, Duration.UNTIL_END_OF_TURN)` / `Duration.PERMANENT`, `Modifiers.grantKeyword(id, Blitz, Duration.UNTIL_END_OF_TURN)`, and declarative `Auras.whileInPlay(condition, targetFilter, +1, +1)` replacing bespoke `getContinuous*` overrides.
5. **`TransformSupport` (`MultiTurnTransformTracker` & Typed Destination):**
   - `MultiTurnTransformTracker.install(this, requiredTurns, destinationSupplier, qualifyingEventInstaller)` encapsulates `bankedTurns`, `unbankedTurn`, `trackedController`, controller-change rollback, `leavePlay()` cleanup, and turn-end `enqueuePendingTransform` in one audited class.
   - `TransformSupport.to(this, AegisHighCommander::new)` derives source/destination IDs from class metadata instead of raw `"base.X"` strings.
6. **`VictoryHooks`:**
   - `VictoryHooks.atEndOfMyTurn(this, () -> hasCounters("dominion", 5))` registers the `TurnEnded` observer and nonrespondable `claimBattlefieldVictory` re-check from a **single** predicate, preserving the turn-player simultaneous tiebreaker.

### 5.2 Concrete Before / After Sketches

#### Example 1 — `ASoulforASoul` (Additional Cost + Dynamic Targeting)

*Before (`ASoulforASoul.java`, 26L — eager `controller` capture, opaque `true`/`false`):*
```java
playable.addTargetSingleUnit(Base.Zone.Play, Predicates.isAllyUnit(controller),
        game::destroy, "Select an ally unit to destroy.", true);
playable.addTargetSingleUnit(Base.Zone.Both_Play, Predicates.isEnemyUnit(controller),
        game::destroy, "Select an enemy unit to destroy.", false);
```

*After (dynamic `controller`, explicit cost vs. effect, sacrifice semantics):*
```java
cost(Targets.allyUnit("Select an allied unit to sacrifice.").then(game::sacrifice));
effect(Targets.enemyUnit("Select an enemy unit to destroy.").then(game::destroy));
```

#### Example 2 — `EvolutionaryIncubator` (Transform Engine Asset)

*Before (`EvolutionaryIncubator.java`, 101L — 45 lines of copy-pasted `bankedTurns`/`unbankedTurn`/`trackedController`/`leavePlay` boilerplate + 2 redundant observers).*

*After (~28 lines — zero duplicated Transform state machine):*
```java
public final class EvolutionaryIncubator extends Asset {
    public EvolutionaryIncubator(Game game, UUID owner) {
        super(game, "Evolutionary Incubator", 2, KnowledgeCost.green(2), TEXT, owner);
        addIntrinsicKeyword(Keyword.Transform, false);
        activate(Ability.slow(this, 1, "{1}, {Use}: Deal 1 damage to target allied unit.")
                .depleting()
                .target(Targets.allyUnit("Choose an allied unit."), id -> game.dealDamage(getId(), id, 1)));
        TransformSupport.trackQualifiedTurns(this, 3, TheProgenitor::new, tracker ->
                onWhen(TypedFacts.HealthDamageSurvived.class,
                        (self, e) -> e.isMyTurn(game, self) && e.isAllyUnitInPlay(game, self) && e.amount() > 0,
                        e -> tracker.creditCurrentTurn()));
    }
}
```

#### Example 3 — `AbsoluteDominion` (Command Thresholds + Alternate Victory)

*Before (`AbsoluteDominion.java`, 35L — manual `instanceof Card` cast, manual `zone == Base.Zone.Play`, duplicate win predicate).*

*After (~16 lines — typed queries, single win predicate):*
```java
public final class AbsoluteDominion extends Asset {
    public AbsoluteDominion(Game game, UUID owner) {
        super(game, "Absolute Dominion", 5, KnowledgeCost.yellow(3), TEXT, owner);
        addIntrinsicKeyword(Card.Keyword.Command, false);
        onMyTurnStart(() -> { if (Queries.readyAllyUnits(game, this) >= 3) game.mobilize(controller, getId(), 1); });
        onMyTurnEnd(() -> { if (Queries.readyAllyUnits(game, this) >= 5) addCounters("dominion", 1); });
        VictoryHooks.atEndOfMyTurn(this, () -> hasCounters("dominion", 5));
    }
}
```

#### Example 4 — `AegisCommander` (Continuous Command Aura + Unit Transform)

*Before (`AegisCommander.java`, 53L — duplicated `readyAllies` scans, manual `getContinuousAttackBonusFor`/`HealthBonusFor` overrides, raw string Transform IDs).*

*After (~22 lines — declarative aura + typed Transform):*
```java
public final class AegisCommander extends Unit {
    public AegisCommander(Game game, UUID owner) {
        super(game, "Aegis Commander", 5, KnowledgeCost.yellow(3), TEXT, 3, 5, 2, owner);
        addSubtypes(Human, Commander);
        addIntrinsicKeywords(Command, Transform);
        Auras.continuousStatBonus(this,
                () -> Queries.otherReadyAllyUnits(game, this) >= 2,
                Targets.otherAllyUnit(), +1, +1);
        TransformSupport.atEndOfMyTurn(this,
                () -> Queries.otherReadyAllyUnits(game, this) >= 4,
                AegisHighCommander::new);
    }
}
```

---

## 6. Architectural & DSL Design Decisions (Awaiting User Sign-Off)

Before Phase 2 modifies any `Server/` code, explicit user sign-off is requested on the following six material architectural and API trade-offs:

1. **D1 — `Game` Decomposition Pattern (`Facade-over-Collaborators` vs. `Breaking Service Split`)**
   - *Options:* **(A) Recommended:** Keep `public class Game` as a thin, backward-compatible facade delegating to composed collaborators (`MatchState`, `EventStagingEngine`, `LegalityEngine`, `StackEngine`, `CombatEngine`, `TurnManager`, `SnapshotSerializer`, `MatchTransport`) while collapsing the 17-class inheritance chain. **(B)** Expose separate service objects directly to cards and endpoints.
   - *Trade-off:* Option A preserves 100% compatibility with existing tests, `MatchReplayVerifier`, and incremental card migration while still achieving full separation of concerns; Option B causes wide test churn for minimal extra benefit.

2. **D2 — `EventStagingEngine` Extraction Order**
   - *Options:* **(A) Recommended:** Extract the ~3,100 lines of `OMEN-EVENT-001` staging/suspension code out of `Game.java` into `com.visitor.game.events.EventStagingEngine` as the **first** Part A extraction slice (before collapsing `Putters`/`Checkers`/`Delegators`). **(B)** Collapse small `game/parts/` layers first and extract `EventStagingEngine` last.
   - *Trade-off:* `Game.java` (3,585L, 46 fields) is by far the largest complexity hotspot; isolating its staging state first makes every subsequent extraction cleaner and safer to verify.

3. **D3 — `helpers/` Replacement Scope (`Arraylist`, `Hashmap`, `UUIDHelper`, `HelperFunctions`, `CounterMap`)**
   - *Options:* **(A) Recommended:** Replace `Hashmap` (26 refs), `UUIDHelper` (11 refs), and trivial `HelperFunctions.runIf*` immediately; replace `Arraylist` with `java.util.List`/`ArrayList` while **explicitly auditing every `.forEach(...)` caller** (replacing index-loop mutation tolerance with snapshot copies and removing `parallelStream()`); keep `CounterMap` as an internal/compatibility type while introducing `KnowledgeCost` in the DSL so 220 card constructors are migrated cleanly once rather than twice. **(B)** Mass-replace all 553 `CounterMap` references with `EnumMap`/`Map` in Part A before DSL migration.
   - *Trade-off:* Option A avoids double-churning 245 files and prevents `ConcurrentModificationException` regressions from `Arraylist.forEach`.

4. **D4 — Card-Authoring DSL Shape (`Composable Fluent Builders` vs. `Declarative CardSpec Hierarchy`)**
   - *Options:* **(A) Recommended:** Composable, Java-9-native fluent builders (`Targets`, `Ability`, `TriggerDsl`, `TransformSupport`, `Auras`, `VictoryHooks`, `Queries`, `KnowledgeCost`) usable incrementally inside existing `Unit`/`Asset`/`Ritual`/`Cantrip`/`Tome` subclasses. **(B)** Replace card subclasses with a declarative `CardSpec` registration table / DSL engine.
   - *Trade-off:* Option A preserves `com.visitor.sets.base.*` class-per-card structure, stack traces, IDE navigation, and incremental per-batch migration with zero reflection/serialization risk.

5. **D5 — `Guides/omen_cards.json` Metadata Parity Strategy**
   - *Options:* **(A) Recommended:** Keep Java card constructors explicit for runtime construction (zero runtime JSON I/O or classpath packaging risk) and enforce 100% parity (name, cost, knowledge, stats, types, subtypes, keywords, rules text) via a strict JUnit/Python catalog parity test — fixing existing drift like `GravefrontRecruiter` vs `"Gravefront Summoner"` explicitly. **(B)** Load printed metadata at runtime from a bundled `omen_cards.json` resource inside `Card` constructors.
   - *Trade-off:* Option A keeps `Card` construction self-contained, fast, and deterministic in unit tests while guaranteeing zero silent drift; Option B eliminates constructor string duplication but couples server runtime startup/tests to JSON resource bundling.

6. **D6 — Phase 2 Card Migration Strategy**
   - *Options:* **(A) Recommended:** Phased vertical batches after Part A engine extractions pass: (1) DSL core + pilot on the 4 copy-pasted Transform Engine Assets & 5 Alternate-Victory cards; (2) 61 eager-`controller` targeting/cost cards; (3) 14 continuous-aura & remaining Transform/Token cards; (4) remaining triggered/simple cards in 20–30 card batches, each verified with `mvn -B -o test` and `OMEN-ENGINE-002` replay tests. **(B)** Migrate all 257 cards in a single pass.
   - *Trade-off:* Option A keeps diffs reviewable, isolates any subtle behavioral edge cases immediately, and lets the replay suite catch regressions per batch.

---

## 7. Phase 2 Implemented Architecture & Canonical New-Card Authoring Guide (2026-12-11)

All six recommendations (`D1`–`D6`) have been implemented on `work/omen-engine-003`:

### 7.1 Refactored `game/parts/` Architecture (`D1`, `D2`)

The 17-class linear inheritance chain has been collapsed to **8 cohesive layers** plus **3 extracted composed collaborators**, cutting `Game.java` from 3,759 lines to a ~872-line backward-compatible facade:

- **Inheritance chain (8 layers, down from 17):**
  `Base` → `ZoneAndLegality` *(consolidated from `Getters`, `Extractors`, `Putters`, `Checkers`, `HigherOrder`)* → `Messaging` *(absorbed `Connections`)* → `Events` → `Stack` → `Actions` *(absorbed `CardDelegators`, `PlayerDelegators`; delegates to `CombatEngine`)* → `ClientActions` *(delegates to `TurnManager`)* → `Game` *(thin facade delegating to `EventStagingEngine`)*.
- **Extracted Collaborators:**
  1. **`EventStagingEngine`** (`com.visitor.game.parts.EventStagingEngine`, ~3,300L) — owns all `OMEN-EVENT-001` staged transactions, live replacement sessions, suspended optional-replacement parents, and atomic draw/zone/damage/trample/death commit pipelines.
  2. **`CombatEngine`** (`com.visitor.game.parts.CombatEngine`, ~250L) — owns First Strike & normal combat damage waves, attacker/blocker cleanup, control-change combat exit, and Killer unit-to-unit combat (using dynamic controller targeting).
  3. **`TurnManager`** (`com.visitor.game.parts.TurnManager`, ~175L) — owns the phase state machine (`REDRAW` → `BEGIN` → `MAIN_BEFORE` → `ATTACK` → `ATTACK_PLAY` → `BLOCK` → `BLOCK_PLAY` → `MAIN_AFTER` → `END`), 5-step turn-start ordering (pre-refresh Asset Transforms → refresh → Debt repayment → normal draw → Lien & start-of-turn abilities), and end-of-turn cleanup.

### 7.2 Helper Replacements & Safety Fixes (`D3`)

- **`Arraylist`:** Replaced unsafe index-loop `forEach` with defensive snapshot iteration (`new ArrayList<>(this)`) so removals during iteration never skip elements or throw `ConcurrentModificationException`; replaced `parallelStream()` in `transform()` and `transformToStringList()` with sequential `stream()` to eliminate thread-safety violations inside `MatchExecutor`.
- **`Hashmap` & `UUIDHelper`:** Replaced all rules-engine usages (`Base`, `Connections`/`Messaging`, `Draft`, `Effect`, `Actions`, `ActivatedAbility`, `Playable`) with standard `java.util.LinkedHashMap` and Java streams; marked `Hashmap` and `UUIDHelper` `@Deprecated`.
- **`HelperFunctions.runIf*`:** Removed all trivial `runIf`/`runIfEquals`/`runIfNotNull` wrappers and replaced with direct null checks in `Card`.
- **`Predicates`:** Added dynamic `Card`-accepting overloads (`Predicates.isAlly(this)`, `isEnemy(this)`, `isAllyUnit(this)`, `isEnemyUnit(this)`, `isEnemyDamagable(this)`) that evaluate `source.controller` at legality-check and resolution time, fixing **80 eager-`controller` capture sites** across 59 card files (plus 17 full-DSL migrated cards = **76 migrated cards** across `base/` and `set2/`).
- **Dead code:** Stripped legacy commented-out blocks in `Game.java` and `Stack.java`.

### 7.3 Canonical New-Card Authoring Pattern (`com.visitor.card.dsl` — `D4`, `D5`, `D6`)

When authoring a new card in `com.visitor.sets.base` or `com.visitor.sets.set2`:

1. **Knowledge cost (`KnowledgeCost`):** Use `KnowledgeCost.purple(2)`, `KnowledgeCost.of(RED, 1, PURPLE, 2)`, or `KnowledgeCost.none()` instead of `new CounterMap<>(...)`.
2. **Dynamic targeting (`Targets`):** Use `Targets.addCost(this, Targets.allyUnit(...), ...)` and `Targets.addEffect(this, Targets.enemyUnit(...), ...)` — never capture `controller` eagerly in a constructor.
3. **Activated abilities (`Ability`):** Use `Ability.slow(this, cost, text)` / `Ability.fast(this, cost, text)` with `.depleting()`, `.sacrificeSelf()`, `.cost(...)`, `.target(...)`, `.effect(...)`, `.register()`.
4. **Triggered abilities (`TriggerDsl`):** Use `TriggerDsl.onMyTurnStart`, `onMyTurnEnd`, `onWhenInPlay`, `onDamageInPlay`, `onDeathInPlay` — `zone == Base.Zone.Play` and dynamic `controller` guards are enforced automatically.
5. **Continuous auras (`Auras`):** Use `Auras.continuousStatBonus(this, condition, targetFilter, +A, +H)` and `Auras.continuousKeyword(...)` instead of overriding `getContinuous*BonusFor`.
6. **Multi-turn & end-of-turn Transforms (`TransformSupport`):** Use `TransformSupport.trackQualifiedTurns(this, requiredTurns, Dest.class, ...)` (auto-installs controller continuity and `leavePlay()` cleanup) or `TransformSupport.atEndOfMyTurn(this, condition, Dest.class)` — never hardcode `"base.X"` string IDs.
7. **Alternate victory (`VictoryHooks`):** Use `VictoryHooks.atEndOfMyTurn(this, winPredicate)` so the trigger and `claimBattlefieldVictory` share one predicate and preserve OMEN's turn-player tiebreaker.
8. **Typed queries, explicit durations & tokens (`Queries`, `Modifiers`, `Tokens`):** Use `Queries.allyUnits`/`readyAllyUnits`/`otherReadyAllyUnits` (zero `instanceof Card` casts), `Modifiers.buff(..., Duration.UNTIL_END_OF_TURN | PERMANENT)`, and `Tokens.create(game, controller, UnitToken::Bat_1_1)`.
9. **Metadata parity (`D5`):** Every card must match `Guides/omen_cards.json` (verified automatically across all 272 cards by `CardCatalogMetadataParityTest`).

