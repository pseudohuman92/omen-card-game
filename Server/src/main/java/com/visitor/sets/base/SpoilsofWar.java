package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.*;
import com.visitor.card.properties.Targetable;
import com.visitor.card.containers.*;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.*;
import com.visitor.protocol.Types;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.game.IllegalGameActionException.require;

public final class SpoilsofWar extends Ritual {
    public SpoilsofWar(Game game, UUID owner) {
        super(game, "Spoils of War", 3, new CounterMap<>(RED, 2),
                "Reveal the top 2 cards of your deck. Until end of turn, you may play them. At the end of your turn, purge any of those cards not played this way.\n" +
                "{R}{R}{R} - If your opponent lost {H} this turn, reveal the top 3 cards instead.", owner);
        playable.addResolveEffect(() -> {
            int count = (game.getKnowledgeCount(controller, RED) >= 3
                    && game.hasLostHealthThisTurn(game.getOpponentId(controller))) ? 3 : 2;
            game.impulseRevealTop(controller, count);
        });
    }
}
