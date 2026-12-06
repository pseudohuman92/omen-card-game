/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.properties.Damagable;
import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.*;

/**
 * @author pseudo
 */
public class Assassin extends Unit {

    public Assassin(Game game, UUID owner) {
        super(game, "Assassin",
                1, new CounterMap(PURPLE, 1),
                "",
                1, 1,
                owner, Card.Keyword.Deadly);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Assassin);
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new Deathbringer(game, controller);
    }

}
