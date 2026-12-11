package com.visitor.card.dsl;

import com.visitor.card.Card;
import com.visitor.game.PendingTransform;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Type-safe Transform helpers and the shared {@link MultiTurnTransformTracker}
 * state machine eliminating duplicated multi-turn banking, controller-continuity,
 * {@code leavePlay()} cleanup, and raw string IDs across Transform cards.
 */
public final class TransformSupport {
    private TransformSupport() {}

    /** Derive a canonical set-qualified card ID ({@code base.X} or {@code set2.X}) from a card class. */
    public static String cardIdFor(Class<? extends Card> cardClass) {
        Objects.requireNonNull(cardClass, "cardClass");
        String pkg = cardClass.getPackage() != null ? cardClass.getPackage().getName() : "";
        String setCode = pkg.endsWith(".set2") ? "set2" : "base";
        return setCode + "." + cardClass.getSimpleName();
    }

    /** Enqueue a typed Transform from {@code source} to {@code destinationClass}. */
    public static void enqueue(Card source, Class<? extends Card> destinationClass) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(destinationClass, "destinationClass");
        source.gameForTransform().enqueuePendingTransform(
                new PendingTransform(source, cardIdFor(source.getClass()), cardIdFor(destinationClass)));
    }

    /** Register an end-of-controller's-turn Transform trigger guarded by {@code zone == Play} and untransformed state. */
    public static void atEndOfMyTurn(
            Card source,
            BooleanSupplier condition,
            Class<? extends Card> destinationClass) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(destinationClass, "destinationClass");
        source.addObserver(TypedObserver.on(
                source,
                TypedFacts.TurnEnded.class,
                event -> source.zone == Base.Zone.Play
                        && event.isPlayersTurn(source.controller)
                        && !source.getTransformProgress().isTransformed()
                        && condition.getAsBoolean(),
                event -> enqueue(source, destinationClass)));
    }

    /**
     * Install the audited multi-turn Transform Engine tracker on {@code source}.
     * Automatically tracks banked vs. unbanked turns, enforces controller continuity,
     * discards unbanked progress on {@code leavePlay()}, and enqueues the Transform at
     * the end of the controller's turn once {@code requiredTurns} are reached.
     */
    public static MultiTurnTransformTracker trackQualifiedTurns(
            Card source,
            int requiredTurns,
            Class<? extends Card> destinationClass,
            Consumer<MultiTurnTransformTracker> qualifyingEventInstaller) {
        MultiTurnTransformTracker tracker = new MultiTurnTransformTracker(source, requiredTurns, destinationClass);
        source.addLeavePlayHook(tracker::discardUnbankedCurrentTurn);
        source.addObserver(TypedObserver.on(
                source,
                TypedFacts.TurnEnded.class,
                event -> source.zone == Base.Zone.Play
                        && event.isPlayersTurn(source.controller)
                        && !source.getTransformProgress().isTransformed(),
                event -> tracker.evaluateTurnEndTransform(source.controller)));
        if (qualifyingEventInstaller != null) {
            qualifyingEventInstaller.accept(tracker);
        }
        return tracker;
    }

    public static final class MultiTurnTransformTracker {
        private final Card source;
        private final Game game;
        private final int requiredTurns;
        private final Class<? extends Card> destinationClass;
        private final Set<Integer> bankedTurns = new HashSet<>();
        private int unbankedTurn = Integer.MIN_VALUE;
        private UUID trackedController;

        MultiTurnTransformTracker(Card source, int requiredTurns, Class<? extends Card> destinationClass) {
            this.source = Objects.requireNonNull(source, "source");
            this.game = source.gameForTransform();
            this.requiredTurns = requiredTurns;
            this.destinationClass = Objects.requireNonNull(destinationClass, "destinationClass");
            this.trackedController = source.controller;
        }

        private void checkControllerContinuity() {
            if (trackedController != null && !trackedController.equals(source.controller)) {
                discardUnbankedCurrentTurn();
                trackedController = source.controller;
            }
        }

        public void creditCurrentTurn() {
            recordQualifiedTurn(game.currentGlobalTurn());
        }

        public void recordQualifiedTurn(int turn) {
            checkControllerContinuity();
            if (source.getTransformProgress().creditQualifiedTurn(turn, true) && !bankedTurns.contains(turn)) {
                unbankedTurn = turn;
            }
        }

        public boolean discardUnbankedCurrentTurn() {
            if (source.getTransformProgress().isTransformed()
                    || unbankedTurn == Integer.MIN_VALUE
                    || bankedTurns.contains(unbankedTurn)) {
                return false;
            }
            unbankedTurn = Integer.MIN_VALUE;
            source.getTransformProgress().clearAfterTransform();
            for (Integer banked : bankedTurns) {
                source.getTransformProgress().creditQualifiedTurn(banked, true);
            }
            return true;
        }

        public void evaluateTurnEndTransform(UUID endingTurnPlayer) {
            checkControllerContinuity();
            if (source.zone != Base.Zone.Play
                    || !source.controller.equals(endingTurnPlayer)
                    || source.getTransformProgress().isTransformed()) {
                return;
            }
            int turn = game.currentGlobalTurn();
            if (unbankedTurn == turn) {
                bankedTurns.add(turn);
                unbankedTurn = Integer.MIN_VALUE;
            }
            if (source.getTransformProgress().reached(requiredTurns)) {
                enqueue(source, destinationClass);
            }
        }
    }
}
