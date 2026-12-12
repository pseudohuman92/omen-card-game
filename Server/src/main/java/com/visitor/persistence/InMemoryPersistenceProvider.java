package com.visitor.persistence;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.LongSupplier;

/**
 * Thread-safe offline {@link PersistenceProvider} default ({@code OMEN_DB_BACKEND=memory}).
 * Requires zero external services or AWS credentials.
 */
public final class InMemoryPersistenceProvider implements PersistenceProvider {
    private final LongSupplier clockMillis;
    private final InMemoryProfileRepository profileRepository;
    private final InMemoryDeckRepository deckRepository;
    private final InMemoryReplayBlobStore replayBlobStore;
    private final InMemoryMatchLogRepository matchLogRepository;
    private final InMemorySessionRepository sessionRepository;
    private final InMemoryTournamentRunRepository tournamentRunRepository;

    public InMemoryPersistenceProvider() {
        this(System::currentTimeMillis);
    }

    public InMemoryPersistenceProvider(LongSupplier clockMillis) {
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
        this.profileRepository = new InMemoryProfileRepository();
        this.deckRepository = new InMemoryDeckRepository();
        this.replayBlobStore = new InMemoryReplayBlobStore(this.clockMillis);
        this.matchLogRepository = new InMemoryMatchLogRepository(this.replayBlobStore, this.clockMillis);
        this.sessionRepository = new InMemorySessionRepository(this.clockMillis);
        this.tournamentRunRepository = new InMemoryTournamentRunRepository();
    }

    @Override
    public String backendName() {
        return PersistenceConfig.BACKEND_MEMORY;
    }

    @Override
    public ProfileRepository profiles() {
        return profileRepository;
    }

    @Override
    public DeckRepository decks() {
        return deckRepository;
    }

    @Override
    public MatchLogRepository matchLogs() {
        return matchLogRepository;
    }

    @Override
    public SessionRepository sessions() {
        return sessionRepository;
    }

    @Override
    public TournamentRunRepository runs() {
        return tournamentRunRepository;
    }

    @Override
    public ReplayBlobStore replayBlobStore() {
        return replayBlobStore;
    }

    @Override
    public boolean isHealthy() {
        return true;
    }

    @Override
    public void close() {
        // Nothing external to release.
    }

    public static final class InMemoryProfileRepository implements ProfileRepository {
        private final ConcurrentMap<UUID, PlayerProfileRecord> profiles = new ConcurrentHashMap<>();
        private final ConcurrentMap<String, UUID> emailToPlayerId = new ConcurrentHashMap<>();
        private final ConcurrentMap<String, UUID> oauthKeyToPlayerId = new ConcurrentHashMap<>();

        private static String oauthCompositeKey(String providerId, String subjectId) {
            if (providerId == null || subjectId == null) return "";
            String p = providerId.trim().toLowerCase(java.util.Locale.ROOT);
            String s = subjectId.trim();
            if (p.isEmpty() || s.isEmpty()) return "";
            return p + ":" + s;
        }

        @Override
        public Optional<PlayerProfileRecord> findById(UUID playerId) {
            return playerId == null ? Optional.empty() : Optional.ofNullable(profiles.get(playerId));
        }

        @Override
        public Optional<PlayerProfileRecord> findByEmail(String normalizedEmail) {
            if (normalizedEmail == null || normalizedEmail.isBlank()) {
                return Optional.empty();
            }
            UUID playerId = emailToPlayerId.get(normalizedEmail.trim().toLowerCase(java.util.Locale.ROOT));
            return playerId == null ? Optional.empty() : findById(playerId);
        }

        @Override
        public Optional<PlayerProfileRecord> findByOAuthProvider(String providerId, String providerSubjectId) {
            String key = oauthCompositeKey(providerId, providerSubjectId);
            if (key.isEmpty()) {
                return Optional.empty();
            }
            UUID playerId = oauthKeyToPlayerId.get(key);
            return playerId == null ? Optional.empty() : findById(playerId);
        }

