package com.visitor.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Repository abstraction for player-owned saved constructed decks. */
public interface DeckRepository {
    List<SavedDeckRecord> listByPlayer(UUID playerId);

    Optional<SavedDeckRecord> findById(UUID playerId, UUID deckId);

    SavedDeckRecord save(SavedDeckRecord deck);

    boolean delete(UUID playerId, UUID deckId);
}
