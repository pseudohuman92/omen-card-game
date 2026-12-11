package com.visitor.sets.base;

import com.visitor.game.events.TypedObserver;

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

public final class RegenerativeChamber extends Asset {
    public RegenerativeChamber(Game game, UUID owner) {
        super(game, "Regenerative Chamber", 3, new CounterMap<>(GREEN, 2),
                "Whenever an allied unit survives damage, heal 1{H} from it.\n" +
                "{G}{G}{G} - Give that unit +1{A}/+0{H}.", owner);

        addObserver(TypedObserver.onDamage(this, fact -> {
                    Card unit = game.getCard(fact.targetId());
                    return zone == Base.Zone.Play && fact.actualAmount() > 0
                            && unit != null && unit.zone == Base.Zone.Play
                            && unit.hasType(CardType.Unit) && unit.controller.equals(controller)
                            && unit.getHealth() > 0;
                }, fact -> {
                    Card unit = game.getCard(fact.targetId());
                    if (unit == null || unit.zone != Base.Zone.Play) return;
                    unit.heal(1);
                    if (game.getKnowledgeCount(controller, GREEN) >= 3)
                        unit.addAttackAndHealth(1, 0, false);
                }));
    }
}
