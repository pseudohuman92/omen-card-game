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
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.sets.token.UnitToken;

import java.util.UUID;

import static com.visitor.helpers.Predicates.isUnit;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/**
 * @author pseudo
 */
public class Ressurrector extends Unit {

    public Ressurrector(Game game, UUID owner) {
        super(game, "Mortuary Reanimator",
                5, new CounterMap<>(PURPLE, 3),
                "Whenever an allied non-Zombie unit dies, if it has more than 0{H}, create a Zombie.",
                1, 8,
                owner, Card.Keyword.Deadly);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Necromancer);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,
                event -> {
                    Card dead = (Card) event.data.get(0);
                    return (zone == Base.Zone.Play || dead == this)
                            && dead != null
                            && isUnit(dead)
                            && controller.equals(event.getControllerAtDeath())
                            && !dead.hasSubtype(CardSubtype.Zombie)
                            && event.getHealthAtDeath() > 0;
                },
                event -> UnitToken.Zombie_2_2(game, controller).resolve()));
    }
}
