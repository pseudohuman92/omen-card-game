package com.visitor.game.events;

import java.util.Objects;
import java.util.UUID;

/** Stable identity of one proposed event; never a card or match identity. */
public final class EventId {
    private final UUID value;
    public EventId(UUID value) { this.value = Objects.requireNonNull(value, "event id"); }
    public static EventId fresh() { return new EventId(UUID.randomUUID()); }
    public UUID value() { return value; }
    @Override public boolean equals(Object other) {
        return other instanceof EventId && value.equals(((EventId) other).value);
    }
    @Override public int hashCode() { return value.hashCode(); }
    @Override public String toString() { return value.toString(); }
}
