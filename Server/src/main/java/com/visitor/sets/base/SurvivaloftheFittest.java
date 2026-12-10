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

public final class SurvivaloftheFittest extends Ritual {
    public SurvivaloftheFittest(Game game, UUID owner) {
        super(game, "Survival of the Fittest", 3, new CounterMap<>(GREEN, 2), "Reveal the top 4 cards of your deck. Put a unit card among them into your hand and the rest on the bottom of your deck in any order.\n{G}{G}{G}{G} - Put up to two unit cards into your hand instead.", owner);
        playable.addResolveEffect(() -> {
            Arraylist<Card> top = game.getPlayerCardsFromTop(controller, 4);
            if (top.isEmpty()) return;
            game.revealCards(top, "Revealed top four cards of the deck.");
            Arraylist<Targetable> visible = new Arraylist<>();
            visible.addAll(top);
            int eligible = 0;
            for (Card card : top) if (card.hasType(CardType.Unit)) eligible++;
            if (eligible > 0) {
                boolean upgraded = game.getKnowledgeCount(controller, GREEN) >= 4;
                int max = Math.min(eligible, upgraded ? 2 : 1);
                int min = upgraded ? 0 : 1;
                Arraylist<UUID> picks = game.selectFromList(controller, visible,
                        target -> target instanceof Card && ((Card) target).hasType(CardType.Unit),
                        min, max, "Choose unit cards to put into your hand.");
                for (UUID id : picks) game.draw(controller, id);
                top.removeIf(card -> picks.contains(card.getId()));
            }
            while (!top.isEmpty()) {
                Card next;
                if (top.size() == 1) next = top.get(0);
                else {
                    Arraylist<Targetable> remaining = new Arraylist<>();
                    remaining.addAll(top);
                    UUID selected = game.selectFromList(controller, remaining, target -> true,
                            1, 1, "Choose the next card for the bottom of your deck.").get(0);
                    next = null;
                    for (Card candidate : top) if (candidate.getId().equals(selected)) next = candidate;
                }
                game.putToBottomOfDeck(next.getId());
                top.remove(next);
            }
        });
    }
}
