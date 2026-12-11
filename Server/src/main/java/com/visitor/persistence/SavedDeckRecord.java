package com.visitor.persistence;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Immutable domain record for a player's saved constructed deck (with optional 0-15 card sideboard and cosmetic variant specs). */
public final class SavedDeckRecord {
    public final UUID playerId;
    public final UUID deckId;
    public final String name;
    public final List<String> cardEntries;
    public final List<String> sideboardEntries;
    public final Map<String, String> cardVariantSpecs;
    public final long createdAtEpochMs;
    public final long updatedAtEpochMs;

    public SavedDeckRecord(UUID playerId,
                           UUID deckId,
                           String name,
                           List<String> cardEntries,
                           long createdAtEpochMs,
                           long updatedAtEpochMs) {
        this(playerId, deckId, name, cardEntries, Collections.emptyList(), Collections.emptyMap(),
                createdAtEpochMs, updatedAtEpochMs);
    }

    public SavedDeckRecord(UUID playerId,
                           UUID deckId,
                           String name,
                           List<String> cardEntries,
                           List<String> sideboardEntries,
                           long createdAtEpochMs,
                           long updatedAtEpochMs) {
        this(playerId, deckId, name, cardEntries, sideboardEntries, Collections.emptyMap(),
                createdAtEpochMs, updatedAtEpochMs);
    }

    public SavedDeckRecord(UUID playerId,
                           UUID deckId,
                           String name,
                           List<String> cardEntries,
                           List<String> sideboardEntries,
                           Map<String, String> cardVariantSpecs,
                           long createdAtEpochMs,
                           long updatedAtEpochMs) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.deckId = Objects.requireNonNull(deckId, "deckId");
        this.name = name == null ? "" : name;
        this.cardEntries = cardEntries == null || cardEntries.isEmpty()
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(cardEntries));
        this.sideboardEntries = sideboardEntries == null || sideboardEntries.isEmpty()
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(sideboardEntries));
        this.cardVariantSpecs = cardVariantSpecs == null || cardVariantSpecs.isEmpty()
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(cardVariantSpecs));
        this.createdAtEpochMs = createdAtEpochMs;
        this.updatedAtEpochMs = updatedAtEpochMs;
    }
}
