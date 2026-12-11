package com.visitor.game.events;

import com.visitor.card.Card;
import com.visitor.game.parts.Base;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Match-owned unified live event, replacement, and observer coordinator.
 * Owns active replacements, lifecycle-scoped optional preferences, active card
 * observer registrations, pending fact queue, buffered fact publication,
 * terminal alternate-victory claim scopes, and match-lifetime committed fact log.
 * Zero static state.
 */
public final class LiveEventCoordinator {

    private final EventFoundation.Registry registry = new EventFoundation.Registry();
    private final OptionalReplacementPreferences preferences = new OptionalReplacementPreferences(registry);
    private final Map<UUID, MixedReplacementResolver.Binding> bindingsByAbility = new LinkedHashMap<>();
    private final List<EventFact> committedFacts = new ArrayList<>();

    // Unified card observer registry & fact dispatch queue
    private final Map<UUID, List<Card>> observerBuckets = new LinkedHashMap<>();
    private final List<Card> pendingDeregister = new ArrayList<>();
    private List<EventFact> pendingFacts = new ArrayList<>();
    private List<EventFact> bufferedFacts;
    private boolean bufferedNeedsFlush;
    private int dispatchDepth;
    private final List<Map<UUID, List<BooleanSupplier>>> terminalClaims = new ArrayList<>();
    private java.util.function.Supplier<UUID> uuidSupplier = UUID::randomUUID;

    public void setUuidSupplier(java.util.function.Supplier<UUID> uuidSupplier) {
        this.uuidSupplier = Objects.requireNonNull(uuidSupplier, "uuidSupplier");
    }

    public EventFoundation.Registry registry() {
        return registry;
    }

    public OptionalReplacementPreferences preferences() {
        return preferences;
    }

    public boolean hasActiveReplacements() {
        return !bindingsByAbility.isEmpty();
    }

    public List<MixedReplacementResolver.Binding> bindingsSnapshot() {
        return Collections.unmodifiableList(new ArrayList<>(bindingsByAbility.values()));
    }

