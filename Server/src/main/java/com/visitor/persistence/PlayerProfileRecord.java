package com.visitor.persistence;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Immutable domain record for a persistent player profile. */
public final class PlayerProfileRecord {
    public static final String DEFAULT_THEME_ID = "obsidian_amber";
    public static final String DEFAULT_CARD_BACK_ID = "theme_matched";
    public static final String DEFAULT_EMOTE_ID = "emote_salute";

    public final UUID playerId;
    public final String displayName;
    public final long createdAtEpochMs;
    public final long updatedAtEpochMs;
    public final int matchesPlayed;
    public final int matchesWon;
    public final int matchesLost;
    public final Set<String> tutorialCompletedChapters;
    public final boolean tutorialComplete;
    public final PlayerRankRecord constructedRank;
    public final PlayerRankRecord draftRank;
    public final Set<String> ownedCardVariants;
    public final Map<String, String> selectedCardVariants;
    public final int cosmeticCurrencyBalance;
    public final Set<String> ownedCosmetics;
    public final String equippedThemeId;
    public final String equippedCardBackId;
    public final String equippedEmoteId;
    public final List<StoreTransactionRecord> storeTransactions;
    public final String email;
    public final String passwordHash;
    public final Map<String, String> linkedOAuthAccounts;
    public final Map<String, Integer> factionWins;
    public final Map<String, Integer> factionLosses;
    public final int runTrophies;

    public PlayerProfileRecord(UUID playerId,
                               String displayName,
                               long createdAtEpochMs,
                               long updatedAtEpochMs,
                               int matchesPlayed,
                               int matchesWon,
                               int matchesLost,
                               Set<String> tutorialCompletedChapters,
                               boolean tutorialComplete) {
        this(playerId, displayName, createdAtEpochMs, updatedAtEpochMs,
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete,
                PlayerRankRecord.initial(), PlayerRankRecord.initial(),
                Collections.emptySet(), Collections.emptyMap(),
                0, Collections.emptySet(),
                DEFAULT_THEME_ID, DEFAULT_CARD_BACK_ID, DEFAULT_EMOTE_ID,
                Collections.emptyList(), "", "");
    }

    public PlayerProfileRecord(UUID playerId,
                               String displayName,
                               long createdAtEpochMs,
                               long updatedAtEpochMs,
                               int matchesPlayed,
                               int matchesWon,
                               int matchesLost,
                               Set<String> tutorialCompletedChapters,
                               boolean tutorialComplete,
                               PlayerRankRecord constructedRank,
                               PlayerRankRecord draftRank) {
        this(playerId, displayName, createdAtEpochMs, updatedAtEpochMs,
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete,
                constructedRank, draftRank,
                Collections.emptySet(), Collections.emptyMap(),
                0, Collections.emptySet(),
                DEFAULT_THEME_ID, DEFAULT_CARD_BACK_ID, DEFAULT_EMOTE_ID,
                Collections.emptyList(), "", "");
    }

    public PlayerProfileRecord(UUID playerId,
                               String displayName,
                               long createdAtEpochMs,
                               long updatedAtEpochMs,
                               int matchesPlayed,
                               int matchesWon,
                               int matchesLost,
                               Set<String> tutorialCompletedChapters,
                               boolean tutorialComplete,
                               PlayerRankRecord constructedRank,
                               PlayerRankRecord draftRank,
                               Set<String> ownedCardVariants,
                               Map<String, String> selectedCardVariants) {
        this(playerId, displayName, createdAtEpochMs, updatedAtEpochMs,
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete,
                constructedRank, draftRank,
                ownedCardVariants, selectedCardVariants,
                0, Collections.emptySet(),
                DEFAULT_THEME_ID, DEFAULT_CARD_BACK_ID, DEFAULT_EMOTE_ID,
                Collections.emptyList(), "", "");
    }

