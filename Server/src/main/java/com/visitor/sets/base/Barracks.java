/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.types.Asset;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.RED;

/**
 * @author pseudo
 */
public class Barracks extends Asset {

    public Barracks(Game game, UUID owner) {
        super(game, "Barracks",
                3, new CounterMap<>(RED, 1),
                "At the end of your turn, if you declared an attack with at least two allied units this turn, create a Stormtrooper.",
                owner);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
                event -> zone == Base.Zone.Play && event.playersTurnEnd(controller)
                        && game.getMaxAttackDeclarationSizeThisTurn(controller) >= 2,
                event -> new Stormtrooper(game, controller).resolve()));
    }
}
