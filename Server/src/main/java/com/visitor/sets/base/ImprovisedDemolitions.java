package com.visitor.sets.base;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;

/** Approved acquisition Tome; creation is not a draw or a play. */
public class ImprovisedDemolitions extends Tome {
    public ImprovisedDemolitions(Game game, UUID owner) {
        super(game, "Improvised Demolitions", "Study: Gain {R}. Create an Explosive Shot in your hand.", owner,
                (player, regular, knowledge) -> {
                    game.addKnowledge(player.getId(), new CounterMap<>(RED, 1), true);
                    game.putTo(player.getId(), new ExplosiveShot(game, player.getId()), Game.Zone.Hand);
                });
    }
}