    public void registerMandatoryReplacement(SourceSnapshot source,
            EventAbilities.Replacement<?> replacement) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(replacement, "replacement");
        UUID abilityId = replacement.id();
        registry.register(abilityId, source, true);
        bindingsByAbility.put(abilityId, new MixedReplacementResolver.Binding(replacement, false));
    }

    public void registerOptionalReplacement(SourceSnapshot source,
            EventAbilities.Replacement<?> replacement, String approvedText) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(replacement, "replacement");
        if (approvedText == null || approvedText.trim().isEmpty())
            throw new IllegalArgumentException("Live optional replacement requires approved ability text");
        UUID abilityId = replacement.id();
        registry.register(abilityId, source, true);
        bindingsByAbility.put(abilityId, new MixedReplacementResolver.Binding(replacement, true, approvedText));
    }

    /** Lifecycle-A reset on battlefield departure: unregister abilities and clear preferences. */
    public int unregisterForSource(UUID cardId, long battlefieldGeneration) {
        Objects.requireNonNull(cardId, "cardId");
        List<UUID> removedIds = new ArrayList<>();
        for (EventFoundation.Registration r : registry.snapshotSource(cardId)) {
            if (r.source().battlefieldGeneration() == battlefieldGeneration) {
                removedIds.add(r.abilityId());
            }
        }
        int count = registry.unregisterSource(cardId, battlefieldGeneration);
        for (UUID abilityId : removedIds) {
            bindingsByAbility.remove(abilityId);
            preferences.resetAbility(abilityId);
        }
        preferences.resetSource(cardId);
        return count;
    }

    /** Lifecycle-A reset on controller change: rebind controller and clear preferences. */
    public int rebindController(UUID cardId, long battlefieldGeneration, UUID newControllerId) {
        Objects.requireNonNull(cardId, "cardId");
        Objects.requireNonNull(newControllerId, "newControllerId");
        int count = registry.rebindController(cardId, battlefieldGeneration, newControllerId);
        preferences.resetSource(cardId);
        return count;
    }

    /** Lifecycle-A reset on Transform to new identity or copy. */
    public int resetPreferencesForSource(UUID cardId) {
        Objects.requireNonNull(cardId, "cardId");
        return preferences.resetSource(cardId);
    }

    public void setPreference(UUID actor, UUID abilityId,
            OptionalReplacementPreferences.Choice choice, EventAbilities.RulesView liveView) {
        preferences.setValidated(actor, abilityId, choice, liveView);
    }

    public OptionalReplacementPreferences.Choice getPreference(UUID abilityId) {
        return preferences.get(abilityId);
    }

    /** Evaluate a single attempt through mixed mandatory/optional replacements in depth-first order. */
    public ReplacementChildContinuation.State evaluateSingleAttempt(
            EventAttempt root, EventAbilities.RulesView view) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(view, "view");
        MixedReplacementResolver resolver = new MixedReplacementResolver();
        List<MixedReplacementResolver.Binding> snapshot = bindingsSnapshot();
        return new ReplacementChildContinuation().start(
                root,
                new EventFoundation.Lineage(root.id()),
                (attempt, lineage) -> {
                    MixedReplacementResolver.Step step = resolver.evaluate(
                            attempt, lineage, registry, snapshot, preferences, view);
                    if (step.awaitingChoice()) {
                        return ReplacementChildContinuation.Outcome.pending(
                                step.attempt(), step.lineage(), step.pendingAbility());
                    }
                    if (step.expanded()) {
                        return ReplacementChildContinuation.Outcome.expand(
                                step.children(), step.lineage());
                    }
                    if (step.prevented()) {
                        return ReplacementChildContinuation.Outcome.prevent(step.lineage());
                    }
                    return ReplacementChildContinuation.Outcome.commit(
                            step.attempt(), step.lineage());
                });
    }

    public ReplacementBatchSession createBatchSession(
            List<EventAttempt> roots, EventAbilities.RulesView view) {
        Objects.requireNonNull(roots, "roots");
        Objects.requireNonNull(view, "view");
        return new ReplacementBatchSession(roots, registry, bindingsSnapshot(), preferences, view, uuidSupplier);
    }

    public long nextFactSequence() {
        return committedFacts.size();
    }

    public void recordCommittedFact(EventFact fact) {
        committedFacts.add(Objects.requireNonNull(fact, "fact"));
    }

    public void recordCommittedFacts(List<? extends EventFact> facts) {
        Objects.requireNonNull(facts, "facts");
        committedFacts.addAll(facts);
    }

    public List<EventFact> committedFacts() {
        return Collections.unmodifiableList(new ArrayList<>(committedFacts));
    }

    // --- Unified Card Observer Registry ---

    public void initializePlayerBucket(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        observerBuckets.computeIfAbsent(playerId, ignored -> new ArrayList<>());
    }

    public void registerCard(UUID playerId, Card card) {
        if (card == null || playerId == null) return;
        List<Card> registered = observerBuckets.get(playerId);
        if (registered == null) return;
        if (card.zone == Base.Zone.Play && pendingDeregister.removeIf(c -> c == card)) {
            card.deregister();
        }
        observerBuckets.forEach((id, cards) -> {
            if (!id.equals(playerId)) cards.remove(card);
        });
        if (!registered.contains(card)) registered.add(card);
    }

    public void unregisterCard(Card card) {
        if (card == null) return;
        observerBuckets.values().forEach(list -> list.remove(card));
    }

    public void deferDeregisterCard(Card card) {
        if (card != null && !pendingDeregister.contains(card)) {
            pendingDeregister.add(card);
        }
    }

    /** Replace a card reference without changing its registration position or controller bucket. */
    public void replaceActiveCard(Card oldCard, Card newCard) {
        if (oldCard == null || newCard == null || oldCard == newCard) return;
        observerBuckets.forEach((id, cards) -> {
            for (int i = 0; i < cards.size(); i++) {
                if (cards.get(i) == oldCard) cards.set(i, newCard);
            }
        });
        for (int i = 0; i < pendingDeregister.size(); i++) {
            if (pendingDeregister.get(i) == oldCard) pendingDeregister.set(i, newCard);
        }
    }

    public boolean isCardRegistered(Card card) {
        if (card == null) return false;
        for (List<Card> cards : observerBuckets.values()) {
            if (cards.contains(card)) return true;
        }
        return false;
    }

    public Map<UUID, List<Card>> observerBucketsView() {
        Map<UUID, List<Card>> view = new LinkedHashMap<>();
        observerBuckets.forEach((k, v) -> view.put(k, Collections.unmodifiableList(v)));
        return Collections.unmodifiableMap(view);
    }

    public List<Card> pendingDeregisterView() {
        return Collections.unmodifiableList(pendingDeregister);
    }

    public int pendingFactCount() {
        return pendingFacts.size();
    }

    public List<EventFact> pendingFactsView() {
        return Collections.unmodifiableList(pendingFacts);
    }

    public boolean isDispatchingFacts() {
        return dispatchDepth != 0;
    }

    public boolean isBufferingFacts() {
        return bufferedFacts != null;
    }

    public void beginBufferedFactPublication() {
        if (bufferedFacts != null || dispatchDepth != 0)
            throw new IllegalStateException("Event publication already active or dispatching");
        bufferedFacts = new ArrayList<>();
        bufferedNeedsFlush = false;
    }

    public void abortBufferedFactPublication() {
        if (bufferedFacts == null)
            throw new IllegalStateException("No owner event publication");
        bufferedFacts = null;
        bufferedNeedsFlush = false;
    }

    public boolean commitBufferedFactPublication() {
        if (bufferedFacts == null)
            throw new IllegalStateException("No owner event publication");
        List<EventFact> staged = bufferedFacts;
        boolean flush = bufferedNeedsFlush;
        bufferedFacts = null;
        bufferedNeedsFlush = false;
        pendingFacts.addAll(staged);
        return flush;
    }

    public boolean enqueueFact(EventFact fact, boolean flush) {
        Objects.requireNonNull(fact, "fact");
        if (bufferedFacts != null) {
            bufferedFacts.add(fact);
            bufferedNeedsFlush |= flush;
            return false;
        }
        pendingFacts.add(fact);
        return flush;
    }

    public boolean hasActiveTerminalClaimScope() {
        return !terminalClaims.isEmpty();
    }

    public void recordTerminalClaim(UUID winner, BooleanSupplier stillValid) {
        terminalClaims.get(terminalClaims.size() - 1)
                .computeIfAbsent(winner, ignored -> new ArrayList<>())
                .add(stillValid);
    }

    /**
     * Dispatch all queued facts in FIFO order, visiting turn-player's registered
     * cards before opponent's cards in registration order. Settles nonrespondable
     * alternate-victory claims at each fact checkpoint with turn-player tiebreaker.
     * Runs deferred departure cleanup when the outermost dispatch exits.
     */
    public void dispatchPendingFacts(UUID turnPlayer, UUID opponentPlayer,
            BooleanSupplier isEnded, Consumer<UUID> settleVictory) {
        if (bufferedFacts != null)
            throw new IllegalStateException("Cannot dispatch while event publication is staged");
        dispatchDepth++;
        Throwable dispatchFailure = null;
        try {
            if (!pendingFacts.isEmpty()) {
                List<EventFact> batch = pendingFacts;
                pendingFacts = new ArrayList<>();
                try {
                    while (!isEnded.getAsBoolean() && !batch.isEmpty()) {
                        EventFact fact = batch.remove(0);
                        Map<UUID, List<BooleanSupplier>> claims = new LinkedHashMap<>();
                        terminalClaims.add(claims);
                        try {
                            Set<UUID> visited = new HashSet<>();
                            List<Card> turnBucket = observerBuckets.get(turnPlayer);
                            if (turnBucket != null) {
                                for (Card card : new ArrayList<>(turnBucket)) {
                                    if (isEnded.getAsBoolean()) break;
                                    if (visited.add(card.getId())) card.dispatchFact(fact);
                                }
                            }
                            List<Card> oppBucket = observerBuckets.get(opponentPlayer);
                            if (oppBucket != null) {
                                for (Card card : new ArrayList<>(oppBucket)) {
                                    if (isEnded.getAsBoolean()) break;
                                    if (visited.add(card.getId())) card.dispatchFact(fact);
                                }
                            }
                        } finally {
                            terminalClaims.remove(terminalClaims.size() - 1);
                        }
                        if (!isEnded.getAsBoolean() && !claims.isEmpty()) {
                            Set<UUID> qualified = new LinkedHashSet<>();
                            claims.forEach((winner, conditions) -> {
                                if (conditions.stream().anyMatch(BooleanSupplier::getAsBoolean))
                                    qualified.add(winner);
                            });
                            if (!qualified.isEmpty()) {
                                UUID winner = qualified.size() > 1 ? turnPlayer : qualified.iterator().next();
                                settleVictory.accept(winner);
                            }
                        }
                    }
                } catch (RuntimeException | Error failure) {
                    pendingFacts.addAll(0, batch);
                    throw failure;
                }
            }
        } catch (RuntimeException | Error failure) {
            dispatchFailure = failure;
            throw failure;
        } finally {
            if (--dispatchDepth == 0) {
                List<Card> departing = new ArrayList<>(pendingDeregister);
                pendingDeregister.clear();
                Throwable cleanupFailure = null;
                for (Card card : departing) {
                    try {
                        card.deregister();
                    } catch (RuntimeException | Error failure) {
                        if (cleanupFailure == null) cleanupFailure = failure;
                        else cleanupFailure.addSuppressed(failure);
                    }
                }
                if (cleanupFailure != null) {
                    if (dispatchFailure != null) dispatchFailure.addSuppressed(cleanupFailure);
                    else if (cleanupFailure instanceof Error) throw (Error) cleanupFailure;
                    else throw (RuntimeException) cleanupFailure;
                }
            }
        }
    }
}
