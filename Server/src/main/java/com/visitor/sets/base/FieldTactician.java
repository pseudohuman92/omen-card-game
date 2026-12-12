/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Unit;
import com.visitor.card.Card;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.RED;

/**
 * @author pseudo
 */
public class FieldTactician extends Unit {
    public FieldTactician(Game game, UUID owner) {
        super(game, "Field Tactician",
                2, new CounterMap(RED, 1),
                "When this unit enters play, each allied unit gains +1{A}/+0{H} and Blitz until end of turn.\nTransform: You declare an attack with at least three allied units on two different turns while this unit is in play. Transform into War Strategist.",
                1, 1,
                owner);
        addIntrinsicKeyword(com.visitor.card.Card.Keyword.Transform, false);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Strategist);
        addObserver(TypedObserver.on(this, TypedFacts.AttackersDeclared.class, event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && event.attackerIds().stream().map(game::getCard)
                                .filter(value -> value instanceof Card && ((Card) value).controller.equals(controller))
                                .count() >= 3, event -> {
                    if (getTransformProgress().creditQualifiedTurn(game.currentGlobalTurn(), true)
                            && getTransformProgress().reached(2))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.FieldTactician", "base.WarStrategist"));
                }));
        addObserver(TypedObserver.on(this, TypedFacts.CardEnteredPlay.class, event -> zone == Base.Zone.Play && event.cardId().equals(getId()), event -> game.getAllFrom(controller, Base.Zone.Play, Predicates.isAllyUnit(controller)).forEach(c -> {
                    game.addAttackAndHealth(c.getId(), 1, 0, true);
                    game.addCombatAbility(c.getId(), Blitz, true);
                })));
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new WarStrategist(game, controller);
    }

}
