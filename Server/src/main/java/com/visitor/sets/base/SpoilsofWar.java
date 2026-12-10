package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.*;
import com.visitor.card.properties.Targetable;
import com.visitor.card.containers.*;
import com.visitor.game.Event;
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
                "If your opponent lost {H} this turn, draw 2 cards.\n" +
                "{R}{R}{R} - If your opponent lost {H} this turn, draw 3 cards instead.", owner);
        playable.addResolveEffect(() -> {
            if (game.hasLostHealthThisTurn(game.getOpponentId(controller)))
                game.draw(controller, game.getKnowledgeCount(controller, RED) >= 3 ? 3 : 2);
        });
    }
}
