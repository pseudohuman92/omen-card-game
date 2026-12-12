package com.visitor.sets.set2;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.card.dsl.KnowledgeCost;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;
import static com.visitor.protocol.Types.Knowledge.GREEN;

/** Choice-based acquisition Tome; normal study grants exactly the selected knowledge. */
public class Bioinformatics extends Tome {
    public Bioinformatics(Game game, UUID owner) {
        super(game, "Bioinformatics", "Study: Gain {B} or {G}. Create a Directed Evolution in your hand.", owner,
                (player, regular, knowledge) ->
                    game.putTo(player.getId(), new DirectedEvolution(game, player.getId()), Game.Zone.Hand));
        this.knowledge = KnowledgeCost.of(BLUE, 1, GREEN, 1);
    }
}
