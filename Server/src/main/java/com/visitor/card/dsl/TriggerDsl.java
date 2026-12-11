package com.visitor.card.dsl;

import com.visitor.card.Card;
import com.visitor.game.events.EventFact;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;
import com.visitor.game.parts.Base;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Auto-scoped triggered ability helpers built directly over OMEN-EVENT-001
 * {@link TypedObserver}. Automatically enforces {@code card.zone == Play} and
 * dynamic {@code card.controller} evaluation so off-battlefield triggers never
 * fire accidentally.
 */
public final class TriggerDsl {
    private TriggerDsl() {}

    public static TypedObserver<TypedFacts.TurnStarted> onMyTurnStart(Card card, Runnable action) {
        return onMyTurnStart(card, () -> true, action);
    }

    public static TypedObserver<TypedFacts.TurnStarted> onMyTurnStart(
            Card card, BooleanSupplier condition, Runnable action) {
        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(action, "action");
        TypedObserver<TypedFacts.TurnStarted> observer = TypedObserver.on(
                card,
                TypedFacts.TurnStarted.class,
                event -> card.zone == Base.Zone.Play
                        && event.isPlayersTurn(card.controller)
                        && condition.getAsBoolean(),
                event -> action.run());
        card.addObserver(observer);
        return observer;
    }

    public static TypedObserver<TypedFacts.TurnEnded> onMyTurnEnd(Card card, Runnable action) {
        return onMyTurnEnd(card, () -> true, action);
    }

    public static TypedObserver<TypedFacts.TurnEnded> onMyTurnEnd(
            Card card, BooleanSupplier condition, Runnable action) {
        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(action, "action");
        TypedObserver<TypedFacts.TurnEnded> observer = TypedObserver.on(
                card,
                TypedFacts.TurnEnded.class,
                event -> card.zone == Base.Zone.Play
                        && event.isPlayersTurn(card.controller)
                        && condition.getAsBoolean(),
                event -> action.run());
        card.addObserver(observer);
        return observer;
    }

    public static TypedObserver<TypedFacts.TurnStarted> onAnyTurnStart(Card card, Runnable action) {
        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(action, "action");
        TypedObserver<TypedFacts.TurnStarted> observer = TypedObserver.on(
                card,
                TypedFacts.TurnStarted.class,
                event -> card.zone == Base.Zone.Play,
                event -> action.run());
        card.addObserver(observer);
        return observer;
    }

    public static TypedObserver<TypedFacts.TurnEnded> onAnyTurnEnd(Card card, Runnable action) {
        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(action, "action");
        TypedObserver<TypedFacts.TurnEnded> observer = TypedObserver.on(
                card,
                TypedFacts.TurnEnded.class,
                event -> card.zone == Base.Zone.Play,
                event -> action.run());
        card.addObserver(observer);
        return observer;
    }

    public static <F extends EventFact> TypedObserver<F> onWhenInPlay(
            Card card, Class<F> factType, Predicate<F> filter, Consumer<F> action) {
        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(factType, "factType");
        Objects.requireNonNull(filter, "filter");
        Objects.requireNonNull(action, "action");
        TypedObserver<F> observer = TypedObserver.on(
                card,
                factType,
                event -> card.zone == Base.Zone.Play && filter.test(event),
                action);
        card.addObserver(observer);
        return observer;
    }

    public static TypedObserver<TypedFacts.DamageDealt> onDamageInPlay(
            Card card, Predicate<TypedFacts.DamageDealt> filter, Consumer<TypedFacts.DamageDealt> action) {
        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(filter, "filter");
        Objects.requireNonNull(action, "action");
        TypedObserver<TypedFacts.DamageDealt> observer = TypedObserver.onDamage(
                card,
                fact -> card.zone == Base.Zone.Play && filter.test(fact),
                action);
        card.addObserver(observer);
        return observer;
    }

    public static TypedObserver<TypedFacts.CardDied> onDeathInPlay(
            Card card, Predicate<TypedFacts.CardDied> filter, Consumer<TypedFacts.CardDied> action) {
        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(filter, "filter");
        Objects.requireNonNull(action, "action");
        TypedObserver<TypedFacts.CardDied> observer = TypedObserver.onDeath(
                card,
                fact -> card.zone == Base.Zone.Play && filter.test(fact),
                action);
        card.addObserver(observer);
        return observer;
    }
}
