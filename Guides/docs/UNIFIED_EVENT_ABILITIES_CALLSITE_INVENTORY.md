# EVENT-001 production call-site inventory

Mechanical scan of `Server/src/main/java` at EVENT-001 checkpoint `450cfed6`. Each row is a matched source line, including method declarations and adapters. This is an exact direct-expression inventory for the listed patterns, not a semantic classification of indirect calls or proof of migration. Production typed helpers are listed separately in the baseline.

The scan walks every production `.java` file and matches direct calls or declarations for `Event.*`, `addEvent`, `processEvents`, `addEventChecker`, `watchUntilTurnEnd`, `draw`, `receiveDamage`, `dealDamage`, `moveToZone`, `extractCard`, `putTo`, `putToTopOfDeck`, `putToBottomOfDeck`, `enterPlay`, `leavePlay`, `gameEnd`, `claimAlternateVictory`, `checkLethalUnits`, `updatePlayers`, `updatePlayer`, `addToHistory`, `commitRecordedActionTransaction`, and `commitBufferedOutboundMessages`, lifecycle/stack helpers, damage helpers, and typed routing entry points. It ignores comment-only lines. The line list is revision sensitive and must be regenerated after source changes.

## Current routing map

| Family | Production path today | Remaining migration |
| --- | --- | --- |
| Draw | `Actions.draw` reaches `Player.draw` and the match-owned `Game.transferDrawChildrenAtomically` for cards already in Deck. Setup hands share one ordered draw group. | Replacement evaluation APIs are separate and have no production caller. Deck-out, generated replacement descendants, and the enclosing command's other mutations still lack a complete staged parent. Creating a card in Hand is a creation, not a draw under the text conventions. |
| Zone | `Game` has restricted typed Deck/Hand/Discard transfers. | `Card.moveToZone`, `Putters`, `Playable`, `ClientActions`, Transform and Stack still perform direct or legacy moves. Play and Stack are not covered by the restricted typed transfer. |
| Damage and lethal | `Game` has restricted typed damage parent and simultaneous death capture helpers. | `Damagable.receiveDamage`, `Combat`, `Actions.destroy`, shield, Trample, Lifelink/Drain, attachments and terminal outcomes still use direct mutations or legacy events outside one general parent transaction. |
| Observers | `Game.registerTypedEventTrigger` supports manually registered typed observers for draw, move and damage facts. | Card classes still install `EventChecker` listeners through `Triggering`; intrinsic, granted and turn-scoped registrations have no production typed migration. Do not publish one ability through both paths. |
| Terminal, replay and outward effects | Restricted `Game` methods buffer selected legacy events, recorder actions and messages. | `Events.processEvents` still invokes legacy callbacks and settles terminal claims inline; arbitrary command callbacks, recorder writes and outward messages are not staged with all Game state. |

The complete direct-expression list below identifies owners for review. It does not settle which callbacks are immediate bookkeeping, which are stack triggers, or which direct calls form one replaceable parent; those require per-call semantic inspection before legacy removal.

## Listener timing finding

The source scan finds 145 direct `addEventChecker(` expressions, including declarations. Only `Card.graft` calls `.createAbility(...)` on its checker; `FleshHarvester` explicitly calls `game.addToStack(...)` from a legacy callback. Other checker callbacks execute inline through `EventChecker.accept` unless their effect code creates a stack item indirectly. Migrating all listeners to the approved deferred trigger checkpoint is therefore a substantial observable timing change. Per-checker effect classification and parity baselines remain required before the compatibility path can be removed.

The most common direct registrations use `startOfTurnChecker` (20), `Turn_End` via `of` (17), `selfDeathChecker` (11), `Death` via `of` (10), `damageChecker` (9), and `deathChecker` (8). These are source-expression counts, not counts of active abilities in a match; a card can register several and a shared helper can be reused.

Reviewed examples show why mechanical conversion is unsafe: `Card.adapt` and `MutationCatalyst` have turn-start flags that reset immediately, while their damage callbacks grant stats; `Unit` installs Regenerate healing at Turn_End; `QuantumReactor` has both a turn-start reset and a card-play draw; `AbsoluteDominion` submits a provisional alternate-victory claim from a Turn_End callback that must retain the approved nonrespondable terminal checkpoint. Each checker needs its own bookkeeping, trigger, or terminal classification before migration.

The legacy producer list below has 25 direct `Event.*` factory calls outside `Event.java`. `Actions.destroy` and simultaneous lethal still enqueue Sacrifice/Death before `Card.destroy` changes the zone; `Damagable` emits shield, damage-survival and actual-damage notifications during its mutable damage method. The typed implementation must derive these from validated committed outcomes and retain their existing causal order. `Event.draw` has a factory but no production caller in this scan; Deck draws instead publish `CardDrawn` through the restricted owner batch.

Five card classes submit alternate-victory claims through legacy checker callbacks: `AbsoluteDominion`, `TheFinalEvolution`, `TheGreatOffering`, `TheTheoryofEverything`, and `TotalWar`. Their claims must settle at the existing nonrespondable event checkpoint after condition revalidation; moving these callbacks to ordinary Fast priority would contradict the approved ruling.

`GameServer` records ordinary incoming command messages before invoking the action, and `Combat`, `Stack`, `Game` setup, and endpoint command paths can publish player snapshots directly. The restricted `Game` buffering helpers cover selected transactions only. The full parent must stage command records, failure/cancellation records, terminal settlement and all player-visible snapshots before one authoritative commit; a failed child cannot leave a successful action record or partial snapshot.

There are 41 direct `game.draw(...)` expressions in `sets/`. `EternalSpawn` and `AmmoFactory` pass newly constructed cards to the overload that creates a card in Hand, which the card-text conventions distinguish from a deck draw. `SurvivaloftheFittest` and `StrategicReinforcements` call the selected-card overload. The other calls must retain their printed count/conditional semantics when `DrawOne` attempts and generated replacement descendants are routed through the parent transaction.

| Family | Matched lines | Migration state |
| --- | ---: | --- |
| Legacy event factories | 25 | Legacy path still used; owner and timing review required |
| Legacy event enqueue | 35 | Legacy path still used; owner and timing review required |
| Legacy event dispatch | 13 | Legacy path still used; owner and timing review required |
| Legacy listener registration | 148 | Legacy path still used; owner and timing review required |
| Draw entry points | 50 | Mixed direct and typed routing; inspect each call before removal |
| Damage entry points | 92 | Mixed direct and typed routing; inspect each call before removal |
| Zone mutations | 89 | Mixed direct and typed routing; inspect each call before removal |
| Lifecycle and stack helpers | 64 | Mixed direct and typed routing; inspect each call before removal |
| Terminal checkpoints | 20 | Mixed direct and typed routing; inspect each call before removal |
| Outward and replay publication | 42 | Mixed direct and typed routing; inspect each call before removal |
| Typed routing entry points | 26 | Partial typed implementation; inspect production callers separately |

## Legacy event factories (25)

