package com.visitor.sets.base;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.*;

/** Approved acquisition Tome: creation is neither a draw nor a play. */
public final class TheForbiddenTestament extends Tome {
    public TheForbiddenTestament(Game game, UUID owner) {
        super(game, "The Forbidden Testament", "Study: Gain {P}. Create an Infernal Contract in your hand.", owner,
                (player, regular, knowledge) -> {
                    game.addKnowledge(player.getId(), new CounterMap<>(PURPLE, 1), true);
                    game.putTo(player.getId(), new InfernalContract(game, player.getId()), Game.Zone.Hand);
                });
    }
}
