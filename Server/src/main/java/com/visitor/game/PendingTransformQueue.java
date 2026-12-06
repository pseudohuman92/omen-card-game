package com.visitor.game;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** FIFO safe-checkpoint queue with at most one pending request per live card identity. */
public final class PendingTransformQueue {
    private final Map<UUID, PendingTransform> pending = new LinkedHashMap<>();

    /** Enqueue once per card identity; duplicate requests do not reorder the queue. */
    public boolean enqueue(PendingTransform request) {
        if (request == null) throw new IllegalArgumentException("Missing pending Transform");
        request.validateStillPending();
        if (pending.containsKey(request.cardId())) return false;
        pending.put(request.cardId(), request);
        return true;
    }

    /** Inspect the next request without consuming it. */
    public PendingTransform peek() {
        return pending.isEmpty() ? null : pending.values().iterator().next();
    }

    /** Remove and return the next request; checkpoint code must revalidate before applying it. */
    public PendingTransform poll() {
        if (pending.isEmpty()) return null;
        Map.Entry<UUID, PendingTransform> first = pending.entrySet().iterator().next();
        pending.remove(first.getKey());
        return first.getValue();
    }

    /** Remove a card's queued request after cancellation or zone/game cleanup. */
    public boolean remove(UUID cardId) {
        return cardId != null && pending.remove(cardId) != null;
    }

    public boolean isEmpty() { return pending.isEmpty(); }
    public int size() { return pending.size(); }
}
