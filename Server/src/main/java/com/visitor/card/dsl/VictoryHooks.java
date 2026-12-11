package com.visitor.card.dsl;

import com.visitor.card.Card;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;
import com.visitor.game.parts.Base;

import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * Single-predicate alternate-victory registration preserving OMEN's
 * nonrespondable alternate-victory settlement and turn-player simultaneous
 * tiebreaker.
 */
public final class VictoryHooks {
    private VictoryHooks() {}

    public static void atEndOfMyTurn(Card source, BooleanSupplier condition) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(condition, "condition");
        source.addObserver(TypedObserver.on(
                source,
                TypedFacts.TurnEnded.class,
                event -> source.zone == Base.Zone.Play
                        && event.isPlayersTurn(source.controller)
                        && condition.getAsBoolean(),
                event -> source.claimBattlefieldVictory(
                        () -> source.zone == Base.Zone.Play && condition.getAsBoolean())));
    }

    public static void atStartOfMyTurn(Card source, BooleanSupplier condition) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(condition, "condition");
        source.addObserver(TypedObserver.on(
                source,
                TypedFacts.TurnStarted.class,
                event -> source.zone == Base.Zone.Play
                        && event.isPlayersTurn(source.controller)
                        && condition.getAsBoolean(),
                event -> source.claimBattlefieldVictory(
                        () -> source.zone == Base.Zone.Play && condition.getAsBoolean())));
    }
}
