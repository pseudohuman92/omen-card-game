package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.PURPLE;

public final class SoulForeclosure extends Cantrip {
    public SoulForeclosure(Game game, UUID owner) {
        super(game, "Soul Foreclosure", 1, new CounterMap<>(PURPLE, 1),
                "Purge up to 3 target cards from any discard piles. Heal 1{H} from you for each card purged this way.", owner);
        playable.addTargetMultipleCards(Base.Zone.Both_Discard_Pile,
                t -> true,
                0,
                3,
                "Choose up to 3 cards from any discard piles to purge.",
                id -> {
                    Card target = game.getCard(id);
                    if (target != null && target.zone == Base.Zone.Discard_Pile) {
                        game.purge(id);
                        game.gainHealth(controller, 1);
                    }
                }, false);
    }
}
