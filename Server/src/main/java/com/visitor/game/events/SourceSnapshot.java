package com.visitor.game.events;

import java.util.Objects;
import java.util.UUID;

/** Last-known source data, never a live Card reference. */
public final class SourceSnapshot {
    private final UUID cardId;
    private final UUID controllerId;
    private final String zone;
    private final long battlefieldGeneration;
    public SourceSnapshot(UUID cardId, UUID controllerId, String zone, long battlefieldGeneration) {
        this.cardId = Objects.requireNonNull(cardId, "card id");
        this.controllerId = Objects.requireNonNull(controllerId, "controller");
        this.zone = Objects.requireNonNull(zone, "zone");
        if (battlefieldGeneration < 0) throw new IllegalArgumentException("Negative generation");
        this.battlefieldGeneration = battlefieldGeneration;
    }
    public UUID cardId() { return cardId; }
    public UUID controllerId() { return controllerId; }
    public String zone() { return zone; }
    public long battlefieldGeneration() { return battlefieldGeneration; }
}
