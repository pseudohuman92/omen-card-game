package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.helpers.Arraylist;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static com.visitor.protocol.Types.Phase.REDRAW;


/**
 * Concrete match assembled from the rule layers in game.parts. The inheritance
 * chain adds zone access, legality checks, messaging, events, combat, turn flow,
 * and validated client actions to the shared state in Base. Endpoints use Game
 * as the single entry point for a running match.
 */
public class Game extends ClientActions {
    private static final Logger LOG = Logger.getLogger(Game.class.getName());

    private volatile boolean clocksDisabled;

    /** Create a deterministic match whose RNG and entity UUIDs derive from {@code seed}. */
    public Game(long seed) {
        this();
        reseed(seed);
    }

    /** Create a match reusing a stable match UUID (used for in-place tutorial chapter resets). */
    public Game(UUID fixedId) {
        this();
        if (fixedId != null) {
            this.id = fixedId;
        }
    }

    public void disableClocks() {
        this.clocksDisabled = true;
        if (players != null) {
            players.values().forEach(player -> {
                if (player != null && player.clock != null) {
                    player.clock.pause();
                }
            });
        }
    }

    public boolean areClocksDisabled() {
        return clocksDisabled;
    }

    public boolean awaitExecutorTermination(long timeout, TimeUnit unit) throws InterruptedException {
        return eventStagingExecutor().awaitTermination(timeout, unit);
    }

    private java.util.function.BiFunction<Card, String, com.visitor.game.TransformFormDefinition> transformCopyFactory;
    // Match-owned replay identity gate for isolated typed card batches.

    public static final class DrawChild {
        public final UUID playerId;
        public final UUID cardId;
        public DrawChild(UUID playerId, UUID cardId) {
            this.playerId = java.util.Objects.requireNonNull(playerId, "playerId");
            this.cardId = java.util.Objects.requireNonNull(cardId, "cardId");
        }
    }

    /** Prepared pre-exit death observation; no authoritative mutation occurs here. */
    public static final class PreparedDeath {
        final com.visitor.game.events.TypedFacts.CardDied fact;
        final com.visitor.game.events.EventCoordinator.ActionFrame frame;
        final java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> captures;
        PreparedDeath(com.visitor.game.events.TypedFacts.CardDied fact,
                com.visitor.game.events.EventCoordinator.ActionFrame frame,
                java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> captures) {
            this.fact = fact;
            this.frame = frame;
            this.captures = captures;
        }
    }

    public static final class OrderedInactiveZoneBatch {
        public final UUID playerId;
        public final java.util.List<UUID> cardIds;
        public OrderedInactiveZoneBatch(UUID playerId, java.util.List<UUID> cardIds) {
            this.playerId = java.util.Objects.requireNonNull(playerId, "playerId");
            this.cardIds = java.util.Collections.unmodifiableList(new java.util.ArrayList<>(
                    java.util.Objects.requireNonNull(cardIds, "cardIds")));
        }
    }

    private final EventStagingEngine eventStaging = new EventStagingEngine(this);

    java.util.concurrent.CompletableFuture<Void> executeActionSuper(Runnable action) {
        return super.executeAction(action);
    }

    boolean typedStackStateRequiresOwnerSuper() {
        return super.typedStackStateRequiresOwner();
    }

    void dealDamageSuper(UUID sourceId, UUID targetId, com.visitor.card.containers.Damage damage) {
        super.dealDamage(sourceId, targetId, damage);
    }

    @Override
    protected boolean hasSuspendedParentOperation() {
        return eventStaging.hasSuspendedParentOperation();
    }

    @Override
    protected void afterStackItemResolved() {
        eventStaging.afterStackItemResolved();
    }

    @Override
    protected boolean typedStackStateRequiresOwner() {
        return eventStaging.typedStackStateRequiresOwner();
    }

    private void requireNoSuspendedParentMutation() {
        eventStaging.requireNoSuspendedParentMutation();
    }

    public boolean hasActiveLiveReplacements() {
        return eventStaging.hasActiveLiveReplacements();
    }

    public com.visitor.game.events.EventAbilities.RulesView liveRulesView() {
        return eventStaging.liveRulesView();
    }

    public void registerLiveMandatoryReplacement(Card source, com.visitor.game.events.EventAbilities.Replacement<?> replacement) {
        eventStaging.registerLiveMandatoryReplacement(source, replacement);
    }

    public void registerLiveOptionalReplacement(Card source, com.visitor.game.events.EventAbilities.Replacement<?> replacement, String approvedText) {
        eventStaging.registerLiveOptionalReplacement(source, replacement, approvedText);
    }

    public void setLiveOptionalPreference(UUID actor, UUID abilityId, com.visitor.game.events.OptionalReplacementPreferences.Choice choice) {
        eventStaging.setLiveOptionalPreference(actor, abilityId, choice);
    }

    public int unregisterLiveReplacementsForSource(UUID cardId, long battlefieldGeneration) {
        return eventStaging.unregisterLiveReplacementsForSource(cardId, battlefieldGeneration);
    }

    public int rebindLiveReplacementController(UUID cardId, long battlefieldGeneration, UUID newControllerId) {
        return eventStaging.rebindLiveReplacementController(cardId, battlefieldGeneration, newControllerId);
    }

    public int resetLiveReplacementPreferences(UUID cardId) {
        return eventStaging.resetLiveReplacementPreferences(cardId);
    }

    public com.visitor.game.events.StagedGamePlan beginStagedGamePlan() {
        return eventStaging.beginStagedGamePlan();
    }