    public PlayerProfileRecord(UUID playerId,
                               String displayName,
                               long createdAtEpochMs,
                               long updatedAtEpochMs,
                               int matchesPlayed,
                               int matchesWon,
                               int matchesLost,
                               Set<String> tutorialCompletedChapters,
                               boolean tutorialComplete,
                               PlayerRankRecord constructedRank,
                               PlayerRankRecord draftRank,
                               Set<String> ownedCardVariants,
                               Map<String, String> selectedCardVariants,
                               int cosmeticCurrencyBalance,
                               Set<String> ownedCosmetics,
                               String equippedThemeId,
                               String equippedCardBackId,
                               String equippedEmoteId,
                               List<StoreTransactionRecord> storeTransactions) {
        this(playerId, displayName, createdAtEpochMs, updatedAtEpochMs,
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete,
                constructedRank, draftRank,
                ownedCardVariants, selectedCardVariants,
                cosmeticCurrencyBalance, ownedCosmetics,
                equippedThemeId, equippedCardBackId, equippedEmoteId,
                storeTransactions, "", "");
    }

    public PlayerProfileRecord(UUID playerId,
                               String displayName,
                               long createdAtEpochMs,
                               long updatedAtEpochMs,
                               int matchesPlayed,
                               int matchesWon,
                               int matchesLost,
                               Set<String> tutorialCompletedChapters,
                               boolean tutorialComplete,
                               PlayerRankRecord constructedRank,
                               PlayerRankRecord draftRank,
                               Set<String> ownedCardVariants,
                               Map<String, String> selectedCardVariants,
                               int cosmeticCurrencyBalance,
                               Set<String> ownedCosmetics,
                               String equippedThemeId,
                               String equippedCardBackId,
                               String equippedEmoteId,
                               List<StoreTransactionRecord> storeTransactions,
                               String email,
                               String passwordHash) {
        this(playerId, displayName, createdAtEpochMs, updatedAtEpochMs,
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete,
                constructedRank, draftRank,
                ownedCardVariants, selectedCardVariants,
                cosmeticCurrencyBalance, ownedCosmetics,
                equippedThemeId, equippedCardBackId, equippedEmoteId,
                storeTransactions, email, passwordHash, Collections.emptyMap());
    }

    public PlayerProfileRecord(UUID playerId,
                               String displayName,
                               long createdAtEpochMs,
                               long updatedAtEpochMs,
                               int matchesPlayed,
                               int matchesWon,
                               int matchesLost,
                               Set<String> tutorialCompletedChapters,
                               boolean tutorialComplete,
                               PlayerRankRecord constructedRank,
                               PlayerRankRecord draftRank,
                               Set<String> ownedCardVariants,
                               Map<String, String> selectedCardVariants,
                               int cosmeticCurrencyBalance,
                               Set<String> ownedCosmetics,
                               String equippedThemeId,
                               String equippedCardBackId,
                               String equippedEmoteId,
                               List<StoreTransactionRecord> storeTransactions,
                               String email,
                               String passwordHash,
                               Map<String, String> linkedOAuthAccounts) {
        this(playerId, displayName, createdAtEpochMs, updatedAtEpochMs,
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete,
                constructedRank, draftRank,
                ownedCardVariants, selectedCardVariants,
                cosmeticCurrencyBalance, ownedCosmetics,
                equippedThemeId, equippedCardBackId, equippedEmoteId,
                storeTransactions, email, passwordHash, linkedOAuthAccounts,
                Collections.emptyMap(), Collections.emptyMap(), 0);
    }

