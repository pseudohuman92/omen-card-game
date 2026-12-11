package com.visitor.game.events;

import com.visitor.card.Card;
import com.visitor.card.containers.AbilityCard;
import com.visitor.game.parts.Game;

import java.util.Objects;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Strongly-typed event observer bound to a card. Explicitly separates immediate
 * lifecycle bookkeeping from boundary triggers and stack-queued abilities, with
 * zero positional Object casts.
 */
public final class TypedObserver<F extends EventFact> implements EventAbility {

    public enum Timing {
        /** Immediate engine/card state maintenance (e.g., per-turn flag resets, Transform counters). */
        LIFECYCLE_BOOKKEEPING,
        /** Trigger evaluated at the enclosing fact checkpoint in turn-player-first registration order. */
        TRIGGER_AT_BOUNDARY,
        /** Trigger that places an AbilityCard onto the LIFO stack. */
        STACK_ABILITY
    }

    private final UUID id;
    private Card sourceCard;
    private final Class<F> factType;
    private SourcePolicy sourcePolicy;
    private Timing timing;
    private String stackAbilityText;
    private final BiPredicate<Card, F> condition;
    private final Consumer<F> effect;

    private TypedObserver(Card sourceCard, Class<F> factType, SourcePolicy sourcePolicy,
            Timing timing, BiPredicate<Card, F> condition, Consumer<F> effect) {
        this.sourceCard = Objects.requireNonNull(sourceCard, "sourceCard");
        Game ownerGame = this.sourceCard.gameForTransform();
        this.id = ownerGame != null ? ownerGame.nextUuid() : UUID.randomUUID();
        this.factType = Objects.requireNonNull(factType, "factType");
        this.sourcePolicy = Objects.requireNonNull(sourcePolicy, "sourcePolicy");
        this.timing = Objects.requireNonNull(timing, "timing");
        this.condition = Objects.requireNonNull(condition, "condition");
        this.effect = Objects.requireNonNull(effect, "effect");
    }

    @Override public UUID id() { return id; }
    @Override public UUID sourceCardId() { return sourceCard.getId(); }
    @Override public SourcePolicy sourcePolicy() { return sourcePolicy; }

    public Card sourceCard() { return sourceCard; }
    public Class<F> factType() { return factType; }
    public Timing timing() { return timing; }
    public String stackAbilityText() { return stackAbilityText; }

    /** Rebind retained observer metadata to the active form object after Transform. */
    public void rebindCard(Card replacement) {
        if (replacement == null) throw new IllegalArgumentException("Missing replacement card");
        this.sourceCard = replacement;
    }

    public TypedObserver<F> asLifecycle() {
        this.timing = Timing.LIFECYCLE_BOOKKEEPING;
        return this;
    }

    public TypedObserver<F> asStackAbility(String abilityText) {
        this.timing = Timing.STACK_ABILITY;
        this.stackAbilityText = abilityText;
        return this;
    }

    public TypedObserver<F> untilTurnEnd() {
        this.sourcePolicy = SourcePolicy.UNTIL_TURN_END;
        return this;
    }

    public void dispatch(Game game, EventFact fact) {
        if (!factType.isInstance(fact)) return;
        F typed = factType.cast(fact);
        if (!condition.test(sourceCard, typed)) return;
        if (timing == Timing.STACK_ABILITY) {
            game.addToStack(new AbilityCard(game, sourceCard, stackAbilityText, () -> effect.accept(typed)));
        } else {
            effect.accept(typed);
        }
    }

    // --- Typed Factories ---

    public static <F extends EventFact> TypedObserver<F> on(Card card, Class<F> factType,
            Predicate<F> condition, Consumer<F> effect) {
        Objects.requireNonNull(condition, "condition");
        return new TypedObserver<>(card, factType, SourcePolicy.WHILE_IN_PLAY,
                Timing.TRIGGER_AT_BOUNDARY, (src, fact) -> condition.test(fact), effect);
    }

    public static <F extends EventFact> TypedObserver<F> lifecycle(Card card, Class<F> factType,
            Predicate<F> condition, Consumer<F> effect) {
        Objects.requireNonNull(condition, "condition");
        return new TypedObserver<>(card, factType, SourcePolicy.WHILE_IN_PLAY,
                Timing.LIFECYCLE_BOOKKEEPING, (src, fact) -> condition.test(fact), effect);
    }

    public static TypedObserver<TypedFacts.TurnStarted> onTurnStart(Card card, Game game,
            boolean controllersTurn, Runnable effect) {
        return new TypedObserver<>(card, TypedFacts.TurnStarted.class, SourcePolicy.WHILE_IN_PLAY,
                Timing.TRIGGER_AT_BOUNDARY,
                (src, fact) -> controllersTurn
                        ? fact.isPlayersTurn(src.controller)
                        : fact.isPlayersTurn(game.getOpponentId(src.controller)),
                fact -> effect.run());
    }

