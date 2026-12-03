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

public final class RegenerativeChamber extends Asset {
    private boolean usedThisTurn;
    public RegenerativeChamber(Game game, UUID owner) {
        super(game, "Regenerative Chamber", 3, new CounterMap<>(GREEN, 2), "The first time each turn an allied unit survives damage, heal 2 damage from it.\n" +
                "{G}{G}{G} - Give that unit +1{A}/+1{H}.", owner);

        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this,
                () -> usedThisTurn = false));
        triggering.addEventChecker(EventChecker.damageChecker(game, this,
                (source, target, damage) -> {
                    Card unit = game.getCard(target);
                    return zone == Base.Zone.Play && !usedThisTurn && damage.amount > 0
                            && unit != null && unit.zone == Base.Zone.Play
                            && unit.hasType(CardType.Unit) && unit.controller.equals(controller)
                            && unit.getHealth() > 0;
                }, (source, target, damage) -> {
                    usedThisTurn = true;
                    Card unit = game.getCard(target);
                    unit.heal(2);
                    if (game.getKnowledgeCount(controller, GREEN) >= 3)
                        unit.addAttackAndHealth(1, 1, false);
                }));
    }

    @Override public void leavePlay() { usedThisTurn = false; super.leavePlay(); }
}
