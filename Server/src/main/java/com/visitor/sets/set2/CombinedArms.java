package com.visitor.sets.set2;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** Choice-based acquisition Tome; normal study grants exactly the selected knowledge. */
public class CombinedArms extends Tome {
    public CombinedArms(Game game, UUID owner) {
        super(game, "Combined Arms", "Study: Gain {R} or {Y}. Create a Covering Fire in your hand.", owner,
                (player, regular, knowledge) ->
                    game.putTo(player.getId(), new CoveringFire(game, player.getId()), Game.Zone.Hand));
        this.knowledge = new CounterMap<>(RED, 1).add(YELLOW, 1);
    }
}
