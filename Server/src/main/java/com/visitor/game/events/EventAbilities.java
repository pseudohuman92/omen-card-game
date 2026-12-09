package com.visitor.game.events;

import java.util.Objects;

/**
 * Typed declarations only. Matching and capture cannot mutate the match;
 * an eventual coordinator determines when captured triggers enter the stack.
 */
public final class EventAbilities {
    private EventAbilities() {}
    public interface RulesView {
        SourceSnapshot source(java.util.UUID cardId);
    }
    public interface Replacement<A extends EventAttempt> extends EventAbility {
        Class<A> attemptType();
        boolean applies(A attempt, RulesView before);
        ReplacementResult propose(A attempt, RulesView before);
    }
    public interface Trigger<F extends EventFact> extends EventAbility {
        Class<F> factType();
        boolean matches(F fact, SourceSnapshot sourceAtOccurrence);
        CapturedTrigger capture(F fact, SourceSnapshot sourceAtOccurrence);
    }
    public static final class CapturedTrigger {
        private final java.util.UUID abilityId;
        private final SourceSnapshot source;
        private final EventFact fact;
        public CapturedTrigger(java.util.UUID abilityId, SourceSnapshot source, EventFact fact) {
            this.abilityId = Objects.requireNonNull(abilityId, "ability");
            this.source = Objects.requireNonNull(source, "source");
            this.fact = Objects.requireNonNull(fact, "fact");
        }
        public java.util.UUID abilityId() { return abilityId; }
        public SourceSnapshot source() { return source; }
        public EventFact fact() { return fact; }
    }
}
