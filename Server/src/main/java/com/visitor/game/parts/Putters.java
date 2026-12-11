package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types;

import java.util.UUID;

/** Insertion half of zone transfer and player resource changes. Discarded
 * units have current health restored so future retrieval starts undamaged. */
public class Putters extends Extractors {
    /** Recheck units after a continuous health source leaves the battlefield. */
    public void checkLethalUnits() {
        if (ended) return;
        for (Card unit : new Arraylist<>(getBothZones(Zone.Play))) {
            if (ended) return;
            if (unit.zone == Zone.Play && unit.hasType(Card.CardType.Unit) && unit.getHealth() <= 0)
                ((Game) this).destroy(unit.getId());
        }
    }

    private boolean isUnplacedResolvingCard(Card card) {
        return card == currentlyResolving && !stack.contains(card)
                && (card.controller == null || getPlayer(card.controller) == null
                || !getAllZones(card.controller).contains(card));
    }

    public void putToBottomOfDeck(UUID cardId) {
        if (ended) return;
        ((Game)this).requireOwnerForTypedMutation();
        Card card = getCard(cardId);
        if (card == null || getPlayer(card.controller) == null || isUnplacedResolvingCard(card)) return;
        if(card.zone==Zone.Deck && isMatchThread()) {
            ((Game)this).reorderDeckCardAtomically(card.controller,cardId,false);
            return;
        }
        if((card.zone==Zone.Hand || card.zone==Zone.Discard_Pile) && isMatchThread()) {
            ((Game)this).transferInactiveCardToDeckAtomically(
                    card.controller,cardId,card.zone,false);
            return;
        }
        boolean leftPlay = card.zone == Zone.Play;
        Zone fromZone = card.zone;
        UUID ownerId = card.controller;
        if (leftPlay) card.leavePlay();
        Card extracted = extractCard(cardId);
        if (extracted == null) return;
        consumeLastExtractedZone(extracted.getId());
        getPlayer(extracted.controller).putToBottomOfDeck(extracted);
        if (fromZone == Zone.Hand) clearHandVisibilityForHiddenExit(ownerId);
        else if (fromZone != Zone.Deck) clearCardVisibility(extracted.getId());
        if (leftPlay) checkLethalUnits();
    }

    public void putToTopOfDeck(UUID cardId) {
        if (ended) return;
        ((Game)this).requireOwnerForTypedMutation();
        Card card = getCard(cardId);
        if (card == null || getPlayer(card.controller) == null || isUnplacedResolvingCard(card)) return;
        if(card.zone==Zone.Deck && isMatchThread()) {
            ((Game)this).reorderDeckCardAtomically(card.controller,cardId,true);
            return;
        }
        if((card.zone==Zone.Hand || card.zone==Zone.Discard_Pile) && isMatchThread()) {
            ((Game)this).transferInactiveCardToDeckAtomically(
                    card.controller,cardId,card.zone,true);
            return;
        }
        boolean leftPlay = card.zone == Zone.Play;
        Zone fromZone = card.zone;
        UUID ownerId = card.controller;
        if (leftPlay) card.leavePlay();
        Card extracted = extractCard(cardId);
        if (extracted == null) return;
        consumeLastExtractedZone(extracted.getId());
        getPlayer(extracted.controller).putToTopOfDeck(extracted);
        if (fromZone == Zone.Hand) clearHandVisibilityForHiddenExit(ownerId);
        else if (fromZone != Zone.Deck) clearCardVisibility(extracted.getId());
        if (leftPlay) checkLethalUnits();
    }

    /** Displace N: tuck a permanent from Play as the Nth card from the top of its controller's deck (1-indexed). */
    public void displace(UUID cardId, int depth) {
        if (ended || cardId == null) return;
        ((Game) this).requireOwnerForTypedMutation();
        Card card = getCard(cardId);
        if (card == null || getPlayer(card.controller) == null || isUnplacedResolvingCard(card)) return;
        boolean leftPlay = card.zone == Zone.Play;
        Zone fromZone = card.zone;
        UUID ownerId = card.controller;
        if (leftPlay) card.leavePlay();
        Card extracted = extractCard(cardId);
        if (extracted == null) return;
        consumeLastExtractedZone(extracted.getId());
        com.visitor.game.Player owner = getPlayer(extracted.controller);
        int boundedIndex = Math.min(Math.max(0, depth - 1), owner.deck.size());
        owner.deck.putToIndex(boundedIndex, extracted);
        if (fromZone == Zone.Hand) clearHandVisibilityForHiddenExit(ownerId);
        else if (fromZone != Zone.Deck) clearCardVisibility(extracted.getId());
        if (leftPlay) checkLethalUnits();
    }

