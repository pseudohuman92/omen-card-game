package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;

/** Permanent growth after allied Transform and a strict evolved-unit victory condition. */
public final class TheFinalEvolution extends Asset {
    public TheFinalEvolution(Game game, UUID owner) {
        super(game, "The Final Evolution", 4, new CounterMap<>(GREEN, 3),
                "Whenever an allied unit Transforms, give it +1{A}/+1{H}.\n" +
                "At the end of your turn, if you control at least three transformed units, each with at least 7{A} and 7{H}, you win the game.", owner);
        addObserver(TypedObserver.lifecycle(this, TypedFacts.CardTransformed.class, event -> zone == Base.Zone.Play && game.getCard(event.cardId()).zone == Base.Zone.Play
                        && game.getCard(event.cardId()).hasType(Card.CardType.Unit)
                        && controller.equals(event.before().controllerId()), event -> game.getCard(event.cardId()).addAttackAndHealth(1, 1, false)));
        addObserver(TypedObserver.on(this, TypedFacts.TurnEnded.class, event -> zone == Base.Zone.Play && event.isPlayersTurn(controller)
                        && qualifyingTransformedUnits() >= 3, event -> claimBattlefieldVictory(() ->
                        zone == Base.Zone.Play && qualifyingTransformedUnits() >= 3)));
    }

    private int qualifyingTransformedUnits() {
        return game.getAllFrom(controller, Base.Zone.Play, target ->
                target instanceof Card && ((Card) target).hasType(Card.CardType.Unit)
                        && ((Card) target).getTransformProgress().isTransformed()
                        && ((Card) target).getAttack() >= 7
                        && ((Card) target).getHealth() >= 7).size();
    }
}
