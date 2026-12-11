package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.Card.Keyword;
import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TransformSupport;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Game;

import java.util.UUID;

public final class ProbabilityEngine extends Asset {
    private final TransformSupport.MultiTurnTransformTracker transformTracker;

    public ProbabilityEngine(Game game, UUID owner) {
        super(game, "Probability Engine", 2, KnowledgeCost.blue(2),
                "{1}, {Use}: Forecast 1.\nTransform: At the end of your turn, if you have completed a Forecast that inspected at least one card on three of your turns while this Asset is in play, transform into Oracle of Singularity.", owner);
        addIntrinsicKeyword(Keyword.Transform, false);
        Ability.slow(this, 1, "{1}, {Use}: Forecast 1.")
                .depleting()
                .effect(() -> game.forecast(controller, 1))
                .register();
        this.transformTracker = TransformSupport.trackQualifiedTurns(this, 3, OracleofSingularity.class, tracker ->
                TriggerDsl.onWhenInPlay(this, TypedFacts.ForecastCompleted.class,
                        event -> !getTransformProgress().isTransformed()
                                && game.isControllerTurn(controller)
                                && controller.equals(event.playerId())
                                && event.inspectedCount() > 0,
                        event -> tracker.creditCurrentTurn()));
    }

    public boolean discardUnbankedCurrentTurn() {
        return transformTracker.discardUnbankedCurrentTurn();
    }

    @Override public Card createTransformDestination() {
        return new OracleofSingularity(game, controller);
    }
}