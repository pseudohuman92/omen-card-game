package com.visitor.game.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Transaction-local capture buffer for the approved enclosing-boundary policy.
 * Captures remain invisible to the stack until the enclosing operation commits.
 * This class does not dispatch abilities, publish events or open priority windows.
 */
public final class EnclosingTriggerBoundary {
    private static final class Entry {
        final EventAbilities.CapturedTrigger capture;
        final long registrationOrder;
        final long occurrenceOrder;
        Entry(EventAbilities.CapturedTrigger capture, long registrationOrder, long occurrenceOrder) {
            this.capture = capture;
            this.registrationOrder = registrationOrder;
            this.occurrenceOrder = occurrenceOrder;
        }
    }

    private final UUID turnPlayer;
    private final Map<UUID, EventFoundation.Registration> registrations = new HashMap<>();
    private final List<Entry> pending = new ArrayList<>();
    private boolean closed;

    public EnclosingTriggerBoundary(UUID turnPlayer, EventFoundation.Registry registry) {
        this.turnPlayer = Objects.requireNonNull(turnPlayer, "turn player");
        Objects.requireNonNull(registry, "registry");
        for (EventFoundation.Registration registration : registry.snapshot()) {
            if (!registration.replacement()
                    && registrations.putIfAbsent(registration.abilityId(), registration) != null)
                throw new IllegalArgumentException("Duplicate trigger registration");
        }
    }

    /** Capture committed observations only; callers must not pass proposals. */
    public void capture(EventAbilities.CapturedTrigger trigger) {
        if (closed) throw new IllegalStateException("Trigger boundary closed");
        Objects.requireNonNull(trigger, "trigger");
        EventFoundation.Registration registration = registrations.get(trigger.abilityId());
        if (registration == null)
            throw new IllegalArgumentException("Unregistered trigger ability");
        if (!registration.source().cardId().equals(trigger.source().cardId())
                || registration.source().battlefieldGeneration() != trigger.source().battlefieldGeneration()
                || !registration.source().controllerId().equals(trigger.source().controllerId())
                || !registration.source().zone().equals(trigger.source().zone()))
            throw new IllegalArgumentException("Trigger source incarnation mismatch");
        pending.add(new Entry(trigger, registration.order(), pending.size()));
    }

    /**
     * Return placement order: turn-player captures first, then other controllers,
     * registration order, then occurrence order. The stack's LIFO behavior is
     * intentionally separate from this ordering.
     */
    public List<EventAbilities.CapturedTrigger> commit() {
        if (closed) throw new IllegalStateException("Trigger boundary closed");
        // Construct the immutable publication transcript before closing the
        // boundary. Allocation or sorting failures cannot consume pending
        // captures or leave a partially published result.
        List<Entry> ordered = new ArrayList<>(pending);
        ordered.sort(Comparator
                .comparingInt((Entry entry) -> entry.capture.source().controllerId().equals(turnPlayer) ? 0 : 1)
                .thenComparingLong(entry -> entry.registrationOrder)
                .thenComparingLong(entry -> entry.occurrenceOrder));
        List<EventAbilities.CapturedTrigger> result = new ArrayList<>();
        for (Entry entry : ordered) result.add(entry.capture);
        List<EventAbilities.CapturedTrigger> immutable =
                Collections.unmodifiableList(result);
        closed = true;
        pending.clear();
        return immutable;
    }

    /** Aborted enclosing operations publish no captured triggers. */
    public void abort() {
        if (closed) throw new IllegalStateException("Trigger boundary closed");
        closed = true;
        pending.clear();
    }
}
