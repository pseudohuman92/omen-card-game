/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;


import com.visitor.card.Card;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.card.containers.ActivatedAbility;

import java.util.UUID;

import static com.visitor.card.Card.Keyword.Defender;
import static com.visitor.game.parts.Base.Zone.Both_Play;
import static com.visitor.helpers.Predicates.and;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/**
 * @author pseudo
 */
public class Fortress extends Unit {

    public Fortress(Game game, UUID owner) {
        super(game, "Fortress",
                5, new CounterMap(YELLOW, 3), "{Use}: Target allied unit gains 2{S}.",
                0, 5,
                owner, Defender);
        subtypes.add(CardSubtype.Machine);
        subtypes.add(CardSubtype.Defender);
        addShield(5, false);
        addKeyword(Keyword.Transform, false);
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 0, text).setDepleting()
                .addTargeting(Both_Play, Predicates.isAllyUnit(controller), 1, 1, "Choose a unit to add Shield 2", t -> {
                    game.addShield(t, 2, false);
                    Card target = game.getCard(t);
                    if (zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                            && target != null && target.zone == Base.Zone.Play
                            && target != this && target.controller.equals(controller)) {
                        getTransformProgress().creditEvent(2);
                        if (getTransformProgress().reached(6))
                            game.enqueuePendingTransform(new PendingTransform(this,
                                    "base.Fortress", "base.Citadel"));
                    }
                }, false));
    }

    @Override public Card createTransformDestination() {
        return new Citadel(game, controller);
    }
}
