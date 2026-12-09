package com.visitor.game.events;

import java.util.Objects;
import java.util.UUID;

/** Immutable proposed action; not an authorization to mutate match state. */
public abstract class EventAttempt {
    private final EventId id;
    private final EventId parentId;
    private final EventCause cause;
    private final UUID affectedPlayer;
    protected EventAttempt(EventId id, EventId parentId, EventCause cause, UUID affectedPlayer) {
        this.id = Objects.requireNonNull(id, "id");
        if (id.equals(parentId)) throw new IllegalArgumentException("Self-parented attempt");
        this.parentId = parentId;
        this.cause = Objects.requireNonNull(cause, "cause");
        this.affectedPlayer = affectedPlayer;
    }
    public final EventId id() { return id; }
    public final EventId parentId() { return parentId; }
    public final EventCause cause() { return cause; }
    public final UUID affectedPlayer() { return affectedPlayer; }
}
