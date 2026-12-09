package com.visitor.game.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Pure depth-first parent evaluation before any authoritative commit. */
public final class ReplacementBatchEvaluator {
    private ReplacementBatchEvaluator() {}

    /**
     * Evaluate every root and its replacement-generated descendants in order.
     * No child is published if a later root rejects or requires a manual choice.
     * The caller must retain a suspended operation for interactive choices.
     */
    public static List<EventAttempt> evaluateComplete(
            List<? extends EventAttempt> roots,
            EventFoundation.Registry registry,
            List<MixedReplacementResolver.Binding> bindings,
            OptionalReplacementPreferences preferences,
            EventAbilities.RulesView view) {
        Objects.requireNonNull(roots,"roots");
        Objects.requireNonNull(registry,"registry");
        Objects.requireNonNull(bindings,"bindings");
        Objects.requireNonNull(preferences,"preferences");
        Objects.requireNonNull(view,"view");
        ReplacementBatchSession parent=new ReplacementBatchSession(
                roots,registry,bindings,preferences,view);
        parent.start();
        if(!parent.complete())
            throw new IllegalStateException("Optional replacement requires suspended parent");
        return parent.committedAttempts();
    }
}
