package com.visitor.sets.base;

import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;

/** Forecast rewards only cards actually committed to the bottom of the deck. */
public final class RecursivePrediction extends Asset {
    public RecursivePrediction(Game game, UUID owner) {
        super(game, "Recursive Prediction", 3, new CounterMap<>(BLUE, 2),
                "The first time each turn you Forecast, gain {1} this turn for each card you put on the bottom of your deck that way.", owner);
        MulticolorEffects.oncePerTurn(game, this, triggering, Event.EventType.Forecast_Completed,
                event -> zone == Base.Zone.Play && controller.equals(event.data.get(0)),
                event -> game.addEnergy(controller, (int) event.data.get(2), true));
    }
}