    public void commitStagedGamePlan(com.visitor.game.events.StagedGamePlan.CommitLog log) {
        eventStaging.commitStagedGamePlan(log);
    }

    public Arraylist<UUID> executeLiveDrawThroughCoordinator(UUID playerId, int count) {
        return eventStaging.executeLiveDrawThroughCoordinator(playerId, count);
    }

    public void executeLiveDamageThroughCoordinator(UUID sourceId, UUID targetId, com.visitor.card.containers.Damage damage) {
        eventStaging.executeLiveDamageThroughCoordinator(sourceId, targetId, damage);
    }

    public boolean executeLiveDestroyThroughCoordinator(Card card, UUID combatKillerId, boolean sacrifice) {
        return eventStaging.executeLiveDestroyThroughCoordinator(card, combatKillerId, sacrifice);
    }

    public com.visitor.game.events.StagedMatchTransaction beginEventStaging() {
        return eventStaging.beginEventStaging();
    }

    public com.visitor.game.events.StagedMatchTransaction.Snapshot publishEventStaging( com.visitor.game.events.StagedMatchTransaction transaction, com.visitor.game.events.StagedMatchTransaction.Validator validator) {
        return eventStaging.publishEventStaging(transaction, validator);
    }

    public com.visitor.game.events.StagedMatchTransaction.Snapshot eventStagingSnapshot() {
        return eventStaging.eventStagingSnapshot();
    }

    public java.util.concurrent.CompletableFuture<Void> executeStagedEvent( java.util.function.Consumer<com.visitor.game.events.StagedMatchTransaction> stage, com.visitor.game.events.StagedMatchTransaction.Validator validator) {
        return eventStaging.executeStagedEvent(stage, validator);
    }

    public com.visitor.game.events.StagedCardState.Snapshot snapshotLiveCardPreState() {
        return eventStaging.snapshotLiveCardPreState();
    }

    public void reorderDeckCardAtomically(UUID playerId,UUID cardId,boolean top) {
        eventStaging.reorderDeckCardAtomically(playerId, cardId, top);
    }

    public void createCardInHandAtomically(UUID playerId,Card card) {
        eventStaging.createCardInHandAtomically(playerId, card);
    }

    public void transferDeckCardsAtomically(UUID playerId, java.util.List<UUID> ids) {
        eventStaging.transferDeckCardsAtomically(playerId, ids);
    }

    public void transferDrawChildrenAtomically(java.util.List<DrawChild> orderedChildren) {
        eventStaging.transferDrawChildrenAtomically(orderedChildren);
    }

    public java.util.List<com.visitor.game.events.EventCoordinator.ActionFrame> committedDrawFrames() {
        return eventStaging.committedDrawFrames();
    }

    public java.util.List<com.visitor.game.events.EventFact> committedDrawFacts() {
        return eventStaging.committedDrawFacts();
    }

    public void executeExpandedDrawAtomically( com.visitor.game.events.TypedAttempts.DrawOne root, com.visitor.game.events.ReplacementChildContinuation.Evaluator evaluator) {
        eventStaging.executeExpandedDrawAtomically(root, evaluator);
    }

    public void executeExpandedDrawWithBufferedEffects( com.visitor.game.events.TypedAttempts.DrawOne root, com.visitor.game.events.ReplacementChildContinuation.Evaluator evaluator, java.util.List<com.visitor.game.events.EventFact> events, java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messages) {
        eventStaging.executeExpandedDrawWithBufferedEffects(root, evaluator, events, messages);
    }

    public void executeRegisteredDrawAtomically( com.visitor.game.events.TypedAttempts.DrawOne root, com.visitor.game.events.EventFoundation.Registry registry, java.util.List<com.visitor.game.events.MixedReplacementResolver.Binding> bindings, com.visitor.game.events.OptionalReplacementPreferences preferences, com.visitor.game.events.EventAbilities.RulesView view) {
        eventStaging.executeRegisteredDrawAtomically(root, registry, bindings, preferences, view);
    }

    public void setLiveOptionalReplacementPreference(UUID actor, UUID abilityId, com.visitor.game.events.OptionalReplacementPreferences.Choice choice, com.visitor.game.events.OptionalReplacementPreferences preferences) {
        eventStaging.setLiveOptionalReplacementPreference(actor, abilityId, choice, preferences);
    }

    public java.util.concurrent.CompletableFuture<Void> executeAction(Runnable action) {
        return eventStaging.executeAction(action);
    }

    public void placeCompletedTriggersAtCheckpoint() {
        eventStaging.placeCompletedTriggersAtCheckpoint();
    }

    public boolean hasEnclosingActionInProgress() {
        return eventStaging.hasEnclosingActionInProgress();
    }

    public com.visitor.game.events.PendingOptionalReplacement beginRegisteredDamageParent( UUID sourceId,java.util.List<UUID> targetIds,int amount, com.visitor.game.events.EventFoundation.Registry registry, java.util.List<com.visitor.game.events.MixedReplacementResolver.Binding> bindings, com.visitor.game.events.OptionalReplacementPreferences preferences, com.visitor.game.events.EventAbilities.RulesView view) {
        return eventStaging.beginRegisteredDamageParent(sourceId, targetIds, amount, registry, bindings, preferences, view);
    }

    public com.visitor.game.events.PendingOptionalReplacement answerRegisteredDamageParent( UUID actor,UUID decisionId,com.visitor.game.events.PendingOptionalReplacement.Answer answer) {
        return eventStaging.answerRegisteredDamageParent(actor, decisionId, answer);
    }

