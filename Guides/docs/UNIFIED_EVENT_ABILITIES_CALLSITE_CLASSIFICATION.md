# Unified Event Abilities — Semantic Call-Site Classification

Generated from the live `Server/src/main/java/com/visitor/` tree against the `OMEN-EVENT-001` approved rulings (2026-12-09 / 2026-12-10).

## Summary Counts

- **Legacy event producers (`addEvent`):** 33
- **Legacy event dispatchers (`processEvents`):** 12
- **Event observer registrations (`addEventChecker` / `watchUntilTurnEnd`):** 175
  - `IMMEDIATE_LIFECYCLE_BOOKKEEPING`: 36
  - `STACK_TRIGGER_CANDIDATE (currently inline)`: 139
- **Core engine/card direct mutation paths (draw/damage/zone):** 102

## 1. Replaceable Mutation Paths (Coordinator Entry Points)

| Operation | Count in `game/` & `card/` | Replacement Attempt | Committed Fact | Coordinator Route |
| --- | ---: | --- | --- | --- |
| `dealDamage` | 21 | `TypedAttempts.DealDamage` | `TypedFacts.DamageDealt` (only when `actualAmount > 0`) | `Combat.dealDamage` -> `Game.executeLiveDamageAttempt` |
| `destroy` | 14 | `TypedAttempts.MoveCard(Play -> Discard_Pile, DEATH/SACRIFICE)` | `TypedFacts.CardDied` (+ `Sacrificed`) only if committed to Discard | `Actions.destroy` -> `Game.executeLiveZoneMoveAttempt` |
| `destroyFromCombat` | 4 | `TypedAttempts.MoveCard(Play -> Discard_Pile, DEATH)` | `TypedFacts.CardDied` with `combatKillerId` | `Actions.destroyFromCombat` -> `Game.executeLiveZoneMoveAttempt` |
| `discard` | 9 | `TypedAttempts.MoveCard(Hand -> Discard_Pile)` | `TypedFacts.CardMoved` + Discard fact | `Actions.discardSelected` -> `Game.transferInactiveCardsWithBufferedEvents` |
| `discardAll` | 3 | `TypedAttempts.MoveCard(Hand -> Discard_Pile)` batch | `TypedFacts.CardMoved` batch | `Actions.discardSelected` |
| `discardAtRandom` | 1 | `TypedAttempts.MoveCard(Hand -> Discard_Pile)` | `TypedFacts.CardMoved` | `Actions.discardAtRandom` -> `Game.transferInactiveCardsAtomically` |
| `extractCard` | 14 | Internal low-level container helper | None directly (wrapped by staged committers) | `Extractors.extractCard` (called inside match-owner commit) |
| `moveToZone` | 3 | `TypedAttempts.MoveCard` | `TypedFacts.CardMoved` | `Card.moveToZone` -> coordinator move |
| `possessTo` | 3 | `TypedAttempts.MoveCard` / controller rebind | `TypedFacts.CardMoved` + lifecycle preference reset | `Actions.possessTo` -> `Game.executeLiveZoneMoveAttempt` |
| `purge` | 4 | `TypedAttempts.MoveCard(from -> None)` | `TypedFacts.CardMoved` (no `CardDied`) | `Game.purge` -> `Game.executeLiveZoneMoveAttempt` |
| `putTo` | 8 | Internal low-level container helper | None directly (wrapped by staged committers) | `Putters.putTo` (called inside match-owner commit) |
| `putToBottomOfDeck` | 5 | `TypedAttempts.MoveCard` / Deck reorder | `TypedFacts.CardMoved` (none for same-zone reorder) | `Putters.putToBottomOfDeck` -> `StagedInactiveZonePlan` |
| `putToTopOfDeck` | 3 | `TypedAttempts.MoveCard` / Deck reorder | `TypedFacts.CardMoved` (none for same-zone reorder) | `Putters.putToTopOfDeck` -> `StagedInactiveZonePlan` |
| `receiveDamage` | 7 | `TypedAttempts.DealDamage` | `TypedFacts.DamageDealt` / `ShieldAbsorbed` | `Damagable.receiveDamage` (committer behind `Combat.dealDamage`) |
| `returnToHand` | 3 | `TypedAttempts.MoveCard(Play -> Hand)` | `TypedFacts.CardMoved` | `Actions.returnToHand` -> `Game.executeLiveZoneMoveAttempt` |

