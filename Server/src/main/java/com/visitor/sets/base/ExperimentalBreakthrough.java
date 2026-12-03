package com.visitor.sets.base;

import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class ExperimentalBreakthrough extends Ritual {
    public ExperimentalBreakthrough(Game game, UUID owner) {
        super(game, "Experimental Breakthrough", 3, new CounterMap<>(BLUE, 2), "Gain {B}. Draw 2 cards.\n" +
                "{B}{B}{B}{B}{B} - Gain {2} this turn.", owner);
        playable.setResearch(2);
        playable.addResolveEffect(() -> {
            game.addKnowledge(controller, new CounterMap<>(BLUE, 1));
            game.draw(controller, 2);
            if (game.getKnowledgeCount(controller, BLUE) >= 5)
                game.addEnergy(controller, 2, true);
        });
    }
}
