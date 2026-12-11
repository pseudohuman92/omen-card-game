package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.Card.Keyword;
import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.dsl.TransformSupport;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Game;

import java.util.UUID;

public final class AltarofAscension extends Asset {
    private final TransformSupport.MultiTurnTransformTracker transformTracker;

    public AltarofAscension(Game game, UUID owner) {
        super(game, "Altar of Ascension", 2, KnowledgeCost.purple(2),
                "{Use}, Sacrifice an allied unit: Gain 2{H}. Forecast 1.\nTransform: At the end of your turn, if you have sacrificed an allied unit on three of your turns while this Asset is in play, transform into The Unhallowed.", owner);
        addIntrinsicKeyword(Keyword.Transform, false);
        Ability.slow(this, 0, "{Use}, Sacrifice an allied unit: Gain 2{H}. Forecast 1.")
                .depleting()
                .cost(Targets.allyUnit("Choose an allied unit to sacrifice."), game::destroy)
                .effect(() -> {
                    game.gainHealth(controller, 2);
                    game.forecast(controller, 1);
                })
                .register();
        this.transformTracker = TransformSupport.trackQualifiedTurns(this, 3, TheUnhallowed.class, tracker ->
                TriggerDsl.onWhenInPlay(this, TypedFacts.CardSacrificed.class,
                        event -> !getTransformProgress().isTransformed()
                                && game.isControllerTurn(controller)
                                && event.wasUnit()
                                && event.before().controllerId().equals(controller),
                        event -> tracker.creditCurrentTurn()));
    }

    public boolean discardUnbankedCurrentTurn() {
        return transformTracker.discardUnbankedCurrentTurn();
    }

    @Override public Card createTransformDestination() {
        return new TheUnhallowed(game, controller);
    }
}