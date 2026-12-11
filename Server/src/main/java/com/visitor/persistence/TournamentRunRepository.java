package com.visitor.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Durable repository for player 7-Win / 3-Loss Tournament Runs ({@code OMEN-RUNS-001}).
 *
 * <p>All state-mutating operations ({@link #recordMatchOutcome}, {@link #updateActiveDraftDeck},
 * {@link #resignRun}) execute atomically and enforce idempotency so duplicate match callbacks or
 * concurrent writes cannot corrupt win/loss records.
 */
public interface TournamentRunRepository {
    TournamentRunRecord save(TournamentRunRecord run);

    Optional<TournamentRunRecord> findById(UUID playerId, UUID runId);

    List<TournamentRunRecord> listByPlayer(UUID playerId);

    List<TournamentRunRecord> listActiveByPlayer(UUID playerId);

    Optional<TournamentRunRecord> findActiveByPlayerAndFormat(UUID playerId, TournamentRunRecord.Format format);

    /**
     * Atomically records a single match outcome against an active run.
     * Idempotent by {@code matchId}: repeated invocations for the same {@code matchId} or against
     * a terminal run return the existing run without incrementing wins/losses again.
     */
    Optional<TournamentRunRecord> recordMatchOutcome(UUID playerId,
                                                     UUID runId,
                                                     UUID matchId,
                                                     boolean won,
                                                     long completedAtEpochMs);

    /**
     * Atomically updates the active deck of an {@code ACTIVE} Draft run ({@code RUN-1B}).
     *
     * @throws IllegalStateException if the run is not an active Draft run.
     */
    Optional<TournamentRunRecord> updateActiveDraftDeck(UUID playerId,
                                                        UUID runId,
                                                        List<String> normalizedActiveDeck,
                                                        long updatedAtEpochMs);

    /** Atomically marks an {@code ACTIVE} run as {@link TournamentRunRecord.Status#RESIGNED}. */
    Optional<TournamentRunRecord> resignRun(UUID playerId, UUID runId, long resignedAtEpochMs);
}
