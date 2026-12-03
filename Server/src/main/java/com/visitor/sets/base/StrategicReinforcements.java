package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.*;
import com.visitor.card.properties.Targetable;
import com.visitor.card.containers.*;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.*;
import com.visitor.protocol.Types;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.game.IllegalGameActionException.require;

public final class StrategicReinforcements extends Ritual {
    public StrategicReinforcements(Game game, UUID owner) {
        super(game, "Strategic Reinforcements", 4, new CounterMap<>(YELLOW, 2), "Search your deck for a unit card with cost {3} or less, reveal it, and put it into your hand. " +
                "Then shuffle your deck.\n" +
                "Give up to two allied units 1{S}.", owner);
        playable.addResolveEffect(() -> {
            if (!game.getAllFrom(controller, Base.Zone.Deck,
                    target -> target instanceof Card && ((Card) target).hasType(CardType.Unit)
                            && ((Card) target).getPrintedCost() <= 3).isEmpty()) {
                UUID chosen = game.selectFromZone(controller, Base.Zone.Deck,
                        target -> target instanceof Card && ((Card) target).hasType(CardType.Unit)
                                && ((Card) target).getPrintedCost() <= 3,
                        1, 1, "Choose a unit card costing 3 or less.").get(0);
                game.revealCards(new Arraylist<>(game.getCard(chosen)), "Revealed searched unit card.");
                game.draw(controller, chosen);
            }
            game.shuffleDeck(controller);
            int available = game.getAllFrom(controller, Base.Zone.Play, Predicates.isAllyUnit(controller)).size();
            if (available == 0) return;
            for (UUID id : game.selectFromZone(controller, Base.Zone.Play, Predicates.isAllyUnit(controller),
                    0, Math.min(2, available), "Choose up to two allied units to gain Shield 1.")) {
                Card target = game.getCard(id);
                if (target != null && target.zone == Base.Zone.Play) target.addShield(1, false);
            }
        });
    }
}
