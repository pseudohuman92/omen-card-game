/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.PURPLE;

/**
 * @author pseudo
 */
public class Necropainter extends Unit {

    public Necropainter(Game game, UUID owner) {
        super(game, "Mortuary Artist",
                2, new CounterMap(PURPLE, 1),
                "Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.\nTransform: You sacrifice three allied units while this unit is in play. Transform into Soul Sculptor.",
                1, 1,
                owner);
        addIntrinsicKeyword(com.visitor.card.Card.Keyword.Transform, false);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Necromancer);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice,
                event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && ((com.visitor.card.Card) event.data.get(0)).controller.equals(controller)
                        && ((com.visitor.card.Card) event.data.get(0)).hasType(CardType.Unit),
                event -> {
                    getTransformProgress().creditEvent(1);
                    if (getTransformProgress().reached(3))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.Necropainter", "base.SoulPainter"));
                }));
        triggering.addEventChecker(EventChecker.deathChecker(game, this, c ->
        {
            if (Predicates.isUnit(c)) {
                game.loseHealth(game.getOpponentId(controller), 1);
                game.gainHealth(controller, 1);
            }
        }));
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new SoulPainter(game, controller);
    }

}