    public com.visitor.game.events.PendingOptionalReplacement pendingRegisteredDamageDecision() {
        return eventStaging.pendingRegisteredDamageDecision();
    }

    public java.util.concurrent.CompletableFuture< com.visitor.game.events.PendingOptionalReplacement> submitRegisteredDamageDecision( UUID actor,UUID decisionId,com.visitor.game.events.PendingOptionalReplacement.Answer answer) {
        return eventStaging.submitRegisteredDamageDecision(actor, decisionId, answer);
    }

    public java.util.concurrent.CompletableFuture<Boolean> cancelRegisteredDamageDecision( UUID controller,UUID decisionId) {
        return eventStaging.cancelRegisteredDamageDecision(controller, decisionId);
    }

    public void cancelRegisteredDamageParent() {
        eventStaging.cancelRegisteredDamageParent();
    }

    public com.visitor.game.events.PendingOptionalReplacement beginRegisteredZoneParent( UUID playerId,java.util.List<UUID> ids,Base.Zone from,Base.Zone to, com.visitor.game.events.EventFoundation.Registry registry, java.util.List<com.visitor.game.events.MixedReplacementResolver.Binding> bindings, com.visitor.game.events.OptionalReplacementPreferences preferences, com.visitor.game.events.EventAbilities.RulesView view) {
        return eventStaging.beginRegisteredZoneParent(playerId, ids, from, to, registry, bindings, preferences, view);
    }

    public com.visitor.game.events.PendingOptionalReplacement answerRegisteredZoneParent( UUID actor,UUID decisionId,com.visitor.game.events.PendingOptionalReplacement.Answer answer) {
        return eventStaging.answerRegisteredZoneParent(actor, decisionId, answer);
    }

    public java.util.concurrent.CompletableFuture< com.visitor.game.events.PendingOptionalReplacement> submitRegisteredZoneDecision(UUID actor,UUID decisionId, com.visitor.game.events.PendingOptionalReplacement.Answer answer) {
        return eventStaging.submitRegisteredZoneDecision(actor, decisionId, answer);
    }

    public com.visitor.game.events.PendingOptionalReplacement pendingRegisteredZoneDecision() {
        return eventStaging.pendingRegisteredZoneDecision();
    }

    public java.util.concurrent.CompletableFuture<Boolean> cancelRegisteredZoneDecision( UUID controller,UUID decisionId) {
        return eventStaging.cancelRegisteredZoneDecision(controller, decisionId);
    }

    public void cancelRegisteredZoneParent() {
        eventStaging.cancelRegisteredZoneParent();
    }

    public com.visitor.game.events.PendingOptionalReplacement beginRegisteredDrawOperation( com.visitor.game.events.TypedAttempts.DrawOne root, com.visitor.game.events.EventFoundation.Registry registry, java.util.List<com.visitor.game.events.MixedReplacementResolver.Binding> bindings, com.visitor.game.events.OptionalReplacementPreferences preferences, com.visitor.game.events.EventAbilities.RulesView view) {
        return eventStaging.beginRegisteredDrawOperation(root, registry, bindings, preferences, view);
    }

    public com.visitor.game.events.PendingOptionalReplacement answerRegisteredDrawOperation( UUID actor,UUID decisionId, com.visitor.game.events.PendingOptionalReplacement.Answer answer) {
        return eventStaging.answerRegisteredDrawOperation(actor, decisionId, answer);
    }

    public java.util.concurrent.CompletableFuture< com.visitor.game.events.PendingOptionalReplacement> submitRegisteredDrawDecision(UUID actor,UUID decisionId, com.visitor.game.events.PendingOptionalReplacement.Answer answer) {
        return eventStaging.submitRegisteredDrawDecision(actor, decisionId, answer);
    }

    public java.util.concurrent.CompletableFuture<Boolean> cancelRegisteredDrawDecision(UUID controller,UUID decisionId) {
        return eventStaging.cancelRegisteredDrawDecision(controller, decisionId);
    }

    public com.visitor.game.events.PendingOptionalReplacement pendingRegisteredDrawDecision() {
        return eventStaging.pendingRegisteredDrawDecision();
    }

    public com.visitor.game.events.PendingOptionalReplacement pendingRegisteredOptionalDecision() {
        return eventStaging.pendingRegisteredOptionalDecision();
    }

    public com.visitor.game.events.PendingOptionalReplacement answerRegisteredOptionalReplacement( UUID actor,UUID decisionId,UUID abilityId, com.visitor.game.events.PendingOptionalReplacement.Answer answer) {
        return eventStaging.answerRegisteredOptionalReplacement(actor, decisionId, abilityId, answer);
    }

    public void publishOptionalReplacementChoice( com.visitor.game.events.PendingOptionalReplacement pending) {
        eventStaging.publishOptionalReplacementChoice(pending);
    }

    public void cancelRegisteredDrawOperation() {
        eventStaging.cancelRegisteredDrawOperation();
    }

    public com.visitor.game.events.PendingOptionalReplacement suspendOptionalReplacement( com.visitor.game.events.MixedReplacementResolver resolver, com.visitor.game.events.MixedReplacementResolver.Step step, com.visitor.game.events.EventFoundation.Registry registry, java.util.List<com.visitor.game.events.MixedReplacementResolver.Binding> bindings, com.visitor.game.events.EventAbilities.RulesView view) {
        return eventStaging.suspendOptionalReplacement(resolver, step, registry, bindings, view);
    }