        @Override
        public PlayerProfileRecord upsert(PlayerProfileRecord profile) {
            profiles.put(profile.playerId, profile);
            if (!profile.email.isEmpty()) {
                emailToPlayerId.put(profile.email, profile.playerId);
            }
            for (Map.Entry<String, String> entry : profile.linkedOAuthAccounts.entrySet()) {
                String key = oauthCompositeKey(entry.getKey(), entry.getValue());
                if (!key.isEmpty()) {
                    oauthKeyToPlayerId.put(key, profile.playerId);
                }
            }
            return profile;
        }

        @Override
        public synchronized PlayerProfileRecord registerAccount(UUID playerId,
                                                                String normalizedEmail,
                                                                String passwordHash,
                                                                String displayName,
                                                                long updatedAtEpochMs) {
            String key = normalizedEmail == null ? "" : normalizedEmail.trim().toLowerCase(java.util.Locale.ROOT);
            if (key.isEmpty() || passwordHash == null || passwordHash.isEmpty()) {
                throw new IllegalArgumentException("Email and password are required");
            }
            UUID existingOwner = emailToPlayerId.get(key);
            if (existingOwner != null && !existingOwner.equals(playerId)) {
                throw new IllegalStateException("Email is already registered");
            }
            PlayerProfileRecord current = profiles.getOrDefault(
                    playerId, PlayerProfileRecord.newProfile(playerId, displayName, updatedAtEpochMs));
            if (!current.email.isEmpty() && !current.email.equals(key)) {
                emailToPlayerId.remove(current.email, playerId);
            }
            PlayerProfileRecord updated = current.withRegisteredCredentials(key, passwordHash, displayName, updatedAtEpochMs);
            profiles.put(playerId, updated);
            emailToPlayerId.put(key, playerId);
            return updated;
        }

        @Override
        public synchronized PlayerProfileRecord linkOAuthAccount(UUID playerId,
                                                                 String providerId,
                                                                 String providerSubjectId,
                                                                 String displayName,
                                                                 String optionalEmail,
                                                                 long updatedAtEpochMs) {
            String key = oauthCompositeKey(providerId, providerSubjectId);
            if (key.isEmpty()) {
                throw new IllegalArgumentException("Provider ID and subject ID are required");
            }
            UUID existingOwner = oauthKeyToPlayerId.get(key);
            if (existingOwner != null && !existingOwner.equals(playerId)) {
                throw new IllegalStateException("OAuth account is already linked to another player");
            }
            PlayerProfileRecord current = profiles.getOrDefault(
                    playerId, PlayerProfileRecord.newProfile(playerId, displayName, updatedAtEpochMs));
            PlayerProfileRecord updated = current.withLinkedOAuth(
                    providerId, providerSubjectId, displayName, optionalEmail, updatedAtEpochMs);
            profiles.put(playerId, updated);
            oauthKeyToPlayerId.put(key, playerId);
            if (!updated.email.isEmpty() && !emailToPlayerId.containsKey(updated.email)) {
                emailToPlayerId.put(updated.email, playerId);
            }
            return updated;
        }

        @Override
        public PlayerProfileRecord updateDisplayName(UUID playerId, String displayName, long updatedAtEpochMs) {
            if (playerId == null) return null;
            return profiles.compute(playerId, (id, existing) -> {
                PlayerProfileRecord base = existing != null
                        ? existing
                        : PlayerProfileRecord.newProfile(id, displayName, updatedAtEpochMs);
                return base.withDisplayName(displayName, updatedAtEpochMs);
            });
        }

        @Override
        public void recordMatchOutcome(UUID playerId, boolean won, long completedAtEpochMs) {
            recordMatchOutcome(playerId, won, Collections.emptyList(), completedAtEpochMs);
        }

