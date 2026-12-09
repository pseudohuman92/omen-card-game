package com.visitor.game.events;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Match-owned optional replacement preference store. No gameplay dispatch is wired yet.
 * Call lifecycle reset hooks at source exit, control change, Transform or copy boundaries.
 */
public final class OptionalReplacementPreferences {
    public enum Choice { ASK_EVERY_TIME, AUTO_YES, AUTO_NO }
    private static final class Entry {
        final UUID card;
        final UUID controller;
        final long generation;
        final Choice choice;
        Entry(SourceSnapshot source, Choice choice) {
            card = source.cardId();
            controller = source.controllerId();
            generation = source.battlefieldGeneration();
            this.choice = choice;
        }
        boolean matches(SourceSnapshot source) {
            return card.equals(source.cardId()) && controller.equals(source.controllerId())
                    && generation == source.battlefieldGeneration();
        }
    }
    private final EventFoundation.Registry registry;
    private final Map<UUID, Entry> entries = new HashMap<>();
    public OptionalReplacementPreferences(EventFoundation.Registry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }
    private EventFoundation.Registration active(UUID abilityId) {
        Objects.requireNonNull(abilityId, "ability");
        for (EventFoundation.Registration r : registry.snapshot())
            if (r.abilityId().equals(abilityId) && r.replacement()) return r;
        return null;
    }
    /** Caller must be the current controller of an active registered replacement. */
    public void set(UUID actor, UUID abilityId, Choice choice) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(choice, "choice");
        EventFoundation.Registration registration = active(abilityId);
        if (registration == null) throw new IllegalArgumentException("Inactive replacement ability");
        SourceSnapshot source = registration.source();
        if (!actor.equals(source.controllerId())) throw new SecurityException("Not current controller");
        if (choice == Choice.ASK_EVERY_TIME) entries.remove(abilityId);
        else entries.put(abilityId, new Entry(source, choice));
    }
    /**
     * Authorize an automatic optional choice against the actual live source,
     * not merely a stale registry entry. This mutation affects future
     * evaluations only; pending manual decisions retain their issued policy.
     */
    public void setValidated(UUID actor, UUID abilityId, Choice choice,
            EventAbilities.RulesView view) {
        Objects.requireNonNull(view, "view");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(choice, "choice");
        EventFoundation.Registration registration = active(abilityId);
        if (registration == null) throw new IllegalArgumentException("Inactive replacement ability");
        SourceSnapshot registered = registration.source();
        SourceSnapshot live = view.source(registered.cardId());
        if (live == null || !live.cardId().equals(registered.cardId())
                || !live.controllerId().equals(registered.controllerId())
                || live.battlefieldGeneration() != registered.battlefieldGeneration()
                || !live.zone().equals(registered.zone()))
            throw new IllegalStateException("Stale optional replacement source");
        if (!actor.equals(live.controllerId()))
            throw new SecurityException("Not current controller");
        set(actor, abilityId, choice);
    }

    public Choice get(UUID abilityId) {
        EventFoundation.Registration registration = active(abilityId);
        Entry entry = entries.get(abilityId);
        if (registration == null || entry == null) return Choice.ASK_EVERY_TIME;
        if (!entry.matches(registration.source())) {
            entries.remove(abilityId);
            return Choice.ASK_EVERY_TIME;
        }
        return entry.choice;
    }
    /** Explicit lifecycle invalidation: departure, control change, Transform or copy. */
    public int resetSource(UUID cardId) {
        Objects.requireNonNull(cardId, "card");
        int count = 0;
        java.util.Iterator<Map.Entry<UUID, Entry>> it = entries.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue().card.equals(cardId)) {
                it.remove();
                count++;
            }
        }
        return count;
    }
    public void resetAbility(UUID abilityId) {
        entries.remove(Objects.requireNonNull(abilityId, "ability"));
    }
}
