package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.game.Player;
import com.visitor.helpers.Arraylist;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Removal half of a zone transfer. Extracted cards temporarily have no zone;
 * callers then insert them into the destination and apply leave-play cleanup
 * when the move originated on the battlefield. */
public class Extractors extends Getters {
    /** Stack layer keeps its interleaved card/ability order in sync with extraction. */
    protected void onLegacyStackCardExtracted(Card card) {}

    public Card extractCard(UUID targetID) {
        for (Player player : players.values()) {
            Card existing = player.getCard(targetID);
            Zone fromZone = existing != null ? existing.zone : null;
            Card c = player.extractCard(targetID);
            if (c != null) {
                c.zone = Zone.None;
                recordLastExtractedZone(c.getId(), fromZone);
                if (fromZone == Zone.Hand) {
                    onCardExitedHand(player.getId(), c, false);
                } else if (fromZone != Zone.Deck) {
                    clearCardVisibility(c.getId());
                }
                return c;
            }
        }
        for (Card c : stack) {
            if (c.getId().equals(targetID)) {
                stack.remove(c);
                onLegacyStackCardExtracted(c);
                c.zone = Zone.None;
                recordLastExtractedZone(c.getId(), Zone.Stack);
                clearCardVisibility(c.getId());
                return c;
            }
        }
        return null;
    }

    private Arraylist<Card> extractAll(List<UUID> list) {
        return new Arraylist<>(list.stream().map(this::extractCard).collect(Collectors.toList()));
    }

    private Arraylist<Card> extractAllCopiesFrom(UUID playerId, String cardName, Game.Zone zone) {
        Arraylist<Card> cards = new Arraylist<>(((Arraylist<Card>) getZone(playerId, zone)).parallelStream()
                .filter(c -> c.name.equals(cardName)).collect(Collectors.toList()));
        getZone(playerId, zone).removeAll(cards);
        cards.forEach(c -> c.zone = Zone.None);
        return cards;
    }

    public Arraylist<Card> extractFromTopOfDeck(UUID playerId, int count) {
        return getPlayer(playerId).extractFromTopOfDeck(count);
    }

    public Card extractTopmostMatchingFromDeck(UUID playerId, Predicate<Card> cardPredicate) {
        return getPlayer(playerId).extractTopmostMatchingFromDeck(cardPredicate);
    }

}
