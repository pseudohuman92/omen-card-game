package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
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
        com.visitor.sets.MulticolorEffects.registerOncePerTurnReset(game, this, triggering);
        subtypes.add(CardSubtype.Mutant);
        subtypes.add(CardSubtype.Scientist);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Permanent_Attack_Gained,
                event -> zone == Base.Zone.Play && event.data.get(0) instanceof Card
                        && event.data.get(0) != this
                        && ((Card) event.data.get(0)).zone == Base.Zone.Play
                        && ((Card) event.data.get(0)).hasType(Card.CardType.Unit)
                        && controller.equals(((Card) event.data.get(0)).controller),
                event -> ((Card) event.data.get(0)).heal(1)));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Transform,
                event -> zone == Base.Zone.Play && com.visitor.sets.MulticolorEffects.canClaimOncePerTurn(game, this)
                        && event.getTransformedCard() != null
                        && event.getTransformedCard() != this
                        && event.getTransformedCard().zone == Base.Zone.Play
                        && event.getTransformedCard().hasType(Card.CardType.Unit)
                        && controller.equals(event.getTransformedCard().controller),
                event -> {
                    com.visitor.sets.MulticolorEffects.claimOncePerTurn(game, this);
                    game.draw(controller, 1);
                }));
    }
}
