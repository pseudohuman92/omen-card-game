/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Unit;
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
        super(game, "Shock Raiders",
                1, new CounterMap(RED, 2), "Whenever this unit deals attack damage to a player, draw a card.\nTransform: This unit has dealt a total of at least 3 attack damage to your opponent. Transform into Notorious Raiders.",
                1, 1,
                owner, Blitz);
        addIntrinsicKeyword(com.visitor.card.Card.Keyword.Transform, false);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Robber);
        playable.setFast();
        addObserver(TypedObserver.onDealCombatDamage(this, fact -> game.isPlayer(fact.targetId()) && fact.actualAmount() > 0, fact -> game.draw(controller, 1)));
        addObserver(TypedObserver.onDealCombatDamage(this, fact -> zone == Base.Zone.Play
                        && !getTransformProgress().isTransformed()
                        && game.getOpponentId(controller).equals(fact.targetId()) && fact.actualAmount() > 0, fact -> {
                    getTransformProgress().creditEvent(fact.actualAmount());
                    if (getTransformProgress().reached(3))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.BlitzRobbers", "base.NotoriousRaiders"));
                }));
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new NotoriousRaiders(game, controller);
    }

}
