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

public final class EmergencyResupply extends Cantrip {
    public EmergencyResupply(Game game, UUID owner) {
        super(game, "Emergency Resupply", 2, new CounterMap<>(YELLOW, 1),
                "Mobilize 1. Draw a card.\nIf an allied unit's Shield absorbed damage this turn, draw an additional card.", owner);
        playable.addResolveEffect(() -> {
            game.mobilize(controller, getId(), 1);
            int cards = game.hasShieldAbsorbedThisTurn(controller) ? 2 : 1;
            game.draw(controller, cards);
        });
    }
}
