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
        enterLethalCheck();
        try {
            for (Card unit : new Arraylist<>(getBothZones(Zone.Play))) {
                if (unit.zone == Zone.Play && unit.hasType(Card.CardType.Unit) && unit.getHealth() <= 0)
                    ((Game) this).destroy(unit.getId());
            }
        } finally {
            exitLethalCheck();
        }
    }

    public void putToBottomOfDeck(UUID cardId) {
        if (ended) return;
        ((Game)this).requireOwnerForTypedMutation();
        Card card = getCard(cardId);
        if (card == null) return;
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
        if (leftPlay) card.leavePlay();
        extractCard(cardId);
        getPlayer(card.controller).putToBottomOfDeck(card);
        if (leftPlay) checkLethalUnits();
    }

    public void putToTopOfDeck(UUID cardId) {
        if (ended) return;
        ((Game)this).requireOwnerForTypedMutation();
        Card card = getCard(cardId);
        if (card == null) return;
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
        if (leftPlay) card.leavePlay();
        extractCard(cardId);
        getPlayer(card.controller).putToTopOfDeck(card);
        if (leftPlay) checkLethalUnits();
    }

    public void putToBottomOfDeck(UUID playerId, Arraylist<Card> toBottom) {
        com.visitor.game.Player player = getPlayer(playerId);
        toBottom.forEach(player::putToBottomOfDeck);
    }

    public void putTo(UUID playerId, Card c, Zone zone) {
        if (zone == Zone.Discard_Pile && c.damagable != null) c.damagable.restoreHealthToMax();
        c.zone = zone;
        ((Arraylist<Card>)getZone(playerId, zone)).add(c);
    }

    public void putTo(UUID playerId, Card c, Zone zone, int index) {
        if (zone == Zone.Discard_Pile && c.damagable != null) c.damagable.restoreHealthToMax();
        c.zone = zone;
        ((Arraylist<Card>)getZone(playerId, zone)).add(index, c);
    }

    public void putTo(UUID playerId, Arraylist<Card> cards, Zone zone) {
        if (zone == Zone.Discard_Pile) cards.forEach(c -> {
            if (c.damagable != null) c.damagable.restoreHealthToMax();
        });
        cards.forEach(c -> c.zone = zone);
        ((Arraylist<Card>)getZone(playerId, zone)).addAll(cards);
    }

    public void addKnowledge(UUID playerId, CounterMap<Types.Knowledge> studyKnowledgeType) {
        getPlayer(playerId).addKnowledge(studyKnowledgeType);
    }

    public void addKnowledge(UUID playerId, CounterMap<Types.Knowledge> knowledge, boolean fromStudy) {
        getPlayer(playerId).addKnowledge(knowledge, fromStudy);
    }

    public void addKnowledge(UUID playerId, CounterMap<Types.Knowledge> knowledge, UUID sourceId) {
        getPlayer(playerId).addKnowledge(knowledge, false, sourceId);
    }
}
