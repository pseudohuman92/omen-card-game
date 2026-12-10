/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.YELLOW;

/**
 * @author pseudo
 */
public class ShieldBarrage extends Cantrip {

    private int shieldAmount = 0;

    public ShieldBarrage(Game game, UUID owner) {
        super(game, "Barrier Discharge",
                1, new CounterMap(YELLOW, 1),
                "Remove all current shields from target allied unit. Deal damage to target enemy unit equal to the number of shields removed this way.",
                owner);
        playable.addPlay(withCost -> shieldAmount = 0);
        playable.addTargetSingleUnit(Base.Zone.Play, Predicates.isAllyUnit(controller), t -> {
            shieldAmount = 0;
            com.visitor.card.Card ally = game.getCard(t);
            if (ally != null && ally.zone == Base.Zone.Play) {
                shieldAmount = ally.getShields();
                if (shieldAmount > 0) ally.removeShields(shieldAmount);
            }
        }, "Remove all shields from ally unit.", false);
        playable.addTargetSingleUnit(Base.Zone.Both_Play, Predicates.isEnemyUnit(controller),
                t -> {
                    if (shieldAmount > 0) game.dealDamage(getId(), t, shieldAmount);
                }, "Choose an enemy unit.", false);
    }
}