        @Override
        public void recordMatchOutcome(UUID playerId, boolean won, java.util.Collection<String> factionsPlayed, long completedAtEpochMs) {
            if (playerId == null) return;
            profiles.compute(playerId, (id, existing) -> {
                PlayerProfileRecord base = existing != null
                        ? existing
                        : PlayerProfileRecord.newProfile(id, "", completedAtEpochMs);
                return base.withMatchOutcome(won, factionsPlayed, completedAtEpochMs);
            });
        }

        @Override
        public void recordRunTrophy(UUID playerId, long completedAtEpochMs) {
            if (playerId == null) return;
            profiles.compute(playerId, (id, existing) -> {
                PlayerProfileRecord base = existing != null
                        ? existing
                        : PlayerProfileRecord.newProfile(id, "", completedAtEpochMs);
                return base.withRunTrophy(completedAtEpochMs);
            });
        }

        @Override
        public void markTutorialChapterCompleted(UUID playerId, String scenarioId,
                                                 boolean tutorialComplete, long updatedAtEpochMs) {
            if (playerId == null) return;
            profiles.compute(playerId, (id, existing) -> {
                PlayerProfileRecord base = existing != null
                        ? existing
                        : PlayerProfileRecord.newProfile(id, "", updatedAtEpochMs);
                return base.withTutorialChapterCompleted(scenarioId, tutorialComplete, updatedAtEpochMs);
            });
        }

        @Override
        public void updateRank(UUID playerId, String ladder, PlayerRankRecord updatedRank, long updatedAtEpochMs) {
            if (playerId == null || updatedRank == null) return;
            profiles.compute(playerId, (id, existing) -> {
                PlayerProfileRecord base = existing != null
                        ? existing
                        : PlayerProfileRecord.newProfile(id, "", updatedAtEpochMs);
                return MatchRankDeltaRecord.LADDER_DRAFT.equalsIgnoreCase(ladder)
                        ? base.withDraftRank(updatedRank, updatedAtEpochMs)
                        : base.withConstructedRank(updatedRank, updatedAtEpochMs);
            });
        }

        @Override
        public void updateCardVariantPreference(UUID playerId, String canonicalCardId,
                                                String encodedSpec, long updatedAtEpochMs) {
            if (playerId == null || canonicalCardId == null || canonicalCardId.isBlank()) return;
            profiles.compute(playerId, (id, existing) -> {
                PlayerProfileRecord base = existing != null
                        ? existing
                        : PlayerProfileRecord.newProfile(id, "", updatedAtEpochMs);
                return base.withCardVariantPreference(canonicalCardId, encodedSpec, updatedAtEpochMs);
            });
        }

        @Override
        public void grantCardVariantOwnership(UUID playerId, String ownershipKey, long updatedAtEpochMs) {
            if (playerId == null || ownershipKey == null || ownershipKey.isBlank()) return;
            profiles.compute(playerId, (id, existing) -> {
                PlayerProfileRecord base = existing != null
                        ? existing
                        : PlayerProfileRecord.newProfile(id, "", updatedAtEpochMs);
                return base.withOwnedCardVariant(ownershipKey, updatedAtEpochMs);
            });
        }

        @Override
        public PlayerProfileRecord creditCosmeticCurrency(UUID playerId, int amount, long updatedAtEpochMs) {
            if (playerId == null) return null;
            int positive = Math.max(0, amount);
            return profiles.compute(playerId, (id, existing) -> {
                PlayerProfileRecord base = existing != null
                        ? existing
                        : PlayerProfileRecord.newProfile(id, "", updatedAtEpochMs);
                return positive == 0 ? base : base.withCosmeticCurrencyDelta(positive, updatedAtEpochMs);
            });
        }