## 2. Event Producers (`addEvent`)

| Location | Event Family | Timing / Boundary | Code |
| --- | --- | --- | --- |
| `com/visitor/game/Player.java:184` | `knowledgeGained` | Deferred to enclosing `processEvents()` | `game.addEvent(Event.knowledgeGained(id, knowledge, fromStudy, sourceId));` |
| `com/visitor/game/TransformCheckpointTransaction.java:22` | `Other` | Immediate checkpoint (`process=true`) | `event -> game.addEvent(event, true), game::checkLethalUnits);` |
| `com/visitor/game/TransformCheckpointTransaction.java:64` | `Other` | Immediate checkpoint (`process=true`) | `this.eventEmitter = event -> game.addEvent(event, true);` |
| `com/visitor/game/parts/Actions.java:117` | `sacrifice` | Deferred to enclosing `processEvents()` | `if (isPayingAdditionalCost()) addEvent(Event.sacrifice(c));` |
| `com/visitor/game/parts/Actions.java:119` | `death` | Deferred to enclosing `processEvents()` | `addEvent(Event.death(c,combatKiller));` |
| `com/visitor/game/parts/Actions.java:150` | `sacrifice` | Deferred to enclosing `processEvents()` | `if (isPayingAdditionalCost()) addEvent(Event.sacrifice(card));` |
| `com/visitor/game/parts/Actions.java:152` | `death` | Deferred to enclosing `processEvents()` | `addEvent(Event.death(card, null));` |
| `com/visitor/game/parts/Actions.java:218` | `discard` | Deferred to enclosing `processEvents()` | `addEvent(Event.discard(playerId,discarded));` |
| `com/visitor/game/parts/Actions.java:252` | `mobilized` | Immediate checkpoint (`process=true`) | `addEvent(Event.mobilized(sourceId, card), true);` |
| `com/visitor/game/parts/ClientActions.java:93` | `playCard` | Immediate checkpoint (`process=true`) | `addEvent(Event.playCard(card, essencePaid), true);` |
| `com/visitor/game/parts/ClientActions.java:146` | `study` | Deferred to enclosing `processEvents()` | `addEvent(Event.study(playerId, card), regular);` |
| `com/visitor/game/parts/ClientActions.java:205` | `attack` | Immediate checkpoint (`process=true`) | `addEvent(Event.attack(attackingCards), true);` |
| `com/visitor/game/parts/Combat.java:60` | `attack` | Immediate checkpoint (`process=true`) | `addEvent(com.visitor.game.Event.attack(acceptedAttackers), true);` |
| `com/visitor/game/parts/Events.java:79` | `debtIncurred` | Immediate checkpoint (`process=true`) | `addEvent(Event.debtIncurred(player, amount), true);` |
| `com/visitor/game/parts/Events.java:83` | `debtRepaid` | Immediate checkpoint (`process=true`) | `addEvent(Event.debtRepaid(player, amount), true);` |
| `com/visitor/game/parts/Events.java:87` | `forecastCompleted` | Immediate checkpoint (`process=true`) | `addEvent(Event.forecastCompleted(playerId, inspectedCount, bottomCount), true);` |
| `com/visitor/game/parts/Events.java:108` | `Other` | Deferred to enclosing `processEvents()` | `addEvent(e, false);` |
| `com/visitor/game/parts/Events.java:189` | `Other` | Immediate checkpoint (`process=true`) | `addEvent(turnStart(turnPlayer), true);` |
| `com/visitor/game/parts/Events.java:195` | `Other` | Immediate checkpoint (`process=true`) | `addEvent(turnEnd(turnPlayer), true);` |
| `com/visitor/game/parts/Game.java:1574` | `Other` | Deferred to enclosing `processEvents()` | `addEvent(copied.get(i),processAtCommit && i==copied.size()-1);` |
| `com/visitor/game/parts/Game.java:1623` | `Other` | Deferred to enclosing `processEvents()` | `for(com.visitor.game.Event event:eventCopy)addEvent(event,false);` |
| `com/visitor/game/parts/Game.java:2172` | `Other` | Deferred to enclosing `processEvents()` | `for(com.visitor.game.Event event:copied)addEvent(event,false);` |
| `com/visitor/game/parts/Game.java:2219` | `Other` | Deferred to enclosing `processEvents()` | `for(com.visitor.game.Event event:eventCopy)addEvent(event,false);` |
| `com/visitor/game/parts/Game.java:2794` | `Other` | Deferred to enclosing `processEvents()` | `for(com.visitor.game.Event event:eventCopy)addEvent(event,false);` |
| `com/visitor/game/parts/Game.java:3111` | `transform` | Deferred to enclosing `processEvents()` | `addEvent(Event.transform(transformingCard, transformedCard, transformTo));` |
| `com/visitor/card/Card.java:249` | `enterPlay` | Immediate checkpoint (`process=true`) | `game.addEvent(Event.enterPlay(this), true);` |
| `com/visitor/card/Card.java:405` | `healthHealed` | Deferred to enclosing `processEvents()` | `game.addEvent(com.visitor.game.Event.healthHealed(this, restored));` |
| `com/visitor/card/Card.java:415` | `permanentAttackGained` | Deferred to enclosing `processEvents()` | `game.addEvent(com.visitor.game.Event.permanentAttackGained(this, attack));` |
| `com/visitor/card/properties/Damagable.java:131` | `blockerCombatSurvived` | Deferred to enclosing `processEvents()` | `game.addEvent(Event.blockerCombatSurvived(card));` |
| `com/visitor/card/properties/Damagable.java:189` | `shieldDamageAbsorbed` | Deferred to enclosing `processEvents()` | `game.addEvent(Event.shieldDamageAbsorbed(card, absorbed));` |
| `com/visitor/card/properties/Damagable.java:242` | `actionUnitKilled` | Deferred to enclosing `processEvents()` | `game.addEvent(Event.actionUnitKilled(source, card));` |
| `com/visitor/card/properties/Damagable.java:248` | `healthDamageSurvived` | Deferred to enclosing `processEvents()` | `game.addEvent(Event.healthDamageSurvived(card, dealtDamageAmount));` |
| `com/visitor/card/properties/Damagable.java:249` | `damage` | Deferred to enclosing `processEvents()` | `game.addEvent(Event.damage(source, playerId != null ? playerId : card.getId(),` |