    public PlayerProfileRecord(UUID playerId,
                               String displayName,
                               long createdAtEpochMs,
                               long updatedAtEpochMs,
                               int matchesPlayed,
                               int matchesWon,
                               int matchesLost,
                               Set<String> tutorialCompletedChapters,
                               boolean tutorialComplete,
                               PlayerRankRecord constructedRank,
                               PlayerRankRecord draftRank,
                               Set<String> ownedCardVariants,
                               Map<String, String> selectedCardVariants,
                               int cosmeticCurrencyBalance,
                               Set<String> ownedCosmetics,
                               String equippedThemeId,
                               String equippedCardBackId,
                               String equippedEmoteId,
                               List<StoreTransactionRecord> storeTransactions,
                               String email,
                               String passwordHash,
                               Map<String, String> linkedOAuthAccounts,
                               Map<String, Integer> factionWins,
                               Map<String, Integer> factionLosses,
                               int runTrophies) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.displayName = displayName == null ? "" : displayName;
        this.createdAtEpochMs = createdAtEpochMs;
        this.updatedAtEpochMs = updatedAtEpochMs;
        this.matchesPlayed = Math.max(0, matchesPlayed);
        this.matchesWon = Math.max(0, matchesWon);
        this.matchesLost = Math.max(0, matchesLost);
        this.tutorialCompletedChapters = tutorialCompletedChapters == null || tutorialCompletedChapters.isEmpty()
                ? Collections.emptySet()
                : Collections.unmodifiableSet(new LinkedHashSet<>(tutorialCompletedChapters));
        this.tutorialComplete = tutorialComplete;
        this.constructedRank = constructedRank == null ? PlayerRankRecord.initial() : constructedRank;
        this.draftRank = draftRank == null ? PlayerRankRecord.initial() : draftRank;
        this.ownedCardVariants = ownedCardVariants == null || ownedCardVariants.isEmpty()
                ? Collections.emptySet()
                : Collections.unmodifiableSet(new LinkedHashSet<>(ownedCardVariants));
        this.selectedCardVariants = selectedCardVariants == null || selectedCardVariants.isEmpty()
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(selectedCardVariants));
        this.cosmeticCurrencyBalance = Math.max(0, cosmeticCurrencyBalance);
        this.ownedCosmetics = ownedCosmetics == null || ownedCosmetics.isEmpty()
                ? Collections.emptySet()
                : Collections.unmodifiableSet(new LinkedHashSet<>(ownedCosmetics));
        this.equippedThemeId = (equippedThemeId == null || equippedThemeId.isBlank())
                ? DEFAULT_THEME_ID : equippedThemeId.trim();
        this.equippedCardBackId = (equippedCardBackId == null || equippedCardBackId.isBlank())
                ? DEFAULT_CARD_BACK_ID : equippedCardBackId.trim();
        this.equippedEmoteId = (equippedEmoteId == null || equippedEmoteId.isBlank())
                ? DEFAULT_EMOTE_ID : equippedEmoteId.trim();
        if (storeTransactions == null || storeTransactions.isEmpty()) {
            this.storeTransactions = Collections.emptyList();
        } else {
            List<StoreTransactionRecord> bounded = new ArrayList<>();
            for (StoreTransactionRecord tx : storeTransactions) {
                if (tx != null) {
                    bounded.add(tx);
                    if (bounded.size() >= StoreTransactionRecord.MAX_PERSISTED_TRANSACTIONS) {
                        break;
                    }
                }
            }
            this.storeTransactions = Collections.unmodifiableList(bounded);
        }
        this.email = email == null ? "" : email.trim().toLowerCase(java.util.Locale.ROOT);
        this.passwordHash = passwordHash == null ? "" : passwordHash;
        if (linkedOAuthAccounts == null || linkedOAuthAccounts.isEmpty()) {
            this.linkedOAuthAccounts = Collections.emptyMap();
        } else {
            Map<String, String> normalized = new LinkedHashMap<>();
            for (Map.Entry<String, String> entry : linkedOAuthAccounts.entrySet()) {
                if (entry.getKey() != null && !entry.getKey().isBlank()
                        && entry.getValue() != null && !entry.getValue().isBlank()) {
                    normalized.put(
                            entry.getKey().trim().toLowerCase(java.util.Locale.ROOT),
                            entry.getValue().trim());
                }
            }
            this.linkedOAuthAccounts = normalized.isEmpty()
                    ? Collections.emptyMap()
                    : Collections.unmodifiableMap(normalized);
        }
        this.factionWins = normalizeFactionCounts(factionWins);
        this.factionLosses = normalizeFactionCounts(factionLosses);
        this.runTrophies = Math.max(0, runTrophies);
    }

    private static Map<String, Integer> normalizeFactionCounts(Map<String, Integer> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, Integer> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : source.entrySet()) {
            if (entry.getKey() != null && !entry.getKey().isBlank() && entry.getValue() != null && entry.getValue() > 0) {
                normalized.put(entry.getKey().trim().toUpperCase(java.util.Locale.ROOT), entry.getValue());
            }
        }
        return normalized.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(normalized);
    }

    public boolean isRegistered() {
        return (!email.isEmpty() && !passwordHash.isEmpty()) || !linkedOAuthAccounts.isEmpty();
    }

    public static PlayerProfileRecord newProfile(UUID playerId, String displayName, long nowEpochMs) {
        return newProfile(playerId, displayName, nowEpochMs, 0);
    }

    public static PlayerProfileRecord newProfile(UUID playerId, String displayName, long nowEpochMs, int startingShards) {
        return new PlayerProfileRecord(playerId, displayName, nowEpochMs, nowEpochMs,
                0, 0, 0, Collections.emptySet(), false,
                PlayerRankRecord.initial(), PlayerRankRecord.initial(),
                Collections.emptySet(), Collections.emptyMap(),
                Math.max(0, startingShards), Collections.emptySet(),
                DEFAULT_THEME_ID, DEFAULT_CARD_BACK_ID, DEFAULT_EMOTE_ID,
                Collections.emptyList());
    }

    public static PlayerProfileRecord newGuestProfile(UUID playerId, String displayName, long nowEpochMs, int startingShards) {
        return newProfile(playerId, displayName, nowEpochMs, startingShards);
    }

    public Optional<StoreTransactionRecord> findTransactionByIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return Optional.empty();
        }
        String trimmed = idempotencyKey.trim();
        for (StoreTransactionRecord tx : storeTransactions) {
            if (trimmed.equals(tx.idempotencyKey)) {
                return Optional.of(tx);
            }
        }
        return Optional.empty();
    }

    public Set<String> allEntitlementKeys() {
        if (ownedCardVariants.isEmpty()) {
            return ownedCosmetics;
        }
        if (ownedCosmetics.isEmpty()) {
            return ownedCardVariants;
        }
        Set<String> merged = new LinkedHashSet<>(ownedCardVariants.size() + ownedCosmetics.size());
        merged.addAll(ownedCardVariants);
        merged.addAll(ownedCosmetics);
        return Collections.unmodifiableSet(merged);
    }

    public PlayerProfileRecord withMatchOutcome(boolean won, long completedAtEpochMs) {
        return withMatchOutcome(won, Collections.emptyList(), completedAtEpochMs);
    }

    public PlayerProfileRecord withMatchOutcome(boolean won,
                                                java.util.Collection<String> factionsPlayed,
                                                long completedAtEpochMs) {
        Map<String, Integer> nextWins = factionWins;
        Map<String, Integer> nextLosses = factionLosses;
        if (factionsPlayed != null && !factionsPlayed.isEmpty()) {
            Set<String> uniqueFactions = new LinkedHashSet<>();
            for (String f : factionsPlayed) {
                if (f != null && !f.isBlank()) {
                    uniqueFactions.add(f.trim().toUpperCase(java.util.Locale.ROOT));
                }
            }
            if (!uniqueFactions.isEmpty()) {
                if (won) {
                    Map<String, Integer> updated = new LinkedHashMap<>(factionWins);
                    for (String f : uniqueFactions) {
                        updated.put(f, updated.getOrDefault(f, 0) + 1);
                    }
                    nextWins = updated;
                } else {
                    Map<String, Integer> updated = new LinkedHashMap<>(factionLosses);
                    for (String f : uniqueFactions) {
                        updated.put(f, updated.getOrDefault(f, 0) + 1);
                    }
                    nextLosses = updated;
                }
            }
        }
        return new PlayerProfileRecord(
                playerId, displayName, createdAtEpochMs, Math.max(updatedAtEpochMs, completedAtEpochMs),
                matchesPlayed + 1, matchesWon + (won ? 1 : 0), matchesLost + (won ? 0 : 1),
                tutorialCompletedChapters, tutorialComplete, constructedRank, draftRank,
                ownedCardVariants, selectedCardVariants, cosmeticCurrencyBalance, ownedCosmetics,
                equippedThemeId, equippedCardBackId, equippedEmoteId, storeTransactions,
                email, passwordHash, linkedOAuthAccounts,
                nextWins, nextLosses, runTrophies);
    }

    public PlayerProfileRecord withRunTrophy(long completedAtEpochMs) {
        return new PlayerProfileRecord(
                playerId, displayName, createdAtEpochMs, Math.max(updatedAtEpochMs, completedAtEpochMs),
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete, constructedRank, draftRank,
                ownedCardVariants, selectedCardVariants, cosmeticCurrencyBalance, ownedCosmetics,
                equippedThemeId, equippedCardBackId, equippedEmoteId, storeTransactions,
                email, passwordHash, linkedOAuthAccounts,
                factionWins, factionLosses, runTrophies + 1);
    }

    public PlayerProfileRecord withTutorialChapterCompleted(String scenarioId,
                                                            boolean complete,
                                                            long nowEpochMs) {
        Set<String> updated = new LinkedHashSet<>(tutorialCompletedChapters);
        if (scenarioId != null && !scenarioId.isEmpty()) {
            updated.add(scenarioId);
        }
        return new PlayerProfileRecord(
                playerId, displayName, createdAtEpochMs, Math.max(updatedAtEpochMs, nowEpochMs),
                matchesPlayed, matchesWon, matchesLost,
                updated, this.tutorialComplete || complete, constructedRank, draftRank,
                ownedCardVariants, selectedCardVariants, cosmeticCurrencyBalance, ownedCosmetics,
                equippedThemeId, equippedCardBackId, equippedEmoteId, storeTransactions,
                email, passwordHash, linkedOAuthAccounts,
                factionWins, factionLosses, runTrophies);
    }

    public PlayerProfileRecord withConstructedRank(PlayerRankRecord updatedRank, long nowEpochMs) {
        return new PlayerProfileRecord(
                playerId, displayName, createdAtEpochMs, Math.max(updatedAtEpochMs, nowEpochMs),
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete,
                updatedRank == null ? constructedRank : updatedRank, draftRank,
                ownedCardVariants, selectedCardVariants, cosmeticCurrencyBalance, ownedCosmetics,
                equippedThemeId, equippedCardBackId, equippedEmoteId, storeTransactions,
                email, passwordHash, linkedOAuthAccounts,
                factionWins, factionLosses, runTrophies);
    }

    public PlayerProfileRecord withDraftRank(PlayerRankRecord updatedRank, long nowEpochMs) {
        return new PlayerProfileRecord(
                playerId, displayName, createdAtEpochMs, Math.max(updatedAtEpochMs, nowEpochMs),
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete,
                constructedRank, updatedRank == null ? draftRank : updatedRank,
                ownedCardVariants, selectedCardVariants, cosmeticCurrencyBalance, ownedCosmetics,
                equippedThemeId, equippedCardBackId, equippedEmoteId, storeTransactions,
                email, passwordHash, linkedOAuthAccounts,
                factionWins, factionLosses, runTrophies);
    }

    public PlayerProfileRecord withCardVariantPreference(String canonicalCardId,
                                                         String encodedSpec,
                                                         long nowEpochMs) {
        Map<String, String> updated = new LinkedHashMap<>(selectedCardVariants);
        if (canonicalCardId != null && !canonicalCardId.isBlank()) {
            if (encodedSpec == null || encodedSpec.isBlank()) {
                updated.remove(canonicalCardId);
            } else {
                updated.put(canonicalCardId, encodedSpec);
            }
        }
        return new PlayerProfileRecord(
                playerId, displayName, createdAtEpochMs, Math.max(updatedAtEpochMs, nowEpochMs),
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete, constructedRank, draftRank,
                ownedCardVariants, updated, cosmeticCurrencyBalance, ownedCosmetics,
                equippedThemeId, equippedCardBackId, equippedEmoteId, storeTransactions,
                email, passwordHash, linkedOAuthAccounts,
                factionWins, factionLosses, runTrophies);
    }

    public PlayerProfileRecord withOwnedCardVariant(String ownershipKey, long nowEpochMs) {
        Set<String> updated = new LinkedHashSet<>(ownedCardVariants);
        if (ownershipKey != null && !ownershipKey.isBlank()) {
            updated.add(ownershipKey.trim());
        }
        return new PlayerProfileRecord(
                playerId, displayName, createdAtEpochMs, Math.max(updatedAtEpochMs, nowEpochMs),
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete, constructedRank, draftRank,
                updated, selectedCardVariants, cosmeticCurrencyBalance, ownedCosmetics,
                equippedThemeId, equippedCardBackId, equippedEmoteId, storeTransactions,
                email, passwordHash, linkedOAuthAccounts,
                factionWins, factionLosses, runTrophies);
    }

    public PlayerProfileRecord withCosmeticCurrencyDelta(int delta, long nowEpochMs) {
        long next = (long) cosmeticCurrencyBalance + delta;
        int clamped = next < 0L ? 0 : (next > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) next);
        return new PlayerProfileRecord(
                playerId, displayName, createdAtEpochMs, Math.max(updatedAtEpochMs, nowEpochMs),
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete, constructedRank, draftRank,
                ownedCardVariants, selectedCardVariants, clamped, ownedCosmetics,
                equippedThemeId, equippedCardBackId, equippedEmoteId, storeTransactions,
                email, passwordHash, linkedOAuthAccounts,
                factionWins, factionLosses, runTrophies);
    }

    public PlayerProfileRecord withCosmeticPurchase(int shardsCharged,
                                                    Set<String> grantedCosmeticKeys,
                                                    Set<String> grantedCardVariantKeys,
                                                    StoreTransactionRecord tx,
                                                    long nowEpochMs) {
        int nextBalance = Math.max(0, cosmeticCurrencyBalance - Math.max(0, shardsCharged));
        Set<String> updatedCosmetics = new LinkedHashSet<>(ownedCosmetics);
        if (grantedCosmeticKeys != null) {
            for (String key : grantedCosmeticKeys) {
                if (key != null && !key.isBlank()) {
                    updatedCosmetics.add(key.trim());
                }
            }
        }
        Set<String> updatedVariants = new LinkedHashSet<>(ownedCardVariants);
        if (grantedCardVariantKeys != null) {
            for (String key : grantedCardVariantKeys) {
                if (key != null && !key.isBlank()) {
                    updatedVariants.add(key.trim());
                }
            }
        }
        List<StoreTransactionRecord> updatedTx = new ArrayList<>();
        if (tx != null) {
            updatedTx.add(tx);
        }
        for (StoreTransactionRecord existing : storeTransactions) {
            if (updatedTx.size() >= StoreTransactionRecord.MAX_PERSISTED_TRANSACTIONS) {
                break;
            }
            updatedTx.add(existing);
        }
        return new PlayerProfileRecord(
                playerId, displayName, createdAtEpochMs, Math.max(updatedAtEpochMs, nowEpochMs),
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete, constructedRank, draftRank,
                updatedVariants, selectedCardVariants, nextBalance, updatedCosmetics,
                equippedThemeId, equippedCardBackId, equippedEmoteId, updatedTx,
                email, passwordHash, linkedOAuthAccounts,
                factionWins, factionLosses, runTrophies);
    }

    public PlayerProfileRecord withEquippedCosmetics(String nextThemeId,
                                                     String nextCardBackId,
                                                     String nextEmoteId,
                                                     long nowEpochMs) {
        return new PlayerProfileRecord(
                playerId, displayName, createdAtEpochMs, Math.max(updatedAtEpochMs, nowEpochMs),
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete, constructedRank, draftRank,
                ownedCardVariants, selectedCardVariants, cosmeticCurrencyBalance, ownedCosmetics,
                (nextThemeId == null || nextThemeId.isBlank()) ? equippedThemeId : nextThemeId.trim(),
                (nextCardBackId == null || nextCardBackId.isBlank()) ? equippedCardBackId : nextCardBackId.trim(),
                (nextEmoteId == null || nextEmoteId.isBlank()) ? equippedEmoteId : nextEmoteId.trim(),
                storeTransactions, email, passwordHash, linkedOAuthAccounts,
                factionWins, factionLosses, runTrophies);
    }

    public PlayerProfileRecord withRegisteredCredentials(String normalizedEmail,
                                                         String nextPasswordHash,
                                                         String nextDisplayName,
                                                         long nowEpochMs) {
        String effectiveName = (nextDisplayName == null || nextDisplayName.isBlank())
                ? displayName : nextDisplayName.trim();
        return new PlayerProfileRecord(
                playerId, effectiveName, createdAtEpochMs, Math.max(updatedAtEpochMs, nowEpochMs),
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete, constructedRank, draftRank,
                ownedCardVariants, selectedCardVariants, cosmeticCurrencyBalance, ownedCosmetics,
                equippedThemeId, equippedCardBackId, equippedEmoteId, storeTransactions,
                normalizedEmail, nextPasswordHash, linkedOAuthAccounts,
                factionWins, factionLosses, runTrophies);
    }

    public PlayerProfileRecord withDisplayName(String nextDisplayName, long nowEpochMs) {
        String effectiveName = (nextDisplayName == null || nextDisplayName.isBlank())
                ? displayName : nextDisplayName.trim();
        return new PlayerProfileRecord(
                playerId, effectiveName, createdAtEpochMs, Math.max(updatedAtEpochMs, nowEpochMs),
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete, constructedRank, draftRank,
                ownedCardVariants, selectedCardVariants, cosmeticCurrencyBalance, ownedCosmetics,
                equippedThemeId, equippedCardBackId, equippedEmoteId, storeTransactions,
                email, passwordHash, linkedOAuthAccounts,
                factionWins, factionLosses, runTrophies);
    }

    public PlayerProfileRecord withLinkedOAuth(String providerId,
                                               String providerSubjectId,
                                               String nextDisplayName,
                                               String optionalEmail,
                                               long nowEpochMs) {
        Map<String, String> updatedLinks = new LinkedHashMap<>(linkedOAuthAccounts);
        if (providerId != null && !providerId.isBlank()
                && providerSubjectId != null && !providerSubjectId.isBlank()) {
            updatedLinks.put(providerId.trim().toLowerCase(java.util.Locale.ROOT), providerSubjectId.trim());
        }
        String effectiveName = (nextDisplayName == null || nextDisplayName.isBlank())
                ? displayName : nextDisplayName.trim();
        String effectiveEmail = email;
        if (effectiveEmail.isEmpty() && optionalEmail != null && !optionalEmail.isBlank()) {
            effectiveEmail = optionalEmail.trim().toLowerCase(java.util.Locale.ROOT);
        }
        return new PlayerProfileRecord(
                playerId, effectiveName, createdAtEpochMs, Math.max(updatedAtEpochMs, nowEpochMs),
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete, constructedRank, draftRank,
                ownedCardVariants, selectedCardVariants, cosmeticCurrencyBalance, ownedCosmetics,
                equippedThemeId, equippedCardBackId, equippedEmoteId, storeTransactions,
                effectiveEmail, passwordHash, updatedLinks,
                factionWins, factionLosses, runTrophies);
    }
}

