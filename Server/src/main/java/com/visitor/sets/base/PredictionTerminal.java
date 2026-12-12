package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.BLUE;

import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import java.util.UUID;

/** Generated-only infrastructure Asset. */
public final class PredictionTerminal extends Asset {
    public PredictionTerminal(Game game, UUID owner) {
        super(game, "Prediction Terminal", 1, KnowledgeCost.blue(1),
                "{1}, {Use}: Forecast 1.", owner);
        Ability.slow(this, 1, text)
                .depleting()
                .effect(() -> game.forecast(controller, 1))
                .register();
    }
}
