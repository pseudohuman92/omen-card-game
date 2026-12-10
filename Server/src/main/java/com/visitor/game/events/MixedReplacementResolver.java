package com.visitor.game.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Pure mixed replacement evaluator. No Game mutation, stack dispatch or prompt IO.
 * A manual optional choice suspends evaluation until an authenticated answer arrives.
 */
public final class MixedReplacementResolver {
    public static final class Binding {
        public final EventAbilities.Replacement<?> ability;
        public final boolean optional;
        /** Approved card wording supplied by a live optional registration. */
        public final String approvedText;
        public Binding(EventAbilities.Replacement<?> ability, boolean optional) {
            this(ability, optional, null);
        }
        public Binding(EventAbilities.Replacement<?> ability, boolean optional, String approvedText) {
            this.ability = Objects.requireNonNull(ability, "ability");
            EventAbility.validate(ability);
            this.optional = optional;
            this.approvedText = approvedText;
        }
    }
    public static final class Step {
        private final EventAttempt attempt;
        private final EventFoundation.Lineage lineage;
        private final UUID pendingAbility;
        private final UUID pendingController;
        private final boolean prevented;
        private final List<EventAttempt> children;
        private final SourceSnapshot pendingSource;
        private Step(EventAttempt attempt, EventFoundation.Lineage lineage, UUID pendingAbility,
                UUID pendingController, SourceSnapshot pendingSource, boolean prevented) {
            this(attempt,lineage,pendingAbility,pendingController,pendingSource,prevented,Collections.emptyList());
        }
        private Step(EventAttempt attempt,EventFoundation.Lineage lineage,UUID pendingAbility,
                UUID pendingController,SourceSnapshot pendingSource,boolean prevented,List<EventAttempt> children) {
            this.children=Collections.unmodifiableList(new ArrayList<>(children));
            this.attempt = attempt; this.lineage = lineage;
            this.pendingAbility = pendingAbility; this.pendingController = pendingController;
            this.pendingSource = pendingSource;
            this.prevented = prevented;
        }
        public EventAttempt attempt() { return attempt; }
        public EventFoundation.Lineage lineage() { return lineage; }
        public UUID pendingAbility() { return pendingAbility; }
        public UUID pendingController() { return pendingController; }
        public SourceSnapshot pendingSource() { return pendingSource; }
        public boolean awaitingChoice() { return pendingAbility != null; }
        public boolean prevented() { return prevented; }
        public boolean expanded() { return !children.isEmpty(); }
        public List<EventAttempt> children() { return children; }
    }

    public Step evaluate(EventAttempt attempt, EventFoundation.Lineage lineage,
            EventFoundation.Registry registry, List<Binding> bindings,
            OptionalReplacementPreferences preferences, EventAbilities.RulesView view) {
        Objects.requireNonNull(attempt, "attempt");
        Objects.requireNonNull(lineage, "lineage");
        Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(preferences, "preferences");
        Objects.requireNonNull(view, "view");
        if (bindings.contains(null)) throw new IllegalArgumentException("Null replacement binding");
        // Ambiguous IDs are invalid even if the duplicate would be reached
        // only after a prior replacement proposal has already run.
        java.util.Set<UUID> bindingIds = new java.util.HashSet<>();
        for (Binding binding : bindings)
            if (!bindingIds.add(binding.ability.id()))
                throw new IllegalArgumentException("Duplicate replacement binding");
        EventAttempt current = attempt;
        EventFoundation.Lineage state = lineage;
        while (true) {
            Binding selected = null;
            EventFoundation.Registration source = null;
            for (EventFoundation.Registration r : registry.snapshot()) {
                if (!r.replacement() || state.consumed(r.abilityId())) continue;
                // Never offer a replacement from an expired battlefield incarnation.
                SourceSnapshot live=view.source(r.source().cardId());
                if(live==null
                        || !live.cardId().equals(r.source().cardId())
                        || live.battlefieldGeneration()!=r.source().battlefieldGeneration()
                        || !live.controllerId().equals(r.source().controllerId())
                        || !live.zone().equals(r.source().zone()))
                    continue;
                Binding matching = null;
                for (Binding binding : bindings) {
                    if (binding == null) throw new IllegalArgumentException("Null binding");
                    if (binding.ability.id().equals(r.abilityId())) {
                        if (matching != null)
                            throw new IllegalArgumentException("Duplicate replacement binding");
                        matching = binding;
                    }
                }
                if (matching != null
                        && matching.ability.sourceCardId().equals(r.source().cardId())
                        && matching.ability.attemptType().isInstance(current)
                        && applies(matching.ability, current, view)) {
                    selected = matching; source = r;
                }
                if (selected != null) break;
            }
            if (selected == null) return new Step(current, state, null, null, null, false);
            if (selected.optional) {
                OptionalReplacementPreferences.Choice choice = preferences.get(selected.ability.id());
                if (choice == OptionalReplacementPreferences.Choice.ASK_EVERY_TIME)
                    return new Step(current, state, selected.ability.id(), source.source().controllerId(), source.source(), false);
                if (choice == OptionalReplacementPreferences.Choice.AUTO_NO) {
                    state = state.mark(selected.ability.id());
                    continue;
                }
            }
            state = state.mark(selected.ability.id());
            ReplacementResult result = propose(selected.ability, current, view);
            if (result == null) throw new IllegalStateException("Null replacement result");
            if (result.kind() == ReplacementResult.Kind.PREVENT)
                return new Step(null, state, null, null, null, true);
            if (result.kind() == ReplacementResult.Kind.EXPAND)
                return new Step(null,state,null,null,null,false,result.children());
            current = Objects.requireNonNull(result.rewritten(), "rewritten attempt");
        }
    }

