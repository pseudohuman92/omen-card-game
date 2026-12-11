package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;

/** Rewards allied permanent Attack development and the first allied Transform each turn. */
public final class EvolutionaryOverseer extends Unit {
    public EvolutionaryOverseer(Game game, UUID owner) {
        super(game, "Evolutionary Overseer", 3, new CounterMap<>(GREEN, 2),
                "Whenever another allied unit gains permanent Attack, heal 1{H} from it.\n" +
                "The first time each turn another allied unit Transforms, draw a card.", 2, 4, 0, owner);
        com.visitor.sets.MulticolorEffects.registerOncePerTurnReset(game, this);
        subtypes.add(CardSubtype.Mutant);
        subtypes.add(CardSubtype.Scientist);
        addObserver(TypedObserver.lifecycle(this, TypedFacts.PermanentAttackGained.class, event -> zone == Base.Zone.Play && !event.targetCardId().equals(getId())
                        && game.getCard(event.targetCardId()).zone == Base.Zone.Play
                        && game.getCard(event.targetCardId()).hasType(Card.CardType.Unit)
                        && controller.equals(event.targetControllerId()), event -> game.getCard(event.targetCardId()).heal(1)));
        addObserver(TypedObserver.lifecycle(this, TypedFacts.CardTransformed.class, event -> zone == Base.Zone.Play && com.visitor.sets.MulticolorEffects.canClaimOncePerTurn(game, this)
                        && !event.cardId().equals(getId())
                        && game.getCard(event.cardId()).zone == Base.Zone.Play
                        && game.getCard(event.cardId()).hasType(Card.CardType.Unit)
                        && controller.equals(event.before().controllerId()), event -> {
                    com.visitor.sets.MulticolorEffects.claimOncePerTurn(game, this);
                    game.draw(controller, 1);
                }));
    }
}
