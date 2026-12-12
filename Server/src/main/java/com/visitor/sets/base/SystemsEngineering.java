package com.visitor.sets.base;/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/**
 * @author pseudo
 */
public class SystemsEngineering extends Tome {

    public SystemsEngineering(Game game, UUID owner) {
        super(game, "Systems Engineering", "Study: Gain {B}{Y}.", owner, new CounterMap<>(BLUE, 1).add(YELLOW, 1));
    }

}