    public int cancelPendingOptionalReplacements() {
        return eventStaging.cancelPendingOptionalReplacements();
    }

    public java.util.List<com.visitor.game.events.PendingOptionalReplacement> pendingOptionalReplacementDecisions() {
        return eventStaging.pendingOptionalReplacementDecisions();
    }

    public com.visitor.game.events.MixedReplacementResolver.Step answerOptionalReplacement( UUID actor,UUID decisionId, com.visitor.game.events.PendingOptionalReplacement.Answer answer) {
        return eventStaging.answerOptionalReplacement(actor, decisionId, answer);
    }

    public void requireOwnerForTypedMutation() {
        eventStaging.requireOwnerForTypedMutation();
    }

    public void registerTypedDrawTriggerResolver(UUID abilityId, java.util.function.Consumer<com.visitor.game.events.EventAbilities.CapturedTrigger> resolver) {
        eventStaging.registerTypedDrawTriggerResolver(abilityId, resolver);
    }

    public void registerTypedEventTrigger(com.visitor.game.events.EventAbilities.Trigger<?> ability, com.visitor.game.events.SourceSnapshot source, java.util.function.Consumer<com.visitor.game.events.EventAbilities.CapturedTrigger> effect) {
        eventStaging.registerTypedEventTrigger(ability, source, effect);
    }

    public void registerTypedDrawTrigger(com.visitor.game.events.EventAbilities.Trigger<?> ability, com.visitor.game.events.SourceSnapshot source) {
        eventStaging.registerTypedDrawTrigger(ability, source);
    }

    public void registerLiveTypedDrawTrigger(com.visitor.game.events.EventAbilities.Trigger<?> ability, com.visitor.game.events.SourceSnapshot source) {
        eventStaging.registerLiveTypedDrawTrigger(ability, source);
    }

    public java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> placePendingTypedDrawTriggersAtCheckpoint() {
        return eventStaging.placePendingTypedDrawTriggersAtCheckpoint();
    }

    public java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> pendingTypedDrawTriggersSnapshot() {
        return eventStaging.pendingTypedDrawTriggersSnapshot();
    }

    public java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> placedTypedDrawTriggers() {
        return eventStaging.placedTypedDrawTriggers();
    }

    public void retireTypedDrawTriggersOnCardExit(UUID cardId,long battlefieldGeneration) {
        eventStaging.retireTypedDrawTriggersOnCardExit(cardId, battlefieldGeneration);
    }

    public int unregisterTypedDrawTriggersForSource(UUID cardId,long battlefieldGeneration) {
        return eventStaging.unregisterTypedDrawTriggersForSource(cardId, battlefieldGeneration);
    }

    public int rebindTypedDrawTriggerController(UUID cardId,long battlefieldGeneration,UUID controllerId) {
        return eventStaging.rebindTypedDrawTriggerController(cardId, battlefieldGeneration, controllerId);
    }

    public java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> committedDrawTriggerCaptures() {
        return eventStaging.committedDrawTriggerCaptures();
    }

    public void transferDeckCardsWithBufferedFacts(UUID playerId, java.util.List<UUID> ids, java.util.List<com.visitor.game.events.EventFact> events, boolean processAtCommit) {
        eventStaging.transferDeckCardsWithBufferedFacts(playerId, ids, events, processAtCommit);
    }

    public void transferDeckCardsWithBufferedEffects(UUID playerId, java.util.List<UUID> ids, java.util.List<com.visitor.game.events.EventFact> events, java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messages) {
        eventStaging.transferDeckCardsWithBufferedEffects(playerId, ids, events, messages);
    }

    public java.util.List<com.visitor.game.events.EventCoordinator.ActionFrame> committedInactiveMoveFrames() {
        return eventStaging.committedInactiveMoveFrames();
    }

    public java.util.List<com.visitor.game.events.TypedFacts.CardMoved> committedInactiveMoveFacts() {
        return eventStaging.committedInactiveMoveFacts();
    }

    public void transferRegisteredInactiveCardsAtomically( UUID playerId,java.util.List<UUID> ids,Base.Zone from,Base.Zone to, com.visitor.game.events.EventFoundation.Registry registry, java.util.List<com.visitor.game.events.MixedReplacementResolver.Binding> bindings, com.visitor.game.events.OptionalReplacementPreferences preferences, com.visitor.game.events.EventAbilities.RulesView view) {
        eventStaging.transferRegisteredInactiveCardsAtomically(playerId, ids, from, to, registry, bindings, preferences, view);
    }

    public java.util.List<com.visitor.game.events.TypedFacts.CardDied> committedDeathFacts() {
        return eventStaging.committedDeathFacts();
    }

    public PreparedDeath prepareDeathObservation(UUID cardId,UUID combatKillerId) {
        return eventStaging.prepareDeathObservation(cardId, combatKillerId);
    }

    public java.util.List<PreparedDeath> prepareSimultaneousDeathObservations( java.util.List<UUID> victims) {
        return eventStaging.prepareSimultaneousDeathObservations(victims);
    }

    public void publishSimultaneousDeathObservations(java.util.List<PreparedDeath> prepared) {
        eventStaging.publishSimultaneousDeathObservations(prepared);
    }

    public void publishDeathObservation(PreparedDeath prepared) {
        eventStaging.publishDeathObservation(prepared);
    }

    public void transferInactiveCardsAtomically(UUID playerId, java.util.List<UUID> ids, Base.Zone sourceZone, Base.Zone destinationZone) {
        eventStaging.transferInactiveCardsAtomically(playerId, ids, sourceZone, destinationZone);
    }