    public void putToBottomOfDeck(UUID playerId, Arraylist<Card> toBottom) {
        if (ended || toBottom == null) return;
        com.visitor.game.Player player = getPlayer(playerId);
        if (player == null) return;
        boolean leftPlay = false;
        for (Card card : new Arraylist<>(toBottom)) {
            if (card == null || isUnplacedResolvingCard(card)) continue;
            Zone fromZone = card.zone;
            UUID ownerId = card.controller;
            if (card.zone == Zone.Play) {
                card.leavePlay();
                leftPlay = true;
            }
            extractCard(card.getId());
            consumeLastExtractedZone(card.getId());
            card.controller = playerId;
            player.putToBottomOfDeck(card);
            if (fromZone == Zone.Hand) clearHandVisibilityForHiddenExit(ownerId);
            else if (fromZone != Zone.Deck) clearCardVisibility(card.getId());
        }
        if (leftPlay) checkLethalUnits();
    }

    private boolean isConcreteStorageZone(UUID playerId, Zone zone) {
        if (zone == Zone.Stack) return true;
        if (zone == Zone.Deck || zone == Zone.Hand || zone == Zone.Play || zone == Zone.Discard_Pile)
            return getPlayer(playerId) != null;
        return false;
    }

    private void updateVisibilityOnPut(UUID playerId, Card c, Zone zone) {
        Zone fromZone = consumeLastExtractedZone(c.getId());
        if ((fromZone == Zone.Play || fromZone == Zone.Discard_Pile || fromZone == Zone.Stack)
                && zone == Zone.Hand) {
            revealCardToAllPlayers(c);
        } else if (fromZone == Zone.Hand && zone == Zone.Deck) {
            clearHandVisibilityForHiddenExit(playerId);
            clearCardVisibility(c.getId());
        } else if (fromZone == Zone.Deck && zone != Zone.Hand) {
            clearCardVisibility(c.getId());
        } else if (zone != Zone.Hand && zone != Zone.Deck) {
            clearCardVisibility(c.getId());
        }
    }

    public void putTo(UUID playerId, Card c, Zone zone) {
        if (ended || c == null || !isConcreteStorageZone(playerId, zone)) return;
        if (zone != Zone.Stack) c.controller = playerId;
        if (zone == Zone.Discard_Pile && c.damagable != null) c.damagable.restoreHealthToMax();
        Arraylist<Card> destination = (Arraylist<Card>) getZone(playerId, zone);
        c.zone = zone;
        if (!destination.contains(c)) destination.add(c);
        updateVisibilityOnPut(playerId, c, zone);
    }

    public void putTo(UUID playerId, Card c, Zone zone, int index) {
        if (ended || c == null || !isConcreteStorageZone(playerId, zone)) return;
        if (zone != Zone.Stack) c.controller = playerId;
        if (zone == Zone.Discard_Pile && c.damagable != null) c.damagable.restoreHealthToMax();
        Arraylist<Card> destination = (Arraylist<Card>) getZone(playerId, zone);
        c.zone = zone;
        if (!destination.contains(c)) {
            int bounded = Math.max(0, Math.min(index, destination.size()));
            destination.add(bounded, c);
        }
        updateVisibilityOnPut(playerId, c, zone);
    }

    public void putTo(UUID playerId, Arraylist<Card> cards, Zone zone) {
        if (ended || cards == null || !isConcreteStorageZone(playerId, zone)) return;
        for (Card c : new Arraylist<>(cards)) {
            putTo(playerId, c, zone);
        }
    }

    public void addKnowledge(UUID playerId, CounterMap<Types.Knowledge> studyKnowledgeType) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).addKnowledge(studyKnowledgeType);
    }

    public void addKnowledge(UUID playerId, CounterMap<Types.Knowledge> knowledge, boolean fromStudy) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).addKnowledge(knowledge, fromStudy);
    }

    public void addKnowledge(UUID playerId, CounterMap<Types.Knowledge> knowledge, UUID sourceId) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).addKnowledge(knowledge, false, sourceId);
    }
}
