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

public final class RealityRejection extends Ritual {
    public RealityRejection(Game game, UUID owner) {
        super(game, "Reality Rejection", 5, new CounterMap<>(BLUE, 4),
                "Return target enemy unit to its controller's hand.\n6{B} - Purge that unit instead.", owner);
        playable.addTargetSingleUnit(Base.Zone.Both_Play, Predicates.isEnemyUnit(controller), id -> {
            if (game.getKnowledgeCount(controller, BLUE) >= 6) game.purge(id);
            else game.returnToHand(id);
        }, "Choose an enemy unit.", false);
    }
}
