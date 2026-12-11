package com.visitor.persistence;

import java.util.Objects;

/** Immutable pre/post-match rating delta recorded on ranked PvP match summaries. */
public final class MatchRankDeltaRecord {
    public static final String LADDER_CONSTRUCTED = "CONSTRUCTED";
    public static final String LADDER_DRAFT = "DRAFT";

    public final String ladder;
    public final int oldRating;
    public final int newRating;
    public final int delta;
    public final String oldTier;
    public final String newTier;

    public MatchRankDeltaRecord(String ladder,
                                int oldRating,
                                int newRating,
                                int delta,
                                String oldTier,
                                String newTier) {
        this.ladder = (ladder == null || ladder.isEmpty()) ? LADDER_CONSTRUCTED : ladder;
        this.oldRating = oldRating;
        this.newRating = newRating;
        this.delta = delta;
        this.oldTier = oldTier == null ? "" : oldTier;
        this.newTier = newTier == null ? "" : newTier;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MatchRankDeltaRecord)) return false;
        MatchRankDeltaRecord that = (MatchRankDeltaRecord) o;
        return oldRating == that.oldRating
                && newRating == that.newRating
                && delta == that.delta
                && Objects.equals(ladder, that.ladder)
                && Objects.equals(oldTier, that.oldTier)
                && Objects.equals(newTier, that.newTier);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ladder, oldRating, newRating, delta, oldTier, newTier);
    }
}
