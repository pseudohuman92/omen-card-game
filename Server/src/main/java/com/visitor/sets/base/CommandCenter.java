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

public final class CommandCenter extends Asset {
    private boolean usedThisTurn;
    public CommandCenter(Game game, UUID owner) {
        super(game, "Command Center", 4, new CounterMap<>(YELLOW, 3), "The first time each turn an allied unit with Shield is dealt damage, draw a card.", owner);

        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this,
                () -> usedThisTurn = false));
        triggering.addEventChecker(EventChecker.damageChecker(game, this,
                (source, target, damage) -> {
                    Card unit = game.getCard(target);
                    return zone == Base.Zone.Play && !usedThisTurn && damage.amount > 0
                            && damage.shieldedBefore && unit != null
                            && unit.hasType(CardType.Unit) && unit.controller.equals(controller);
                }, (source, target, damage) -> {
                    usedThisTurn = true;
                    game.draw(controller, 1);
                }));
    }

    @Override public void leavePlay() { usedThisTurn = false; super.leavePlay(); }
}