    public void transferInactiveCardToDeckAtomically(UUID playerId,UUID cardId, Base.Zone sourceZone,boolean top) {
        eventStaging.transferInactiveCardToDeckAtomically(playerId, cardId, sourceZone, top);
    }

    public void transferInactiveCardsWithBufferedFacts(UUID playerId,java.util.List<UUID> ids, Base.Zone from,Base.Zone to,java.util.List<com.visitor.game.events.EventFact> events) {
        eventStaging.transferInactiveCardsWithBufferedFacts(playerId, ids, from, to, events);
    }

    public void transferInactiveCardsWithBufferedEffects(UUID playerId,java.util.List<UUID> ids, Base.Zone from,Base.Zone to,java.util.List<com.visitor.game.events.EventFact> events, java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messages) {
        eventStaging.transferInactiveCardsWithBufferedEffects(playerId, ids, from, to, events, messages);
    }

    public java.util.List<com.visitor.game.events.EventCoordinator.ActionFrame> committedNonlethalDamageFrames() {
        return eventStaging.committedNonlethalDamageFrames();
    }

    public java.util.List<com.visitor.game.events.TypedFacts.DamageDealt> committedNonlethalDamageFacts() {
        return eventStaging.committedNonlethalDamageFacts();
    }

    public void dealRegisteredNonlethalCardDamageAtomically( UUID sourceId,java.util.List<UUID> targetIds,int amount, com.visitor.game.events.EventFoundation.Registry registry, java.util.List<com.visitor.game.events.MixedReplacementResolver.Binding> bindings, com.visitor.game.events.OptionalReplacementPreferences preferences, com.visitor.game.events.EventAbilities.RulesView view) {
        eventStaging.dealRegisteredNonlethalCardDamageAtomically(sourceId, targetIds, amount, registry, bindings, preferences, view);
    }

    public void dealNonlethalCardDamageAtomically(UUID sourceId,java.util.List<UUID> targets,int amount) {
        eventStaging.dealNonlethalCardDamageAtomically(sourceId, targets, amount);
    }

    public void dealNonlethalCardDamageWithBufferedEffects(UUID sourceId,java.util.List<UUID> targets, int amount,java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messages) {
        eventStaging.dealNonlethalCardDamageWithBufferedEffects(sourceId, targets, amount, messages);
    }

    public void dealNonlethalDamagePacketsWithBufferedEffects(UUID sourceId,java.util.List<UUID> targets, java.util.List<Integer> amounts, java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messages) {
        eventStaging.dealNonlethalDamagePacketsWithBufferedEffects(sourceId, targets, amounts, messages);
    }

    public void dealNonterminalTrampleAtomically(UUID sourceId,UUID blockerId,int amount) {
        eventStaging.dealNonterminalTrampleAtomically(sourceId, blockerId, amount);
    }

    public void dealNonterminalTrampleWithBufferedEffects(UUID sourceId,UUID blockerId,int amount, java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messages) {
        eventStaging.dealNonterminalTrampleWithBufferedEffects(sourceId, blockerId, amount, messages);
    }

    public void transferInactiveCardsAcrossPlayersAtomically( java.util.List<OrderedInactiveZoneBatch> orderedBatches,Base.Zone from,Base.Zone to) {
        eventStaging.transferInactiveCardsAcrossPlayersAtomically(orderedBatches, from, to);
    }

    public void transferInactiveCardsAcrossPlayersWithBufferedEffects( java.util.List<OrderedInactiveZoneBatch> orderedBatches,Base.Zone from,Base.Zone to, java.util.List<com.visitor.game.events.EventFact> events, java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messages) {
        eventStaging.transferInactiveCardsAcrossPlayersWithBufferedEffects(orderedBatches, from, to, events, messages);
    }

    public com.visitor.game.events.StagedCardState beginCardStaging() {
        return eventStaging.beginCardStaging();
    }

    public com.visitor.game.events.StagedCardState.Snapshot cardStagingSnapshot() {
        return eventStaging.cardStagingSnapshot();
    }

    public com.visitor.game.events.StagedCardState.Snapshot publishCardStaging( com.visitor.game.events.StagedCardState staged, java.util.function.Consumer<com.visitor.game.events.StagedCardState.Snapshot> validator) {
        return eventStaging.publishCardStaging(staged, validator);
    }

    public void initializeCardStaging(com.visitor.game.events.StagedCardState.Snapshot initial) {
        eventStaging.initializeCardStaging(initial);
    }

    public java.util.concurrent.CompletableFuture<Void> executeStagedCardAttempts( java.util.List<? extends com.visitor.game.events.EventAttempt> attempts, java.util.function.Consumer<com.visitor.game.events.StagedCardState.Snapshot> validator) {
        return eventStaging.executeStagedCardAttempts(attempts, validator);
    }

    /** Production games use source-owned destination constructors by default. */
    public Game() {
        super();
        installSourceOwnedTransforms();
    }

