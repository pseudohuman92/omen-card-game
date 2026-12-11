package com.visitor.sets.base;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.dsl.VictoryHooks;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

/** Forecast at upkeep and win only at the controller's end-of-turn checkpoint. */
public final class TheTheoryofEverything extends Asset {
    public TheTheoryofEverything(Game game, UUID owner) {
        super(game, "The Unified Theorem", 5, KnowledgeCost.blue(4),
                "At the start of your turn, Forecast 2.\n" +
                "At the end of your turn, if you have at least 15{B}, you win the game.", owner);
        TriggerDsl.onMyTurnStart(this, () -> game.forecast(controller, 2));
        VictoryHooks.atEndOfMyTurn(this, () -> game.getKnowledgeCount(controller, BLUE) >= 15);
    }
}
