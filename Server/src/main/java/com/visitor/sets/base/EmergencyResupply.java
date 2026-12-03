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

public final class EmergencyResupply extends Cantrip {
    public EmergencyResupply(Game game, UUID owner) {
        super(game, "Emergency Resupply", 2, new CounterMap<>(YELLOW, 1), "Draw a card.\nIf you control a unit with Shield, draw an additional card.", owner);
        playable.addResolveEffect(() -> {
            int cards = game.getAllFrom(controller, Base.Zone.Play,
                    target -> Predicates.isAllyUnit(controller).test(target)
                            && ((Card) target).getShield() > 0).isEmpty() ? 1 : 2;
            game.draw(controller, cards);
        });
    }
}
