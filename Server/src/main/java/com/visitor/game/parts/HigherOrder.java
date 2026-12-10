package com.visitor.game.parts;

import com.visitor.card.properties.Targetable;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static com.visitor.game.parts.Base.Zone.Both_Play;

public class HigherOrder extends Checkers {
    private boolean canResolveZone(UUID playerId, Zone zone) {
        if (zone == null) return false;
        switch (zone) {
            case Deck:
            case Hand:
            case Play:
            case Play_With_Player:
            case Discard_Pile:
                return playerId != null && getPlayer(playerId) != null;
            default:
                return true;
        }
    }

    public void forEachInZone(UUID playerId, Zone zone, Predicate<Targetable> filter, Consumer<UUID> cardIdConsumer) {
        if (ended || filter == null || cardIdConsumer == null || !canResolveZone(playerId, zone)) return;
        for (Targetable card : new Arraylist<>(getZone(playerId, zone))) {
            if (ended) return;
            if (card != null && filter.test(card)) {
                cardIdConsumer.accept(card.getId());
            }
        }
    }

    public int countInZone(UUID playerId, Zone zone, Predicate<Targetable> cardConsumer) {
        if (cardConsumer == null || !canResolveZone(playerId, zone)) return 0;
        int matches = 0;
        for (Targetable card : new Arraylist<>(getZone(playerId, zone))) {
            if (card != null && cardConsumer.test(card)) {
                matches++;
            }
        }
        return matches;
    }

    public void runIfInZone(UUID playerId, Zone zone, UUID cardId, Runnable function) {
        if (!ended && function != null && isIn(playerId, zone, cardId)) {
            function.run();
        }
    }

    public void runIfHasKnowledge(UUID playerId, CounterMap<Types.Knowledge> knowledge, Runnable effect) {
        if (!ended && effect != null && getPlayer(playerId) != null && getPlayer(playerId).hasKnowledge(knowledge)) {
            effect.run();
        }
    }

    public void runIfInPlay(UUID cardId, Runnable r) {
        runIfInZone(UUID.randomUUID(), Both_Play, cardId, r);
    }
}
