package com.visitor.game.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable proposed replacement outcome. It describes work without executing it.
 * Selection, ordering, optional decisions and mutation belong to a future coordinator.
 */
public final class ReplacementResult {
    public enum Kind { REWRITE, PREVENT, EXPAND }
    private final Kind kind;
    private final EventAttempt rewritten;
    private final List<EventAttempt> children;

    private ReplacementResult(Kind kind, EventAttempt rewritten, List<EventAttempt> children) {
        this.kind = kind;
        this.rewritten = rewritten;
        this.children = children;
    }
    public static ReplacementResult rewrite(EventAttempt attempt) {
        return new ReplacementResult(Kind.REWRITE, Objects.requireNonNull(attempt, "attempt"),
                Collections.emptyList());
    }
    public static ReplacementResult prevent() {
        return new ReplacementResult(Kind.PREVENT, null, Collections.emptyList());
    }
    public static ReplacementResult expand(List<? extends EventAttempt> attempts) {
        Objects.requireNonNull(attempts, "attempts");
        if (attempts.isEmpty() || attempts.contains(null))
            throw new IllegalArgumentException("Expansion needs nonnull children");
        return new ReplacementResult(Kind.EXPAND, null,
                Collections.unmodifiableList(new ArrayList<EventAttempt>(attempts)));
    }
    public Kind kind() { return kind; }
    public EventAttempt rewritten() { return rewritten; }
    public List<EventAttempt> children() { return children; }
}
