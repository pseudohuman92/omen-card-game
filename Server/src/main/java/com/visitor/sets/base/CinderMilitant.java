/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.RED;

/**
 * @author pseudo
 */
public class CinderMilitant extends Unit {

    public CinderMilitant(Game game, UUID owner) {
        super(game, "Cinder Militant",
                1, new CounterMap(RED, 1), "When this unit dies, deal 1 damage to your opponent.",
                1, 1,
                owner, Blitz);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Soldier);
        addObserver(TypedObserver.onSelfDeath(this, () -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));
    }
}
