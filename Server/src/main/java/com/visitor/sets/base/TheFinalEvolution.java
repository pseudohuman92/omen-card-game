package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Queries;
import com.visitor.card.dsl.VictoryHooks;
import com.visitor.card.types.Asset;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;

import java.util.UUID;

/** Permanent growth after allied Transform and a strict evolved-unit victory condition. */
public final class TheFinalEvolution extends Asset {
    public TheFinalEvolution(Game game, UUID owner) {
        super(game, "The Final Evolution", 4, KnowledgeCost.green(3),
                "Whenever an allied unit Transforms, give it +1{A}/+1{H}.\n" +
                "At the end of your turn, if you control at least three transformed units, each with at least 5{A} and 5{H}, you win the game.", owner);
        addObserver(TypedObserver.lifecycle(this, TypedFacts.CardTransformed.class,
                event -> zone == Base.Zone.Play
                        && game.getCard(event.cardId()).zone == Base.Zone.Play
                        && game.getCard(event.cardId()).hasType(Card.CardType.Unit)
                        && controller.equals(event.before().controllerId()),
                event -> game.getCard(event.cardId()).addAttackAndHealth(1, 1, false)));
        VictoryHooks.atEndOfMyTurn(this, () -> qualifyingTransformedUnits() >= 3);
    }

    private int qualifyingTransformedUnits() {
        return (int) Queries.allyUnits(game, this).stream()
                .filter(c -> c.getTransformProgress().isTransformed() && c.getAttack() >= 5 && c.getHealth() >= 5)
                .count();
    }
}
