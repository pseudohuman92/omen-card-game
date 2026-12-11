package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.game.events.EventCause;
import com.visitor.game.events.EventFact;
import com.visitor.game.events.EventId;
import com.visitor.game.events.TypedFacts;

import java.util.UUID;
import java.util.function.BooleanSupplier;

/** Publishes strongly-typed event facts and dispatches them through LiveEventCoordinator. */
public class Events extends Messaging {

    /** A nested fact dispatch is not an enclosing trigger-placement boundary. */
    protected final boolean isDispatchingFacts() {
        return liveEventCoordinator.isDispatchingFacts();
    }

    public void beginBufferedFactPublication() {
        if (!isMatchThread() || ended) throw new IllegalStateException("Active match owner required");
        liveEventCoordinator.beginBufferedFactPublication();
    }

    public void abortBufferedFactPublication() {
        if (!isMatchThread()) throw new IllegalStateException("Active match owner required");
        liveEventCoordinator.abortBufferedFactPublication();
    }

    public void commitBufferedFactPublication() {
        if (!isMatchThread()) throw new IllegalStateException("Active match owner required");
        boolean flush = liveEventCoordinator.commitBufferedFactPublication();
        if (flush) flushFacts();
    }

    /** Resolve competing alternate-win claims only after their shared fact checkpoint. */
    public void claimAlternateVictory(UUID winner) {
        claimAlternateVictory(winner, () -> true);
    }

    /** A claim is provisional until the shared checkpoint settles. */
    public void claimAlternateVictory(UUID winner, BooleanSupplier stillValid) {
        if (ended || winner == null || !players.containsKey(winner) || stillValid == null) return;
        if (hasActiveRecordedActionTransaction())
            throw new IllegalStateException("Alternate victory during staged transaction");
        if (!liveEventCoordinator.hasActiveTerminalClaimScope()) {
            if (stillValid.getAsBoolean()) gameEnd(winner, true, com.visitor.protocol.ServerGameMessages.GameEndReason.GAME_END_ALT_VICTORY);
            return;
        }
        liveEventCoordinator.recordTerminalClaim(winner, stillValid);
    }

    @Override protected void onDebtIncurred(UUID player, int amount) {
        publishFact(new TypedFacts.DebtIncurred(EventId.fresh(),
                new EventCause(EventCause.Kind.RULE, null, null),
                liveEventCoordinator.nextFactSequence(), player, amount), true);
    }

    @Override protected void onDebtRepaid(UUID player, int amount) {
        publishFact(new TypedFacts.DebtRepaid(EventId.fresh(),
                new EventCause(EventCause.Kind.RULE, null, null),
                liveEventCoordinator.nextFactSequence(), player, amount), true);
    }

    @Override protected void onForecastCompleted(UUID playerId, int inspectedCount, int bottomCount) {
        publishFact(new TypedFacts.ForecastCompleted(EventId.fresh(),
                new EventCause(EventCause.Kind.RULE, null, null),
                liveEventCoordinator.nextFactSequence(), playerId, inspectedCount, bottomCount), true);
    }

    public void publishFact(EventFact fact, boolean flush) {
        if (ended || fact == null) return;
        if (liveEventCoordinator.isBufferingFacts() && !isMatchThread()) {
            throw new IllegalStateException("Match owner required");
        }
        boolean shouldFlush = liveEventCoordinator.enqueueFact(fact, flush);
        if (shouldFlush) flushFacts();
    }

    public void publishFact(EventFact fact) {
        publishFact(fact, false);
    }

    public void flushFacts() {
        liveEventCoordinator.dispatchPendingFacts(
                turnPlayer,
                turnPlayer == null ? null : getOpponentId(turnPlayer),
                () -> ended,
                winner -> gameEnd(winner, true, com.visitor.protocol.ServerGameMessages.GameEndReason.GAME_END_ALT_VICTORY));
    }

    void processBeginEvents() {
        publishFact(new TypedFacts.TurnStarted(EventId.fresh(),
                new EventCause(EventCause.Kind.RULE, null, null),
                liveEventCoordinator.nextFactSequence(), turnPlayer), true);
    }

    void processEndEvents() {
        publishFact(new TypedFacts.TurnEnded(EventId.fresh(),
                new EventCause(EventCause.Kind.RULE, null, null),
                liveEventCoordinator.nextFactSequence(), turnPlayer), true);
    }

    /** Replace a card reference without changing its registration position or controller bucket. */
    public void replaceActiveObserverCard(Card oldCard, Card newCard) {
        liveEventCoordinator.replaceActiveCard(oldCard, newCard);
    }

    public void registerObserverCard(UUID playerId, Card card) {
        if (ended || card == null || playerId == null || !players.containsKey(playerId)) return;
        liveEventCoordinator.registerCard(playerId, card);
    }

    public void unregisterObserverCard(Card card) {
        liveEventCoordinator.unregisterCard(card);
    }

    public void deferDeregisterObserverCard(Card card) {
        liveEventCoordinator.deferDeregisterCard(card);
    }
}
