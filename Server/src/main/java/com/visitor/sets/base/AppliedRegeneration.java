package com.visitor.sets.base;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;

/** Generates a fresh infrastructure Asset directly in play, without playing it. */
public final class AppliedRegeneration extends Tome {
    public AppliedRegeneration(Game game, UUID owner) {
        super(game, "Applied Regeneration", "Study: Gain {G}. Create an Incubation Pod.", owner,
                (player, regular, knowledge) -> {
                    game.addKnowledge(player.getId(), new CounterMap<>(GREEN, 1), true);
                    IncubationPod asset = new IncubationPod(game, player.getId());
                    game.putTo(player.getId(), asset, Game.Zone.Play);
                    asset.enterPlay();
                });
    }
}
