package com.visitor.sets.base;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** Approved acquisition Tome; creation is not a draw or a play. */
public class ProtectiveEngineering extends Tome {
    public ProtectiveEngineering(Game game, UUID owner) {
        super(game, "Protective Engineering", "Study: Gain {Y}. Create a Shield Technician in your hand.", owner,
                (player, regular, knowledge) -> {
                    game.addKnowledge(player.getId(), new CounterMap<>(YELLOW, 1), true);
                    game.putTo(player.getId(), new ShieldTechnician(game, player.getId()), Game.Zone.Hand);
                });
    }
}
