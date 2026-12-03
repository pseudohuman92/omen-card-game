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
        super(game, "Defense Network", 3, new CounterMap<>(YELLOW, 2), "At the start of your turn, give an allied unit 1{S}.", owner);
        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, true, () -> {
            if (zone != Base.Zone.Play || game.getAllFrom(controller, Base.Zone.Play,
                    Predicates.isAllyUnit(controller)).isEmpty()) return;
            UUID chosen = game.selectFromZone(controller, Base.Zone.Play, Predicates.isAllyUnit(controller),
                    1, 1, "Choose an allied unit to gain Shield 1.").get(0);
            Card target = game.getCard(chosen);
            if (target != null && target.zone == Base.Zone.Play) target.addShield(1, false);
        }));
    }
}
