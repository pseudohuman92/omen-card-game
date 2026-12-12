package com.visitor.sets.set2;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.card.dsl.KnowledgeCost;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** Choice-based acquisition Tome; normal study grants exactly the selected knowledge. */
public class BiologicalFortification extends Tome {
    public BiologicalFortification(Game game, UUID owner) {
        super(game, "Biological Fortification", "Study: Gain {G} or {Y}. Create a Reinforced Tissue in your hand.", owner,
                (player, regular, knowledge) ->
                    game.putTo(player.getId(), new ReinforcedTissue(game, player.getId()), Game.Zone.Hand));
        this.knowledge = KnowledgeCost.of(GREEN, 1, YELLOW, 1);
    }
}