        @Override
        public CosmeticPurchaseCommit commitCosmeticPurchase(UUID playerId,
                                                             String itemId,
                                                             String idempotencyKey,
                                                             String providerId,
                                                             int shardsToDebit,
                                                             java.util.Set<String> grantedCosmeticKeys,
                                                             java.util.Set<String> grantedCardVariantKeys,
                                                             long nowEpochMs) {
            if (playerId == null || itemId == null || itemId.isBlank()
                    || idempotencyKey == null || idempotencyKey.isBlank()) {
                throw new IllegalArgumentException("playerId, itemId, and idempotencyKey are required");
            }
            String cleanItemId = itemId.trim();
            String cleanKey = idempotencyKey.trim();
            int cleanDebit = Math.max(0, shardsToDebit);
            final CosmeticPurchaseCommit[] resultHolder = new CosmeticPurchaseCommit[1];
            profiles.compute(playerId, (id, existing) -> {
                PlayerProfileRecord base = existing != null
                        ? existing
                        : PlayerProfileRecord.newProfile(id, "", nowEpochMs);
                Optional<StoreTransactionRecord> existingTx = base.findTransactionByIdempotencyKey(cleanKey);
                if (existingTx.isPresent()) {
                    StoreTransactionRecord tx = existingTx.get();
                    if (cleanItemId.equals(tx.itemId)) {
                        resultHolder[0] = new CosmeticPurchaseCommit(
                                CosmeticPurchaseCommit.Outcome.IDEMPOTENT_REPLAY, base, tx);
                    } else {
                        resultHolder[0] = new CosmeticPurchaseCommit(
                                CosmeticPurchaseCommit.Outcome.IDEMPOTENCY_CONFLICT, base, tx);
                    }
                    return base;
                }
                if (base.ownedCosmetics.contains(cleanItemId)) {
                    resultHolder[0] = new CosmeticPurchaseCommit(
                            CosmeticPurchaseCommit.Outcome.ALREADY_OWNED, base, null);
                    return base;
                }
                if (cleanDebit > 0 && base.cosmeticCurrencyBalance < cleanDebit) {
                    resultHolder[0] = new CosmeticPurchaseCommit(
                            CosmeticPurchaseCommit.Outcome.INSUFFICIENT_BALANCE, base, null);
                    return base;
                }
                int balanceAfter = base.cosmeticCurrencyBalance - cleanDebit;
                String txId = "tx_" + UUID.randomUUID().toString().replace("-", "");
                StoreTransactionRecord tx = new StoreTransactionRecord(
                        txId, cleanKey, cleanItemId, providerId, cleanDebit, balanceAfter, nowEpochMs);
                java.util.Set<String> allCosmetics = new java.util.LinkedHashSet<>();
                allCosmetics.add(cleanItemId);
                if (grantedCosmeticKeys != null) {
                    allCosmetics.addAll(grantedCosmeticKeys);
                }
                PlayerProfileRecord updated = base.withCosmeticPurchase(
                        cleanDebit, allCosmetics, grantedCardVariantKeys, tx, nowEpochMs);
                resultHolder[0] = new CosmeticPurchaseCommit(
                        CosmeticPurchaseCommit.Outcome.COMMITTED, updated, tx);
                return updated;
            });
            return resultHolder[0];
        }

        @Override
        public PlayerProfileRecord updateEquippedCosmetics(UUID playerId,
                                                           String equippedThemeId,
                                                           String equippedCardBackId,
                                                           String equippedEmoteId,
                                                           long updatedAtEpochMs) {
            if (playerId == null) return null;
            return profiles.compute(playerId, (id, existing) -> {
                PlayerProfileRecord base = existing != null
                        ? existing
                        : PlayerProfileRecord.newProfile(id, "", updatedAtEpochMs);
                return base.withEquippedCosmetics(equippedThemeId, equippedCardBackId, equippedEmoteId, updatedAtEpochMs);
            });
        }
    }

    public static final class InMemoryDeckRepository implements DeckRepository {
        private final ConcurrentMap<UUID, ConcurrentMap<UUID, SavedDeckRecord>> byPlayer = new ConcurrentHashMap<>();

