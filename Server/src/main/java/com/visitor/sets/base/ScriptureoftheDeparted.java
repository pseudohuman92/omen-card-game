package com.visitor.sets.base;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Creates a fresh infrastructure Asset in play without playing it. */
public final class ScriptureoftheDeparted extends Tome {
    public ScriptureoftheDeparted(Game game, UUID owner) {
        super(game, "Scripture of the Departed", "Study: Gain {P}. Create a Bone Altar.", owner,
                (player, regular, knowledge) -> {
                    game.addKnowledge(player.getId(), new CounterMap<>(PURPLE, 1), true);
                    BoneAltar asset = new BoneAltar(game, player.getId());
                    game.putTo(player.getId(), asset, Game.Zone.Play);
                    asset.enterPlay();
                });
    }
}
