/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.card.Card.Keyword.Vigilance;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/**
 * @author pseudo
 */
public class GuardianDrone extends Unit {

    public GuardianDrone(Game game, UUID owner) {
        super(game, "Guardian Drone",
                3, new CounterMap(YELLOW, 1),
                "",
                2, 2, 2,
                owner);
        subtypes.add(CardSubtype.Machine);
        subtypes.add(CardSubtype.Guardian);
        addIntrinsicPrintedKeyword(Keyword.Mobilize, 1);
    }
}
