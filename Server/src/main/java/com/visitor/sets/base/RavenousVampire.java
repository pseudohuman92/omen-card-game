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
import com.visitor.sets.token.UnitToken;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.PURPLE;

/**
 * @author pseudo
 */
public class RavenousVampire extends Unit {

    public RavenousVampire(Game game, UUID owner) {
        super(game, "Ravenous Vampire",
                6, new CounterMap<>(PURPLE, 3), "Whenever this unit deals attack damage to your opponent, create 2 Bats.",
                6, 6,
                owner, Card.Keyword.Drain, Card.Keyword.Evasive);
        subtypes.add(CardSubtype.Vampire);
        subtypes.add(CardSubtype.Predator);
        triggering.addEventChecker(EventChecker.dealCombatDamageChecker(game, this,
                (c, tid, d) -> d.amount > 0 && tid.equals(game.getOpponentId(controller)),
                (c, tid, d) -> {
                    UnitToken.Bat_1_1(game, controller).resolve();
                    UnitToken.Bat_1_1(game, controller).resolve();
                }));
    }
}
