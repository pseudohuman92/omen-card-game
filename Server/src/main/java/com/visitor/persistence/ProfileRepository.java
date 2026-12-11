package com.visitor.persistence;

import java.util.Optional;
import java.util.UUID;

/** Repository abstraction for persistent player profiles and match/tutorial counters. */
public interface ProfileRepository {
    Optional<PlayerProfileRecord> findById(UUID playerId);

    PlayerProfileRecord upsert(PlayerProfileRecord profile);

    void recordMatchOutcome(UUID playerId, boolean won, long completedAtEpochMs);

    void markTutorialChapterCompleted(UUID playerId, String scenarioId, boolean tutorialComplete, long updatedAtEpochMs);

    void updateRank(UUID playerId, String ladder, PlayerRankRecord updatedRank, long updatedAtEpochMs);

    void updateCardVariantPreference(UUID playerId, String canonicalCardId, String encodedSpec, long updatedAtEpochMs);

    void grantCardVariantOwnership(UUID playerId, String ownershipKey, long updatedAtEpochMs);
}
