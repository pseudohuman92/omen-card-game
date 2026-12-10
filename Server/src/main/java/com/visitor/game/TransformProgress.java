package com.visitor.game;

import java.util.HashSet;
import java.util.Set;

/**
 * Persistent per-instance Transform progress. The caller decides whether an
 * event qualifies; this class only enforces one credit per global turn where
 * required. It never replaces a card or triggers transformation by itself.
 */
public final class TransformProgress {
    private int total;
    private final Set<Integer> creditedTurns = new HashSet<>();
    private final Set<Integer> bankedTurns = new HashSet<>();
    private String transformedDestination;

    /** The evolved form remains recorded even after leaving Play. */
    public String transformedDestination() { return transformedDestination; }

    public boolean isTransformed() { return transformedDestination != null; }

    /** A source may only complete its catalogue-approved evolution. */
    public void markTransformedFrom(String sourceId) {
        if (isTransformed()) throw new IllegalStateException("Instance already transformed");
        String destination = TransformCatalog.destinationFor(sourceId);
        if (destination == null) throw new IllegalArgumentException("Unknown Transform source");
        markTransformed(destination);
    }

    public void markTransformed(String destinationId) {
        if (destinationId == null || !destinationId.startsWith("base.")
                || !TransformCatalog.isTransformDestination(destinationId))
            throw new IllegalArgumentException("Unknown Transform destination");
        if (transformedDestination != null)
            throw new IllegalStateException("Instance already transformed");
        clearAfterTransform();
        transformedDestination = destinationId;
    }

    /**
     * Validate a queued source/destination pair before a safe-checkpoint commit.
     * This is metadata validation only; the caller must finish the form, ability,
     * attachment, and lethal-state transition before marking the card evolved.
     */
    public void validatePendingTransform(String sourceId, String destinationId) {
        requireUntransformed();
        if (sourceId == null || destinationId == null
                || !destinationId.equals(TransformCatalog.destinationFor(sourceId)))
            throw new IllegalArgumentException("Unapproved Transform source/destination");
    }

    public int total() { return total; }

    /** Prevent progress mutation after this instance has evolved. */
    private void requireUntransformed() {
        if (isTransformed()) throw new IllegalStateException("Instance already transformed");
    }

    public boolean creditEvent(int amount) {
        requireUntransformed();
        if (amount <= 0) throw new IllegalArgumentException("Progress must be positive");
        total = Math.addExact(total, amount);
        return true;
    }

    public boolean creditTurn(int turn) {
        requireUntransformed();
        if (turn < 0) throw new IllegalArgumentException("Invalid global turn");
        if (creditedTurns.contains(turn)) return false;
        int nextTotal = Math.addExact(total, 1);
        creditedTurns.add(turn);
        total = nextTotal;
        return true;
    }

    /** Credit a qualifying event once per turn; unqualified events never mutate progress. */
    public boolean creditQualifiedTurn(int turn, boolean qualifies) {
        requireUntransformed();
        if (turn < 0) throw new IllegalArgumentException("Invalid global turn");
        return qualifies && creditTurn(turn);
    }

    /** Seal a completed turn window so later departures preserve its banked credit. */
    public void bankTurn(int turn) {
        if (!isTransformed() && creditedTurns.contains(turn)) {
            bankedTurns.add(turn);
        }
    }

    /** Discard unbanked credit from the interrupted current turn observation window. */
    public boolean discardUnbankedTurn(int turn) {
        if (isTransformed() || bankedTurns.contains(turn) || !creditedTurns.remove(turn)) {
            return false;
        }
        total = Math.max(0, total - 1);
        return true;
    }

    public boolean reached(int threshold) {
        if (threshold <= 0) throw new IllegalArgumentException("Invalid threshold");
        return total >= threshold;
    }

    public void clearAfterTransform() {
        requireUntransformed();
        total = 0;
        creditedTurns.clear();
        bankedTurns.clear();
    }
}
