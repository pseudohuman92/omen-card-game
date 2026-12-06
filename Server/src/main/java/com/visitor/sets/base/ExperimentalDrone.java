package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class ExperimentalDrone extends Unit {
    public ExperimentalDrone(Game game, UUID owner) {
        super(game, "Experimental Drone", 2, new CounterMap<>(BLUE, 1),
                "When this unit enters play, if you have less than {B}{B}{B}{B}, gain {B}. Otherwise, draw a " +
                "card.", 2, 2, owner);
        subtypes.add(CardSubtype.Machine);
        subtypes.add(CardSubtype.Researcher);
        addKeyword(Keyword.Forecast, 1, false);
        playable.setResearch(1);
        playable.addAfterResolveEffect(() -> {
            if (game.getKnowledgeCount(controller, BLUE) < 4)
                game.addKnowledge(controller, new CounterMap<>(BLUE, 1));
            else
                game.draw(controller, 1);
        });
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new PredictiveDrone(game, controller);
    }

}
