package com.visitor.sets.base;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;

/** Creates a fresh infrastructure Asset in play without playing it. */
public final class PrinciplesofPrediction extends Tome {
    public PrinciplesofPrediction(Game game, UUID owner) {
        super(game, "Principles of Prediction", "Study: Gain {B}. Create a Prediction Terminal.", owner,
                (player, regular, knowledge) -> {
                    game.addKnowledge(player.getId(), new CounterMap<>(BLUE, 1), true);
                    PredictionTerminal asset = new PredictionTerminal(game, player.getId());
                    game.putTo(player.getId(), asset, Game.Zone.Play);
                    asset.enterPlay();
                });
    }
}
