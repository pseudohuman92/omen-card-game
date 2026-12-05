package com.visitor.sets.base;

import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class ExperimentalBreakthrough extends Ritual {
    public ExperimentalBreakthrough(Game game, UUID owner) {
        super(game, "Experimental Breakthrough", 3, new CounterMap<>(BLUE, 2), "Gain {B}. Draw a card.\n" +
                "{B}{B}{B}{B}{B} - Draw an additional card.", owner);
        addKeyword(Keyword.Forecast, 2, false);
        playable.addResolveEffect(() -> {
            game.addKnowledge(controller, new CounterMap<>(BLUE, 1));
            game.draw(controller, 1);
            if (game.getKnowledgeCount(controller, BLUE) >= 5)
                game.draw(controller, 1);
        });
    }
}
