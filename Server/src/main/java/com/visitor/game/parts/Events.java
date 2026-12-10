package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.game.Event;
import com.visitor.helpers.Arraylist;

import java.util.UUID;

import static com.visitor.game.Event.turnEnd;
import static com.visitor.game.Event.turnStart;
import static java.lang.System.out;

/** Queues trigger events and processes them in a stable order relative to the active turn. */
public class Events extends Messaging {
    private int eventProcessingDepth;

    /** A nested legacy event dispatch is not an enclosing trigger-placement boundary. */
    protected final boolean isDispatchingLegacyEvents() {
        return eventProcessingDepth != 0;
    }

    public final boolean isDispatchingEvents() {
        return eventProcessingDepth != 0;
    }

    /**
     * Explicit owner-only buffer for legacy event publication. This isolates
     * event enqueueing, not arbitrary live Game mutations or callback effects.
     */
    private java.util.ArrayList<Event> bufferedTransactionEvents;
    private boolean bufferedTransactionNeedsCheckpoint;

    public void beginBufferedEventPublication() {
        if (!isMatchThread() || ended) throw new IllegalStateException("Active match owner required");
        if (bufferedTransactionEvents != null || eventProcessingDepth != 0)
            throw new IllegalStateException("Event publication already active or dispatching");
        bufferedTransactionEvents = new java.util.ArrayList<>();
        bufferedTransactionNeedsCheckpoint = false;
    }

    public void abortBufferedEventPublication() {
        if (!isMatchThread() || bufferedTransactionEvents == null)
            throw new IllegalStateException("No owner event publication");
        bufferedTransactionEvents = null;
        bufferedTransactionNeedsCheckpoint = false;
    }

    public void commitBufferedEventPublication() {
        if (!isMatchThread() || bufferedTransactionEvents == null)
            throw new IllegalStateException("No owner event publication");
        java.util.ArrayList<Event> staged = bufferedTransactionEvents;
        boolean checkpoint = bufferedTransactionNeedsCheckpoint;
        bufferedTransactionEvents = null;
        bufferedTransactionNeedsCheckpoint = false;
        // The legacy queue remains the only dispatcher. Enqueue in one batch
        // before honoring the existing immediate-process checkpoint.
        eventQueue.addAll(staged);
        if (checkpoint) processEvents();
    }


    private final java.util.ArrayList<java.util.Map<UUID, java.util.List<java.util.function.BooleanSupplier>>> terminalClaims = new java.util.ArrayList<>();

    /** Resolve competing alternate-win claims only after their shared event checkpoint. */
    public void claimAlternateVictory(UUID winner) {
        claimAlternateVictory(winner, () -> true);
    }

    /** A claim is provisional until the shared checkpoint settles. */
    public void claimAlternateVictory(UUID winner, java.util.function.BooleanSupplier stillValid) {
        if (ended || winner == null || stillValid == null) return;
        if (hasActiveRecordedActionTransaction())
            throw new IllegalStateException("Alternate victory during staged transaction");
        if (terminalClaims.isEmpty()) {
            if (stillValid.getAsBoolean()) gameEnd(winner, true);
            return;
        }
        terminalClaims.get(terminalClaims.size() - 1)
                .computeIfAbsent(winner, ignored -> new java.util.ArrayList<>()).add(stillValid);
    }

    @Override protected void onDebtIncurred(UUID player, int amount) {
        addEvent(Event.debtIncurred(player, amount), true);
    }

    @Override protected void onDebtRepaid(UUID player, int amount) {
        addEvent(Event.debtRepaid(player, amount), true);
    }

    @Override protected void onForecastCompleted(UUID playerId, int inspectedCount, int bottomCount) {
        addEvent(Event.forecastCompleted(playerId, inspectedCount, bottomCount), true);
    }
    /**
     * Event Related Methods
     * These are the methods that implements event mechanism.
     * Events are used to implement triggered abilities.
     */
    public void addEvent(Event e, boolean process) {
        if (ended || e == null) return;
        if (bufferedTransactionEvents != null) {
            if (!isMatchThread()) throw new IllegalStateException("Match owner required");
            bufferedTransactionEvents.add(e);
            bufferedTransactionNeedsCheckpoint |= process;
            return;
        }
        eventQueue.add(e);
        if (process)
            processEvents();
    }

    public void addEvent(Event e) {
        addEvent(e, false);
    }

