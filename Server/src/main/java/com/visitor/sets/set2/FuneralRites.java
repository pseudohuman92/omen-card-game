package com.visitor.sets.set2;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.card.dsl.KnowledgeCost;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** Choice-based acquisition Tome; normal study grants exactly the selected knowledge. */
public class FuneralRites extends Tome {
    public FuneralRites(Game game, UUID owner) {
        super(game, "Funeral Rites", "Study: Gain {P} or {Y}. Create a Fallen Guardian in your hand.", owner,
                (player, regular, knowledge) ->
                    game.putTo(player.getId(), new FallenGuardian(game, player.getId()), Game.Zone.Hand));
        this.knowledge = KnowledgeCost.of(PURPLE, 1, YELLOW, 1);
    }
}