        @Override
        public List<SavedDeckRecord> listByPlayer(UUID playerId) {
            if (playerId == null) return Collections.emptyList();
            Map<UUID, SavedDeckRecord> decks = byPlayer.get(playerId);
            if (decks == null || decks.isEmpty()) return Collections.emptyList();
            List<SavedDeckRecord> result = new ArrayList<>(decks.values());
            result.sort(Comparator.comparingLong((SavedDeckRecord d) -> d.updatedAtEpochMs).reversed()
                    .thenComparing(d -> d.deckId.toString()));
            return Collections.unmodifiableList(result);
        }

        @Override
        public Optional<SavedDeckRecord> findById(UUID playerId, UUID deckId) {
            if (playerId == null || deckId == null) return Optional.empty();
            Map<UUID, SavedDeckRecord> decks = byPlayer.get(playerId);
            return decks == null ? Optional.empty() : Optional.ofNullable(decks.get(deckId));
        }

        @Override
        public SavedDeckRecord save(SavedDeckRecord deck) {
            byPlayer.computeIfAbsent(deck.playerId, k -> new ConcurrentHashMap<>()).put(deck.deckId, deck);
            return deck;
        }

        @Override
        public boolean delete(UUID playerId, UUID deckId) {
            if (playerId == null || deckId == null) return false;
            Map<UUID, SavedDeckRecord> decks = byPlayer.get(playerId);
            return decks != null && decks.remove(deckId) != null;
        }
    }

    public static final class InMemoryReplayBlobStore implements ReplayBlobStore {
        private static final class StoredBlob {
            final byte[] bytes;
            final long expiresAtEpochSec;

            StoredBlob(byte[] bytes, long expiresAtEpochSec) {
                this.bytes = bytes;
                this.expiresAtEpochSec = expiresAtEpochSec;
            }
        }

        private final ConcurrentMap<UUID, StoredBlob> blobs = new ConcurrentHashMap<>();
        private final LongSupplier clockMillis;

        public InMemoryReplayBlobStore(LongSupplier clockMillis) {
            this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
        }

        @Override
        public String saveReplayBlob(UUID matchId, byte[] gzippedPayload, long expiresAtEpochSec) {
            if (matchId == null || gzippedPayload == null || gzippedPayload.length == 0) {
                return null;
            }
            blobs.put(matchId, new StoredBlob(Arrays.copyOf(gzippedPayload, gzippedPayload.length), expiresAtEpochSec));
            return "memory:blob:" + matchId;
        }

        @Override
        public Optional<byte[]> loadReplayBlob(UUID matchId) {
            if (matchId == null) return Optional.empty();
            StoredBlob blob = blobs.get(matchId);
            if (blob == null) return Optional.empty();
            long nowSec = clockMillis.getAsLong() / 1000L;
            if (blob.expiresAtEpochSec > 0L && nowSec >= blob.expiresAtEpochSec) {
                blobs.remove(matchId, blob);
                return Optional.empty();
            }
            return Optional.of(Arrays.copyOf(blob.bytes, blob.bytes.length));
        }

        @Override
        public void deleteReplayBlob(UUID matchId) {
            if (matchId != null) {
                blobs.remove(matchId);
            }
        }
    }

    public static final class InMemoryMatchLogRepository implements MatchLogRepository {
        private final ConcurrentMap<UUID, MatchSummaryRecord> summaries = new ConcurrentHashMap<>();
        private final ConcurrentMap<UUID, ConcurrentMap<UUID, MatchSummaryRecord>> byPlayer = new ConcurrentHashMap<>();
        private final ReplayBlobStore replayBlobStore;
        private final LongSupplier clockMillis;

        public InMemoryMatchLogRepository(ReplayBlobStore replayBlobStore, LongSupplier clockMillis) {
            this.replayBlobStore = replayBlobStore;
            this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
        }

