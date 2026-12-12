package com.visitor.sets.set2;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.card.dsl.KnowledgeCost;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** Choice-based acquisition Tome; normal study grants exactly the selected knowledge. */
public class PredictiveDefense extends Tome {
    public PredictiveDefense(Game game, UUID owner) {
        super(game, "Predictive Defense", "Study: Gain {B} or {Y}. Create a Defensive Calculation in your hand.", owner,
                (player, regular, knowledge) ->
                    game.putTo(player.getId(), new DefensiveCalculation(game, player.getId()), Game.Zone.Hand));
        this.knowledge = KnowledgeCost.of(BLUE, 1, YELLOW, 1);
    }
}
