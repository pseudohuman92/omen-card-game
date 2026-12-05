package com.visitor.sets.base;

import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;

/** Generated-only infrastructure Asset. */
public final class PredictionTerminal extends Asset {
    public PredictionTerminal(Game game, UUID owner) {
        super(game, "Prediction Terminal", 1, new CounterMap<>(BLUE, 1), "{1}, {Use}: Forecast 1.", owner);
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 1, text,
                () -> game.forecast(controller, 1)).setDepleting().setSlow());
    }
}
