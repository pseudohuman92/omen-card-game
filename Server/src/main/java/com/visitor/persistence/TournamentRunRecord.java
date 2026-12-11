package com.visitor.persistence;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable domain record for a persistent 7-Win / 3-Loss Tournament Run ({@code OMEN-RUNS-001}).
 *
 * <p>For {@link Format#CONSTRUCTED}, {@link #activeDeck} is locked for the duration of the run and
 * {@link #draftPool} is empty. For {@link Format#DRAFT} ({@code RUN-1B}), {@link #draftPool} stores
 * the immutable 40-card drafted pool while {@link #activeDeck} stores the currently active
 * 30–40 card deck editable between matches.
 */
public final class TournamentRunRecord {
    public static final int MAX_WINS = 7;
    public static final int MAX_LOSSES = 3;

    public enum Format {
        CONSTRUCTED,
        DRAFT;

        public static Format fromString(String raw) {
            if (raw == null || raw.trim().isEmpty()) {
                return CONSTRUCTED;
            }
            return Format.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        }
    }

    public enum Status {
        ACTIVE,
        COMPLETED_TROPHY,
        ELIMINATED,
        RESIGNED;

        public boolean isTerminal() {
            return this != ACTIVE;
        }

        public static Status fromString(String raw) {
            if (raw == null || raw.trim().isEmpty()) {
                return ACTIVE;
            }
            return Status.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        }
    }

    public final UUID runId;
    public final UUID playerId;
    public final Format format;
    public final Status status;
    public final int wins;
    public final int losses;
    public final List<String> activeDeck;
    public final List<String> draftPool;
    public final List<String> matchIds;
    public final UUID sourceDraftId;
    public final long createdAtEpochMs;
    public final long updatedAtEpochMs;
    public final long completedAtEpochMs;
    public final int version;
    public final List<String> sideboard;
    public final boolean bestOfThree;

    public TournamentRunRecord(UUID runId,
                               UUID playerId,
                               Format format,
                               Status status,
                               int wins,
                               int losses,
                               List<String> activeDeck,
                               List<String> draftPool,
                               List<String> matchIds,
                               UUID sourceDraftId,
                               long createdAtEpochMs,
                               long updatedAtEpochMs,
                               long completedAtEpochMs,
                               int version) {
        this(runId, playerId, format, status, wins, losses, activeDeck, draftPool, matchIds,
                sourceDraftId, createdAtEpochMs, updatedAtEpochMs, completedAtEpochMs, version,
                Collections.emptyList(), false);
    }

    public TournamentRunRecord(UUID runId,
                               UUID playerId,
                               Format format,
                               Status status,
                               int wins,
                               int losses,
                               List<String> activeDeck,
                               List<String> draftPool,
                               List<String> matchIds,
                               UUID sourceDraftId,
                               long createdAtEpochMs,
                               long updatedAtEpochMs,
                               long completedAtEpochMs,
                               int version,
                               List<String> sideboard,
                               boolean bestOfThree) {
        this.runId = Objects.requireNonNull(runId, "runId");
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.format = Objects.requireNonNull(format, "format");
        this.status = Objects.requireNonNull(status, "status");
        this.wins = Math.max(0, Math.min(MAX_WINS, wins));
        this.losses = Math.max(0, Math.min(MAX_LOSSES, losses));
        this.activeDeck = activeDeck == null || activeDeck.isEmpty()
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(activeDeck));
        this.draftPool = draftPool == null || draftPool.isEmpty()
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(draftPool));
        this.matchIds = matchIds == null || matchIds.isEmpty()
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(matchIds));
        this.sourceDraftId = sourceDraftId;
        this.createdAtEpochMs = createdAtEpochMs;
        this.updatedAtEpochMs = updatedAtEpochMs;
        this.completedAtEpochMs = completedAtEpochMs;
        this.version = Math.max(1, version);
        this.sideboard = sideboard == null || sideboard.isEmpty()
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(sideboard));
        this.bestOfThree = bestOfThree;
    }

    public static TournamentRunRecord newConstructedRun(UUID runId,
                                                        UUID playerId,
                                                        List<String> lockedDeck,
                                                        long nowEpochMs) {
        return newConstructedRun(runId, playerId, lockedDeck, Collections.emptyList(), false, nowEpochMs);
    }

    public static TournamentRunRecord newConstructedRun(UUID runId,
                                                        UUID playerId,
                                                        List<String> lockedDeck,
                                                        List<String> lockedSideboard,
                                                        boolean bestOfThree,
                                                        long nowEpochMs) {
        return new TournamentRunRecord(
                runId,
                playerId,
                Format.CONSTRUCTED,
                Status.ACTIVE,
                0,
                0,
                lockedDeck,
                Collections.emptyList(),
                Collections.emptyList(),
                null,
                nowEpochMs,
                nowEpochMs,
                0L,
                1,
                lockedSideboard,
                bestOfThree);
    }

    public static TournamentRunRecord newDraftRun(UUID runId,
                                                  UUID playerId,
                                                  UUID sourceDraftId,
                                                  List<String> draftPool,
                                                  List<String> initialActiveDeck,
                                                  long nowEpochMs) {
        return newDraftRun(runId, playerId, sourceDraftId, draftPool, initialActiveDeck, false, nowEpochMs);
    }

    public static TournamentRunRecord newDraftRun(UUID runId,
                                                  UUID playerId,
                                                  UUID sourceDraftId,
                                                  List<String> draftPool,
                                                  List<String> initialActiveDeck,
                                                  boolean bestOfThree,
                                                  long nowEpochMs) {
        return new TournamentRunRecord(
                runId,
                playerId,
                Format.DRAFT,
                Status.ACTIVE,
                0,
                0,
                initialActiveDeck,
                draftPool,
                Collections.emptyList(),
                sourceDraftId,
                nowEpochMs,
                nowEpochMs,
                0L,
                1,
                Collections.emptyList(),
                bestOfThree);
    }

    /** Convenience alias for the locked/active deck played in matches. */
    public List<String> lockedDeck() {
        return activeDeck;
    }

    /** Constructed runs are always locked; completed/resigned runs are also locked. */
    public boolean isDeckLocked() {
        return format == Format.CONSTRUCTED || status != Status.ACTIVE;
    }

    public boolean isActive() {
        return status == Status.ACTIVE;
    }

    public int recordDifferential() {
        return wins - losses;
    }

    public boolean hasRecordedMatch(UUID matchId) {
        return matchId != null && matchIds.contains(matchId.toString());
    }

    /**
     * Atomically computes the next state for a completed match.
     * Returns {@code this} unchanged if the run is already terminal or if {@code matchId} was already recorded.
     */
    public TournamentRunRecord withMatchResult(UUID matchId, boolean won, long completedAtEpochMs) {
        if (matchId == null || status != Status.ACTIVE || hasRecordedMatch(matchId)) {
            return this;
        }
        int nextWins = won ? Math.min(MAX_WINS, wins + 1) : wins;
        int nextLosses = won ? losses : Math.min(MAX_LOSSES, losses + 1);
        Status nextStatus;
        if (nextWins >= MAX_WINS) {
            nextStatus = Status.COMPLETED_TROPHY;
        } else if (nextLosses >= MAX_LOSSES) {
            nextStatus = Status.ELIMINATED;
        } else {
            nextStatus = Status.ACTIVE;
        }
        List<String> updatedMatches = new ArrayList<>(matchIds.size() + 1);
        updatedMatches.addAll(matchIds);
        updatedMatches.add(matchId.toString());
        long nextUpdated = Math.max(updatedAtEpochMs, completedAtEpochMs);
        long nextCompleted = nextStatus == Status.ACTIVE ? 0L : nextUpdated;
        return new TournamentRunRecord(
                runId,
                playerId,
                format,
                nextStatus,
                nextWins,
                nextLosses,
                activeDeck,
                draftPool,
                updatedMatches,
                sourceDraftId,
                createdAtEpochMs,
                nextUpdated,
                nextCompleted,
                version + 1,
                sideboard,
                bestOfThree);
    }

    /**
     * Produces a new Draft Run record with an updated between-match active deck ({@code RUN-1B}).
     *
     * @throws IllegalStateException if this run is Constructed or no longer {@link Status#ACTIVE}.
     */
    public TournamentRunRecord withUpdatedDraftDeck(List<String> updatedActiveDeck, long nowEpochMs) {
        if (format != Format.DRAFT) {
            throw new IllegalStateException("Constructed run decks are locked and cannot be edited");
        }
        if (status != Status.ACTIVE) {
            throw new IllegalStateException("Cannot edit deck of a non-active run");
        }
        return new TournamentRunRecord(
                runId,
                playerId,
                format,
                status,
                wins,
                losses,
                updatedActiveDeck,
                draftPool,
                matchIds,
                sourceDraftId,
                createdAtEpochMs,
                Math.max(updatedAtEpochMs, nowEpochMs),
                completedAtEpochMs,
                version + 1,
                sideboard,
                bestOfThree);
    }

    /** Transitions an active run to {@link Status#RESIGNED}. Terminal runs are returned unchanged. */
    public TournamentRunRecord withResigned(long resignedAtEpochMs) {
        if (status != Status.ACTIVE) {
            return this;
        }
        long effectiveTime = Math.max(updatedAtEpochMs, resignedAtEpochMs);
        return new TournamentRunRecord(
                runId,
                playerId,
                format,
                Status.RESIGNED,
                wins,
                losses,
                activeDeck,
                draftPool,
                matchIds,
                sourceDraftId,
                createdAtEpochMs,
                effectiveTime,
                effectiveTime,
                version + 1,
                sideboard,
                bestOfThree);
    }
}
