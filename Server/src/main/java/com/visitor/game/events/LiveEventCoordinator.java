package com.visitor.game.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Match-owned live replacement and event coordinator.
 * Owns the active replacement registry, ordered bindings, lifecycle-scoped
 * optional preferences, and match-lifetime committed fact log. Zero static state.
 */
public final class LiveEventCoordinator {

    private final EventFoundation.Registry registry = new EventFoundation.Registry();
    private final OptionalReplacementPreferences preferences = new OptionalReplacementPreferences(registry);
    private final Map<UUID, MixedReplacementResolver.Binding> bindingsByAbility = new LinkedHashMap<>();
    private final List<EventFact> committedFacts = new ArrayList<>();

    public EventFoundation.Registry registry() {
        return registry;
    }

    public OptionalReplacementPreferences preferences() {
        return preferences;
    }

    public boolean hasActiveReplacements() {
        return !bindingsByAbility.isEmpty();
    }

    public List<MixedReplacementResolver.Binding> bindingsSnapshot() {
        return Collections.unmodifiableList(new ArrayList<>(bindingsByAbility.values()));
    }

    public void registerMandatoryReplacement(SourceSnapshot source,
            EventAbilities.Replacement<?> replacement) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(replacement, "replacement");
        UUID abilityId = replacement.id();
        registry.register(abilityId, source, true);
        bindingsByAbility.put(abilityId, new MixedReplacementResolver.Binding(replacement, false));
    }

    public void registerOptionalReplacement(SourceSnapshot source,
            EventAbilities.Replacement<?> replacement, String approvedText) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(replacement, "replacement");
        if (approvedText == null || approvedText.trim().isEmpty())
            throw new IllegalArgumentException("Live optional replacement requires approved ability text");
        UUID abilityId = replacement.id();
        registry.register(abilityId, source, true);
        bindingsByAbility.put(abilityId, new MixedReplacementResolver.Binding(replacement, true, approvedText));
    }

    /** Lifecycle-A reset on battlefield departure: unregister abilities and clear preferences. */
    public int unregisterForSource(UUID cardId, long battlefieldGeneration) {
        Objects.requireNonNull(cardId, "cardId");
        List<UUID> removedIds = new ArrayList<>();
        for (EventFoundation.Registration r : registry.snapshotSource(cardId)) {
            if (r.source().battlefieldGeneration() == battlefieldGeneration) {
                removedIds.add(r.abilityId());
            }
        }
        int count = registry.unregisterSource(cardId, battlefieldGeneration);
        for (UUID abilityId : removedIds) {
            bindingsByAbility.remove(abilityId);
            preferences.resetAbility(abilityId);
        }
        preferences.resetSource(cardId);
        return count;
    }

    /** Lifecycle-A reset on controller change: rebind controller and clear preferences. */
    public int rebindController(UUID cardId, long battlefieldGeneration, UUID newControllerId) {
        Objects.requireNonNull(cardId, "cardId");
        Objects.requireNonNull(newControllerId, "newControllerId");
        int count = registry.rebindController(cardId, battlefieldGeneration, newControllerId);
        preferences.resetSource(cardId);
        return count;
    }

    /** Lifecycle-A reset on Transform to new identity or copy. */
    public int resetPreferencesForSource(UUID cardId) {
        Objects.requireNonNull(cardId, "cardId");
        return preferences.resetSource(cardId);
    }

    public void setPreference(UUID actor, UUID abilityId,
            OptionalReplacementPreferences.Choice choice, EventAbilities.RulesView liveView) {
        preferences.setValidated(actor, abilityId, choice, liveView);
    }

    public OptionalReplacementPreferences.Choice getPreference(UUID abilityId) {
        return preferences.get(abilityId);
    }

    /** Evaluate a single attempt through mixed mandatory/optional replacements in depth-first order. */
    public ReplacementChildContinuation.State evaluateSingleAttempt(
            EventAttempt root, EventAbilities.RulesView view) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(view, "view");
        MixedReplacementResolver resolver = new MixedReplacementResolver();
        List<MixedReplacementResolver.Binding> snapshot = bindingsSnapshot();
        return new ReplacementChildContinuation().start(
                root,
                new EventFoundation.Lineage(root.id()),
                (attempt, lineage) -> {
                    MixedReplacementResolver.Step step = resolver.evaluate(
                            attempt, lineage, registry, snapshot, preferences, view);
                    if (step.awaitingChoice()) {
                        return ReplacementChildContinuation.Outcome.pending(
                                step.attempt(), step.lineage(), step.pendingAbility());
                    }
                    if (step.expanded()) {
                        return ReplacementChildContinuation.Outcome.expand(
                                step.children(), step.lineage());
                    }
                    if (step.prevented()) {
                        return ReplacementChildContinuation.Outcome.prevent(step.lineage());
                    }
                    return ReplacementChildContinuation.Outcome.commit(
                            step.attempt(), step.lineage());
                });
    }

    public ReplacementBatchSession createBatchSession(
            List<EventAttempt> roots, EventAbilities.RulesView view) {
        Objects.requireNonNull(roots, "roots");
        Objects.requireNonNull(view, "view");
        return new ReplacementBatchSession(roots, registry, bindingsSnapshot(), preferences, view);
    }

    public void recordCommittedFact(EventFact fact) {
        committedFacts.add(Objects.requireNonNull(fact, "fact"));
    }

    public void recordCommittedFacts(List<? extends EventFact> facts) {
        Objects.requireNonNull(facts, "facts");
        committedFacts.addAll(facts);
    }

    public List<EventFact> committedFacts() {
        return Collections.unmodifiableList(new ArrayList<>(committedFacts));
    }
}
