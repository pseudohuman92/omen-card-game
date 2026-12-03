package com.visitor.sets.base;

import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class AbsoluteUnderstanding extends Ritual {
    public AbsoluteUnderstanding(Game game, UUID owner) {
        super(game, "Absolute Understanding", 6, new CounterMap<>(BLUE, 4),
                "Gain {B}. Draw 3 cards.\n" +
                "{B}{B}{B}{B}{B}{B} - Gain {3} this turn. You may play one card from your hand without paying " +
                "its cost this turn. You must still satisfy its knowledge requirements and Research " +
                "requirements.", owner);
        playable.setResearch(3);
        playable.addResolveEffect(() -> {
            game.addKnowledge(controller, new CounterMap<>(BLUE, 1));
            game.draw(controller, 3);
            if (game.getKnowledgeCount(controller, BLUE) >= 6)
                game.addEnergy(controller, 3, true);
            game.addFreePlayCredit(controller);
        });
    }
}