    /** Resume after a separately validated decision; does not read updated preferences. */
    public Step answer(Step pending, UUID actor, UUID abilityId,
            PendingOptionalReplacement.Answer answer, EventFoundation.Registry registry,
            List<Binding> bindings, EventAbilities.RulesView view) {
        Objects.requireNonNull(pending, "pending");
        Objects.requireNonNull(answer, "answer");
        if (!pending.awaitingChoice() || !pending.pendingAbility().equals(abilityId))
            throw new IllegalArgumentException("Not the pending ability");
        if (!pending.pendingController().equals(actor)) throw new SecurityException("Wrong controller");
        Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(view, "view");
        Binding binding = null;
        for (Binding b : bindings) {
            Objects.requireNonNull(b, "binding");
            if (b.ability.id().equals(abilityId)) {
                if (binding != null) throw new IllegalArgumentException("Duplicate pending ability binding");
                binding = b;
            }
        }
        if (binding == null || !binding.optional)
            throw new IllegalArgumentException("Missing optional ability");
        EventFoundation.Registration active = null;
        for (EventFoundation.Registration r : registry.snapshot())
            if (r.abilityId().equals(abilityId)) {
                if (active != null) throw new IllegalStateException("Duplicate active ability registration");
                active=r;
            }
        SourceSnapshot live=pending.pendingSource()==null ? null
                : view.source(pending.pendingSource().cardId());
        if (active == null || !active.replacement()
                || live==null || pending.pendingSource()==null
                || !live.cardId().equals(pending.pendingSource().cardId())
                || live.battlefieldGeneration()!=pending.pendingSource().battlefieldGeneration()
                || !live.controllerId().equals(actor)
                || !live.zone().equals(pending.pendingSource().zone())
                || !active.source().cardId().equals(pending.pendingSource().cardId())
                || active.source().battlefieldGeneration() != pending.pendingSource().battlefieldGeneration()
                || !active.source().zone().equals(pending.pendingSource().zone())
                || !active.source().controllerId().equals(actor)
                || !active.source().cardId().equals(binding.ability.sourceCardId())
                || !binding.ability.attemptType().isInstance(pending.attempt())
                || !applies(binding.ability, pending.attempt(), view))
            throw new IllegalStateException("Pending ability no longer applicable");
        EventFoundation.Lineage state = pending.lineage().mark(abilityId);
        if (answer == PendingOptionalReplacement.Answer.DECLINE)
            return new Step(pending.attempt(), state, null, null, null, false);
        ReplacementResult result = propose(binding.ability, pending.attempt(), view);
        if (result == null) throw new IllegalStateException("Null replacement result");
        if (result.kind() == ReplacementResult.Kind.PREVENT)
            return new Step(null, state, null, null, null, true);
        if (result.kind() == ReplacementResult.Kind.EXPAND)
            return new Step(null,state,null,null,null,false,result.children());
        return new Step(Objects.requireNonNull(result.rewritten()), state, null, null, null, false);
    }
    private static <A extends EventAttempt> boolean applies(EventAbilities.Replacement<A> a,
            EventAttempt attempt, EventAbilities.RulesView view) {
        return a.applies(a.attemptType().cast(attempt), view);
    }
    private static <A extends EventAttempt> ReplacementResult propose(EventAbilities.Replacement<A> a,
            EventAttempt attempt, EventAbilities.RulesView view) {
        return a.propose(a.attemptType().cast(attempt), view);
    }
}
