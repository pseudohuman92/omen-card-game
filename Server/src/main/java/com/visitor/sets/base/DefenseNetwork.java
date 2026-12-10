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

public final class DefenseNetwork extends Asset {
    public DefenseNetwork(Game game, UUID owner) {
        super(game, "Defense Network", 3, new CounterMap<>(YELLOW, 2),
                "At the end of your turn, Mobilize 1.\n{Y}{Y}{Y}{Y} - Mobilize 2 instead.", owner);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
                event -> zone == Base.Zone.Play && event.playersTurnEnd(controller),
                event -> game.mobilize(controller, getId(),
                        game.getKnowledgeCount(controller, YELLOW) >= 4 ? 2 : 1)));
    }
}
