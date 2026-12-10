/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.properties.Damagable;
import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.*;

/**
 * @author pseudo
 */
public class Assassin extends Unit {

    public Assassin(Game game, UUID owner) {
        super(game, "Assassin",
                1, new CounterMap(PURPLE, 1),
                "Transform: Two enemy units are killed in combat by allied units with Deadly while this unit is in play. Transform into Deathbringer.",
                1, 1,
                owner, Card.Keyword.Deadly);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Assassin);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,
                event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && ((Card) event.data.get(0)).hasType(CardType.Unit)
                        && !controller.equals(event.getControllerAtDeath() != null
                                ? event.getControllerAtDeath() : ((Card) event.data.get(0)).controller)
                        && event.getCombatKillerId() != null
                        && game.getCard(event.getCombatKillerId()) != null
                        && game.getCard(event.getCombatKillerId()).controller.equals(controller)
                        && (event.didCombatKillerHaveDeadly()
                                || game.getCard(event.getCombatKillerId()).hasKeyword(Card.Keyword.Deadly)),
                event -> {
                    getTransformProgress().creditEvent(1);
                    if (getTransformProgress().reached(2))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.Assassin", "base.Deathbringer"));
                }));
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new Deathbringer(game, controller);
    }

}
