package com.visitor.sets.base;

import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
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
        subtypes.add(CardSubtype.Researcher);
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
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Forecast_Completed,
                event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && controller.equals(event.data.get(0)) && (Integer) event.data.get(1) > 0,
                event -> creditForecastTurn()));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> zone == Base.Zone.Play && event.data.get(0) == this,
                event -> {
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