    /** Rebuild a transformed form on a fresh identity; ordinary copy rules do not copy modifiers. */
    public Card copyTransformedCard(Card original, Card copy) {
        if (original == null || copy == null || original == copy
                || original.gameForTransform() != this || copy.gameForTransform() != this)
            throw new IllegalArgumentException("Invalid transformed-card copy");
        if (transformCopyFactory == null)
            throw new IllegalStateException("Transform executor is not installed");
        com.visitor.game.Transforming originalState = original.getTransforming();
        if (originalState == null || !original.getTransformProgress().isTransformed()
                || originalState.activeForm() != original)
            throw new IllegalArgumentException("Only an active transformed card can be copied");
        String sourceId = originalState.sourceFormId();
        String destinationId = originalState.destinationFormId();
        if (sourceId == null || sourceId.isEmpty() || destinationId == null
                || !destinationId.equals(com.visitor.game.TransformCatalog.destinationFor(sourceId)))
            throw new IllegalStateException("Transformed card has incomplete form history");

        // Build and validate the destination before mutating the copy's Transform history.
        // The destination is source-owned: rebuild its prototype from the approved
        // source class, not from the already transformed destination class.
        Card sourcePrototype = com.visitor.helpers.HelperFunctions.createCard(
                this, copy.controller, sourceId);
        if (sourcePrototype == null)
            throw new IllegalStateException("Cannot reconstruct Transform source " + sourceId);
        com.visitor.game.TransformFormDefinition definition =
                transformCopyFactory.apply(sourcePrototype, destinationId);
        if (!destinationId.equals(definition.destinationId()))
            throw new IllegalStateException("Transform copy destination mismatch");
        Card replacement = definition.applyTo(copy);
        replacement.getTransforming().bindSourceFormId(sourceId);
        replacement.getTransformProgress().markTransformedFrom(sourceId);
        replacement.getTransforming().setDestinationForm(replacement, destinationId);
        return replacement;
    }

    /** Atomically substitute the active form object in every match-owned card reference. */
    public void replaceCardObject(Card oldCard, Card newCard) {
        if (oldCard == null || newCard == null || oldCard == newCard
                || !oldCard.getId().equals(newCard.getId())
                || oldCard.gameForTransform() != newCard.gameForTransform())
            throw new IllegalArgumentException("Invalid same-identity card replacement");
        players.values().forEach(player -> player.replaceCardWith(oldCard, newCard));
        for (int i = 0; i < stack.size(); i++) {
            if (stack.get(i) == oldCard) stack.set(i, newCard);
        }
        if (currentlyResolving == oldCard) currentlyResolving = newCard;
        replaceActiveObserverCard(oldCard, newCard);
        resetLiveReplacementPreferences(oldCard.getId());
    }

    /** Explicit factory injection for isolated tests; production remains source-owned. */
    public void installTransformFactories(
            java.util.function.Function<com.visitor.game.PendingTransform, com.visitor.game.TransformFormDefinition> checkpointFactory,
            java.util.function.BiFunction<Card, String, com.visitor.game.TransformFormDefinition> copyFactory) {
        if (checkpointFactory == null || copyFactory == null)
            throw new IllegalArgumentException("Missing Transform factory dependency");
        com.visitor.game.TransformCheckpointTransaction transaction =
                new com.visitor.game.TransformCheckpointTransaction(this, checkpointFactory);
        transformCopyFactory = copyFactory;
        setTransformCheckpointExecutor(transaction::execute);
    }

    /** Install the approved source-owned Transform executor without a factory registry. */
    public void installSourceOwnedTransforms() {
        com.visitor.game.TransformCheckpointTransaction transaction =
                new com.visitor.game.TransformCheckpointTransaction(this,
                        request -> com.visitor.game.TransformCheckpointTransaction.sourceOwnedDefinition(
                                request.card(), request.destinationId()));
        transformCopyFactory = com.visitor.game.TransformCheckpointTransaction::sourceOwnedDefinition;
        setTransformCheckpointExecutor(transaction::execute);
    }

    /** Shuffle before recording the ordered starting decks, then deal opening hands and publish state. */
    public void addPlayers(com.visitor.game.Player p1, com.visitor.game.Player p2) {
        addPlayers(p1, p2, null);
    }

    /**
     * Shuffle and initialize both players, optionally forcing a deterministic starting turn player
     * (used by {@code BO3-2} so the loser of the previous game automatically plays first).
     */
    public void addPlayers(com.visitor.game.Player p1, com.visitor.game.Player p2, UUID forcedStartingPlayerId) {
        Runnable setup=() -> initializePlayers(p1,p2,forcedStartingPlayerId);
        if(isMatchThread())setup.run();
        else executeControl(setup).join();
    }

    private void initializePlayers(com.visitor.game.Player p1,com.visitor.game.Player p2,UUID forcedStartingPlayerId) {
        if(!isMatchThread() || isEnded())
            throw new IllegalStateException("Active match owner required for setup");
        liveEventCoordinator.initializePlayerBucket(p1.getId());
        liveEventCoordinator.initializePlayerBucket(p2.getId());

        players.put(p1.getId(), p1);
        players.put(p2.getId(), p2);
        primarySeatId = p1.getId();
        secondarySeatId = p2.getId();

        p1.deck.shuffle();
        p2.deck.shuffle();

        phase = REDRAW;
        if (forcedStartingPlayerId != null) {
            if (!forcedStartingPlayerId.equals(p1.getId()) && !forcedStartingPlayerId.equals(p2.getId())) {
                throw new IllegalArgumentException("Forced starting player is not in match: " + forcedStartingPlayerId);
            }
            turnPlayer = forcedStartingPlayerId;
        } else {
            turnPlayer = nextBoolean() ? p1.getId() : p2.getId();
        }
        activePlayer = turnPlayer;
        turnCount = 0;
        passCount = 0;
        if (matchRecorder != null) matchRecorder.start(this, p1, p2);
        java.util.List<UUID> first=openingDrawIds(p1,5);
        java.util.List<UUID> second=openingDrawIds(p2,5);
        // Both decks validate before either side is moved. Opening hands
        // are one ordered group with one committed frame and rollback.
        java.util.List<DrawChild> ordered=new java.util.ArrayList<>();
        for(UUID cardId:first)ordered.add(new DrawChild(p1.getId(),cardId));
        for(UUID cardId:second)ordered.add(new DrawChild(p2.getId(),cardId));
        transferDrawChildrenAtomically(ordered);
        LOG.fine(() -> "Updating players from Game addPlayers matchId=" + id + " activePlayer=" + activePlayer);
        updatePlayers();
        startActiveClock();
    }

