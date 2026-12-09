package com.visitor.game.events;

import java.util.Objects;

/** Immutable committed observation; only the future commit path may produce facts. */
public abstract class EventFact {
    private final EventId id;
    private final EventCause cause;
    private final long sequence;
    protected EventFact(EventId id, EventCause cause, long sequence) {
        this.id = Objects.requireNonNull(id, "id");
        this.cause = Objects.requireNonNull(cause, "cause");
        if (sequence < 0) throw new IllegalArgumentException("Negative fact sequence");
        this.sequence = sequence;
    }
    public final EventId id() { return id; }
    public final EventCause cause() { return cause; }
    public final long sequence() { return sequence; }
}