        @Override
        public void saveMatchSummary(MatchSummaryRecord summary) {
            summaries.put(summary.matchId, summary);
            for (UUID playerId : summary.participantPlayerIds) {
                if (playerId != null) {
                    byPlayer.computeIfAbsent(playerId, k -> new ConcurrentHashMap<>())
                            .put(summary.matchId, summary);
                }
            }
        }

        @Override
        public Optional<MatchSummaryRecord> findMatchSummary(UUID matchId) {
            if (matchId == null) return Optional.empty();
            MatchSummaryRecord rec = summaries.get(matchId);
            if (rec == null || isExpired(rec)) {
                return Optional.empty();
            }
            return Optional.of(rec);
        }

        @Override
        public List<MatchSummaryRecord> listRecentMatchesForPlayer(UUID playerId, int limit) {
            if (playerId == null || limit <= 0) return Collections.emptyList();
            Map<UUID, MatchSummaryRecord> map = byPlayer.get(playerId);
            if (map == null || map.isEmpty()) return Collections.emptyList();
            List<MatchSummaryRecord> list = new ArrayList<>();
            for (MatchSummaryRecord rec : map.values()) {
                if (!isExpired(rec)) {
                    list.add(rec);
                }
            }
            list.sort(Comparator.comparingLong((MatchSummaryRecord m) -> m.endedAtEpochMs).reversed()
                    .thenComparing(m -> m.matchId.toString()));
            if (list.size() > limit) {
                return Collections.unmodifiableList(new ArrayList<>(list.subList(0, limit)));
            }
            return Collections.unmodifiableList(list);
        }

        @Override
        public String saveReplay(UUID matchId, byte[] gzippedJsonl, long expiresAtEpochSec) {
            return replayBlobStore.saveReplayBlob(matchId, gzippedJsonl, expiresAtEpochSec);
        }

        @Override
        public Optional<byte[]> loadReplay(UUID matchId) {
            return replayBlobStore.loadReplayBlob(matchId);
        }

        private boolean isExpired(MatchSummaryRecord rec) {
            long nowSec = clockMillis.getAsLong() / 1000L;
            return rec.expiresAtEpochSec > 0L && nowSec >= rec.expiresAtEpochSec;
        }
    }

    public static final class InMemorySessionRepository implements SessionRepository {
        private final ConcurrentMap<String, SessionRecord> sessions = new ConcurrentHashMap<>();
        private final LongSupplier clockMillis;

        public InMemorySessionRepository(LongSupplier clockMillis) {
            this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
        }

        @Override
        public Optional<SessionRecord> findByTokenHash(String sha256HexToken) {
            if (sha256HexToken == null || sha256HexToken.isEmpty()) return Optional.empty();
            SessionRecord rec = sessions.get(sha256HexToken);
            if (rec == null) return Optional.empty();
            long nowSec = clockMillis.getAsLong() / 1000L;
            if (rec.expiresAtEpochSec > 0L && nowSec >= rec.expiresAtEpochSec) {
                sessions.remove(sha256HexToken, rec);
                return Optional.empty();
            }
            return Optional.of(rec);
        }

        @Override
        public void save(SessionRecord record) {
            sessions.put(record.tokenHashHex, record);
        }

        @Override
        public void touchExpiration(String sha256HexToken, long lastActivityEpochMs, long expiresAtEpochSec) {
            if (sha256HexToken == null) return;
            sessions.computeIfPresent(sha256HexToken,
                    (k, existing) -> existing.withTouchedExpiration(lastActivityEpochMs, expiresAtEpochSec));
        }

        @Override
        public void revokeByTokenHash(String sha256HexToken) {
            if (sha256HexToken != null) {
                sessions.remove(sha256HexToken);
            }
        }
    }

    public static final class InMemoryTournamentRunRepository implements TournamentRunRepository {
        private final ConcurrentMap<UUID, ConcurrentMap<UUID, TournamentRunRecord>> byPlayer = new ConcurrentHashMap<>();