    /**
     * Current batch: FIFO events, turn player's cards before opponent's cards, then registration
     * order. Nested calls run inline; deregistration waits until the outermost batch completes so
     * cards leaving play cannot remove checkers while this batch is iterating over them.
     */
    public void processEvents() {
        if (bufferedTransactionEvents != null)
            throw new IllegalStateException("Cannot dispatch while event publication is staged");
        eventProcessingDepth++;
        Throwable dispatchFailure = null;
        try {
            if (!eventQueue.isEmpty()) {
                Arraylist<Event> tempQueue = eventQueue;
                eventQueue = new Arraylist<>();
                try {
                    while (!ended && !tempQueue.isEmpty()) {
                    Event e = tempQueue.remove(0);
                    out.println("Processing Event: " + e.type);
                    if (e.type == Event.EventType.Turn_Start) {
                        for (Card card : getBothZones(Zone.Play)) {
                            if (card != null) card.resetOncePerTurnTriggerWindow();
                        }
                    } else if (e.type == Event.EventType.Turn_End && !e.data.isEmpty() && e.data.get(0) instanceof UUID) {
                        UUID endingOwner = (UUID) e.data.get(0);
                        for (Card card : new Arraylist<>(getBothZones(Zone.Play))) {
                            if (ended) break;
                            if (card != null && card.zone == Zone.Play) {
                                card.evaluateTurnEndTransformBeforeTriggers(endingOwner);
                            }
                        }
                    }
                    java.util.Map<UUID, java.util.List<java.util.function.BooleanSupplier>> claims = new java.util.LinkedHashMap<>();
                    terminalClaims.add(claims);
                    try {
                        java.util.Set<UUID> visited = new java.util.HashSet<>();
                        for (Card card : new Arraylist<>(triggeringCards.get(turnPlayer))) {
                            if (ended) break;
                            if (visited.add(card.getId())) card.checkEvent(e);
                        }
                        for (Card card : new Arraylist<>(triggeringCards.get(getOpponentId(turnPlayer)))) {
                            if (ended) break;
                            if (visited.add(card.getId())) card.checkEvent(e);
                        }
                    } finally {
                        terminalClaims.remove(terminalClaims.size() - 1);
                    }
                    if (!ended && !claims.isEmpty()) {
                        java.util.Set<UUID> qualified = new java.util.LinkedHashSet<>();
                        claims.forEach((winner, conditions) -> {
                            if (conditions.stream().anyMatch(java.util.function.BooleanSupplier::getAsBoolean))
                                qualified.add(winner);
                        });
                        if (!qualified.isEmpty()) {
                            UUID winner = qualified.size() > 1 ? turnPlayer : qualified.iterator().next();
                            gameEnd(winner, true);
                        }
                    }
                    }
                } catch (RuntimeException | Error failure) {
                    // Preserve unprocessed events ahead of events queued by callbacks.
                    eventQueue.addAll(0, tempQueue);
                    throw failure;
                }
            }
        } catch (RuntimeException | Error failure) {
            dispatchFailure = failure;
            throw failure;
        } finally {
            if (--eventProcessingDepth == 0) {
                Arraylist<Card> departing = new Arraylist<>(toDeregister);
                toDeregister.clear();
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

    void processBeginEvents() {
        //out.println("Starting Begin Triggers");
        addEvent(turnStart(turnPlayer), true);
        //out.println("Ending Begin Triggers");
    }

    void processEndEvents() {
        //out.println("Starting End Triggers");
        addEvent(turnEnd(turnPlayer), true);
        //out.println("Ending End Triggers");
    }

    /** Replace a card reference without changing its registration position or controller bucket. */
    public void replaceTriggeringCard(Card oldCard, Card newCard) {
        if (oldCard == null || newCard == null || oldCard == newCard) return;
        triggeringCards.forEach((id, cards) -> {
            for (int i = 0; i < cards.size(); i++) {
                if (cards.get(i) == oldCard) cards.set(i, newCard);
            }
        });
        for (int i = 0; i < toDeregister.size(); i++) {
            if (toDeregister.get(i) == oldCard) toDeregister.set(i, newCard);
        }
    }

    public void addTriggeringCard(UUID playerId, Card t) {
        // A fresh entry supersedes deferred departure cleanup. Clear the old
        // subscription and its temporary watchers before registering anew.
        if (t.zone == Zone.Play && toDeregister.removeIf(card -> card == t)) t.deregister();
        // Repeated registration must not multiply a card's event subscriptions.
        Arraylist<Card> registered = triggeringCards.get(playerId);
        // A new controller registration replaces the old one, without changing
        // registration order for repeated registration under the same controller.
        triggeringCards.forEach((id, cards) -> {
            if (!id.equals(playerId)) cards.remove(t);
        });
        if (!registered.contains(t)) registered.add(t);
    }

    public void removeTriggeringCard(Card card) {
        triggeringCards.values().forEach(l -> l.remove(card));
    }

    public void addToDeregister(Card card) {
        if (card != null && !toDeregister.contains(card)) toDeregister.add(card);
    }
}