    private java.util.List<UUID> openingDrawIds(com.visitor.game.Player player,int count) {
        java.util.List<UUID> ids=new java.util.ArrayList<>();
        for(Card card:player.deck.getFromTop(count)) {
            if(card==null || card.zone!=Zone.Deck || !player.getId().equals(card.controller)
                    || java.util.Collections.frequency(player.deck,card)!=1
                    || player.hand.contains(card) || player.playArea.contains(card)
                    || player.discardPile.contains(card) || stack.contains(card))
                throw new IllegalStateException("Invalid opening draw card");
            ids.add(card.getId());
        }
        if(new java.util.HashSet<>(ids).size()!=ids.size())
            throw new IllegalStateException("Duplicate opening draw card");
        return ids;
    }

    /** Keep the opening redraw's return, shuffle, and new draw in one owner action. */
    public void redrawOpeningHand(UUID playerId) {
        if(!isMatchThread() || isEnded())
            throw new IllegalStateException("Active match owner required");
        requireNoSuspendedParentMutation();
        com.visitor.game.Player player=players.get(playerId);
        if(player==null)throw new IllegalArgumentException("Unknown player");
        java.util.List<Card> deckBefore=new java.util.ArrayList<>(player.deck);
        java.util.List<Card> handBefore=new java.util.ArrayList<>(player.hand);
        java.util.Set<UUID> seen=new java.util.HashSet<>();
        for(Card card:deckBefore) {
            if(card==null || card.getId()==null || !seen.add(card.getId())
                    || card.zone!=Zone.Deck || !playerId.equals(card.controller))
                throw new IllegalStateException("Invalid opening deck");
        }
        for(Card card:handBefore) {
            if(card==null || card.getId()==null || !seen.add(card.getId())
                    || card.zone!=Zone.Hand || !playerId.equals(card.controller))
                throw new IllegalStateException("Invalid opening hand");
        }
        if(handBefore.isEmpty())return;
        java.util.Map<UUID, java.util.Set<UUID>> visibilityBefore = snapshotCardVisibility();
        try {
            player.deck.putToBottom(handBefore.toArray(new Card[0]));
            player.hand.clear();
            player.deck.shuffle();
            transferDeckCardsAtomically(playerId,openingDrawIds(player,handBefore.size()-1));
        } catch(RuntimeException | Error failure) {
            restoreCardVisibility(visibilityBefore);
            player.deck.clear();
            player.deck.addAll(deckBefore);
            player.hand.clear();
            player.hand.addAll(handBefore);
            for(Card card:deckBefore)card.zone=Zone.Deck;
            for(Card card:handBefore)card.zone=Zone.Hand;
            throw failure;
        }
    }

    public void stopActiveClock() {
        if (activePlayer != null) {
            getPlayer(activePlayer).clock.pause();
        }
        if(isMatchThread()) {
            com.visitor.game.events.PendingOptionalReplacement pending=pendingRegisteredOptionalDecision();
            if(pending!=null && !pending.controllerId().equals(activePlayer))
                getPlayer(pending.controllerId()).clock.pause();
        }
    }

    public void startActiveClock() {
        if (clocksDisabled) {
            stopActiveClock();
            return;
        }
        com.visitor.game.events.PendingOptionalReplacement pending=
                isMatchThread()?pendingRegisteredOptionalDecision():null;
        UUID clockOwner=pending==null?activePlayer:pending.controllerId();
        if(activePlayer!=null && !activePlayer.equals(clockOwner))
            getPlayer(activePlayer).clock.pause();
        if(clockOwner!=null)getPlayer(clockOwner).clock.activate();
    }

    /**
     * Initialize a deterministic tutorial match without shuffling decks or starting clocks.
     * Runs atomically on the match thread and invokes {@code checkpointSetup} before publishing state.
     */
    public void setupTutorialMatch(com.visitor.game.Player p1, com.visitor.game.Player p2,
                                   UUID startingTurnPlayer, int p1OpeningDraw, int p2OpeningDraw,
                                   java.util.function.Consumer<Game> checkpointSetup) {
        Runnable setup = () -> {
            if (!isMatchThread() || isEnded()) {
                throw new IllegalStateException("Active match owner required for tutorial setup");
            }
            disableClocks();
            liveEventCoordinator.initializePlayerBucket(p1.getId());
            liveEventCoordinator.initializePlayerBucket(p2.getId());
            players.put(p1.getId(), p1);
            players.put(p2.getId(), p2);
            primarySeatId = p1.getId();
            secondarySeatId = p2.getId();
            setFullSnapshotOnlyPlayer(p2.getId());
            p1.clock.pause();
            p2.clock.pause();

            phase = REDRAW;
            turnPlayer = startingTurnPlayer != null ? startingTurnPlayer : p1.getId();
            activePlayer = turnPlayer;
            turnCount = 0;
            passCount = 0;
            if (matchRecorder != null) matchRecorder.start(this, p1, p2);

            java.util.List<DrawChild> ordered = new java.util.ArrayList<>();
            if (p1OpeningDraw > 0) {
                for (UUID cardId : openingDrawIds(p1, p1OpeningDraw)) {
                    ordered.add(new DrawChild(p1.getId(), cardId));
                }
            }
            if (p2OpeningDraw > 0) {
                for (UUID cardId : openingDrawIds(p2, p2OpeningDraw)) {
                    ordered.add(new DrawChild(p2.getId(), cardId));
                }
            }
            if (!ordered.isEmpty()) {
                transferDrawChildrenAtomically(ordered);
            }
            if (checkpointSetup != null) {
                checkpointSetup.accept(this);
            }
            updatePlayers();
        };
        if (isMatchThread()) setup.run();
        else executeControl(setup).join();
    }

