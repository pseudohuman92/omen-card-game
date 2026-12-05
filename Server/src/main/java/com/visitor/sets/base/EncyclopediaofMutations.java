package com.visitor.sets.base;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;

/** Approved acquisition Tome; creation is not a draw or a play. */
public class EncyclopediaofMutations extends Tome {
    public EncyclopediaofMutations(Game game, UUID owner) {
        super(game, "Encyclopedia of Mutations", "Study: Gain {G}. Create a Mutagenic Serum in your hand.", owner,
                (player, regular, knowledge) -> {
                    game.addKnowledge(player.getId(), new CounterMap<>(GREEN, 1), true);
                    game.putTo(player.getId(), new ExperimentalSerum(game, player.getId()), Game.Zone.Hand);
                });
    }
}
