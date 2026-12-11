package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Unit;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;

public class ExperimentalDrone extends Unit {
    private boolean playedFromHandWithNonEmptyDeck;

    public ExperimentalDrone(Game game, UUID owner) {
        super(game, "Experimental Drone", 3, new CounterMap<>(BLUE, 1),
                "When this unit enters play, if you have less than {B}{B}{B}{B}, gain {B}. Otherwise, draw a " +
                "card.\nTransform: You Forecast on three different turns while this unit is in play. Transform into Predictive Drone.", 1, 2, owner);
        subtypes.add(CardSubtype.Machine);
        subtypes.add(CardSubtype.Experiment);
        addIntrinsicPrintedKeyword(Keyword.Forecast, 1);
        addIntrinsicKeyword(Keyword.Transform, false);
        playable.addPlay(withCost -> playedFromHandWithNonEmptyDeck =
                getKeywordValue(Keyword.Forecast) > 0
                        && !game.getAllFrom(controller, Base.Zone.Deck, c -> true).isEmpty());
        playable.addAfterResolveEffect(() -> {
            if (playedFromHandWithNonEmptyDeck) {
                playedFromHandWithNonEmptyDeck = false;
                creditForecastTurn();
            }
        });
        addObserver(TypedObserver.on(this, TypedFacts.ForecastCompleted.class, event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && controller.equals(event.playerId()) && event.inspectedCount() > 0, event -> creditForecastTurn()));
        addObserver(TypedObserver.on(this, TypedFacts.CardEnteredPlay.class, event -> zone == Base.Zone.Play && event.cardId().equals(getId()), event -> {
                    if (game.getKnowledgeCount(controller, BLUE) < 4)
                        game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId());
                    else
                        game.draw(controller, 1);
                }));
    }

    private void creditForecastTurn() {
        if (zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                && getTransformProgress().creditQualifiedTurn(game.currentGlobalTurn(), true)
                && getTransformProgress().reached(3)) {
            game.enqueuePendingTransform(new PendingTransform(this,
                    "base.ExperimentalDrone", "base.PredictiveDrone"));
        }
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new PredictiveDrone(game, controller);
    }
}
