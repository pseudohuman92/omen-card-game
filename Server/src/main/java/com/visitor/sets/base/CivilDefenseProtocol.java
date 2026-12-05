package com.visitor.sets.base;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** Generates a fresh infrastructure Asset directly in play, without playing it. */
public final class CivilDefenseProtocol extends Tome {
    public CivilDefenseProtocol(Game game, UUID owner) {
        super(game, "Civil Defense Protocol", "Study: Gain {Y}. Create a Shield Station.", owner,
                (player, regular, knowledge) -> {
                    game.addKnowledge(player.getId(), new CounterMap<>(YELLOW, 1), true);
                    ShieldStation asset = new ShieldStation(game, player.getId());
                    game.putTo(player.getId(), asset, Game.Zone.Play);
                    asset.enterPlay();
                });
    }
}