## 3. Event Dispatch Boundaries (`processEvents`)

| Location | Enclosing Boundary Role | Code |
| --- | --- | --- |
| `com/visitor/game/parts/Actions.java:394` | Simultaneous Fight / Spell Exchange boundary | `processEvents();` |
| `com/visitor/game/parts/Actions.java:416` | Simultaneous Fight / Spell Exchange boundary | `processEvents();` |
| `com/visitor/game/parts/Combat.java:75` | Combat wave (First Strike / Normal / Killer) boundary | `processEvents();` |
| `com/visitor/game/parts/Combat.java:90` | Combat wave (First Strike / Normal / Killer) boundary | `processEvents();` |
| `com/visitor/game/parts/Combat.java:182` | Combat wave (First Strike / Normal / Killer) boundary | `processEvents();` |
| `com/visitor/game/parts/Combat.java:199` | Combat wave (First Strike / Normal / Killer) boundary | `processEvents();` |
| `com/visitor/game/parts/Events.java:54` | Legacy queue flush / buffered commit boundary | `if (checkpoint) processEvents();` |
| `com/visitor/game/parts/Events.java:104` | Legacy queue flush / buffered commit boundary | `processEvents();` |
| `com/visitor/game/parts/Stack.java:81` | Stack insertion / post-resolution boundary | `processEvents();` |
| `com/visitor/game/parts/Stack.java:247` | Stack insertion / post-resolution boundary | `processEvents();` |
| `com/visitor/game/parts/Stack.java:259` | Stack insertion / post-resolution boundary | `if(!ended)processEvents();` |
| `com/visitor/game/parts/Turns.java:74` | Enclosing command / combat wave / stack resolution boundary | `processEvents();` |

