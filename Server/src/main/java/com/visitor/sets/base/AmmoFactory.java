/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.types.Asset;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.RED;

/**
 * @author pseudo
 */
public class AmmoFactory extends Asset {

    public AmmoFactory(Game game, UUID owner) {
        super(game, "Ammo Factory",
                5, new CounterMap<>(RED, 3),
                "At the start of your turn, create an Explosive Shot in your hand.",
                owner);
        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, true,
                () -> game.draw(controller, new ExplosiveShot(game, controller))));
    }
}