    /** Set phase, turn owner, active player, and turn count during tutorial checkpoint setup. */
    public void setTutorialPhase(com.visitor.protocol.Types.Phase nextPhase,
                                 UUID nextTurnPlayer, UUID nextActivePlayer, int nextTurnCount) {
        requireOwnerForTypedMutation();
        this.phase = nextPhase;
        this.turnPlayer = nextTurnPlayer;
        this.activePlayer = nextActivePlayer;
        this.turnCount = nextTurnCount;
        this.passCount = 0;
    }

    /** Configure a player's starting health, essence, persistent knowledge, and studies for a tutorial checkpoint. */
    public void setTutorialPlayerState(UUID playerId, int health, int energy, int maxEnergy,
                                       com.visitor.helpers.CounterMap<com.visitor.protocol.Types.Knowledge> knowledge,
                                       int studiesLeft) {
        requireOwnerForTypedMutation();
        com.visitor.game.Player player = getPlayer(playerId);
        if (player == null) {
            throw new IllegalArgumentException("Unknown tutorial player: " + playerId);
        }
        player.setTutorialState(health, energy, maxEnergy, knowledge, studiesLeft);
    }

    /** Place a card directly onto the battlefield during tutorial checkpoint setup. */
    public Card placeTutorialCardInPlay(UUID playerId, String cardName, boolean depleted, boolean deploying) {
        requireOwnerForTypedMutation();
        com.visitor.game.Player player = getPlayer(playerId);
        if (player == null) {
            throw new IllegalArgumentException("Unknown tutorial player: " + playerId);
        }
        String canonical = com.visitor.helpers.HelperFunctions.resolveCardName(cardName);
        Card card = com.visitor.helpers.HelperFunctions.createCard(this, playerId, canonical);
        if (card == null) {
            throw new IllegalArgumentException("Unknown tutorial card: " + cardName);
        }
        card.zone = Zone.Play;
        player.playArea.add(card);
        card.enterPlay();
        if (!deploying && card.damagable != null) {
            card.damagable.newTurn();
        }
        if (depleted) {
            card.deplete();
        }
        return card;
    }

    /** Place a card directly into a player's hand during tutorial checkpoint setup. */
    public Card placeTutorialCardInHand(UUID playerId, String cardName) {
        requireOwnerForTypedMutation();
        com.visitor.game.Player player = getPlayer(playerId);
        if (player == null) {
            throw new IllegalArgumentException("Unknown tutorial player: " + playerId);
        }
        String canonical = com.visitor.helpers.HelperFunctions.resolveCardName(cardName);
        Card card = com.visitor.helpers.HelperFunctions.createCard(this, playerId, canonical);
        if (card == null) {
            throw new IllegalArgumentException("Unknown tutorial card: " + cardName);
        }
        card.zone = Zone.Hand;
        player.hand.add(card);
        return card;
    }

    public com.visitor.protocol.Types.Phase getPhase() {
        return phase;
    }

    public UUID getActivePlayer() {
        return activePlayer;
    }

    public int getStackSize() {
        return stack == null ? 0 : stack.size();
    }

    public com.visitor.game.Player getPlayerView(UUID playerId) {
        return getPlayer(playerId);
    }

    public int getPlayerHealth(UUID playerId) {
        com.visitor.game.Player player = getPlayer(playerId);
        return player == null || player.damagable == null ? 0 : player.damagable.getHealth();
    }

    public void purge(UUID controller, UUID cardId) {
        if (ended) return;
        Card card = getCard(cardId);
        if (card != null && controller != null && controller.equals(card.controller)) purge(cardId);
    }

    public void purge(UUID targetId) {
        if (ended) return;
        Card c = getCard(targetId);
        if (c == null) return;
        // Leaving play must run cleanup and lethal checks, even though purge has no destination zone.
        boolean leftPlay = c.zone == Zone.Play;
        if (leftPlay) c.leavePlay();
        extractCard(targetId);
        c.zone = Zone.None;
        if (leftPlay) checkLethalUnits();
    }

    /** Validate global structural, identity, zone, resource, initiative, combat and attachment invariants. */
    public void validateMatchStateInvariants() {
        MatchStateInvariants.validate(this);
    }

    /** Validate that player-perspective snapshots redact opponent hand, deck colors, and hidden candidates. */
    public void validatePerspectivePrivacyInvariants() {
        MatchStateInvariants.validatePerspectivePrivacy(this);
    }

    /** Validate that read-only spectator snapshots leak zero hidden information from either seat. */
    public void validateSpectatorPrivacyInvariants() {
        MatchStateInvariants.validateSpectatorPrivacy(this);
    }


}