## 4. Observer Registrations by Event Family

| Event Family | Total Registrations | Stack Trigger (Current) | Stack Trigger Candidate (Currently Inline) | Lifecycle Bookkeeping | Nonrespondable Terminal Checkpoint |
| --- | ---: | ---: | ---: | ---: | ---: |
| `Action_Unit_Killed` | 1 | 0 | 1 | 0 | 0 |
| `Attack` | 12 | 0 | 11 | 1 | 0 |
| `Blocker_Combat_Survived` | 3 | 0 | 1 | 2 | 0 |
| `Damage` | 20 | 0 | 19 | 1 | 0 |
| `Death` | 29 | 0 | 26 | 3 | 0 |
| `Debt_Incurred` | 3 | 0 | 3 | 0 | 0 |
| `Debt_Repaid` | 2 | 0 | 2 | 0 | 0 |
| `Enter_Play` | 25 | 0 | 22 | 3 | 0 |
| `Forecast_Completed` | 4 | 0 | 3 | 1 | 0 |
| `Health_Damage_Survived` | 3 | 0 | 3 | 0 | 0 |
| `Health_Healed` | 1 | 0 | 1 | 0 | 0 |
| `Knowledge_Gained` | 13 | 0 | 7 | 6 | 0 |
| `Mobilized` | 1 | 0 | 1 | 0 | 0 |
| `Other` | 1 | 0 | 0 | 1 | 0 |
| `Permanent_Attack_Gained` | 1 | 0 | 0 | 1 | 0 |
| `Play_Card` | 5 | 0 | 3 | 2 | 0 |
| `Sacrifice` | 9 | 0 | 9 | 0 | 0 |
| `Shield_Damage_Absorbed` | 2 | 0 | 1 | 1 | 0 |
| `Transform` | 2 | 0 | 0 | 2 | 0 |
| `Turn_End` | 21 | 0 | 16 | 5 | 0 |
| `Turn_Start` | 14 | 0 | 7 | 7 | 0 |
| `of` | 3 | 0 | 3 | 0 | 0 |

## 5. Complete Per-Call Observer Classification

