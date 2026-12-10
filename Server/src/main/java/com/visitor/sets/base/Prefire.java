/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.RED;

/**
 * @author pseudo
 */
public class Prefire extends Asset {

    public Prefire(Game game, UUID owner) {
        super(game, "Incendiary Doctrine",
                3, new CounterMap<>(RED, 1),
                "Whenever an allied unit attacks, deal 1 damage to your opponent.",
                owner);
        triggering.addEventChecker(EventChecker.attackChecker(game, this,
                attackers -> zone == Base.Zone.Play && attackers.stream().anyMatch(c -> controller.equals(c.controller)),
                attackers -> {
                    for (Card attacker : attackers) {
                        if (controller.equals(attacker.controller)) {
                            game.dealDamage(getId(), game.getOpponentId(controller), 1);
                        }
                    }
                }));
    }
}
