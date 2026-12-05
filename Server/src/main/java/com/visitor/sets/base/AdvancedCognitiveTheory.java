package com.visitor.sets.base;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;

/** Approved acquisition Tome; creation is not a draw or a play. */
public class AdvancedCognitiveTheory extends Tome {
    public AdvancedCognitiveTheory(Game game, UUID owner) {
        super(game, "Advanced Cognitive Theory", "Study: Gain {B}. Create an Experimental Breakthrough in your hand.", owner,
                (player, regular, knowledge) -> {
                    game.addKnowledge(player.getId(), new CounterMap<>(BLUE, 1), true);
                    game.putTo(player.getId(), new ExperimentalBreakthrough(game, player.getId()), Game.Zone.Hand);
                });
    }
}
