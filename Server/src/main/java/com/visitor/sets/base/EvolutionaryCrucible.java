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

public final class EvolutionaryCrucible extends Asset {
    public EvolutionaryCrucible(Game game, UUID owner) {
        super(game, "Evolutionary Crucible", 4, new CounterMap<>(GREEN, 3), "At the end of your turn, if you control a unit with greater Attack than its printed Attack, draw a card.", owner);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
                event -> zone == Base.Zone.Play && event.playersTurnEnd(controller)
                        && !game.getAllFrom(controller, Base.Zone.Play,
                        target -> target instanceof Card && ((Card) target).hasType(CardType.Unit)
                                && ((Card) target).getAttack() > ((Card) target).damagable.getPrintedAttack()).isEmpty(),
                event -> game.draw(controller, 1)));
    }
}