| Location | Event Family | Semantic Classification |
| --- | --- | --- |
| `com/visitor/card/Card.java:265` | `Other` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/card/Card.java:304` | `Turn_Start` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/card/Card.java:305` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/card/Card.java:319` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/card/Card.java:339` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/card/types/Unit.java:27` | `Turn_End` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/MulticolorEffects.java:63` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/MulticolorEffects.java:67` | `of` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/MulticolorEffects.java:156` | `Turn_Start` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/AbsoluteDominion.java:21` | `Turn_Start` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/AbsoluteDominion.java:24` | `Turn_End` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/AbsoluteDominion.java:27` | `Turn_End` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/AcceleratedWarhead.java:31` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/AdaptiveBulwark.java:22` | `Turn_Start` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/AegisCommander.java:22` | `Turn_End` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/AegisMarshal.java:26` | `Blocker_Combat_Survived` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/AegisMarshal.java:29` | `Turn_Start` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/AegisMarshal.java:32` | `Turn_End` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/AlphaPredator.java:26` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/AltarofAscension.java:37` | `Sacrifice` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/AltarofAscension.java:44` | `Turn_End` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/AmmoFactory.java:27` | `Turn_Start` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/ArmoredSurvivor.java:27` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/AshenReclaimer.java:22` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/Assassin.java:28` | `Turn_Start` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/Assassin.java:31` | `Turn_End` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/Assassin.java:34` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/Assassin.java:39` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/Barracks.java:22` | `Attack` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/Barracks.java:35` | `Turn_End` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/BarrierEngineer.java:22` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/BarrierRecyclingSystem.java:20` | `Shield_Damage_Absorbed` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/BastionEvolution.java:22` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/BlitzRobbers.java:34` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/BlitzRobbers.java:35` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/BloodPrice.java:29` | `Turn_Start` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/Bloodrunner.java:21` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/CarrionMutator.java:29` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/ChainReaction.java:20` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/ChainReaction.java:31` | `Action_Unit_Killed` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/CitadelConstructionSite.java:29` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/CognitiveOverseer.java:24` | `Knowledge_Gained` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/CommandCenter.java:26` | `Blocker_Combat_Survived` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/CreditorofSouls.java:20` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/CrimsonWarmonger.java:24` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/CrimsonWarmonger.java:28` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/DeathfedGrowth.java:23` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/DefenseNetwork.java:22` | `Turn_End` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/DeploymentTruck.java:30` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/DirectorateHeadquarters.java:21` | `Turn_Start` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/DirectorateHeadquarters.java:24` | `Turn_End` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/DiscardedSpecimen.java:25` | `of` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/DoomsdayArsenal.java:19` | `Turn_Start` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/DoomsdayArsenal.java:21` | `Attack` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/DoomsdayCultist.java:27` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/DoomsdayCultist.java:29` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/Drone.java:34` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/EconomyofSouls.java:18` | `Sacrifice` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/EternalSpawn.java:31` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/EvolutionaryCrucible.java:21` | `Turn_End` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/EvolutionaryIncubator.java:34` | `Health_Damage_Survived` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/EvolutionaryIncubator.java:43` | `Turn_End` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/EvolutionaryIncubator.java:52` | `Turn_End` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/EvolutionaryOverseer.java:22` | `Permanent_Attack_Gained` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/EvolutionaryOverseer.java:29` | `Transform` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/ExperimentalDrone.java:33` | `Forecast_Completed` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/ExperimentalDrone.java:37` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/FallenGuardian.java:27` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/ForwardCommand.java:22` | `Attack` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/FrenziedMutation.java:34` | `Damage` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/FuneralSentinel.java:30` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/GenomeArchive.java:23` | `Knowledge_Gained` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/GraveScholar.java:30` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/GravefrontRecruiter.java:23` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/HitTeam.java:32` | `Attack` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/HitTeam.java:35` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/InfernalAccountant.java:25` | `Debt_Incurred` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/InfernalAccountant.java:28` | `Debt_Repaid` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/InsurgentCommander.java:22` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/JuniorResearcher.java:19` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/KeeperoftheDead.java:23` | `Death` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/KnowledgeBastion.java:23` | `Forecast_Completed` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/KnowledgeHarvester.java:22` | `Knowledge_Gained` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/KnowledgeHarvester.java:24` | `Knowledge_Gained` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/LivingEcosystem.java:20` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/LivingRampart.java:27` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/LogisticsCoordinator.java:23` | `Mobilized` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/MemorialWard.java:24` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/MutationCatalyst.java:19` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/Necropainter.java:35` | `Sacrifice` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/Necropainter.java:45` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/NeuralAnalyst.java:23` | `Knowledge_Gained` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/NeuralAnalyst.java:33` | `Knowledge_Gained` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/NeuralAscendant.java:19` | `Knowledge_Gained` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/NeuralAscendant.java:28` | `Knowledge_Gained` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/NeuralCollective.java:21` | `Play_Card` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/NeurogeneticCultivator.java:31` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/NotoriousRaiders.java:19` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/OracleofSingularity.java:23` | `Knowledge_Gained` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/OracleofSingularity.java:24` | `Knowledge_Gained` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/OracleofSingularity.java:27` | `Forecast_Completed` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/OverclockedRaider.java:29` | `Attack` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/PactAscendant.java:22` | `Debt_Incurred` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/PactKeeper.java:21` | `Debt_Incurred` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/PactKeeper.java:27` | `Debt_Repaid` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/ParallaxEntity.java:25` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/PatientZero.java:23` | `Health_Damage_Survived` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/PhaseInterceptor.java:23` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/PitbornBruiser.java:17` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/PredictiveDrone.java:19` | `Turn_Start` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/PredictiveShielding.java:23` | `Knowledge_Gained` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/Prefire.java:29` | `Attack` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/ProbabilityEngine.java:30` | `Forecast_Completed` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/ProbabilityEngine.java:35` | `Turn_End` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/QuantumReactor.java:19` | `Turn_Start` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/QuantumReactor.java:22` | `Play_Card` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/RapidRegenerator.java:24` | `Health_Healed` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/RavenousVampire.java:32` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/RealityArchitect.java:29` | `Play_Card` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/RealityArchitect.java:40` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/RealityShaper.java:26` | `Enter_Play` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/RealityShaper.java:32` | `Play_Card` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/Reanimator.java:21` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/RecklessMercenary.java:22` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/RegenerativeChamber.java:24` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/ResearchLaboratory.java:22` | `Knowledge_Gained` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/Ressurrector.java:31` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/RiotMutant.java:30` | `Enter_Play` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/RiotbornPredator.java:29` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/SanctuaryofRemains.java:23` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/SecurityOfficer.java:36` | `Shield_Damage_Absorbed` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/SecurityOfficer.java:43` | `Blocker_Combat_Survived` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/ShieldSystemsAnalyst.java:29` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/ShieldTechnician.java:25` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/ShieldedSkirmisher.java:30` | `Attack` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/SingularityProtocol.java:25` | `Play_Card` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/SoulArchivist.java:27` | `Death` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/SoulBroker.java:17` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/SoulPainter.java:18` | `Sacrifice` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/SoulPainter.java:24` | `Sacrifice` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/Stormtrooper.java:30` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/SymbioticColony.java:17` | `Health_Damage_Survived` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/SynapticSymbiote.java:30` | `Knowledge_Gained` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/SynapticSymbiote.java:33` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/TacticalDataRunner.java:30` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/TacticalGenius.java:36` | `Attack` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/TacticalGenius.java:47` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/TheBloodworks.java:24` | `Death` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/TheBloodworks.java:32` | `Sacrifice` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/TheEndlessFuneral.java:21` | `Sacrifice` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/TheFinalEvolution.java:19` | `Transform` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/TheFinalEvolution.java:25` | `Turn_End` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/TheGreatOffering.java:22` | `Sacrifice` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/TheGreatOffering.java:33` | `Turn_End` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/TheIronCitadel.java:20` | `Turn_Start` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/ThePerfectOrganism.java:20` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/ThePrimeOrganism.java:26` | `Enter_Play` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/ThePrimeOrganism.java:37` | `of` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/TheProgenitor.java:24` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/TheTheoryofEverything.java:18` | `Turn_Start` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/TheTheoryofEverything.java:21` | `Turn_End` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/TheUnhallowed.java:32` | `Sacrifice` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/TotalWar.java:21` | `Attack` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/TotalWar.java:30` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/TotalWar.java:36` | `Turn_End` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/UnstableChimera.java:20` | `Turn_End` | `IMMEDIATE_LIFECYCLE_BOOKKEEPING` |
| `com/visitor/sets/base/Vampireling.java:32` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/VanguardCaptain.java:29` | `Attack` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/VeteranHitTeam.java:18` | `Attack` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/WarStrategist.java:22` | `Enter_Play` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/WarStrategist.java:28` | `Attack` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/WarbornEvolution.java:24` | `Damage` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/WeaponsDevelopmentFacility.java:30` | `Turn_End` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/WeaponsDevelopmentFacility.java:36` | `Turn_End` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
| `com/visitor/sets/base/ZombieAmalgam.java:33` | `Death` | `STACK_TRIGGER_CANDIDATE (currently inline)` |
