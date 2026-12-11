package com.visitor.sets.set2;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Choice-based acquisition Tome; normal study grants exactly the selected knowledge. */
public class Necrobiology extends Tome {
    public Necrobiology(Game game, UUID owner) {
        super(game, "Necrobiology", "Study: Gain {G} or {P}. Create a Recycled Biomass in your hand.", owner,
                (player, regular, knowledge) ->
                    game.putTo(player.getId(), new RecycledBiomass(game, player.getId()), Game.Zone.Hand));
        this.knowledge = new CounterMap<>(GREEN, 1).add(PURPLE, 1);
    }
}
