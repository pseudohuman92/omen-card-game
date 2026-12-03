/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.card.Card.Keyword.Evasive;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/**
 * @author pseudo
 */
public class Drone extends Unit {

    public Drone(Game game, UUID owner) {
        super(game, "Drone",
                2, new CounterMap(YELLOW, 1),
                "",
                2, 1,
                owner, Evasive);
        subtypes.add(CardSubtype.Machine);
        subtypes.add(CardSubtype.Scout);
        addShield(1, false);
    }
}
