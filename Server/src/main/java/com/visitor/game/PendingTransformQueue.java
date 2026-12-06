package com.visitor.game;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** FIFO safe-checkpoint queue with at most one pending request per live card identity. */
public final class PendingTransformQueue {
    private final Map<UUID, PendingTransform> pending = new LinkedHashMap<>();
    private boolean processing;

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
        if (processing) throw new IllegalStateException("Cannot dequeue during Transform checkpoint");
        if (pending.isEmpty()) return null;
        Map.Entry<UUID, PendingTransform> first = pending.entrySet().iterator().next();
        pending.remove(first.getKey());
        return first.getValue();
    }

    /**
     * Run one request at a caller-established safe checkpoint. The executor must
     * complete form/ability/attachment/lethal transition before returning.
     * Failure retains the request for explicit recovery; this queue does not
     * roll back mutations performed by the executor.
     */
    public boolean processNextAtCheckpoint(java.util.function.Consumer<PendingTransform> executor) {
        if (executor == null) throw new IllegalArgumentException("Missing Transform executor");
        if (processing) throw new IllegalStateException("Transform checkpoint already processing");
        PendingTransform request = peek();
        if (request == null) return false;
        processing = true;
        try {
            request.validateStillPending();
            executor.accept(request);
            // A successful callback must have committed the approved destination.
            // Never silently discard a request after a no-op or wrong-form callback.
            if (!request.destinationId().equals(request.card().getTransformProgress().transformedDestination()))
                throw new IllegalStateException("Transform checkpoint did not commit approved destination");
            // A callback may enqueue additional work; only acknowledge the head
            // that was successfully processed, preserving FIFO order.
            if (peek() != request)
                throw new IllegalStateException("Transform queue head changed during checkpoint");
            pending.remove(request.cardId());
            return true;
        } finally {
            processing = false;
        }
    }

    /** Remove a card's queued request after cancellation or zone/game cleanup. */
    public boolean remove(UUID cardId) {
        if (processing && peek() != null && peek().cardId().equals(cardId))
            throw new IllegalStateException("Cannot cancel active Transform checkpoint");
        return cardId != null && pending.remove(cardId) != null;
    }

    public boolean isEmpty() { return pending.isEmpty(); }
    public int size() { return pending.size(); }
}