    public static TypedObserver<TypedFacts.TurnStarted> onAnyTurnStart(Card card, Runnable effect) {
        return on(card, TypedFacts.TurnStarted.class, fact -> true, fact -> effect.run());
    }

    public static TypedObserver<TypedFacts.TurnEnded> onTurnEnd(Card card, Game game,
            boolean controllersTurn, Runnable effect) {
        return new TypedObserver<>(card, TypedFacts.TurnEnded.class, SourcePolicy.WHILE_IN_PLAY,
                Timing.TRIGGER_AT_BOUNDARY,
                (src, fact) -> controllersTurn
                        ? fact.isPlayersTurn(src.controller)
                        : fact.isPlayersTurn(game.getOpponentId(src.controller)),
                fact -> effect.run());
    }

    public static TypedObserver<TypedFacts.TurnEnded> onAnyTurnEnd(Card card, Runnable effect) {
        return on(card, TypedFacts.TurnEnded.class, fact -> true, fact -> effect.run());
    }

    public static TypedObserver<TypedFacts.CardDied> onSelfDeath(Card card, Runnable effect) {
        return new TypedObserver<>(card, TypedFacts.CardDied.class, SourcePolicy.WHILE_IN_PLAY,
                Timing.TRIGGER_AT_BOUNDARY,
                (src, fact) -> fact.cardId().equals(src.getId()),
                fact -> effect.run());
    }

    public static TypedObserver<TypedFacts.CardDied> onDeath(Card card,
            Predicate<TypedFacts.CardDied> condition, Consumer<TypedFacts.CardDied> effect) {
        return on(card, TypedFacts.CardDied.class, condition, effect);
    }

    public static TypedObserver<TypedFacts.CardEnteredPlay> onSelfEnterPlay(Card card, Runnable effect) {
        return new TypedObserver<>(card, TypedFacts.CardEnteredPlay.class, SourcePolicy.WHILE_IN_PLAY,
                Timing.TRIGGER_AT_BOUNDARY,
                (src, fact) -> fact.cardId().equals(src.getId()),
                fact -> effect.run());
    }

    public static TypedObserver<TypedFacts.CardEnteredPlay> onEnterPlay(Card card,
            Predicate<TypedFacts.CardEnteredPlay> condition, Consumer<TypedFacts.CardEnteredPlay> effect) {
        return on(card, TypedFacts.CardEnteredPlay.class, condition, effect);
    }

    public static TypedObserver<TypedFacts.CardPlayed> onPlayCard(Card card,
            Predicate<TypedFacts.CardPlayed> condition, Consumer<TypedFacts.CardPlayed> effect) {
        return on(card, TypedFacts.CardPlayed.class, condition, effect);
    }

    public static TypedObserver<TypedFacts.AttackersDeclared> onAttack(Card card,
            Predicate<TypedFacts.AttackersDeclared> condition, Consumer<TypedFacts.AttackersDeclared> effect) {
        return on(card, TypedFacts.AttackersDeclared.class, condition, effect);
    }

    public static TypedObserver<TypedFacts.DamageDealt> onDamage(Card card,
            Predicate<TypedFacts.DamageDealt> condition, Consumer<TypedFacts.DamageDealt> effect) {
        return on(card, TypedFacts.DamageDealt.class, condition, effect);
    }

    public static TypedObserver<TypedFacts.DamageDealt> onDealDamage(Card card,
            Predicate<TypedFacts.DamageDealt> condition, Consumer<TypedFacts.DamageDealt> effect) {
        Objects.requireNonNull(condition, "condition");
        return new TypedObserver<>(card, TypedFacts.DamageDealt.class, SourcePolicy.WHILE_IN_PLAY,
                Timing.TRIGGER_AT_BOUNDARY,
                (src, fact) -> src.getId().equals(fact.sourceCardId()) && condition.test(fact),
                effect);
    }

    public static TypedObserver<TypedFacts.DamageDealt> onDealCombatDamage(Card card,
            Predicate<TypedFacts.DamageDealt> condition, Consumer<TypedFacts.DamageDealt> effect) {
        Objects.requireNonNull(condition, "condition");
        return new TypedObserver<>(card, TypedFacts.DamageDealt.class, SourcePolicy.WHILE_IN_PLAY,
                Timing.TRIGGER_AT_BOUNDARY,
                (src, fact) -> src.getId().equals(fact.sourceCardId()) && fact.combat() && condition.test(fact),
                effect);
    }
}
