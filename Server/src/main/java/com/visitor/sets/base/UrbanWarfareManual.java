package com.visitor.sets.base;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;

/** Generates a fresh infrastructure Asset directly in play, without playing it. */
public final class UrbanWarfareManual extends Tome {
    public UrbanWarfareManual(Game game, UUID owner) {
        super(game, "Urban Warfare Manual", "Study: Gain {R}. Create an Ammunition Cache.", owner,
                (player, regular, knowledge) -> {
                    game.addKnowledge(player.getId(), new CounterMap<>(RED, 1), true);
                    AmmunitionCache asset = new AmmunitionCache(game, player.getId());
                    game.putTo(player.getId(), asset, Game.Zone.Play);
                    asset.enterPlay();
                });
    }
}
