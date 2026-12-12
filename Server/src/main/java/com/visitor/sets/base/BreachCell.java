/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.Card;

import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Unit;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.RED;

/**
 * @author pseudo
 */
public class BreachCell extends Unit {

    public BreachCell(Game game, UUID owner) {
        super(game, "Breach Cell",
                2, new CounterMap(RED, 1), "Whenever this unit attacks, deal 1 damage to your opponent.\nTransform: This unit deals attack damage to your opponent on two different turns. Transform into Veteran Breach Cell.",
                2, 2,
                owner);
        addIntrinsicKeyword(com.visitor.card.Card.Keyword.Transform, false);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Operative);
        addObserver(TypedObserver.onAttack(this, fact -> { com.visitor.helpers.Arraylist<Card> l = game.getAllCardsById(new com.visitor.helpers.Arraylist<>(fact.attackerIds())); return zone == Base.Zone.Play && l.hasOne(c-> c.getId().equals(getId())); }, fact -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));
        addObserver(TypedObserver.onDealCombatDamage(this, fact -> zone == Base.Zone.Play
                        && !getTransformProgress().isTransformed()
                        && game.getOpponentId(controller).equals(fact.targetId()) && fact.actualAmount() > 0, fact -> {
                    if (getTransformProgress().creditQualifiedTurn(game.currentGlobalTurn(), true)
                            && getTransformProgress().reached(2))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.BreachCell", "base.VeteranBreachCell"));
                }));

    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new VeteranBreachCell(game, controller);
    }

}
