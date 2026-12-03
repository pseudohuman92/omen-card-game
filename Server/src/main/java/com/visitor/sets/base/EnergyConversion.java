package com.visitor.sets.base;

import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class EnergyConversion extends Cantrip {
    public EnergyConversion(Game game, UUID owner) {
        super(game, "Essence Conversion", 2, new CounterMap<>(BLUE, 2),
                "Gain {1} this turn for each {B} you have, up to {4}.\n" +
                "{B}{B}{B}{B}{B}{B} - Draw a card.", owner);
        playable.addResolveEffect(() -> {
            int blue = game.getKnowledgeCount(controller, BLUE);
            game.addEnergy(controller, Math.min(4, blue), true);
            if (blue >= 6) game.draw(controller, 1);
        });
    }
}
