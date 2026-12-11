package com.visitor.game;

import com.visitor.card.Card;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Authoritative per-player visibility tracking for hidden-zone cards (Hand and Deck).
 * Tracks which players currently know the identity of specific hidden-zone cards and
 * supports atomic snapshot/restore for transactional rule rollbacks.
 */
public final class CardVisibilityState {

    private final Map<UUID, Set<UUID>> viewersByCard = new HashMap<>();

    public void revealTo(UUID cardId, UUID viewerId) {
        if (cardId == null || viewerId == null) {
            return;
        }
        viewersByCard.computeIfAbsent(cardId, ignored -> new HashSet<>()).add(viewerId);
    }

    public void revealToAll(UUID cardId, Collection<UUID> viewerIds) {
        if (cardId == null || viewerIds == null || viewerIds.isEmpty()) {
            return;
        }
        Set<UUID> viewers = viewersByCard.computeIfAbsent(cardId, ignored -> new HashSet<>());
        for (UUID viewerId : viewerIds) {
            if (viewerId != null) {
                viewers.add(viewerId);
            }
        }
        if (viewers.isEmpty()) {
            viewersByCard.remove(cardId);
        }
    }

    public boolean isRevealedTo(UUID cardId, UUID viewerId) {
        if (cardId == null || viewerId == null) {
            return false;
        }
        Set<UUID> viewers = viewersByCard.get(cardId);
        return viewers != null && viewers.contains(viewerId);
    }

    public Set<UUID> getViewers(UUID cardId) {
        if (cardId == null) {
            return Collections.emptySet();
        }
        Set<UUID> viewers = viewersByCard.get(cardId);
        if (viewers == null || viewers.isEmpty()) {
            return Collections.emptySet();
        }
        return Collections.unmodifiableSet(new HashSet<>(viewers));
    }

    public Set<UUID> getRevealedCardsFor(UUID viewerId) {
        if (viewerId == null || viewersByCard.isEmpty()) {
            return Collections.emptySet();
        }
        Set<UUID> result = new HashSet<>();
        for (Map.Entry<UUID, Set<UUID>> entry : viewersByCard.entrySet()) {
            if (entry.getValue().contains(viewerId)) {
                result.add(entry.getKey());
            }
        }
        return Collections.unmodifiableSet(result);
    }

    public void clearCard(UUID cardId) {
        if (cardId != null) {
            viewersByCard.remove(cardId);
        }
    }

    public void clearCardForViewer(UUID cardId, UUID viewerId) {
        if (cardId == null || viewerId == null) {
            return;
        }
        Set<UUID> viewers = viewersByCard.get(cardId);
        if (viewers != null) {
            viewers.remove(viewerId);
            if (viewers.isEmpty()) {
                viewersByCard.remove(cardId);
            }
        }
    }

    public void clearCards(Collection<UUID> cardIds) {
        if (cardIds == null || cardIds.isEmpty()) {
            return;
        }
        for (UUID cardId : cardIds) {
            if (cardId != null) {
                viewersByCard.remove(cardId);
            }
        }
    }

    public void clearCardInstances(Collection<Card> cards) {
        if (cards == null || cards.isEmpty()) {
            return;
        }
        for (Card card : cards) {
            if (card != null && card.getId() != null) {
                viewersByCard.remove(card.getId());
            }
        }
    }

    public void clearAll() {
        viewersByCard.clear();
    }

    public Map<UUID, Set<UUID>> snapshot() {
        if (viewersByCard.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<UUID, Set<UUID>> copy = new HashMap<>(viewersByCard.size());
        for (Map.Entry<UUID, Set<UUID>> entry : viewersByCard.entrySet()) {
            copy.put(entry.getKey(), new HashSet<>(entry.getValue()));
        }
        return copy;
    }

    public void restore(Map<UUID, Set<UUID>> snapshot) {
        viewersByCard.clear();
        if (snapshot == null || snapshot.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, Set<UUID>> entry : snapshot.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null && !entry.getValue().isEmpty()) {
                viewersByCard.put(entry.getKey(), new HashSet<>(entry.getValue()));
            }
        }
    }
}
