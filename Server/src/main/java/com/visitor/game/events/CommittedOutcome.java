package com.visitor.game.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Snapshot of actual committed facts; no live mutable Card or event queue reference. */
public final class CommittedOutcome {
    private final EventId attemptId;
    private final boolean prevented;
    private final List<EventFact> facts;

    private CommittedOutcome(EventId attemptId, boolean prevented, List<EventFact> facts) {
        this.attemptId = Objects.requireNonNull(attemptId, "attempt");
        this.prevented = prevented;
        this.facts = Collections.unmodifiableList(new ArrayList<>(facts));
    }
    public static CommittedOutcome prevented(EventId id) {
        return new CommittedOutcome(id, true, Collections.emptyList());
    }
    public static CommittedOutcome committed(EventId id, List<? extends EventFact> facts) {
        Objects.requireNonNull(facts, "facts");
        if (facts.contains(null)) throw new IllegalArgumentException("Null committed fact");
        return new CommittedOutcome(id, false, new ArrayList<EventFact>(facts));
    }
    public EventId attemptId() { return attemptId; }
    public boolean isPrevented() { return prevented; }
    public List<EventFact> facts() { return facts; }
}
