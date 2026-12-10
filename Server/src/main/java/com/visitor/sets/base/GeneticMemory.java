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

public final class GeneticMemory extends Ritual {
    public GeneticMemory(Game game, UUID owner) {
        super(game, "Genetic Reconstruction", 2, new CounterMap<>(GREEN, 2),
                "Reveal the top 3 cards of your deck. Put a unit card among them into your hand and the rest on the bottom of your deck in any order.\n" +
                "{G}{G}{G} - Give that unit card +1{A}/+1{H}.", owner);
        playable.addResolveEffect(() -> {
            Arraylist<Card> top = game.getPlayerCardsFromTop(controller, 3);
            if (top.isEmpty()) return;
            game.revealCards(top, "Revealed top three cards of the deck.");
            Arraylist<Targetable> visible = new Arraylist<>();
            visible.addAll(top);
            boolean hasUnit = false;
            for (Card card : top) {
                if (card.hasType(CardType.Unit)) {
                    hasUnit = true;
                    break;
                }
            }
            if (hasUnit) {
                UUID pickedId = game.selectFromList(controller, visible,
                        target -> target instanceof Card && ((Card) target).hasType(CardType.Unit),
                        1, 1, "Choose a unit card to put into your hand.").get(0);
                Card picked = game.getCard(pickedId);
                game.draw(controller, pickedId);
                if (picked != null && game.getKnowledgeCount(controller, GREEN) >= 3) {
                    picked.addPersistentAttackAndHealth(1, 1);
                }
                top.removeIf(card -> card.getId().equals(pickedId));
            }
            while (!top.isEmpty()) {
                Card next;
                if (top.size() == 1) {
                    next = top.get(0);
                } else {
                    Arraylist<Targetable> remaining = new Arraylist<>();
                    remaining.addAll(top);
                    UUID selected = game.selectFromList(controller, remaining, target -> true,
                            1, 1, "Choose the next card for the bottom of your deck.").get(0);
                    next = null;
                    for (Card candidate : top) {
                        if (candidate.getId().equals(selected)) next = candidate;
                    }
                }
                game.putToBottomOfDeck(next.getId());
                top.remove(next);
            }
        });
    }
}