        @Override
        public TournamentRunRecord save(TournamentRunRecord run) {
            byPlayer.computeIfAbsent(run.playerId, k -> new ConcurrentHashMap<>()).put(run.runId, run);
            return run;
        }

        @Override
        public Optional<TournamentRunRecord> findById(UUID playerId, UUID runId) {
            if (playerId == null || runId == null) return Optional.empty();
            Map<UUID, TournamentRunRecord> map = byPlayer.get(playerId);
            return map == null ? Optional.empty() : Optional.ofNullable(map.get(runId));
        }

        @Override
        public List<TournamentRunRecord> listByPlayer(UUID playerId) {
            if (playerId == null) return Collections.emptyList();
            Map<UUID, TournamentRunRecord> map = byPlayer.get(playerId);
            if (map == null || map.isEmpty()) return Collections.emptyList();
            List<TournamentRunRecord> result = new ArrayList<>(map.values());
            result.sort(Comparator.comparingLong((TournamentRunRecord r) -> r.updatedAtEpochMs).reversed()
                    .thenComparing(r -> r.runId.toString()));
            return Collections.unmodifiableList(result);
        }

        @Override
        public List<TournamentRunRecord> listActiveByPlayer(UUID playerId) {
            List<TournamentRunRecord> all = listByPlayer(playerId);
            if (all.isEmpty()) return Collections.emptyList();
            List<TournamentRunRecord> active = new ArrayList<>();
            for (TournamentRunRecord run : all) {
                if (run.isActive()) {
                    active.add(run);
                }
            }
            return Collections.unmodifiableList(active);
        }

        @Override
        public Optional<TournamentRunRecord> findActiveByPlayerAndFormat(UUID playerId, TournamentRunRecord.Format format) {
            if (playerId == null || format == null) return Optional.empty();
            for (TournamentRunRecord run : listActiveByPlayer(playerId)) {
                if (run.format == format) {
                    return Optional.of(run);
                }
            }
            return Optional.empty();
        }

        @Override
        public Optional<TournamentRunRecord> recordMatchOutcome(UUID playerId,
                                                                UUID runId,
                                                                UUID matchId,
                                                                boolean won,
                                                                long completedAtEpochMs) {
            if (playerId == null || runId == null || matchId == null) return Optional.empty();
            ConcurrentMap<UUID, TournamentRunRecord> map = byPlayer.get(playerId);
            if (map == null) return Optional.empty();
            TournamentRunRecord updated = map.computeIfPresent(runId,
                    (id, existing) -> existing.withMatchResult(matchId, won, completedAtEpochMs));
            return Optional.ofNullable(updated);
        }

        @Override
        public Optional<TournamentRunRecord> updateActiveDraftDeck(UUID playerId,
                                                                   UUID runId,
                                                                   List<String> normalizedActiveDeck,
                                                                   long updatedAtEpochMs) {
            if (playerId == null || runId == null) return Optional.empty();
            ConcurrentMap<UUID, TournamentRunRecord> map = byPlayer.get(playerId);
            if (map == null) return Optional.empty();
            TournamentRunRecord updated = map.computeIfPresent(runId,
                    (id, existing) -> existing.withUpdatedDraftDeck(normalizedActiveDeck, updatedAtEpochMs));
            return Optional.ofNullable(updated);
        }

        @Override
        public Optional<TournamentRunRecord> resignRun(UUID playerId, UUID runId, long resignedAtEpochMs) {
            if (playerId == null || runId == null) return Optional.empty();
            ConcurrentMap<UUID, TournamentRunRecord> map = byPlayer.get(playerId);
            if (map == null) return Optional.empty();
            TournamentRunRecord updated = map.computeIfPresent(runId,
                    (id, existing) -> existing.withResigned(resignedAtEpochMs));
            return Optional.ofNullable(updated);
        }
    }
}
