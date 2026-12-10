/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.sets.token.UnitToken;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.PURPLE;

/**
 * @author pseudo
 */
public class Reanimator extends Asset {

    public Reanimator(Game game, UUID owner) {
        super(game, "Reanimation Chamber",
                2, new CounterMap<>(PURPLE, 2),
                "Whenever an allied unit without the Bat subtype dies, create a Bat and lose 1{H}.",
                owner);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,
                event -> {
                    Card c = (Card) event.data.get(0);
                    return zone == Base.Zone.Play
                            && c != null
                            && c.hasType(CardType.Unit)
                            && controller.equals(event.getControllerAtDeath())
                            && !c.hasSubtype(CardSubtype.Bat);
                },
                event -> {
                    UnitToken.Bat_1_1(game, controller).resolve();
                    game.loseHealth(controller, 1);
                }));
    }
}
