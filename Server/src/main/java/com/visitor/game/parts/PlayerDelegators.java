package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.helpers.Arraylist;
import com.visitor.protocol.Types;

import java.util.UUID;

public class PlayerDelegators extends CardDelegators {
    public Arraylist<Card> getPlayerCardsFromTop(UUID playerId, int count) {
        return getPlayer(playerId) == null ? new Arraylist<>() : getPlayer(playerId).getFromTopOfDeck(count);
    }
    public void shuffleIntoDeck(UUID playerId, Card... cards) {
        if (ended || cards == null || getPlayer(playerId) == null) return;
        getPlayer(playerId).shuffleIntoDeck(cards);
    }

    public int getPlayerEnergy(UUID playerId) {
        return getPlayer(playerId).getEnergy();
    }

    public int getMaxEnergy(UUID playerId) {
        return getPlayer(playerId).getMaxEnergy();
    }

    public boolean hasMaxEnergy(UUID playerId, int count) {
        return count >= 0 && getPlayer(playerId) != null && getPlayer(playerId).getMaxEnergy() >= count;
    }

    public boolean hasFreePlayCredit(UUID playerId) {
        return getPlayer(playerId) != null && getPlayer(playerId).hasFreePlayCredit();
    }

    public void addFreePlayCredit(UUID playerId) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).addFreePlayCredit();
    }

    public void armLastStand(UUID playerId) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).armLastStand();
    }


    public void shuffleDeck(UUID playerId) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).shuffleDeck();
    }


    public int getKnowledgeCount(UUID playerId, Types.Knowledge knowledge) {
        return getPlayer(playerId) == null ? 0 : getPlayer(playerId).getKnowledgeCount(knowledge);
    }

    public int getTotalKnowledge(UUID playerId) {
        if (getPlayer(playerId) == null) return 0;
        int total = 0;
        for (Types.Knowledge knowledge : Types.Knowledge.values()) {
            if (knowledge != Types.Knowledge.NONE && knowledge != Types.Knowledge.UNRECOGNIZED)
                total += getKnowledgeCount(playerId, knowledge);
        }
        return total;
    }

    public int getStudiesThisTurn(UUID playerId) {
        return getPlayer(playerId) == null ? 0 : getPlayer(playerId).getStudiesThisTurn();
    }

    public boolean hasHealth(UUID playerId, int i) {
        return getPlayer(playerId) != null && getPlayer(playerId).hasHealth(i);
    }

    public int getDeckSize(UUID playerId) {
        return getPlayer(playerId) == null ? 0 : getPlayer(playerId).deck.size();
    }

    public void addEnergy(UUID playerId, int i, boolean turnly) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).addEnergy(i, turnly);
    }

    public void removeEnergy(UUID playerId, int i) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).removeEnergy(i);
    }

    public void removeMaxEnergy(UUID playerId, int count) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).removeMaxEnergy(count);
    }

    public void loseHealth(UUID playerId, int count) {
        if (ended || count <= 0 || getPlayer(playerId) == null) return;
        getPlayer(playerId).payHealth(count);
    }

    public void addStudyCount(UUID playerId, int count) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).addStudyCount(count);
    }

    public void gainHealth(UUID playerId, int health) {
        if (ended || health <= 0 || getPlayer(playerId) == null) return;
        getPlayer(playerId).addHealth(health);
    }
}
