/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.RED;

/**
 * @author pseudo
 */
public class BlitzRobbers extends Unit {

    public BlitzRobbers(Game game, UUID owner) {
        super(game, "Blitz Robbers",
                1, new CounterMap(RED, 2), "Fast.\nWhen this unit deals attack damage to a player, draw a card.\nTransform: This unit has dealt a total of at least 3 attack damage to your opponent. Transform into Notorious Raiders.",
                1, 1,
                owner, Blitz);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Robber);
        playable.setFast();
        addKeyword(Keyword.Transform, false);
        triggering.addEventChecker(EventChecker.dealCombatDamageChecker(game, this, (c, tid, d) -> game.isPlayer(tid), (c, tid, d) -> game.draw(controller, 1)));
        triggering.addEventChecker(EventChecker.dealCombatDamageChecker(game, this,
                (source, target, damage) -> zone == Base.Zone.Play
                        && !getTransformProgress().isTransformed()
                        && game.getOpponentId(controller).equals(target) && damage.amount > 0,
                (source, target, damage) -> {
                    getTransformProgress().creditEvent(damage.amount);
                    if (getTransformProgress().reached(3))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.BlitzRobbers", "base.NotoriousRaiders"));
                }));
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new NotoriousRaiders(game, controller);
    }

}
