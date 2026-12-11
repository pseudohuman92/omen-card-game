package com.visitor.sets.set2;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Choice-based acquisition Tome; normal study grants exactly the selected knowledge. */
public class OccultSciences extends Tome {
    public OccultSciences(Game game, UUID owner) {
        super(game, "Occult Sciences", "Study: Gain {B} or {P}. Create a Forbidden Autopsy in your hand.", owner,
                (player, regular, knowledge) ->
                    game.putTo(player.getId(), new ForbiddenAutopsy(game, player.getId()), Game.Zone.Hand));
        this.knowledge = new CounterMap<>(BLUE, 1).add(PURPLE, 1);
    }
}
