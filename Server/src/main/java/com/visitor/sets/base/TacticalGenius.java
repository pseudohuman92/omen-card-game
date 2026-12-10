/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.RED;

/**
 * @author pseudo
 */
public class TacticalGenius extends Unit {
    public TacticalGenius(Game game, UUID owner) {
        super(game, "Field Tactician",
                2, new CounterMap(RED, 1),
                "When this unit enters play, each allied unit gains +1{A}/+0{H} and Blitz until end of turn.\nTransform: You declare an attack with at least three allied units on two different turns while this unit is in play. Transform into War Strategist.",
                1, 1,
                owner);
        addIntrinsicKeyword(com.visitor.card.Card.Keyword.Transform, false);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Strategist);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Attack,
                event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && ((com.visitor.helpers.Arraylist<?>) event.data.get(0)).stream()
                                .filter(value -> value instanceof Card && ((Card) value).controller.equals(controller))
                                .count() >= 3,
                event -> {
                    if (getTransformProgress().creditQualifiedTurn(game.currentGlobalTurn(), true)
                            && getTransformProgress().reached(2))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.TacticalGenius", "base.WarStrategist"));
                }));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> zone == Base.Zone.Play && event.data.get(0) == this,
                event -> game.getAllFrom(controller, Base.Zone.Play, Predicates.isAllyUnit(controller)).forEach(c -> {
                    game.addAttackAndHealth(c.getId(), 1, 0, true);
                    game.addCombatAbility(c.getId(), Blitz, true);
                })));
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new WarStrategist(game, controller);
    }

}
