package com.visitor.game.events;

import java.util.UUID;

/** Immutable attribution; null IDs mean the action has no card/ability source. */
public final class EventCause {
    public enum Kind { ACTION, ABILITY, COMBAT, COST, RULE }
    private final Kind kind;
    private final UUID sourceCardId;
    private final UUID sourceAbilityId;
    public EventCause(Kind kind, UUID sourceCardId, UUID sourceAbilityId) {
        this.kind = java.util.Objects.requireNonNull(kind, "cause kind");
        this.sourceCardId = sourceCardId;
        this.sourceAbilityId = sourceAbilityId;
        if (sourceAbilityId != null && sourceCardId == null)
            throw new IllegalArgumentException("Ability source requires a card");
    }
    public Kind kind() { return kind; }
    public UUID sourceCardId() { return sourceCardId; }
    public UUID sourceAbilityId() { return sourceAbilityId; }
}
