package com.visitor.persistence;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Immutable domain record for a player's saved constructed deck. */
public final class SavedDeckRecord {
    public final UUID playerId;
    public final UUID deckId;
    public final String name;
    public final List<String> cardEntries;
    public final long createdAtEpochMs;
    public final long updatedAtEpochMs;

    public SavedDeckRecord(UUID playerId,
                           UUID deckId,
                           String name,
                           List<String> cardEntries,
                           long createdAtEpochMs,
                           long updatedAtEpochMs) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.deckId = Objects.requireNonNull(deckId, "deckId");
        this.name = name == null ? "" : name;
        this.cardEntries = cardEntries == null || cardEntries.isEmpty()
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(cardEntries));
        this.createdAtEpochMs = createdAtEpochMs;
        this.updatedAtEpochMs = updatedAtEpochMs;
    }
}
