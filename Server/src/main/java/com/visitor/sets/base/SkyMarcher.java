/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.properties.Damagable;
import com.visitor.card.types.Unit;
import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.helpers.HelperFunctions.runIf;
import static com.visitor.protocol.Types.Knowledge.RED;

/**
 * @author pseudo
 */
public class SkyMarcher extends Unit {

    public SkyMarcher(Game game, UUID owner) {
        super(game, "Sky Marcher",
                4, new CounterMap(RED, 3),
                "Whenever this unit deals attack damage to a player, gain that much essence this turn.",
                3, 5,
                owner, Card.Keyword.Evasive);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Soldier);
        triggering.addEventChecker(EventChecker.dealCombatDamageChecker(game, this, (c, tid, d) -> game.isPlayer(tid), (c, tid, d) ->  game.addEnergy(controller, d.amount, true)));
    }
}
