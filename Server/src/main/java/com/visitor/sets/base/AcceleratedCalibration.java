package com.visitor.sets.base;

import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class AcceleratedCalibration extends Cantrip {
    public AcceleratedCalibration(Game game, UUID owner) {
        super(game, "Accelerated Calibration", 1, new CounterMap<>(BLUE, 1), "Gain {B}. Draw a card.", owner);
        playable.addResolveEffect(() -> {
            game.addKnowledge(controller, new CounterMap<>(BLUE, 1));
            game.draw(controller, 1);
        });
    }
}
