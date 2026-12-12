/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.RED;

/**
 * @author pseudo
 */
public class SalvageOrdnanceShop extends Asset {

    public SalvageOrdnanceShop(Game game, UUID owner) {
        super(game, "Salvage Ordnance Shop",
                5, new CounterMap<>(RED, 3),
                "At the start of your turn, create an Explosive Shot in your hand.",
                owner);
        addObserver(TypedObserver.onTurnStart(this, game, true, () -> game.draw(controller, new ExplosiveShot(game, controller))));
    }
}
