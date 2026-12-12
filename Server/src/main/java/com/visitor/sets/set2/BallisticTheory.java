package com.visitor.sets.set2;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.card.dsl.KnowledgeCost;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.*;

/** Approved acquisition Tome: creation is neither a draw nor a play. */
public final class BallisticTheory extends Tome {
    public BallisticTheory(Game game, UUID owner) {
        super(game, "Ballistic Theory", "Study: Gain {B} or {R}. Create a Precision Detonation in your hand.", owner,
                (player, regular, knowledge) -> {
                    game.putTo(player.getId(), new PrecisionDetonation(game, player.getId()), Game.Zone.Hand);
                });
        this.knowledge = KnowledgeCost.of(BLUE, 1, RED, 1);
    }
}
