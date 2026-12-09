package com.visitor.game.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Isolated migration foundation. Does not intercept legacy actions, dispatch triggers,
 * or choose replacement ordering; those require the approved rules contract.
 */
public final class EventFoundation {
    public static final class Registration {
        private final UUID abilityId;
        private final SourceSnapshot source;
        private final long order;
        private final boolean replacement;
        private Registration(UUID abilityId, SourceSnapshot source, long order, boolean replacement) {
            this.abilityId = abilityId;
            this.source = source;
            this.order = order;
            this.replacement = replacement;
        }
        public UUID abilityId() { return abilityId; }
        public SourceSnapshot source() { return source; }
        public long order() { return order; }
        public boolean replacement() { return replacement; }
    }

    /** Registry is intentionally match-owned and has no static/global state. */
    public static final class Registry {
        private final Map<UUID, Registration> registrations = new HashMap<>();
        private long nextOrder;
        public void register(UUID abilityId, SourceSnapshot source, boolean replacement) {
            Objects.requireNonNull(abilityId, "ability");
            Objects.requireNonNull(source, "source");
            if (registrations.containsKey(abilityId))
                throw new IllegalArgumentException("Duplicate active ability ID");
            registrations.put(abilityId, new Registration(abilityId, source, nextOrder++, replacement));
        }
        public boolean unregister(UUID abilityId) { return registrations.remove(abilityId) != null; }
        public List<Registration> snapshot() {
            List<Registration> result = new ArrayList<>(registrations.values());
            result.sort((a, b) -> Long.compare(a.order(), b.order()));
            return Collections.unmodifiableList(result);
        }
        /** Remove only registrations owned by this battlefield incarnation. */
        public int unregisterSource(UUID cardId, long generation) {
            Objects.requireNonNull(cardId, "card");
            if (generation < 0) throw new IllegalArgumentException("Negative generation");
            int before = registrations.size();
            registrations.values().removeIf(r -> r.source().cardId().equals(cardId)
                    && r.source().battlefieldGeneration() == generation);
            return before - registrations.size();
        }
        /** Snapshot active registrations of one source without exposing the registry. */
        public List<Registration> snapshotSource(UUID cardId) {
            Objects.requireNonNull(cardId, "card");
            List<Registration> result = new ArrayList<>();
            for (Registration registration : snapshot())
                if (registration.source().cardId().equals(cardId)) result.add(registration);
            return Collections.unmodifiableList(result);
        }
        /** Rebind only one live incarnation on controller change, preserving ability IDs.
         * Re-registration order is explicit and never changes unrelated sources. */
        public int rebindController(UUID cardId, long generation, UUID controllerId) {
            Objects.requireNonNull(cardId, "card");
            Objects.requireNonNull(controllerId, "controller");
            if (generation < 0) throw new IllegalArgumentException("Negative generation");
            List<Registration> selected = new ArrayList<>();
            for (Registration registration : snapshot())
                if (registration.source().cardId().equals(cardId)
                        && registration.source().battlefieldGeneration() == generation)
                    selected.add(registration);
            for (Registration registration : selected) {
                SourceSnapshot prior = registration.source();
                registrations.put(registration.abilityId(), new Registration(registration.abilityId(),
                        new SourceSnapshot(prior.cardId(), controllerId, prior.zone(),
                                prior.battlefieldGeneration()), nextOrder++, registration.replacement()));
            }
            return selected.size();
        }
        public int size() { return registrations.size(); }
    }

    /** One proposed event's applied/declined replacement IDs, copied to rewritten children. */
    public static final class Lineage {
        private final EventId root;
        private final Set<UUID> consumed;
        public Lineage(EventId root) {
            this(root, Collections.emptySet());
        }
        private Lineage(EventId root, Set<UUID> consumed) {
            this.root = Objects.requireNonNull(root, "root");
            this.consumed = Collections.unmodifiableSet(new HashSet<>(consumed));
        }
        public EventId root() { return root; }
        public boolean consumed(UUID abilityId) { return consumed.contains(abilityId); }
        public Set<UUID> consumedIds() { return consumed; }
        public Lineage mark(UUID abilityId) {
            Objects.requireNonNull(abilityId, "ability");
            if (consumed.contains(abilityId)) throw new IllegalArgumentException("Already applied or declined");
            Set<UUID> next = new HashSet<>(consumed);
            next.add(abilityId);
            return new Lineage(root, next);
        }
        public Lineage child() { return new Lineage(root, consumed); }
    }

    /** A read-only collection frame; does not commit actions or publish legacy events. */
    public static final class Frame {
        private final List<EventFact> facts = new ArrayList<>();
        public void record(EventFact fact) {
            Objects.requireNonNull(fact, "fact");
            if (fact.sequence() != facts.size())
                throw new IllegalArgumentException("Noncontiguous fact sequence");
            facts.add(fact);
        }
        public void reserve(int additional) {
            if(additional<0)throw new IllegalArgumentException("Negative fact reservation");
            ((ArrayList<EventFact>)facts).ensureCapacity(facts.size()+additional);
        }
        /** Validate and reserve a complete fact batch before publication. */
        public void recordAll(java.util.List<? extends EventFact> batch) {
            Objects.requireNonNull(batch,"batch");
            long expected=facts.size();
            for(EventFact fact:batch) {
                Objects.requireNonNull(fact,"fact");
                if(fact.sequence()!=expected++)
                    throw new IllegalArgumentException("Noncontiguous fact sequence");
            }
            if(facts instanceof ArrayList)
                ((ArrayList<EventFact>)facts).ensureCapacity(facts.size()+batch.size());
            facts.addAll(batch);
        }
        public long nextSequence() { return facts.size(); }
        public List<EventFact> facts() {
            return Collections.unmodifiableList(new ArrayList<>(facts));
        }
    }
}
