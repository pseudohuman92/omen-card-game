package com.visitor.persistence;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Repository abstraction for persistent player profiles, match/tutorial counters, and cosmetic store state. */
public interface ProfileRepository {
    Optional<PlayerProfileRecord> findById(UUID playerId);

    PlayerProfileRecord upsert(PlayerProfileRecord profile);

    void recordMatchOutcome(UUID playerId, boolean won, long completedAtEpochMs);

    default void recordMatchOutcome(UUID playerId, boolean won, java.util.Collection<String> factionsPlayed, long completedAtEpochMs) {
        recordMatchOutcome(playerId, won, completedAtEpochMs);
    }

    default void recordRunTrophy(UUID playerId, long completedAtEpochMs) {
        PlayerProfileRecord existing = findById(playerId)
                .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, "", completedAtEpochMs));
        upsert(existing.withRunTrophy(completedAtEpochMs));
    }

    void markTutorialChapterCompleted(UUID playerId, String scenarioId, boolean tutorialComplete, long updatedAtEpochMs);

    void updateRank(UUID playerId, String ladder, PlayerRankRecord updatedRank, long updatedAtEpochMs);

    void updateCardVariantPreference(UUID playerId, String canonicalCardId, String encodedSpec, long updatedAtEpochMs);

    void grantCardVariantOwnership(UUID playerId, String ownershipKey, long updatedAtEpochMs);

    PlayerProfileRecord creditCosmeticCurrency(UUID playerId, int amount, long updatedAtEpochMs);

    CosmeticPurchaseCommit commitCosmeticPurchase(UUID playerId,
                                                  String itemId,
                                                  String idempotencyKey,
                                                  String providerId,
                                                  int shardsToDebit,
                                                  Set<String> grantedCosmeticKeys,
                                                  Set<String> grantedCardVariantKeys,
                                                  long nowEpochMs);

    PlayerProfileRecord updateEquippedCosmetics(UUID playerId,
                                                String equippedThemeId,
                                                String equippedCardBackId,
                                                String equippedEmoteId,
                                                long updatedAtEpochMs);

    default Optional<PlayerProfileRecord> findByEmail(String normalizedEmail) {
        return Optional.empty();
    }

    default PlayerProfileRecord registerAccount(UUID playerId,
                                                String normalizedEmail,
                                                String passwordHash,
                                                String displayName,
                                                long updatedAtEpochMs) {
        PlayerProfileRecord existing = findById(playerId)
                .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, displayName, updatedAtEpochMs));
        return upsert(existing.withRegisteredCredentials(normalizedEmail, passwordHash, displayName, updatedAtEpochMs));
    }

    default PlayerProfileRecord updateDisplayName(UUID playerId,
                                                  String displayName,
                                                  long updatedAtEpochMs) {
        PlayerProfileRecord existing = findById(playerId)
                .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, displayName, updatedAtEpochMs));
        return upsert(existing.withDisplayName(displayName, updatedAtEpochMs));
    }

    default Optional<PlayerProfileRecord> findByOAuthProvider(String providerId, String providerSubjectId) {
        return Optional.empty();
    }

    default PlayerProfileRecord linkOAuthAccount(UUID playerId,
                                                 String providerId,
                                                 String providerSubjectId,
                                                 String displayName,
                                                 String optionalEmail,
                                                 long updatedAtEpochMs) {
        PlayerProfileRecord existing = findById(playerId)
                .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, displayName, updatedAtEpochMs));
        return upsert(existing.withLinkedOAuth(providerId, providerSubjectId, displayName, optionalEmail, updatedAtEpochMs));
    }
}

