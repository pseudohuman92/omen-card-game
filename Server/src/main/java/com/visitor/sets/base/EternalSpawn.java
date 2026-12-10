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

import static com.visitor.protocol.Types.Knowledge.*;

/**
 * @author pseudo
 */
public class EternalSpawn extends Unit {

    public EternalSpawn(Game game, UUID owner) {
        super(game, "Deathless Spawn",
                2, new CounterMap<>(PURPLE, 2), "When this unit dies, Forecast 1. Create a copy of it in your hand.",
                2, 2,
                owner, Card.Keyword.Decay);
        subtypes.add(CardSubtype.Undead);
        subtypes.add(CardSubtype.Spawn);
        triggering.addEventChecker(EventChecker.selfDeathChecker(game, this, () -> {
            game.forecast(controller, 1);
            game.draw(controller, new EternalSpawn(game, controller));
        }));
    }
}
