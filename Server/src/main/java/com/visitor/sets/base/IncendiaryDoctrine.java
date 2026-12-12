/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.RED;

/**
 * @author pseudo
 */
public class IncendiaryDoctrine extends Asset {

    public IncendiaryDoctrine(Game game, UUID owner) {
        super(game, "Incendiary Doctrine",
                3, new CounterMap<>(RED, 1),
                "Whenever an allied unit attacks, deal 1 damage to your opponent.",
                owner);
        addObserver(TypedObserver.onAttack(this, fact -> { com.visitor.helpers.Arraylist<Card> attackers = game.getAllCardsById(new com.visitor.helpers.Arraylist<>(fact.attackerIds())); return zone == Base.Zone.Play && attackers.stream().anyMatch(c -> controller.equals(c.controller)); }, fact -> { com.visitor.helpers.Arraylist<Card> attackers = game.getAllCardsById(new com.visitor.helpers.Arraylist<>(fact.attackerIds())); for (Card attacker : attackers) {
                        if (controller.equals(attacker.controller)) {
                            game.dealDamage(getId(), game.getOpponentId(controller), 1);
                        }
                    } }));
    }
}
