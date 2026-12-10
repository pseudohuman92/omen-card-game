package com.visitor.game.parts;

import com.visitor.card.properties.Targetable;
import com.visitor.card.Card;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types;

import java.util.UUID;
import java.util.function.Predicate;

import static com.visitor.protocol.Types.Phase.*;

/** Shared rule predicates for timing, resources, zones, and phase ownership.
 * Card properties compose these checks with card-specific conditions. */
public class Checkers extends Putters {

    public boolean hasIn(UUID playerId, Zone zone, Predicate<Targetable> validTarget, int count) {
        return getZone(playerId, zone).parallelStream().filter(validTarget).count() >= count;
    }

    public boolean hasInWithPlayers(UUID playerId, Zone zone, Predicate<Targetable> validTarget, int count) {
        Arraylist<Targetable> a = new Arraylist<>();
        a.addAll(getZone(playerId, zone));
        a.addAll(getAllPlayers(validTarget));
        return a.parallelStream().filter(validTarget).count() >= count;
    }

    public boolean isIn(UUID playerId, Zone zone, UUID cardID) {
        return cardID != null && getZone(playerId, zone).stream().anyMatch(target -> cardID.equals(target.getId()));
    }

    public boolean hasEnergy(UUID playerId, int i) {
        return i >= 0 && getPlayer(playerId) != null && getPlayer(playerId).getEnergy() >= i;
    }

    public boolean hasKnowledge(UUID playerId, CounterMap<Types.Knowledge> knowledge) {
        return getPlayer(playerId) != null && knowledge != null && getPlayer(playerId).hasKnowledge(knowledge);
    }

    protected boolean hasPendingTypedStackItems() {
        return false;
    }

    public boolean canPlaySlow(UUID playerId) {
        // Slow actions require an empty stack and the acting player's main phase.
        return !ended && playerId != null && playerId.equals(turnPlayer)
                && playerId.equals(activePlayer)
                && stack.isEmpty()
                && !hasPendingTypedStackItems()
                && (phase == MAIN_BEFORE || phase == MAIN_AFTER);
    }

    public boolean canPlayFast(UUID playerId) {
        // Fast actions still require priority, but also work in combat windows.
        return !ended && playerId != null && playerId.equals(activePlayer)
                && (phase == MAIN_BEFORE ||
                phase == ATTACK_PLAY ||
                phase == BLOCK ||
                phase == BLOCK_PLAY ||
                phase == MAIN_AFTER);
    }


    public boolean canStudy(UUID playerId) {
        return canPlaySlow(playerId)
                && getPlayer(playerId).hasStudy(1);
    }

    public boolean canAttack(UUID playerId) {
        return !ended && playerId != null && playerId.equals(turnPlayer)
                && playerId.equals(activePlayer)
                && (phase == ATTACK);
    }

    public boolean canBlock(UUID playerId) {
        return !ended && playerId != null && turnPlayer != null && !playerId.equals(turnPlayer)
                && playerId.equals(activePlayer)
                && (phase == BLOCK);
    }

    public boolean isPlayerActive(UUID playerId) {
        return playerId != null && playerId.equals(activePlayer);
    }

    public boolean isPlayerInGame(String username) {
        return getPlayerId(username) != null;
    }

    public boolean isTurnPlayer(UUID playerId) {
        return playerId != null && playerId.equals(turnPlayer);
    }

    public boolean isPlayer(UUID targetId) {
        return targetId != null && players.values().stream().anyMatch(p -> p.getId().equals(targetId));
    }

    public boolean controlledByOpponent(UUID targetID) {
        Card c = getCard(targetID);
        return c != null && c.controller != null && c.controller.equals(this.getOpponentId(c.controller));
    }

    public boolean controlsUnownedCard(UUID playerId, Zone zone) {
        return getZone(playerId, zone).parallelStream().anyMatch(c -> controlledByOpponent(c.getId()));
    }

}
