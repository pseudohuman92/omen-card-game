package com.visitor.game.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Pure mandatory replacement evaluation. Uses approved registration order,
 * reevaluates applicability after each rewrite, and never mutates Game or emits events.
 * Optional replacements are deliberately unsupported until their policy is approved.
 */
public final class MandatoryReplacementResolver {
    public static final class Result {
        private final List<EventAttempt> attempts;
        private final List<UUID> applied;
        private Result(List<EventAttempt> attempts, List<UUID> applied) {
            this.attempts = Collections.unmodifiableList(new ArrayList<>(attempts));
            this.applied = Collections.unmodifiableList(new ArrayList<>(applied));
        }
        public List<EventAttempt> attempts() { return attempts; }
        public List<UUID> appliedAbilityIds() { return applied; }
        public boolean prevented() { return attempts.isEmpty(); }
    }

    public Result resolve(EventAttempt attempt, EventFoundation.Lineage lineage,
            EventFoundation.Registry registry, List<? extends EventAbilities.Replacement<?>> mandatory,
            EventAbilities.RulesView before) {
        Objects.requireNonNull(attempt, "attempt");
        Objects.requireNonNull(lineage, "lineage");
        Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(mandatory, "mandatory");
        Objects.requireNonNull(before, "before");
        List<EventAttempt> outputs = new ArrayList<>();
        List<UUID> applied = new ArrayList<>();
        resolveOne(attempt, lineage, registry, mandatory, before, outputs, applied);
        return new Result(outputs, applied);
    }

    private void resolveOne(EventAttempt initial, EventFoundation.Lineage lineage,
            EventFoundation.Registry registry, List<? extends EventAbilities.Replacement<?>> mandatory,
            EventAbilities.RulesView before, List<EventAttempt> outputs, List<UUID> applied) {
        EventAttempt current = initial;
        EventFoundation.Lineage state = lineage;
        while (true) {
            EventAbilities.Replacement<?> selected = null;
            for (EventFoundation.Registration registration : registry.snapshot()) {
                if (!registration.replacement() || state.consumed(registration.abilityId())) continue;
                for (EventAbilities.Replacement<?> candidate : mandatory) {
                    if (candidate == null) throw new IllegalArgumentException("Null replacement");
                    EventAbility.validate(candidate);
                    if (candidate.id().equals(registration.abilityId())
                            && candidate.sourceCardId().equals(registration.source().cardId())
                            && candidate.attemptType().isInstance(current)
                            && applies(candidate, current, before)) {
                        selected = candidate;
                        break;
                    }
                }
                if (selected != null) break;
            }
            if (selected == null) { outputs.add(current); return; }
            state = state.mark(selected.id());
            applied.add(selected.id());
            ReplacementResult result = propose(selected, current, before);
            if (result == null) throw new IllegalStateException("Null replacement result");
            switch (result.kind()) {
                case PREVENT: return;
                case REWRITE:
                    current = result.rewritten();
                    if (current == null) throw new IllegalStateException("Missing rewritten attempt");
                    break;
                case EXPAND:
                    for (EventAttempt child : result.children())
                        resolveOne(child, state.child(), registry, mandatory, before, outputs, applied);
                    return;
                default: throw new IllegalStateException("Unknown replacement result");
            }
        }
    }

    private static <A extends EventAttempt> boolean applies(EventAbilities.Replacement<A> ability,
            EventAttempt attempt, EventAbilities.RulesView before) {
        return ability.applies(ability.attemptType().cast(attempt), before);
    }
    private static <A extends EventAttempt> ReplacementResult propose(EventAbilities.Replacement<A> ability,
            EventAttempt attempt, EventAbilities.RulesView before) {
        return ability.propose(ability.attemptType().cast(attempt), before);
    }
}
