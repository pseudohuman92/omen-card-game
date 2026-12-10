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

import static com.visitor.protocol.Types.Knowledge.RED;

/**
 * @author pseudo
 */
public class HitTeam extends Unit {

    public HitTeam(Game game, UUID owner) {
        super(game, "Hit Team",
                2, new CounterMap(RED, 1), "Whenever this unit attacks, deal 1 damage to your opponent.\nTransform: This unit deals attack damage to your opponent on two different turns. Transform into Veteran Hit Team.",
                2, 2,
                owner);
        addIntrinsicKeyword(com.visitor.card.Card.Keyword.Transform, false);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Operative);
        triggering.addEventChecker(EventChecker.attackChecker(game, this,
                l -> zone == Base.Zone.Play && l.hasOne(c-> c.getId().equals(getId())),
                l -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));
        triggering.addEventChecker(EventChecker.dealCombatDamageChecker(game, this,
                (source, targetId, damage) -> zone == Base.Zone.Play
                        && !getTransformProgress().isTransformed()
                        && game.getOpponentId(controller).equals(targetId) && damage.amount > 0,
                (source, targetId, damage) -> {
                    if (getTransformProgress().creditQualifiedTurn(game.currentGlobalTurn(), true)
                            && getTransformProgress().reached(2))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.HitTeam", "base.VeteranHitTeam"));
                }));

    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new VeteranHitTeam(game, controller);
    }

}