- `Server/src/main/java/com/visitor/card/Card.java:230` — `game.addEvent(Event.enterPlay(this), true);`
- `Server/src/main/java/com/visitor/card/Card.java:396` — `game.addEvent(com.visitor.game.Event.healthHealed(this, restored));`
- `Server/src/main/java/com/visitor/card/Card.java:406` — `game.addEvent(com.visitor.game.Event.permanentAttackGained(this, attack));`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:130` — `game.addEvent(Event.blockerCombatSurvived(card));`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:184` — `game.addEvent(Event.shieldDamageAbsorbed(card, absorbed));`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:237` — `game.addEvent(Event.actionUnitKilled(source, card));`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:243` — `game.addEvent(Event.healthDamageSurvived(card, dealtDamageAmount));`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:244` — `game.addEvent(Event.damage(source, playerId != null ? playerId : card.getId(),`
- `Server/src/main/java/com/visitor/game/Player.java:184` — `game.addEvent(Event.knowledgeGained(id, knowledge, fromStudy, sourceId));`
- `Server/src/main/java/com/visitor/game/TransformCheckpointTransaction.java:119` — `eventEmitter.accept(Event.transform(replacement, request.sourceId(), request.destinationId()));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:112` — `if (isPayingAdditionalCost()) addEvent(Event.sacrifice(c));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:114` — `addEvent(Event.death(c,combatKiller));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:145` — `if (isPayingAdditionalCost()) addEvent(Event.sacrifice(card));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:147` — `addEvent(Event.death(card, null));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:209` — `java.util.Collections.singletonList(Event.discard(playerId,selected)));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:213` — `addEvent(Event.discard(playerId,discarded));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:244` — `addEvent(Event.mobilized(sourceId, card), true);`
- `Server/src/main/java/com/visitor/game/parts/ClientActions.java:69` — `addEvent(Event.playCard(card, essencePaid), true);`
- `Server/src/main/java/com/visitor/game/parts/ClientActions.java:125` — `addEvent(Event.study(playerId, card), regular);`
- `Server/src/main/java/com/visitor/game/parts/ClientActions.java:184` — `addEvent(Event.attack(attackingCards), true);`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:60` — `addEvent(com.visitor.game.Event.attack(acceptedAttackers), true);`
- `Server/src/main/java/com/visitor/game/parts/Events.java:79` — `addEvent(Event.debtIncurred(player, amount), true);`
- `Server/src/main/java/com/visitor/game/parts/Events.java:83` — `addEvent(Event.debtRepaid(player, amount), true);`
- `Server/src/main/java/com/visitor/game/parts/Events.java:87` — `addEvent(Event.forecastCompleted(playerId, inspectedCount, bottomCount), true);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2979` — `addEvent(Event.transform(transformingCard, transformedCard, transformTo));`

## Legacy event enqueue (35)

- `Server/src/main/java/com/visitor/card/Card.java:230` — `game.addEvent(Event.enterPlay(this), true);`
- `Server/src/main/java/com/visitor/card/Card.java:396` — `game.addEvent(com.visitor.game.Event.healthHealed(this, restored));`
- `Server/src/main/java/com/visitor/card/Card.java:406` — `game.addEvent(com.visitor.game.Event.permanentAttackGained(this, attack));`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:130` — `game.addEvent(Event.blockerCombatSurvived(card));`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:184` — `game.addEvent(Event.shieldDamageAbsorbed(card, absorbed));`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:237` — `game.addEvent(Event.actionUnitKilled(source, card));`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:243` — `game.addEvent(Event.healthDamageSurvived(card, dealtDamageAmount));`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:244` — `game.addEvent(Event.damage(source, playerId != null ? playerId : card.getId(),`
- `Server/src/main/java/com/visitor/game/Player.java:184` — `game.addEvent(Event.knowledgeGained(id, knowledge, fromStudy, sourceId));`
- `Server/src/main/java/com/visitor/game/TransformCheckpointTransaction.java:22` — `event -> game.addEvent(event, true), game::checkLethalUnits);`
- `Server/src/main/java/com/visitor/game/TransformCheckpointTransaction.java:64` — `this.eventEmitter = event -> game.addEvent(event, true);`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:112` — `if (isPayingAdditionalCost()) addEvent(Event.sacrifice(c));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:114` — `addEvent(Event.death(c,combatKiller));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:145` — `if (isPayingAdditionalCost()) addEvent(Event.sacrifice(card));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:147` — `addEvent(Event.death(card, null));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:213` — `addEvent(Event.discard(playerId,discarded));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:244` — `addEvent(Event.mobilized(sourceId, card), true);`
- `Server/src/main/java/com/visitor/game/parts/ClientActions.java:69` — `addEvent(Event.playCard(card, essencePaid), true);`
- `Server/src/main/java/com/visitor/game/parts/ClientActions.java:125` — `addEvent(Event.study(playerId, card), regular);`
- `Server/src/main/java/com/visitor/game/parts/ClientActions.java:184` — `addEvent(Event.attack(attackingCards), true);`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:60` — `addEvent(com.visitor.game.Event.attack(acceptedAttackers), true);`
- `Server/src/main/java/com/visitor/game/parts/Events.java:79` — `addEvent(Event.debtIncurred(player, amount), true);`
- `Server/src/main/java/com/visitor/game/parts/Events.java:83` — `addEvent(Event.debtRepaid(player, amount), true);`
- `Server/src/main/java/com/visitor/game/parts/Events.java:87` — `addEvent(Event.forecastCompleted(playerId, inspectedCount, bottomCount), true);`
- `Server/src/main/java/com/visitor/game/parts/Events.java:94` — `public void addEvent(Event e, boolean process) {`
- `Server/src/main/java/com/visitor/game/parts/Events.java:107` — `public void addEvent(Event e) {`
- `Server/src/main/java/com/visitor/game/parts/Events.java:108` — `addEvent(e, false);`
- `Server/src/main/java/com/visitor/game/parts/Events.java:189` — `addEvent(turnStart(turnPlayer), true);`
- `Server/src/main/java/com/visitor/game/parts/Events.java:195` — `addEvent(turnEnd(turnPlayer), true);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:1510` — `addEvent(copied.get(i),processAtCommit && i==copied.size()-1);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:1559` — `for(com.visitor.game.Event event:eventCopy)addEvent(event,false);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2077` — `for(com.visitor.game.Event event:copied)addEvent(event,false);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2124` — `for(com.visitor.game.Event event:eventCopy)addEvent(event,false);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2674` — `for(com.visitor.game.Event event:eventCopy)addEvent(event,false);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2979` — `addEvent(Event.transform(transformingCard, transformedCard, transformTo));`

## Legacy event dispatch (13)

- `Server/src/main/java/com/visitor/game/parts/Actions.java:378` — `processEvents();`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:400` — `processEvents();`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:75` — `processEvents();`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:90` — `processEvents();`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:146` — `processEvents();`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:158` — `processEvents();`
- `Server/src/main/java/com/visitor/game/parts/Events.java:54` — `if (checkpoint) processEvents();`
- `Server/src/main/java/com/visitor/game/parts/Events.java:104` — `processEvents();`
- `Server/src/main/java/com/visitor/game/parts/Events.java:116` — `public void processEvents() {`
- `Server/src/main/java/com/visitor/game/parts/Stack.java:81` — `processEvents();`
- `Server/src/main/java/com/visitor/game/parts/Stack.java:235` — `processEvents();`
- `Server/src/main/java/com/visitor/game/parts/Stack.java:247` — `if(!ended)processEvents();`
- `Server/src/main/java/com/visitor/game/parts/Turns.java:72` — `processEvents();`

## Legacy listener registration (148)

- `Server/src/main/java/com/visitor/card/Card.java:243` — `public final void watchUntilTurnEnd(EventChecker checker) {`
- `Server/src/main/java/com/visitor/card/Card.java:284` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, () -> adaptedThisTurn = false));`
- `Server/src/main/java/com/visitor/card/Card.java:285` — `triggering.addEventChecker(EventChecker.damageChecker(game, this,`
- `Server/src/main/java/com/visitor/card/Card.java:299` — `triggering.addEventChecker(EventChecker.deathChecker(game, this, dead -> {`
- `Server/src/main/java/com/visitor/card/Card.java:306` — `triggering.addEventChecker(EventChecker.selfDeathChecker(game, this, () -> {`
- `Server/src/main/java/com/visitor/card/Card.java:330` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,`
- `Server/src/main/java/com/visitor/card/properties/Triggering.java:79` — `public final Triggering addEventChecker(EventChecker eventChecker) {`
- `Server/src/main/java/com/visitor/card/types/Unit.java:27` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/MulticolorEffects.java:63` — `triggering.addEventChecker(`
- `Server/src/main/java/com/visitor/sets/MulticolorEffects.java:67` — `triggering.addEventChecker(`
- `Server/src/main/java/com/visitor/sets/base/AbsoluteDominion.java:21` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_Start,`
- `Server/src/main/java/com/visitor/sets/base/AbsoluteDominion.java:24` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/base/AbsoluteDominion.java:27` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/base/AdaptiveBulwark.java:23` — `triggering.addEventChecker(`
- `Server/src/main/java/com/visitor/sets/base/AegisCommander.java:23` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/base/AlphaPredator.java:25` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,`
- `Server/src/main/java/com/visitor/sets/base/AltarofAscension.java:29` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice,`
- `Server/src/main/java/com/visitor/sets/base/AltarofAscension.java:35` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/base/AmmoFactory.java:27` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/ApexPredator.java:21` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,`
- `Server/src/main/java/com/visitor/sets/base/AshenReclaimer.java:24` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,`
- `Server/src/main/java/com/visitor/sets/base/AshenReclaimer.java:28` — `triggering.addEventChecker(EventChecker.attackChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/Assassin.java:36` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,`
- `Server/src/main/java/com/visitor/sets/base/BarrierEngineer.java:22` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,`
- `Server/src/main/java/com/visitor/sets/base/BarrierRecyclingSystem.java:20` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Shield_Damage_Absorbed,`
- `Server/src/main/java/com/visitor/sets/base/BlitzRobbers.java:34` — `triggering.addEventChecker(EventChecker.dealCombatDamageChecker(game, this, (c, tid, d) -> game.isPlayer(tid), (c, tid, d) -> game.draw(cont`
- `Server/src/main/java/com/visitor/sets/base/BlitzRobbers.java:35` — `triggering.addEventChecker(EventChecker.dealCombatDamageChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/BloodPrice.java:28` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, true, () -> {`
- `Server/src/main/java/com/visitor/sets/base/Bloodrunner.java:21` — `triggering.addEventChecker(EventChecker.selfDeathChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/ChainReaction.java:20` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Damage,`
- `Server/src/main/java/com/visitor/sets/base/ChainReaction.java:31` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Action_Unit_Killed,`
- `Server/src/main/java/com/visitor/sets/base/CitadelConstructionSite.java:23` — `triggering.addEventChecker(EventChecker.damageChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/CitadelConstructionSite.java:27` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_Start,`
- `Server/src/main/java/com/visitor/sets/base/CognitiveOverseer.java:23` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, () -> drewThisTurn = false));`
- `Server/src/main/java/com/visitor/sets/base/CognitiveOverseer.java:24` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,`
- `Server/src/main/java/com/visitor/sets/base/CommandCenter.java:23` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/CommandCenter.java:25` — `triggering.addEventChecker(EventChecker.damageChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/CrimsonWarmonger.java:25` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,`
- `Server/src/main/java/com/visitor/sets/base/CrimsonWarmonger.java:29` — `triggering.addEventChecker(EventChecker.selfDeathChecker(game, this, () -> {`
- `Server/src/main/java/com/visitor/sets/base/DefenseNetwork.java:21` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, true, () -> {`
- `Server/src/main/java/com/visitor/sets/base/DeploymentTruck.java:30` — `triggering.addEventChecker(EventChecker.selfDeathChecker(game, this, () -> {`
- `Server/src/main/java/com/visitor/sets/base/DirectorateHeadquarters.java:21` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_Start,`
- `Server/src/main/java/com/visitor/sets/base/DirectorateHeadquarters.java:24` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/base/DiscardedSpecimen.java:21` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/base/DoomsdayArsenal.java:21` — `triggering.addEventChecker(EventChecker.attackChecker(game, this, attackers -> attackers.stream().anyMatch(card -> card.controller.equals(co`
- `Server/src/main/java/com/visitor/sets/base/DoomsdayCultist.java:27` — `triggering.addEventChecker(EventChecker.selfDeathChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/DoomsdayCultist.java:29` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,`
- `Server/src/main/java/com/visitor/sets/base/EconomyofSouls.java:18` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice,`
- `Server/src/main/java/com/visitor/sets/base/EternalSpawn.java:31` — `triggering.addEventChecker(EventChecker.selfDeathChecker(game, this, () ->`
- `Server/src/main/java/com/visitor/sets/base/EvolutionaryCrucible.java:21` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/base/EvolutionaryIncubator.java:27` — `triggering.addEventChecker(EventChecker.damageChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/EvolutionaryIncubator.java:36` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/base/EvolutionaryOverseer.java:22` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Permanent_Attack_Gained,`
- `Server/src/main/java/com/visitor/sets/base/EvolutionaryOverseer.java:29` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Transform,`
- `Server/src/main/java/com/visitor/sets/base/ExperimentalDrone.java:25` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Forecast_Completed,`
- `Server/src/main/java/com/visitor/sets/base/FallenGuardian.java:27` — `triggering.addEventChecker(`
- `Server/src/main/java/com/visitor/sets/base/FleshboundColossus.java:18` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, () -> harvestsThisTurn = 0));`
- `Server/src/main/java/com/visitor/sets/base/FrenziedMutation.java:34` — `unit.watchUntilTurnEnd(`
- `Server/src/main/java/com/visitor/sets/base/FuneralSentinel.java:27` — `triggering.addEventChecker(`
- `Server/src/main/java/com/visitor/sets/base/GravefrontRecruiter.java:23` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,`
- `Server/src/main/java/com/visitor/sets/base/HitTeam.java:31` — `triggering.addEventChecker(EventChecker.attackChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/HitTeam.java:35` — `triggering.addEventChecker(EventChecker.dealCombatDamageChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/InfernalAccountant.java:25` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Debt_Incurred,`
- `Server/src/main/java/com/visitor/sets/base/InfernalAccountant.java:28` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Debt_Repaid,`
- `Server/src/main/java/com/visitor/sets/base/InsurgentCommander.java:22` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,`
- `Server/src/main/java/com/visitor/sets/base/KeeperoftheDead.java:23` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, () -> used.set(false)));`
- `Server/src/main/java/com/visitor/sets/base/KeeperoftheDead.java:24` — `triggering.addEventChecker(EventChecker.deathChecker(game, this, dead -> {`
- `Server/src/main/java/com/visitor/sets/base/KnowledgeHarvester.java:22` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/KnowledgeHarvester.java:24` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,`
- `Server/src/main/java/com/visitor/sets/base/LivingEcosystem.java:20` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,`
- `Server/src/main/java/com/visitor/sets/base/LogisticsCoordinator.java:23` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,`
- `Server/src/main/java/com/visitor/sets/base/LogisticsCoordinator.java:26` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Mobilized,`
- `Server/src/main/java/com/visitor/sets/base/MutationCatalyst.java:19` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, () -> usedThisTurn = false));`
- `Server/src/main/java/com/visitor/sets/base/MutationCatalyst.java:20` — `triggering.addEventChecker(EventChecker.damageChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/Necropainter.java:35` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice,`
- `Server/src/main/java/com/visitor/sets/base/Necropainter.java:45` — `triggering.addEventChecker(EventChecker.deathChecker(game, this, c ->`
- `Server/src/main/java/com/visitor/sets/base/NeuralAnalyst.java:23` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,`
- `Server/src/main/java/com/visitor/sets/base/NeuralAnalyst.java:33` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,`
- `Server/src/main/java/com/visitor/sets/base/NeuralAscendant.java:19` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, () -> blueDrawn.set(false)));`
- `Server/src/main/java/com/visitor/sets/base/NeuralAscendant.java:20` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,`
- `Server/src/main/java/com/visitor/sets/base/NeuralAscendant.java:23` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,`
- `Server/src/main/java/com/visitor/sets/base/NeuralCollective.java:21` — `triggering.addEventChecker(EventChecker.playChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/NotoriousRaiders.java:18` — `triggering.addEventChecker(EventChecker.dealCombatDamageChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/OracleofSingularity.java:22` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, true, () -> game.forecast(controller, 2)));`
- `Server/src/main/java/com/visitor/sets/base/OracleofSingularity.java:23` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained, event -> event.data.get(0).equals(controller) && ev`
- `Server/src/main/java/com/visitor/sets/base/OverclockedRaider.java:29` — `triggering.addEventChecker(`
- `Server/src/main/java/com/visitor/sets/base/PactAscendant.java:22` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Debt_Incurred,`
- `Server/src/main/java/com/visitor/sets/base/PactKeeper.java:21` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Debt_Incurred,`
- `Server/src/main/java/com/visitor/sets/base/PactKeeper.java:27` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Debt_Repaid,`
- `Server/src/main/java/com/visitor/sets/base/PatientZero.java:21` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Health_Damage_Survived,`
- `Server/src/main/java/com/visitor/sets/base/PitbornBruiser.java:17` — `triggering.addEventChecker(EventChecker.damageChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/PredictiveDrone.java:19` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, true,`
- `Server/src/main/java/com/visitor/sets/base/Prefire.java:27` — `triggering.addEventChecker(EventChecker.playChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/ProbabilityEngine.java:23` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Forecast_Completed,`
- `Server/src/main/java/com/visitor/sets/base/ProbabilityEngine.java:27` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/base/QuantumReactor.java:20` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, true,`
- `Server/src/main/java/com/visitor/sets/base/QuantumReactor.java:23` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, () -> drewThisTurn = false));`
- `Server/src/main/java/com/visitor/sets/base/QuantumReactor.java:24` — `triggering.addEventChecker(EventChecker.playChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/RapidRegenerator.java:22` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Health_Healed,`
- `Server/src/main/java/com/visitor/sets/base/RavenousVampire.java:32` — `triggering.addEventChecker(EventChecker.dealDamageChecker(game, this, (c, tid, d) -> game.isPlayer(tid), (c, tid, d) -> {`
- `Server/src/main/java/com/visitor/sets/base/RealityArchitect.java:26` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Play_Card,`
- `Server/src/main/java/com/visitor/sets/base/RealityShaper.java:22` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play, event -> event.data.get(0) instanceof Card && ((Card)even`
- `Server/src/main/java/com/visitor/sets/base/Reanimator.java:28` — `triggering.addEventChecker(EventChecker.deathChecker(game, this, c -> {`
- `Server/src/main/java/com/visitor/sets/base/RecklessMercenary.java:21` — `triggering.addEventChecker(EventChecker.dealCombatDamageChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/RegenerativeChamber.java:24` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/RegenerativeChamber.java:26` — `triggering.addEventChecker(EventChecker.damageChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/ResearchLaboratory.java:24` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/ResearchLaboratory.java:26` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,`
- `Server/src/main/java/com/visitor/sets/base/Ressurrector.java:33` — `triggering.addEventChecker(EventChecker.deathChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/SecurityOfficer.java:33` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Shield_Damage_Absorbed,`
- `Server/src/main/java/com/visitor/sets/base/SecurityOfficer.java:40` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Blocker_Combat_Survived,`
- `Server/src/main/java/com/visitor/sets/base/ShieldedSkirmisher.java:30` — `triggering.addEventChecker(`
- `Server/src/main/java/com/visitor/sets/base/SingularityProtocol.java:25` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Play_Card,`
- `Server/src/main/java/com/visitor/sets/base/SoulArchivist.java:27` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/SoulArchivist.java:29` — `triggering.addEventChecker(EventChecker.deathChecker(game, this, dead -> {`
- `Server/src/main/java/com/visitor/sets/base/SoulPainter.java:18` — `triggering.addEventChecker(EventChecker.deathChecker(game, this, dead -> {`
- `Server/src/main/java/com/visitor/sets/base/SoulPainter.java:24` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice,`
- `Server/src/main/java/com/visitor/sets/base/Stormtrooper.java:30` — `triggering.addEventChecker(EventChecker.selfDeathChecker(game, this, () -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));`
- `Server/src/main/java/com/visitor/sets/base/SymbioticColony.java:17` — `triggering.addEventChecker(EventChecker.of(game, this, com.visitor.game.Event.EventType.Health_Damage_Survived,`
- `Server/src/main/java/com/visitor/sets/base/TacticalDataRunner.java:30` — `triggering.addEventChecker(`
- `Server/src/main/java/com/visitor/sets/base/TacticalGenius.java:36` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Attack,`
- `Server/src/main/java/com/visitor/sets/base/TheBloodworks.java:23` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_Start,`
- `Server/src/main/java/com/visitor/sets/base/TheBloodworks.java:25` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,`
- `Server/src/main/java/com/visitor/sets/base/TheBloodworks.java:31` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice,`
- `Server/src/main/java/com/visitor/sets/base/TheEndlessFuneral.java:21` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice,`
- `Server/src/main/java/com/visitor/sets/base/TheFinalEvolution.java:19` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Transform,`
- `Server/src/main/java/com/visitor/sets/base/TheFinalEvolution.java:25` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/base/TheGreatOffering.java:22` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice,`
- `Server/src/main/java/com/visitor/sets/base/TheGreatOffering.java:33` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/base/TheIronCitadel.java:21` — `triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, true, () -> game.addShield(controller, 3, true)));`
- `Server/src/main/java/com/visitor/sets/base/ThePerfectOrganism.java:20` — `triggering.addEventChecker(EventChecker.deathChecker(game, this, dead -> {`
- `Server/src/main/java/com/visitor/sets/base/ThePrimeOrganism.java:22` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,`
- `Server/src/main/java/com/visitor/sets/base/ThePrimeOrganism.java:30` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/base/TheProgenitor.java:24` — `triggering.addEventChecker(EventChecker.damageChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/TheTheoryofEverything.java:18` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_Start,`
- `Server/src/main/java/com/visitor/sets/base/TheTheoryofEverything.java:21` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/base/TheUnhallowed.java:32` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice, event -> event.data.get(0) instanceof Card && ((Card)event`
- `Server/src/main/java/com/visitor/sets/base/TotalWar.java:21` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Attack,`
- `Server/src/main/java/com/visitor/sets/base/TotalWar.java:30` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,`
- `Server/src/main/java/com/visitor/sets/base/TotalWar.java:36` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/base/UnstableChimera.java:20` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/base/Vampireling.java:32` — `triggering.addEventChecker(EventChecker.selfDeathChecker(game, this, () -> {`
- `Server/src/main/java/com/visitor/sets/base/VanguardCaptain.java:30` — `triggering.addEventChecker(`
- `Server/src/main/java/com/visitor/sets/base/VeteranHitTeam.java:18` — `triggering.addEventChecker(EventChecker.attackChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/WarStrategist.java:22` — `triggering.addEventChecker(EventChecker.attackChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/WeaponsDevelopmentFacility.java:23` — `triggering.addEventChecker(EventChecker.damageChecker(game, this,`
- `Server/src/main/java/com/visitor/sets/base/WeaponsDevelopmentFacility.java:30` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,`
- `Server/src/main/java/com/visitor/sets/base/ZombieAmalgam.java:32` — `triggering.addEventChecker(EventChecker.selfDeathChecker(game, this, ()->`

## Draw entry points (50)

- `Server/src/main/java/com/visitor/game/Event.java:41` — `public static Event draw(UUID playerId, Arraylist<Card> drawnCards) {`
- `Server/src/main/java/com/visitor/game/Player.java:69` — `public Arraylist<UUID> draw(int count) {`
- `Server/src/main/java/com/visitor/game/Player.java:149` — `draw(size - 1);`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:26` — `public Arraylist<UUID> draw(UUID playerId, int count) {`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:33` — `Arraylist<UUID> drawn=player.draw(count);`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:40` — `public void draw(UUID playerId, UUID cardID) {`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:74` — `public void draw(UUID playerId, Card card) {`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:154` — `this.draw(playerId, x);`
- `Server/src/main/java/com/visitor/game/parts/Turns.java:100` — `draw(turnPlayer, 1);`
- `Server/src/main/java/com/visitor/sets/base/AbsoluteUnderstanding.java:21` — `game.draw(controller, 3);`
- `Server/src/main/java/com/visitor/sets/base/AcceleratedLearning.java:16` — `game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/AmmoFactory.java:28` — `() -> game.draw(controller, new ExplosiveShot(game, controller))));`
- `Server/src/main/java/com/visitor/sets/base/BarrierRecyclingSystem.java:29` — `game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/BlitzRobbers.java:34` — `triggering.addEventChecker(EventChecker.dealCombatDamageChecker(game, this, (c, tid, d) -> game.isPlayer(tid), (c, tid, d) -> game.draw(cont`
- `Server/src/main/java/com/visitor/sets/base/BloodPrice.java:29` — `Arraylist<UUID> drawn = game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/CalculatedAssault.java:32` — `playable.addResolveEffect(() -> game.draw(controller, 1));`
- `Server/src/main/java/com/visitor/sets/base/CognitiveOverseer.java:28` — `game.draw(controller, game.getKnowledgeCount(controller, BLUE) >= 6 ? 2 : 1);`
- `Server/src/main/java/com/visitor/sets/base/CombatSupplies.java:21` — `playable.addResolveEffect(() -> game.draw(controller, game.hasAttackedThisTurn(controller) ? 2 : 1));`
- `Server/src/main/java/com/visitor/sets/base/CombustionFormula.java:31` — `if (upgraded && target.zone == Base.Zone.Discard_Pile) game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/CommandCenter.java:33` — `game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/ContingencyMatrix.java:33` — `() -> game.draw(controller, has(game, controller, BLUE, 2, YELLOW, 2) ? 2 : 1));`
- `Server/src/main/java/com/visitor/sets/base/DefensiveCalculation.java:33` — `playable.addResolveEffect(() -> game.draw(controller, 1));`
- `Server/src/main/java/com/visitor/sets/base/DirectedEvolution.java:36` — `playable.addResolveEffect(() -> game.draw(controller, 1));`
- `Server/src/main/java/com/visitor/sets/base/DirectorateHeadquarters.java:23` — `event -> game.draw(controller, 1)));`
- `Server/src/main/java/com/visitor/sets/base/EmergencyResupply.java:25` — `game.draw(controller, cards);`
- `Server/src/main/java/com/visitor/sets/base/EnergyConversion.java:19` — `if (blue >= 6) game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/EternalSpawn.java:32` — `game.draw(controller, new EternalSpawn(game, controller))));`
- `Server/src/main/java/com/visitor/sets/base/EvolutionaryCrucible.java:26` — `event -> game.draw(controller, 1)));`
- `Server/src/main/java/com/visitor/sets/base/EvolutionaryInsight.java:24` — `() -> game.draw(controller, has(game, controller, BLUE, 2, GREEN, 2) ? 2 : 1));`
- `Server/src/main/java/com/visitor/sets/base/EvolutionaryOverseer.java:38` — `game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/ExperimentalBreakthrough.java:18` — `game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/ExperimentalBreakthrough.java:20` — `game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/ExperimentalDrone.java:38` — `game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/ForbiddenAutopsy.java:33` — `game.draw(controller, has(game, controller, BLUE, 2, PURPLE, 2) ? 2 : 1);`
- `Server/src/main/java/com/visitor/sets/base/GreaterSacrifice.java:33` — `int drawn = game.draw(controller, count).size();`
- `Server/src/main/java/com/visitor/sets/base/InfernalContract.java:13` — `playable.addResolveEffect(() -> game.draw(controller, 2));`
- `Server/src/main/java/com/visitor/sets/base/LastCredit.java:15` — `game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/LastingTribute.java:46` — `game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/NecroticInquiry.java:31` — `game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/NeuralAscendant.java:22` — `event -> { if (!blueDrawn.getAndSet(true)) game.draw(controller, 1); }));`
- `Server/src/main/java/com/visitor/sets/base/NotoriousRaiders.java:20` — `(source, target, dealt) -> game.draw(controller, 1)));`
- `Server/src/main/java/com/visitor/sets/base/ParallaxEntity.java:22` — `playable.addAfterResolveEffect(() -> game.draw(controller,`
- `Server/src/main/java/com/visitor/sets/base/QuantumReactor.java:29` — `game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/RecycledBiomass.java:40` — `if (has(game, controller, GREEN, 2, PURPLE, 2)) game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/SoulBroker.java:15` — `game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/SoulResearchFacility.java:28` — `game.draw(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/SpoilsofWar.java:23` — `game.draw(controller, game.getKnowledgeCount(controller, RED) >= 3 ? 3 : 2);`
- `Server/src/main/java/com/visitor/sets/base/StrategicReinforcements.java:32` — `game.draw(controller, chosen);`
- `Server/src/main/java/com/visitor/sets/base/SurvivaloftheFittest.java:35` — `for (UUID id : picks) game.draw(controller, id);`
- `Server/src/main/java/com/visitor/sets/base/TheUnhallowed.java:30` — `.addAbility("Draw a card.", () -> game.draw(controller, 1), false)`

## Damage entry points (92)

- `Server/src/main/java/com/visitor/card/Card.java:386` — `public final void receiveDamage(Damage damage, Card source) {`
- `Server/src/main/java/com/visitor/card/Card.java:387` — `runIfNotNull(damagable, () -> damagable.receiveDamage(damage, source));`
- `Server/src/main/java/com/visitor/card/Card.java:929` — `public void loseHealth(int health) {`
- `Server/src/main/java/com/visitor/card/Card.java:930` — `runIfNotNull(damagable, () -> damagable.loseHealth(health));`
- `Server/src/main/java/com/visitor/card/Card.java:1003` — `public int drain(int amount) {`
- `Server/src/main/java/com/visitor/card/Card.java:1004` — `return damagable.drain(amount);`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:144` — `loseHealth(1);`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:158` — `game.dealDamage(id, attackTarget, new Damage(getAttack(), false, true));`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:162` — `game.dealDamage(id, blockedBy, new Damage(getAttack(), false, true));`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:164` — `game.dealDamage(id, attackTarget, new Damage(getAttack(), false, true));`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:174` — `game.dealDamage(id, blockedAttacker, new Damage(getAttack(), false, true));`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:177` — `public final void receiveDamage(Damage damage, Card source) {`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:205` — `game.dealDamage(source.getId(), card.controller, new Damage(leftoverDamage));`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:559` — `public void loseHealth(int amount) {`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:605` — `public int drain(int amount) {`
- `Server/src/main/java/com/visitor/game/Player.java:106` — `public void receiveDamage(Damage damage, Card source) {`
- `Server/src/main/java/com/visitor/game/Player.java:107` — `damagable.receiveDamage(new Damage(damage.amount, false, damage.combat), source);`
- `Server/src/main/java/com/visitor/game/Player.java:113` — `public void payHealth(int amount) {`
- `Server/src/main/java/com/visitor/game/Player.java:114` — `damagable.loseHealth(amount);`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:351` — `public void fight(UUID cardId, UUID targetId) {`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:368` — `dealDamage(cardId, targetId, new Damage(firstAttack, false, false));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:369` — `dealDamage(targetId, cardId, new Damage(secondAttack, false, false));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:394` — `dealDamage(firstId, secondId, new Damage(firstAttack, false, false));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:395` — `dealDamage(secondId, firstId, new Damage(secondAttack, false, false));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:412` — `public void drain(UUID sourceId, UUID targetId, int amount) {`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:419` — `int drained = target.drain(amount);`
- `Server/src/main/java/com/visitor/game/parts/CardDelegators.java:42` — `getCard(cardId).loseHealth(health);`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:71` — `if (attackerFirst) dealDamage(attackerId, defenderId, new Damage(attacker.getAttack(), false, true));`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:72` — `if (defenderFirst) dealDamage(defenderId, attackerId, new Damage(defender.getAttack(), false, true));`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:86` — `if (!attackerFirst) dealDamage(attackerId, defenderId, new Damage(currentAttacker.getAttack(), false, true));`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:87` — `if (!defenderFirst) dealDamage(defenderId, attackerId, new Damage(currentDefender.getAttack(), false, true));`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:99` — `public void dealDamage(UUID sourceId, UUID targetId, Damage damage) {`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:103` — `getPlayer(targetId).receiveDamage(damage, source);`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:107` — `c.receiveDamage(damage, source);`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:113` — `public void dealDamage(UUID sourceId, UUID targetId, int damage) {`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:114` — `dealDamage(sourceId, targetId, new Damage(damage));`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:118` — `players.values().forEach(p -> dealDamage(sourceId, p.getId(), damage));`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:119` — `getBothZones(Play).forEach(c -> dealDamage(sourceId, c.getId(), damage));`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:180` — `dealDamage(id, targetId, new Damage(assignedDamage, damage.mayKill, damage.combat));`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2336` — `dealDamage(sourceId,cards.get(i).getId(),`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2464` — `super.dealDamage(sourceId,blockerId,`
- `Server/src/main/java/com/visitor/game/parts/PlayerDelegators.java:84` — `public void loseHealth(UUID playerId, int count) {`
- `Server/src/main/java/com/visitor/game/parts/PlayerDelegators.java:85` — `getPlayer(playerId).payHealth(count);`
- `Server/src/main/java/com/visitor/sets/base/AcceleratedWarhead.java:46` — `game.dealDamage(getId(), id, has(game, controller, BLUE, 3, RED, 2) ? 4 : 2);`
- `Server/src/main/java/com/visitor/sets/base/ApexPredation.java:36` — `game.dealDamage(ally, id, new Damage(damage, true, false));`
- `Server/src/main/java/com/visitor/sets/base/BloodAmmunition.java:29` — `id -> game.dealDamage(getId(), id, sacrificedAttack), true, false);`
- `Server/src/main/java/com/visitor/sets/base/BloodPrice.java:31` — `game.loseHealth(controller, game.getCard(drawn.get(0)).getCost());`
- `Server/src/main/java/com/visitor/sets/base/BloodfireDemolitionist.java:24` — `1, 1, "Choose an enemy.", id -> game.dealDamage(getId(), id, 2), false));`
- `Server/src/main/java/com/visitor/sets/base/Bloodrunner.java:22` — `() -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));`
- `Server/src/main/java/com/visitor/sets/base/CalculatedAssault.java:28` — `game.dealDamage(getId(), id, has(game, controller, BLUE, 2, RED, 2) ? 4 : 2);`
- `Server/src/main/java/com/visitor/sets/base/ChainReaction.java:30` — `event -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));`
- `Server/src/main/java/com/visitor/sets/base/CombustionFormula.java:30` — `game.dealDamage(getId(), id, upgraded ? 4 : 2);`
- `Server/src/main/java/com/visitor/sets/base/Contagion.java:24` — `game.loseHealth(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/CoordinatedBarrage.java:27` — `if (unit != null && unit.zone == Base.Zone.Play) game.dealDamage(getId(), id, 3);`
- `Server/src/main/java/com/visitor/sets/base/CoveringFire.java:29` — `game.dealDamage(getId(), id, has(game, controller, RED, 2, YELLOW, 2) ? 3 : 2);`
- `Server/src/main/java/com/visitor/sets/base/CreditorofSouls.java:18` — `game.loseHealth(game.getOpponentId(controller), 3);`
- `Server/src/main/java/com/visitor/sets/base/CrimsonWarmonger.java:28` — `e -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));`
- `Server/src/main/java/com/visitor/sets/base/DoomsdayArsenal.java:21` — `triggering.addEventChecker(EventChecker.attackChecker(game, this, attackers -> attackers.stream().anyMatch(card -> card.controller.equals(co`
- `Server/src/main/java/com/visitor/sets/base/DoomsdayCultist.java:28` — `() -> game.dealDamage(getId(), game.getOpponentId(controller), 3)));`
- `Server/src/main/java/com/visitor/sets/base/EvolutionaryIncubator.java:25` — `"Choose an allied unit.", id -> game.dealDamage(getId(), id, 1), false)`
- `Server/src/main/java/com/visitor/sets/base/ExperimentalSerum.java:20` — `game.dealDamage(getId(), id, new Damage(1, true, false));`
- `Server/src/main/java/com/visitor/sets/base/ExplosiveShot.java:24` — `game.dealDamage(getId(), t, 3);`
- `Server/src/main/java/com/visitor/sets/base/ExplosiveShot.java:26` — `game.dealDamage(getId(), t, 2);`
- `Server/src/main/java/com/visitor/sets/base/FeralAssault.java:52` — `game.dealDamage(ally, enemy, new Damage(alliedUnit.getAttack(), true, false));`
- `Server/src/main/java/com/visitor/sets/base/FireAtWill.java:22` — `game.dealDamage(getId(), game.getOpponentId(controller), 1);`
- `Server/src/main/java/com/visitor/sets/base/FlameStrike.java:20` — `t -> game.dealDamage(getId(), t, game.getKnowledgeCount(controller, Types.Knowledge.RED)), false);`
- `Server/src/main/java/com/visitor/sets/base/FlameSweep.java:23` — `game.forEachInZone(controller, Base.Zone.Both_Play, Predicates::isUnit, i -> game.dealDamage(getId(), i, 3));`
- `Server/src/main/java/com/visitor/sets/base/GraveRetrieval.java:32` — `playable.addResolveEffect(() -> game.loseHealth(controller, 2));`
- `Server/src/main/java/com/visitor/sets/base/HitTeam.java:33` — `l -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));`
- `Server/src/main/java/com/visitor/sets/base/InsurgentCommander.java:29` — `event -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));`
- `Server/src/main/java/com/visitor/sets/base/KnowledgeOverload.java:22` — `target -> game.dealDamage(getId(), target, game.getTotalKnowledge(controller)), true, false);`
- `Server/src/main/java/com/visitor/sets/base/MassExecution.java:32` — `playable.addResolveEffect(() -> game.dealDamage(getId(), game.getOpponentId(controller), 2 * destroyedCount));`
- `Server/src/main/java/com/visitor/sets/base/Necropainter.java:48` — `game.loseHealth(game.getOpponentId(controller), 1);`
- `Server/src/main/java/com/visitor/sets/base/NuclearBlast.java:22` — `t -> game.dealDamage(getId(), t.getId(), 10));`
- `Server/src/main/java/com/visitor/sets/base/NuclearBlast.java:23` — `game.getAllPlayerIds().forEach(i -> game.dealDamage(getId(), i, 10));`
- `Server/src/main/java/com/visitor/sets/base/Prefire.java:29` — `c -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));`
- `Server/src/main/java/com/visitor/sets/base/Prick.java:18` — `t -> game.dealDamage(getId(), t, 1), false);`
- `Server/src/main/java/com/visitor/sets/base/Reanimator.java:31` — `game.loseHealth(controller, 1);`
- `Server/src/main/java/com/visitor/sets/base/SavagePounce.java:35` — `game.dealDamage(ally, enemy, new Damage(yourUnit.getAttack(), true, false));`
- `Server/src/main/java/com/visitor/sets/base/ShieldBarrage.java:35` — `t -> game.dealDamage(getId(), t, shield_amount), false);`
- `Server/src/main/java/com/visitor/sets/base/SingularityProtocol.java:40` — `game.dealDamage(getId(), target, 1);`
- `Server/src/main/java/com/visitor/sets/base/SiphonLife.java:22` — `game.drain(controller, t, 3);`
- `Server/src/main/java/com/visitor/sets/base/SiphonLife.java:24` — `game.drain(controller, t, 2);`
- `Server/src/main/java/com/visitor/sets/base/SoulBroker.java:16` — `game.loseHealth(controller, 2);`
- `Server/src/main/java/com/visitor/sets/base/SoulPainter.java:20` — `game.loseHealth(game.getOpponentId(controller), 1);`
- `Server/src/main/java/com/visitor/sets/base/Stormtrooper.java:30` — `triggering.addEventChecker(EventChecker.selfDeathChecker(game, this, () -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));`
- `Server/src/main/java/com/visitor/sets/base/TheBloodworks.java:33` — `e -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));`
- `Server/src/main/java/com/visitor/sets/base/TheUnhallowed.java:32` — `triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice, event -> event.data.get(0) instanceof Card && ((Card)event`
- `Server/src/main/java/com/visitor/sets/base/TotalWar.java:35` — `event -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));`
- `Server/src/main/java/com/visitor/sets/base/UnstableChimera.java:22` — `e -> game.dealDamage(getId(), getId(), new Damage(1, true, false))));`
- `Server/src/main/java/com/visitor/sets/base/VeteranHitTeam.java:20` — `attackers -> game.loseHealth(game.getOpponentId(controller), 2)));`
- `Server/src/main/java/com/visitor/sets/base/WeaponsDevelopmentFacility.java:22` — `() -> game.dealDamage(getId(), game.getOpponentId(controller), 1)).setDepleting().setSlow());`

## Zone mutations (89)

- `Server/src/main/java/com/visitor/card/Card.java:222` — `public void enterPlay() {`
- `Server/src/main/java/com/visitor/card/Card.java:230` — `game.addEvent(Event.enterPlay(this), true);`
- `Server/src/main/java/com/visitor/card/Card.java:249` — `public void leavePlay() {`
- `Server/src/main/java/com/visitor/card/Card.java:270` — `public void moveToZone(Game.Zone zone) {`
- `Server/src/main/java/com/visitor/card/Card.java:274` — `leavePlay();`
- `Server/src/main/java/com/visitor/card/Card.java:276` — `game.extractCard(id);`
- `Server/src/main/java/com/visitor/card/Card.java:277` — `game.putTo(controller, this, zone);`
- `Server/src/main/java/com/visitor/card/Card.java:337` — `moveToZone(Discard_Pile);`
- `Server/src/main/java/com/visitor/card/Card.java:341` — `moveToZone(Hand);`
- `Server/src/main/java/com/visitor/card/properties/Playable.java:103` — `game.putTo(card.controller, card, zone);`
- `Server/src/main/java/com/visitor/card/properties/Playable.java:105` — `card.enterPlay();`
- `Server/src/main/java/com/visitor/card/properties/Studiable.java:46` — `game.extractCard(card.getId());`
- `Server/src/main/java/com/visitor/game/Event.java:199` — `public static Event enterPlay(Card card) {`
- `Server/src/main/java/com/visitor/game/Player.java:231` — `public Card extractCard(UUID cardID) {`
- `Server/src/main/java/com/visitor/game/Player.java:338` — `public void putToBottomOfDeck(Card card) {`
- `Server/src/main/java/com/visitor/game/Player.java:342` — `public void putToTopOfDeck(Card card) {`
- `Server/src/main/java/com/visitor/game/Player.java:389` — `Card c = extractCard(cardId);`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:275` — `extractCard(cardId);`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:303` — `Card card = extractCard(cardId);`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:305` — `putTo(card.controller, card, Discard_Pile);`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:340` — `if (leftPlay) source.leavePlay();`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:341` — `Card c = extractCard(cardID);`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:344` — `putTo(newController, c, zone);`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:347` — `if (enteringPlay) c.enterPlay();`
- `Server/src/main/java/com/visitor/game/parts/ClientActions.java:66` — `extractCard(cardId);`
- `Server/src/main/java/com/visitor/game/parts/Extractors.java:19` — `public Card extractCard(UUID targetID) {`
- `Server/src/main/java/com/visitor/game/parts/Extractors.java:21` — `Card c = player.extractCard(targetID);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2956` — `if (leftPlay) c.leavePlay();`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2957` — `extractCard(targetId);`
- `Server/src/main/java/com/visitor/game/parts/Putters.java:21` — `public void putToBottomOfDeck(UUID cardId) {`
- `Server/src/main/java/com/visitor/game/parts/Putters.java:26` — `if (leftPlay) card.leavePlay();`
- `Server/src/main/java/com/visitor/game/parts/Putters.java:27` — `extractCard(cardId);`
- `Server/src/main/java/com/visitor/game/parts/Putters.java:28` — `getPlayer(card.controller).putToBottomOfDeck(card);`
- `Server/src/main/java/com/visitor/game/parts/Putters.java:32` — `public void putToTopOfDeck(UUID cardId) {`
- `Server/src/main/java/com/visitor/game/parts/Putters.java:37` — `if (leftPlay) card.leavePlay();`
- `Server/src/main/java/com/visitor/game/parts/Putters.java:38` — `extractCard(cardId);`
- `Server/src/main/java/com/visitor/game/parts/Putters.java:39` — `getPlayer(card.controller).putToTopOfDeck(card);`
- `Server/src/main/java/com/visitor/game/parts/Putters.java:43` — `public void putToBottomOfDeck(UUID playerId, Arraylist<Card> toBottom) {`
- `Server/src/main/java/com/visitor/game/parts/Putters.java:48` — `public void putTo(UUID playerId, Card c, Zone zone) {`
- `Server/src/main/java/com/visitor/game/parts/Putters.java:54` — `public void putTo(UUID playerId, Card c, Zone zone, int index) {`
- `Server/src/main/java/com/visitor/game/parts/Putters.java:60` — `public void putTo(UUID playerId, Arraylist<Card> cards, Zone zone) {`
- `Server/src/main/java/com/visitor/sets/base/AdvancedCognitiveTheory.java:15` — `game.putTo(player.getId(), new ExperimentalBreakthrough(game, player.getId()), Game.Zone.Hand);`
- `Server/src/main/java/com/visitor/sets/base/AncestralTissue.java:27` — `id -> game.getCard(id).moveToZone(Base.Zone.Hand),`
- `Server/src/main/java/com/visitor/sets/base/AppliedRegeneration.java:16` — `game.putTo(player.getId(), asset, Game.Zone.Play);`
- `Server/src/main/java/com/visitor/sets/base/AppliedRegeneration.java:17` — `asset.enterPlay();`
- `Server/src/main/java/com/visitor/sets/base/BallisticTheory.java:14` — `game.putTo(player.getId(), new CombustionFormula(game, player.getId()), Game.Zone.Hand);`
- `Server/src/main/java/com/visitor/sets/base/Bioinformatics.java:15` — `game.putTo(player.getId(), new DirectedEvolution(game, player.getId()), Game.Zone.Hand));`
- `Server/src/main/java/com/visitor/sets/base/BiologicalFortification.java:15` — `game.putTo(player.getId(), new ReinforcedTissue(game, player.getId()), Game.Zone.Hand));`
- `Server/src/main/java/com/visitor/sets/base/CalculatedErasure.java:22` — `if (game.getKnowledgeCount(controller, BLUE) >= 5) game.putToTopOfDeck(id);`
- `Server/src/main/java/com/visitor/sets/base/ChainReaction.java:38` — `event -> game.putTo(controller, new ExplosiveShot(game, controller), Base.Zone.Hand)));`
- `Server/src/main/java/com/visitor/sets/base/CivilDefenseProtocol.java:16` — `game.putTo(player.getId(), asset, Game.Zone.Play);`
- `Server/src/main/java/com/visitor/sets/base/CivilDefenseProtocol.java:17` — `asset.enterPlay();`
- `Server/src/main/java/com/visitor/sets/base/CognitiveOverseer.java:32` — `@Override public void leavePlay() {`
- `Server/src/main/java/com/visitor/sets/base/CognitiveOverseer.java:34` — `super.leavePlay();`
- `Server/src/main/java/com/visitor/sets/base/CombatEvolution.java:15` — `game.putTo(player.getId(), new FrenziedMutation(game, player.getId()), Game.Zone.Hand));`
- `Server/src/main/java/com/visitor/sets/base/CombinedArms.java:15` — `game.putTo(player.getId(), new CoveringFire(game, player.getId()), Game.Zone.Hand));`
- `Server/src/main/java/com/visitor/sets/base/CommandCenter.java:37` — `@Override public void leavePlay() { usedThisTurn = false; super.leavePlay(); }`
- `Server/src/main/java/com/visitor/sets/base/EncyclopediaofMutations.java:15` — `game.putTo(player.getId(), new ExperimentalSerum(game, player.getId()), Game.Zone.Hand);`
- `Server/src/main/java/com/visitor/sets/base/FleshboundColossus.java:26` — `@Override public void leavePlay() { harvestsThisTurn = 0; super.leavePlay(); }`
- `Server/src/main/java/com/visitor/sets/base/FuneralRites.java:15` — `game.putTo(player.getId(), new FallenGuardian(game, player.getId()), Game.Zone.Hand));`
- `Server/src/main/java/com/visitor/sets/base/GeneticMemory.java:26` — `unit.moveToZone(Base.Zone.Hand);`
- `Server/src/main/java/com/visitor/sets/base/GraveRetrieval.java:25` — `"Choose a unit card from your discard pile.", id -> game.getCard(id).moveToZone(Base.Zone.Hand), false);`
- `Server/src/main/java/com/visitor/sets/base/GraveRetrieval.java:31` — `id -> game.getCard(id).moveToZone(Base.Zone.Hand), false);`
- `Server/src/main/java/com/visitor/sets/base/ImprovisedDemolitions.java:15` — `game.putTo(player.getId(), new ExplosiveShot(game, player.getId()), Game.Zone.Hand);`
- `Server/src/main/java/com/visitor/sets/base/KeeperoftheDead.java:35` — `if (chosen != null) game.getCard(chosen).moveToZone(Base.Zone.Hand);`
- `Server/src/main/java/com/visitor/sets/base/KnowledgeHarvester.java:33` — `@Override public void leavePlay() {`
- `Server/src/main/java/com/visitor/sets/base/KnowledgeHarvester.java:35` — `super.leavePlay();`
- `Server/src/main/java/com/visitor/sets/base/MutationCatalyst.java:31` — `@Override public void leavePlay() { usedThisTurn = false; super.leavePlay(); }`
- `Server/src/main/java/com/visitor/sets/base/Necrobiology.java:15` — `game.putTo(player.getId(), new RecycledBiomass(game, player.getId()), Game.Zone.Hand));`
- `Server/src/main/java/com/visitor/sets/base/NecroticInquiry.java:27` — `id -> game.getCard(id).moveToZone(Base.Zone.Hand),`
- `Server/src/main/java/com/visitor/sets/base/OccultSciences.java:15` — `game.putTo(player.getId(), new ForbiddenAutopsy(game, player.getId()), Game.Zone.Hand));`
- `Server/src/main/java/com/visitor/sets/base/PredictiveDefense.java:15` — `game.putTo(player.getId(), new DefensiveCalculation(game, player.getId()), Game.Zone.Hand));`
- `Server/src/main/java/com/visitor/sets/base/PrinciplesofPrediction.java:16` — `game.putTo(player.getId(), asset, Game.Zone.Play);`
- `Server/src/main/java/com/visitor/sets/base/PrinciplesofPrediction.java:17` — `asset.enterPlay();`
- `Server/src/main/java/com/visitor/sets/base/ProtectiveEngineering.java:15` — `game.putTo(player.getId(), new ShieldTechnician(game, player.getId()), Game.Zone.Hand);`
- `Server/src/main/java/com/visitor/sets/base/QuantumReactor.java:33` — `@Override public void leavePlay() {`
- `Server/src/main/java/com/visitor/sets/base/QuantumReactor.java:35` — `super.leavePlay();`
- `Server/src/main/java/com/visitor/sets/base/RegenerativeChamber.java:42` — `@Override public void leavePlay() { usedThisTurn = false; super.leavePlay(); }`
- `Server/src/main/java/com/visitor/sets/base/ResearchLaboratory.java:46` — `@Override public void leavePlay() {`
- `Server/src/main/java/com/visitor/sets/base/ResearchLaboratory.java:48` — `super.leavePlay();`
- `Server/src/main/java/com/visitor/sets/base/RitesofRuin.java:14` — `game.putTo(player.getId(), new LastCredit(game, player.getId()), Game.Zone.Hand);`
- `Server/src/main/java/com/visitor/sets/base/ScriptureoftheDeparted.java:16` — `game.putTo(player.getId(), asset, Game.Zone.Play);`
- `Server/src/main/java/com/visitor/sets/base/ScriptureoftheDeparted.java:17` — `asset.enterPlay();`
- `Server/src/main/java/com/visitor/sets/base/SoulArchivist.java:44` — `returned.moveToZone(Base.Zone.Hand);`
- `Server/src/main/java/com/visitor/sets/base/SoulArchivist.java:56` — `@Override public void leavePlay() { usedThisTurn = false; super.leavePlay(); }`
- `Server/src/main/java/com/visitor/sets/base/SurvivaloftheFittest.java:49` — `game.putToBottomOfDeck(next.getId());`
- `Server/src/main/java/com/visitor/sets/base/TheForbiddenTestament.java:14` — `game.putTo(player.getId(), new InfernalContract(game, player.getId()), Game.Zone.Hand);`
- `Server/src/main/java/com/visitor/sets/base/UrbanWarfareManual.java:16` — `game.putTo(player.getId(), asset, Game.Zone.Play);`
- `Server/src/main/java/com/visitor/sets/base/UrbanWarfareManual.java:17` — `asset.enterPlay();`

## Lifecycle and stack helpers (64)

- `Server/src/main/java/com/visitor/card/Card.java:265` — `for (UUID attachmentId : new Arraylist<>(attachments)) game.destroy(attachmentId);`
- `Server/src/main/java/com/visitor/card/Card.java:336` — `public void destroy() {`
- `Server/src/main/java/com/visitor/card/Card.java:340` — `public void returnToHand() {`
- `Server/src/main/java/com/visitor/card/containers/ActivatedAbility.java:116` — `game.payAdditionalCosts(() -> game.destroy(card.getId()));`
- `Server/src/main/java/com/visitor/card/containers/ActivatedAbility.java:118` — `game.addToStack(new AbilityCard(game, card, text, resolution, resolutionTargets));`
- `Server/src/main/java/com/visitor/card/containers/EventChecker.java:169` — `game.addToStack(new AbilityCard(game, card, abilityText, () -> effect.accept(event)));`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:189` — `game.destroy(card.getId());`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:239` — `else game.destroy(card.getId());`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:303` — `.addAllPossibleBlockTargets(new Arraylist<String>((List<String>) game.getPossibleBlockTargets(this::canBlock).transform(c -> c.getId().toStr`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:569` — `game.destroy(card.getId());`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:616` — `game.destroy(card.getId());`
- `Server/src/main/java/com/visitor/card/properties/Damagable.java:640` — `game.destroy(card.getId());`
- `Server/src/main/java/com/visitor/card/properties/Playable.java:268` — `game.addToStack(card);`
- `Server/src/main/java/com/visitor/game/Draft.java:194` — `.addAllCandidates(cards.transform(c -> c.toCardMessage().build()))`
- `Server/src/main/java/com/visitor/game/Event.java:160` — `public static Event transform(Card card, String sourceId, String destinationId) {`
- `Server/src/main/java/com/visitor/game/MatchExecutor.java:106` — `decision.cancel(false);`
- `Server/src/main/java/com/visitor/game/Player.java:303` — `.addAllPlay(playArea.transform(c -> c.toCardMessage().build()))`
- `Server/src/main/java/com/visitor/game/Player.java:304` — `.addAllDiscardPile(discardPile.transform(c -> c.toCardMessage().build()));`
- `Server/src/main/java/com/visitor/game/Player.java:311` — `builder.addAllHand(hand.transform(c -> c.toCardMessage().build()));`
- `Server/src/main/java/com/visitor/game/Player.java:388` — `public void purge(UUID cardId) {`
- `Server/src/main/java/com/visitor/game/TransformCheckpointTransaction.java:119` — `eventEmitter.accept(Event.transform(replacement, request.sourceId(), request.destinationId()));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:93` — `public void destroy(UUID targetId) {`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:115` — `c.destroy();`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:149` — `for (Card card : live) card.destroy();`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:249` — `possessTo(newController, donatedCardId, newZone);`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:268` — `public Card restore(UUID cardId) {`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:279` — `public void resurrect(UUID cardId) {`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:280` — `Card restored = restore(cardId);`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:287` — `destroy(c.getId());`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:295` — `destroy(card.getId());`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:299` — `public void cancel(UUID cardId) {`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:317` — `public void returnToHand(UUID cardId) {`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:321` — `c.returnToHand();`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:327` — `() -> possessTo(newController, targetId, newZone));`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:330` — `public void possessTo(UUID newController, UUID cardID, Zone zone) {`
- `Server/src/main/java/com/visitor/game/parts/Base.java:278` — `if (pendingDecision != null) pendingDecision.answer.cancel(false);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2946` — `public void purge(UUID controller, UUID cardId) {`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2948` — `if (card != null && controller.equals(card.controller)) purge(cardId);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2951` — `public void purge(UUID targetId) {`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2979` — `addEvent(Event.transform(transformingCard, transformedCard, transformTo));`
- `Server/src/main/java/com/visitor/game/parts/Putters.java:17` — `((Game) this).destroy(unit.getId());`
- `Server/src/main/java/com/visitor/game/parts/Stack.java:58` — `public void addToStack(Card c) {`
- `Server/src/main/java/com/visitor/helpers/Arraylist.java:87` — `public <R> List<? extends R> transform(Function<? super T, ? extends R> f) {`
- `Server/src/main/java/com/visitor/server/GeneralEndpoint.java:97` — `c.addAllCards(HelperFunctions.getCollection().transform(x -> x.toCardMessage().build()));`
- `Server/src/main/java/com/visitor/sets/MulticolorEffects.java:122` — `game.purge(source.controller, id);`
- `Server/src/main/java/com/visitor/sets/base/AltarofAscension.java:25` — `"Choose an allied unit to sacrifice.", id -> game.destroy(id), true)`
- `Server/src/main/java/com/visitor/sets/base/BloodAmmunition.java:25` — `game.destroy(id);`
- `Server/src/main/java/com/visitor/sets/base/CalculatedErasure.java:23` — `else game.returnToHand(id);`
- `Server/src/main/java/com/visitor/sets/base/Contagion.java:22` — `game.destroy(c.getId());`
- `Server/src/main/java/com/visitor/sets/base/FleshHarvester.java:19` — `harvest(dead -> game.addToStack(new AbilityCard(game, this, "Harvest", () -> {`
- `Server/src/main/java/com/visitor/sets/base/ForbiddenResurrection.java:23` — `game.possessTo(controller, id, Base.Zone.Play);`
- `Server/src/main/java/com/visitor/sets/base/GreaterSacrifice.java:29` — `game.destroy(id);`
- `Server/src/main/java/com/visitor/sets/base/InfuseLife.java:28` — `game.destroy(c);`
- `Server/src/main/java/com/visitor/sets/base/MassExecution.java:28` — `game.destroy(id);`
- `Server/src/main/java/com/visitor/sets/base/NaturalSelection.java:39` — `&& yourUnit.getAttack() > theirUnit.getAttack()) game.destroy(enemy);`
- `Server/src/main/java/com/visitor/sets/base/NeuralShutdown.java:22` — `if (game.getKnowledgeCount(controller, BLUE) >= 3) game.returnToHand(id);`
- `Server/src/main/java/com/visitor/sets/base/OrbitalStrike.java:25` — `game.destroy(id);`
- `Server/src/main/java/com/visitor/sets/base/PhaseInterceptor.java:27` — `if (game.getKnowledgeCount(controller, BLUE) >= 4) game.returnToHand(chosen);`
- `Server/src/main/java/com/visitor/sets/base/RealityRejection.java:22` — `if (game.getKnowledgeCount(controller, BLUE) >= 6) game.purge(id);`
- `Server/src/main/java/com/visitor/sets/base/RealityRejection.java:23` — `else game.returnToHand(id);`
- `Server/src/main/java/com/visitor/sets/base/TheEndlessFuneral.java:34` — `game.possessTo(controller, id, Base.Zone.Play);`
- `Server/src/main/java/com/visitor/sets/base/TheUnhallowed.java:29` — `id -> game.destroy(id), true)`
- `Server/src/main/java/com/visitor/sets/base/TissueTransplant.java:31` — `game.destroy(id);`
- `Server/src/main/java/com/visitor/sets/base/ViolentResurrection.java:26` — `game.purge(id);`

## Terminal checkpoints (20)

- `Server/src/main/java/com/visitor/card/Card.java:76` — `game.claimAlternateVictory(claimedController, () -> zone == Base.Zone.Play`
- `Server/src/main/java/com/visitor/card/Card.java:278` — `if (leftPlay) game.checkLethalUnits();`
- `Server/src/main/java/com/visitor/game/Player.java:63` — `clock = new Clock(20 * 60, () -> game.gameEnd(id, false), tick -> game.executeControl(() -> {`
- `Server/src/main/java/com/visitor/game/Player.java:109` — `game.gameEnd(id, false);`
- `Server/src/main/java/com/visitor/game/Player.java:116` — `game.gameEnd(id, false);`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:35` — `gameEnd(playerId, false);`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:348` — `if (leftPlay \|\| changedControllerInPlay \|\| enteringPlay) checkLethalUnits();`
- `Server/src/main/java/com/visitor/game/parts/Events.java:61` — `public void claimAlternateVictory(UUID winner) {`
- `Server/src/main/java/com/visitor/game/parts/Events.java:62` — `claimAlternateVictory(winner, () -> true);`
- `Server/src/main/java/com/visitor/game/parts/Events.java:66` — `public void claimAlternateVictory(UUID winner, java.util.function.BooleanSupplier stillValid) {`
- `Server/src/main/java/com/visitor/game/parts/Events.java:71` — `if (stillValid.getAsBoolean()) gameEnd(winner, true);`
- `Server/src/main/java/com/visitor/game/parts/Events.java:152` — `gameEnd(winner, true);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2959` — `if (leftPlay) checkLethalUnits();`
- `Server/src/main/java/com/visitor/game/parts/Messaging.java:317` — `public void gameEnd(UUID playerId, boolean win) {`
- `Server/src/main/java/com/visitor/game/parts/Messaging.java:320` — `executeControl(() -> gameEnd(playerId, win));`
- `Server/src/main/java/com/visitor/game/parts/Putters.java:14` — `public void checkLethalUnits() {`
- `Server/src/main/java/com/visitor/game/parts/Putters.java:29` — `if (leftPlay) checkLethalUnits();`
- `Server/src/main/java/com/visitor/game/parts/Putters.java:40` — `if (leftPlay) checkLethalUnits();`
- `Server/src/main/java/com/visitor/game/parts/Turns.java:81` — `gameEnd(player, false);`
- `Server/src/main/java/com/visitor/server/GameServer.java:121` — `if (game.isPlayer(sender)) game.gameEnd(sender, false);`

## Outward and replay publication (42)

- `Server/src/main/java/com/visitor/game/parts/Base.java:147` — `protected final void commitRecordedActionTransaction() {`
- `Server/src/main/java/com/visitor/game/parts/Base.java:159` — `public void addToHistory(Object message) {`
- `Server/src/main/java/com/visitor/game/parts/Combat.java:174` — `updatePlayers();`
- `Server/src/main/java/com/visitor/game/parts/Game.java:1521` — `commitRecordedActionTransaction();`
- `Server/src/main/java/com/visitor/game/parts/Game.java:1573` — `commitRecordedActionTransaction();`
- `Server/src/main/java/com/visitor/game/parts/Game.java:1578` — `commitBufferedOutboundMessages();`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2087` — `commitRecordedActionTransaction();`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2135` — `commitRecordedActionTransaction();`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2138` — `commitBufferedOutboundMessages();`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2395` — `commitRecordedActionTransaction();`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2398` — `commitBufferedOutboundMessages();`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2479` — `commitRecordedActionTransaction();`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2482` — `commitBufferedOutboundMessages();`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2685` — `commitRecordedActionTransaction();`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2688` — `commitBufferedOutboundMessages();`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2870` — `updatePlayers();`
- `Server/src/main/java/com/visitor/game/parts/Messaging.java:67` — `public void commitBufferedOutboundMessages() {`
- `Server/src/main/java/com/visitor/game/parts/Messaging.java:363` — `public final void updatePlayers() {`
- `Server/src/main/java/com/visitor/game/parts/Messaging.java:372` — `public final void updatePlayer(UUID playerId) {`
- `Server/src/main/java/com/visitor/game/parts/Stack.java:262` — `updatePlayers();`
- `Server/src/main/java/com/visitor/server/GameServer.java:89` — `game.updatePlayers();`
- `Server/src/main/java/com/visitor/server/GameServer.java:93` — `game.updatePlayer(playerId);`
- `Server/src/main/java/com/visitor/server/GameServer.java:120` — `game.addToHistory(message);`
- `Server/src/main/java/com/visitor/server/GameServer.java:141` — `game.addToHistory(message);`
- `Server/src/main/java/com/visitor/server/GameServer.java:145` — `game.updatePlayers();`
- `Server/src/main/java/com/visitor/server/GameServer.java:151` — `game.addToHistory(message);`
- `Server/src/main/java/com/visitor/server/GameServer.java:157` — `current.addToHistory(message);`
- `Server/src/main/java/com/visitor/server/GameServer.java:357` — `game.addToHistory("Game Type: Draft");`
- `Server/src/main/java/com/visitor/server/GameServer.java:358` — `game.addToHistory(waitingPlayer.username + ":\n" + Arrays.toString(waitingPlayer.decklist));`
- `Server/src/main/java/com/visitor/server/GameServer.java:359` — `game.addToHistory(username + ":\n" + Arrays.toString(decklist));`
- `Server/src/main/java/com/visitor/server/GameServer.java:426` — `game.addToHistory("Game Type: AI Draft");`
- `Server/src/main/java/com/visitor/server/GameServer.java:427` — `game.addToHistory(username + ":\n" + Arrays.toString(humanDeck));`
- `Server/src/main/java/com/visitor/server/GameServer.java:428` — `game.addToHistory("Draft AI:\n" + Arrays.toString(draft.getAiDecklist()));`
- `Server/src/main/java/com/visitor/server/GameServer.java:454` — `game.addToHistory("Game Type: Best-of-1");`
- `Server/src/main/java/com/visitor/server/GameServer.java:455` — `game.addToHistory(waitingPlayer.username + ":\n" + Arrays.toString(waitingPlayer.decklist));`
- `Server/src/main/java/com/visitor/server/GameServer.java:456` — `game.addToHistory(username + ":\n" + Arrays.toString(decklist));`
- `Server/src/main/java/com/visitor/server/GameServer.java:476` — `game.addToHistory("Game Type: AI Best-of-1");`
- `Server/src/main/java/com/visitor/server/GameServer.java:477` — `game.addToHistory(username + ":\n" + Arrays.toString(decklist));`
- `Server/src/main/java/com/visitor/server/GameServer.java:500` — `game.addToHistory("Game Type: AI vs AI match");`
- `Server/src/main/java/com/visitor/server/GameServer.java:501` — `game.addToHistory("Alpha: " + Arrays.toString(mirrorDeck));`
- `Server/src/main/java/com/visitor/server/GameServer.java:502` — `game.addToHistory("Omega: " + Arrays.toString(aiDecklist == null \|\| aiDecklist.length == 0 ? mirrorDeck : aiDecklist));`
- `Server/src/main/java/com/visitor/server/GameServer.java:564` — `return observe(game.executeControl(() -> game.addToHistory(message)));`

## Typed routing entry points (26)

- `Server/src/main/java/com/visitor/game/Player.java:74` — `game.transferDeckCardsAtomically(id,ids);`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:51` — `((Game)this).transferDeckCardsAtomically(`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:116` — `if(prepared!=null)((Game)this).publishDeathObservation(prepared);`
- `Server/src/main/java/com/visitor/game/parts/Actions.java:150` — `if(isMatchThread())((Game)this).publishSimultaneousDeathObservations(prepared);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:137` — `public void transferDeckCardsAtomically(UUID playerId, java.util.List<UUID> ids) {`
- `Server/src/main/java/com/visitor/game/parts/Game.java:144` — `transferDrawChildrenAtomically(children);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:148` — `public void transferDrawChildrenAtomically(java.util.List<DrawChild> orderedChildren) {`
- `Server/src/main/java/com/visitor/game/parts/Game.java:540` — `public com.visitor.game.events.PendingOptionalReplacement beginRegisteredDamageParent(`
- `Server/src/main/java/com/visitor/game/parts/Game.java:746` — `public com.visitor.game.events.PendingOptionalReplacement beginRegisteredZoneParent(`
- `Server/src/main/java/com/visitor/game/parts/Game.java:843` — `transferInactiveCardsAtomically(pendingZonePlayer,cards,pendingZoneFrom,pendingZoneTo);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:963` — `public com.visitor.game.events.PendingOptionalReplacement beginRegisteredDrawOperation(`
- `Server/src/main/java/com/visitor/game/parts/Game.java:1203` — `if(!ids.isEmpty())transferDeckCardsAtomically(root.playerId(),ids);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:1328` — `public void registerTypedEventTrigger(com.visitor.game.events.EventAbilities.Trigger<?> ability,`
- `Server/src/main/java/com/visitor/game/parts/Game.java:1511` — `transferDeckCardsAtomically(playerId,ids);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:1560` — `transferDeckCardsAtomically(playerId,ids);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:1669` — `if(!committed.isEmpty())transferInactiveCardsAtomically(playerId,committed,from,to);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:1799` — `public void publishSimultaneousDeathObservations(java.util.List<PreparedDeath> prepared) {`
- `Server/src/main/java/com/visitor/game/parts/Game.java:1863` — `public void publishDeathObservation(PreparedDeath prepared) {`
- `Server/src/main/java/com/visitor/game/parts/Game.java:1938` — `public void transferInactiveCardsAtomically(UUID playerId, java.util.List<UUID> ids,`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2078` — `transferInactiveCardsAtomically(playerId,ids,from,to);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2125` — `transferInactiveCardsAtomically(playerId,ids,from,to);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2500` — `public void transferInactiveCardsAcrossPlayersAtomically(`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2601` — `transferInactiveCardsAtomically(batch.getKey(),batch.getValue(),from,to);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2675` — `transferInactiveCardsAcrossPlayersAtomically(orderedBatches,from,to);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2868` — `transferDrawChildrenAtomically(ordered);`
- `Server/src/main/java/com/visitor/game/parts/Game.java:2914` — `transferDeckCardsAtomically(playerId,openingDrawIds(player,handBefore.size()-1));`
