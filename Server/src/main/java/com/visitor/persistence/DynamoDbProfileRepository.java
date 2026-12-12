package com.visitor.persistence;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * DynamoDB implementation of {@link ProfileRepository} backed by table {@code <prefix>profiles}
 * (PK: {@code playerId}).
 */
public final class DynamoDbProfileRepository implements ProfileRepository {
    private final DynamoDbClient client;
    private final String tableName;
    private final ConcurrentHashMap<UUID, Object> playerLocks = new ConcurrentHashMap<>();

    public DynamoDbProfileRepository(DynamoDbClient client, String tableName) {
        this.client = Objects.requireNonNull(client, "client");
        this.tableName = Objects.requireNonNull(tableName, "tableName");
    }

    private Object lockFor(UUID playerId) {
        return playerLocks.computeIfAbsent(playerId, k -> new Object());
    }

    @Override
    public Optional<PlayerProfileRecord> findById(UUID playerId) {
        if (playerId == null) return Optional.empty();
        GetItemResponse response = client.getItem(GetItemRequest.builder()
                .tableName(tableName)
                .key(Collections.singletonMap("playerId", AttributeValue.fromS(playerId.toString())))
                .build());
        if (!response.hasItem() || response.item().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(fromItem(response.item()));
    }

    @Override
    public PlayerProfileRecord upsert(PlayerProfileRecord profile) {
        Objects.requireNonNull(profile, "profile");
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("playerId", AttributeValue.fromS(profile.playerId.toString()));
        item.put("displayName", AttributeValue.fromS(profile.displayName));
        item.put("createdAtEpochMs", AttributeValue.fromN(Long.toString(profile.createdAtEpochMs)));
        item.put("updatedAtEpochMs", AttributeValue.fromN(Long.toString(profile.updatedAtEpochMs)));
        item.put("matchesPlayed", AttributeValue.fromN(Integer.toString(profile.matchesPlayed)));
        item.put("matchesWon", AttributeValue.fromN(Integer.toString(profile.matchesWon)));
        item.put("matchesLost", AttributeValue.fromN(Integer.toString(profile.matchesLost)));
        item.put("tutorialComplete", AttributeValue.fromBool(profile.tutorialComplete));
        if (!profile.tutorialCompletedChapters.isEmpty()) {
            item.put("tutorialCompletedChapters",
                    AttributeValue.fromSs(new ArrayList<>(profile.tutorialCompletedChapters)));
        }
        putRankAttributes(item, "constructed", profile.constructedRank);
        putRankAttributes(item, "draft", profile.draftRank);
        if (!profile.ownedCardVariants.isEmpty()) {
            item.put("ownedCardVariants",
                    AttributeValue.fromSs(new ArrayList<>(profile.ownedCardVariants)));
        }
        if (!profile.selectedCardVariants.isEmpty()) {
            Map<String, AttributeValue> variantMap = new HashMap<>(profile.selectedCardVariants.size());
            for (Map.Entry<String, String> entry : profile.selectedCardVariants.entrySet()) {
                if (entry.getKey() != null && !entry.getKey().isBlank()
                        && entry.getValue() != null && !entry.getValue().isBlank()) {
                    variantMap.put(entry.getKey(), AttributeValue.fromS(entry.getValue()));
                }
            }
            if (!variantMap.isEmpty()) {
                item.put("selectedCardVariants", AttributeValue.fromM(variantMap));
            }
        }
        item.put("cosmeticCurrencyBalance", AttributeValue.fromN(Integer.toString(profile.cosmeticCurrencyBalance)));
        if (!profile.ownedCosmetics.isEmpty()) {
            item.put("ownedCosmetics", AttributeValue.fromSs(new ArrayList<>(profile.ownedCosmetics)));
        }
        item.put("equippedThemeId", AttributeValue.fromS(profile.equippedThemeId));
        item.put("equippedCardBackId", AttributeValue.fromS(profile.equippedCardBackId));
        item.put("equippedEmoteId", AttributeValue.fromS(profile.equippedEmoteId));
        if (!profile.storeTransactions.isEmpty()) {
            List<AttributeValue> txList = new ArrayList<>(profile.storeTransactions.size());
            for (StoreTransactionRecord tx : profile.storeTransactions) {
                Map<String, AttributeValue> txMap = new HashMap<>();
                txMap.put("transactionId", AttributeValue.fromS(tx.transactionId));
                txMap.put("idempotencyKey", AttributeValue.fromS(tx.idempotencyKey));
                txMap.put("itemId", AttributeValue.fromS(tx.itemId));
                txMap.put("providerId", AttributeValue.fromS(tx.providerId));
                txMap.put("shardsCharged", AttributeValue.fromN(Integer.toString(tx.shardsCharged)));
                txMap.put("balanceAfter", AttributeValue.fromN(Integer.toString(tx.balanceAfter)));
                txMap.put("purchasedAtEpochMs", AttributeValue.fromN(Long.toString(tx.purchasedAtEpochMs)));
                txList.add(AttributeValue.fromM(txMap));
            }
            item.put("storeTransactions", AttributeValue.fromL(txList));
        }
        if (!profile.email.isEmpty()) {
            item.put("email", AttributeValue.fromS(profile.email));
        }
        if (!profile.passwordHash.isEmpty()) {
            item.put("passwordHash", AttributeValue.fromS(profile.passwordHash));
        }
        if (!profile.linkedOAuthAccounts.isEmpty()) {
            Map<String, AttributeValue> oauthMap = new HashMap<>();
            for (Map.Entry<String, String> entry : profile.linkedOAuthAccounts.entrySet()) {
                oauthMap.put(entry.getKey(), AttributeValue.fromS(entry.getValue()));
            }
            item.put("linkedOAuthAccounts", AttributeValue.fromM(oauthMap));
        }
        if (!profile.factionWins.isEmpty()) {
            Map<String, AttributeValue> fwMap = new HashMap<>();
            for (Map.Entry<String, Integer> entry : profile.factionWins.entrySet()) {
                fwMap.put(entry.getKey(), AttributeValue.fromN(Integer.toString(entry.getValue())));
            }
            item.put("factionWins", AttributeValue.fromM(fwMap));
        }
        if (!profile.factionLosses.isEmpty()) {
            Map<String, AttributeValue> flMap = new HashMap<>();
            for (Map.Entry<String, Integer> entry : profile.factionLosses.entrySet()) {
                flMap.put(entry.getKey(), AttributeValue.fromN(Integer.toString(entry.getValue())));
            }
            item.put("factionLosses", AttributeValue.fromM(flMap));
        }
        if (profile.runTrophies > 0) {
            item.put("runTrophies", AttributeValue.fromN(Integer.toString(profile.runTrophies)));
        }
        client.putItem(PutItemRequest.builder()
                .tableName(tableName)
                .item(item)
                .build());
        return profile;
    }

    @Override
    public void recordMatchOutcome(UUID playerId, boolean won, long completedAtEpochMs) {
        if (playerId == null) return;
        Map<String, AttributeValue> values = new HashMap<>();
        values.put(":one", AttributeValue.fromN("1"));
        values.put(":winInc", AttributeValue.fromN(won ? "1" : "0"));
        values.put(":lossInc", AttributeValue.fromN(won ? "0" : "1"));
        values.put(":now", AttributeValue.fromN(Long.toString(completedAtEpochMs)));

        client.updateItem(UpdateItemRequest.builder()
                .tableName(tableName)
                .key(Collections.singletonMap("playerId", AttributeValue.fromS(playerId.toString())))
                .updateExpression("ADD matchesPlayed :one, matchesWon :winInc, matchesLost :lossInc "
                        + "SET updatedAtEpochMs = :now, createdAtEpochMs = if_not_exists(createdAtEpochMs, :now)")
                .expressionAttributeValues(values)
                .build());
    }

    @Override
    public void recordMatchOutcome(UUID playerId, boolean won, java.util.Collection<String> factionsPlayed, long completedAtEpochMs) {
        if (playerId == null) return;
        if (factionsPlayed == null || factionsPlayed.isEmpty()) {
            recordMatchOutcome(playerId, won, completedAtEpochMs);
            return;
        }
        synchronized (lockFor(playerId)) {
            PlayerProfileRecord current = findById(playerId)
                    .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, "", completedAtEpochMs));
            upsert(current.withMatchOutcome(won, factionsPlayed, completedAtEpochMs));
        }
    }

    @Override
    public void recordRunTrophy(UUID playerId, long completedAtEpochMs) {
        if (playerId == null) return;
        synchronized (lockFor(playerId)) {
            PlayerProfileRecord current = findById(playerId)
                    .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, "", completedAtEpochMs));
            upsert(current.withRunTrophy(completedAtEpochMs));
        }
    }

    @Override
    public void markTutorialChapterCompleted(UUID playerId, String scenarioId,
                                             boolean tutorialComplete, long updatedAtEpochMs) {
        if (playerId == null) return;
        Map<String, AttributeValue> values = new HashMap<>();
        values.put(":now", AttributeValue.fromN(Long.toString(updatedAtEpochMs)));
        values.put(":complete", AttributeValue.fromBool(tutorialComplete));
        StringBuilder expr = new StringBuilder(
                "SET updatedAtEpochMs = :now, createdAtEpochMs = if_not_exists(createdAtEpochMs, :now)");
        if (tutorialComplete) {
            expr.append(", tutorialComplete = :complete");
        } else {
            expr.append(", tutorialComplete = if_not_exists(tutorialComplete, :complete)");
        }
        if (scenarioId != null && !scenarioId.isEmpty()) {
            values.put(":chapter", AttributeValue.fromSs(Collections.singletonList(scenarioId)));
            expr.append(" ADD tutorialCompletedChapters :chapter");
        }
        client.updateItem(UpdateItemRequest.builder()
                .tableName(tableName)
                .key(Collections.singletonMap("playerId", AttributeValue.fromS(playerId.toString())))
                .updateExpression(expr.toString())
                .expressionAttributeValues(values)
                .build());
    }

    @Override
    public void updateRank(UUID playerId, String ladder, PlayerRankRecord updatedRank, long updatedAtEpochMs) {
        if (playerId == null || updatedRank == null) return;
        String prefix = MatchRankDeltaRecord.LADDER_DRAFT.equalsIgnoreCase(ladder) ? "draft" : "constructed";
        Map<String, AttributeValue> values = new HashMap<>();
        values.put(":rating", AttributeValue.fromN(Integer.toString(updatedRank.rating)));
        values.put(":rd", AttributeValue.fromN(Integer.toString(updatedRank.rd)));
        values.put(":tier", AttributeValue.fromS(updatedRank.tier));
        values.put(":division", AttributeValue.fromS(updatedRank.division));
        values.put(":wins", AttributeValue.fromN(Integer.toString(updatedRank.wins)));
        values.put(":losses", AttributeValue.fromN(Integer.toString(updatedRank.losses)));
        values.put(":now", AttributeValue.fromN(Long.toString(updatedAtEpochMs)));

        String expr = "SET "
                + prefix + "Rating = :rating, "
                + prefix + "Rd = :rd, "
                + prefix + "Tier = :tier, "
                + prefix + "Division = :division, "
                + prefix + "Wins = :wins, "
                + prefix + "Losses = :losses, "
                + "updatedAtEpochMs = :now, "
                + "createdAtEpochMs = if_not_exists(createdAtEpochMs, :now)";

        client.updateItem(UpdateItemRequest.builder()
                .tableName(tableName)
                .key(Collections.singletonMap("playerId", AttributeValue.fromS(playerId.toString())))
                .updateExpression(expr)
                .expressionAttributeValues(values)
                .build());
    }

    @Override
    public void updateCardVariantPreference(UUID playerId, String canonicalCardId,
                                            String encodedSpec, long updatedAtEpochMs) {
        if (playerId == null || canonicalCardId == null || canonicalCardId.isBlank()) return;
        synchronized (lockFor(playerId)) {
            PlayerProfileRecord base = findById(playerId)
                    .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, "", updatedAtEpochMs));
            upsert(base.withCardVariantPreference(canonicalCardId, encodedSpec, updatedAtEpochMs));
        }
    }

    @Override
    public void grantCardVariantOwnership(UUID playerId, String ownershipKey, long updatedAtEpochMs) {
        if (playerId == null || ownershipKey == null || ownershipKey.isBlank()) return;
        synchronized (lockFor(playerId)) {
            PlayerProfileRecord base = findById(playerId)
                    .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, "", updatedAtEpochMs));
            upsert(base.withOwnedCardVariant(ownershipKey, updatedAtEpochMs));
        }
    }

    @Override
    public PlayerProfileRecord creditCosmeticCurrency(UUID playerId, int amount, long updatedAtEpochMs) {
        if (playerId == null) return null;
        int positive = Math.max(0, amount);
        synchronized (lockFor(playerId)) {
            PlayerProfileRecord base = findById(playerId)
                    .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, "", updatedAtEpochMs));
            if (positive == 0) {
                return base;
            }
            return upsert(base.withCosmeticCurrencyDelta(positive, updatedAtEpochMs));
        }
    }

    @Override
    public CosmeticPurchaseCommit commitCosmeticPurchase(UUID playerId,
                                                         String itemId,
                                                         String idempotencyKey,
                                                         String providerId,
                                                         int shardsToDebit,
                                                         Set<String> grantedCosmeticKeys,
                                                         Set<String> grantedCardVariantKeys,
                                                         long nowEpochMs) {
        if (playerId == null || itemId == null || itemId.isBlank()
                || idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("playerId, itemId, and idempotencyKey are required");
        }
        String cleanItemId = itemId.trim();
        String cleanKey = idempotencyKey.trim();
        int cleanDebit = Math.max(0, shardsToDebit);
        synchronized (lockFor(playerId)) {
            PlayerProfileRecord base = findById(playerId)
                    .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, "", nowEpochMs));
            Optional<StoreTransactionRecord> existingTx = base.findTransactionByIdempotencyKey(cleanKey);
            if (existingTx.isPresent()) {
                StoreTransactionRecord tx = existingTx.get();
                if (cleanItemId.equals(tx.itemId)) {
                    return new CosmeticPurchaseCommit(
                            CosmeticPurchaseCommit.Outcome.IDEMPOTENT_REPLAY, base, tx);
                }
                return new CosmeticPurchaseCommit(
                        CosmeticPurchaseCommit.Outcome.IDEMPOTENCY_CONFLICT, base, tx);
            }
            if (base.ownedCosmetics.contains(cleanItemId)) {
                return new CosmeticPurchaseCommit(
                        CosmeticPurchaseCommit.Outcome.ALREADY_OWNED, base, null);
            }
            if (cleanDebit > 0 && base.cosmeticCurrencyBalance < cleanDebit) {
                return new CosmeticPurchaseCommit(
                        CosmeticPurchaseCommit.Outcome.INSUFFICIENT_BALANCE, base, null);
            }
            int balanceAfter = base.cosmeticCurrencyBalance - cleanDebit;
            String txId = "tx_" + UUID.randomUUID().toString().replace("-", "");
            StoreTransactionRecord tx = new StoreTransactionRecord(
                    txId, cleanKey, cleanItemId, providerId, cleanDebit, balanceAfter, nowEpochMs);
            Set<String> allCosmetics = new LinkedHashSet<>();
            allCosmetics.add(cleanItemId);
            if (grantedCosmeticKeys != null) {
                allCosmetics.addAll(grantedCosmeticKeys);
            }
            PlayerProfileRecord updated = upsert(base.withCosmeticPurchase(
                    cleanDebit, allCosmetics, grantedCardVariantKeys, tx, nowEpochMs));
            return new CosmeticPurchaseCommit(CosmeticPurchaseCommit.Outcome.COMMITTED, updated, tx);
        }
    }

    @Override
    public PlayerProfileRecord updateEquippedCosmetics(UUID playerId,
                                                       String equippedThemeId,
                                                       String equippedCardBackId,
                                                       String equippedEmoteId,
                                                       long updatedAtEpochMs) {
        if (playerId == null) return null;
        synchronized (lockFor(playerId)) {
            PlayerProfileRecord base = findById(playerId)
                    .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, "", updatedAtEpochMs));
            return upsert(base.withEquippedCosmetics(
                    equippedThemeId, equippedCardBackId, equippedEmoteId, updatedAtEpochMs));
        }
    }

    private static void putRankAttributes(Map<String, AttributeValue> item, String prefix, PlayerRankRecord rank) {
        PlayerRankRecord effective = rank == null ? PlayerRankRecord.initial() : rank;
        item.put(prefix + "Rating", AttributeValue.fromN(Integer.toString(effective.rating)));
        item.put(prefix + "Rd", AttributeValue.fromN(Integer.toString(effective.rd)));
        item.put(prefix + "Tier", AttributeValue.fromS(effective.tier));
        item.put(prefix + "Division", AttributeValue.fromS(effective.division));
        item.put(prefix + "Wins", AttributeValue.fromN(Integer.toString(effective.wins)));
        item.put(prefix + "Losses", AttributeValue.fromN(Integer.toString(effective.losses)));
    }

    private static PlayerRankRecord parseRankAttributes(Map<String, AttributeValue> item, String prefix) {
        int rating = (int) parseLong(item.get(prefix + "Rating"), PlayerRankRecord.DEFAULT_RATING);
        int rd = (int) parseLong(item.get(prefix + "Rd"), PlayerRankRecord.DEFAULT_RD);
        AttributeValue tierVal = item.get(prefix + "Tier");
        String tier = (tierVal != null && tierVal.s() != null && !tierVal.s().isEmpty())
                ? tierVal.s() : PlayerRankRecord.DEFAULT_TIER;
        AttributeValue divVal = item.get(prefix + "Division");
        String division = (divVal != null && divVal.s() != null)
                ? divVal.s() : PlayerRankRecord.DEFAULT_DIVISION;
        int wins = (int) parseLong(item.get(prefix + "Wins"), 0L);
        int losses = (int) parseLong(item.get(prefix + "Losses"), 0L);
        return new PlayerRankRecord(rating, rd, tier, division, wins, losses);
    }

    private static PlayerProfileRecord fromItem(Map<String, AttributeValue> item) {
        UUID playerId = UUID.fromString(item.get("playerId").s());
        String displayName = item.containsKey("displayName") && item.get("displayName").s() != null
                ? item.get("displayName").s() : "";
        long createdAt = parseLong(item.get("createdAtEpochMs"), 0L);
        long updatedAt = parseLong(item.get("updatedAtEpochMs"), createdAt);
        int played = (int) parseLong(item.get("matchesPlayed"), 0L);
        int won = (int) parseLong(item.get("matchesWon"), 0L);
        int lost = (int) parseLong(item.get("matchesLost"), 0L);
        boolean tutorialComplete = item.containsKey("tutorialComplete")
                && Boolean.TRUE.equals(item.get("tutorialComplete").bool());
        Set<String> chapters = new LinkedHashSet<>();
        if (item.containsKey("tutorialCompletedChapters") && item.get("tutorialCompletedChapters").hasSs()) {
            chapters.addAll(item.get("tutorialCompletedChapters").ss());
        }
        PlayerRankRecord constructed = parseRankAttributes(item, "constructed");
        PlayerRankRecord draft = parseRankAttributes(item, "draft");
        Set<String> ownedVariants = new LinkedHashSet<>();
        if (item.containsKey("ownedCardVariants") && item.get("ownedCardVariants").hasSs()) {
            ownedVariants.addAll(item.get("ownedCardVariants").ss());
        }
        Map<String, String> selectedVariants = new java.util.LinkedHashMap<>();
        if (item.containsKey("selectedCardVariants") && item.get("selectedCardVariants").hasM()) {
            for (Map.Entry<String, AttributeValue> e : item.get("selectedCardVariants").m().entrySet()) {
                if (e.getKey() != null && e.getValue() != null && e.getValue().s() != null) {
                    selectedVariants.put(e.getKey(), e.getValue().s());
                }
            }
        }
        int cosmeticBalance = (int) parseLong(item.get("cosmeticCurrencyBalance"), 0L);
        Set<String> ownedCosmetics = new LinkedHashSet<>();
        if (item.containsKey("ownedCosmetics") && item.get("ownedCosmetics").hasSs()) {
            ownedCosmetics.addAll(item.get("ownedCosmetics").ss());
        }
        String equippedTheme = parseString(item.get("equippedThemeId"), PlayerProfileRecord.DEFAULT_THEME_ID);
        String equippedCardBack = parseString(item.get("equippedCardBackId"), PlayerProfileRecord.DEFAULT_CARD_BACK_ID);
        String equippedEmote = parseString(item.get("equippedEmoteId"), PlayerProfileRecord.DEFAULT_EMOTE_ID);
        List<StoreTransactionRecord> storeTxs = new ArrayList<>();
        if (item.containsKey("storeTransactions") && item.get("storeTransactions").hasL()) {
            for (AttributeValue entry : item.get("storeTransactions").l()) {
                if (entry != null && entry.hasM()) {
                    Map<String, AttributeValue> m = entry.m();
                    String txId = parseString(m.get("transactionId"), "");
                    String idemp = parseString(m.get("idempotencyKey"), "");
                    String itemId = parseString(m.get("itemId"), "");
                    if (!txId.isEmpty() && !idemp.isEmpty() && !itemId.isEmpty()) {
                        storeTxs.add(new StoreTransactionRecord(
                                txId,
                                idemp,
                                itemId,
                                parseString(m.get("providerId"), ""),
                                (int) parseLong(m.get("shardsCharged"), 0L),
                                (int) parseLong(m.get("balanceAfter"), 0L),
                                parseLong(m.get("purchasedAtEpochMs"), 0L)));
                    }
                }
            }
        }
        String email = parseString(item.get("email"), "");
        String passwordHash = parseString(item.get("passwordHash"), "");
        Map<String, String> linkedOAuth = new java.util.LinkedHashMap<>();
        AttributeValue oauthAttr = item.get("linkedOAuthAccounts");
        if (oauthAttr != null && oauthAttr.hasM()) {
            for (Map.Entry<String, AttributeValue> entry : oauthAttr.m().entrySet()) {
                String sub = parseString(entry.getValue(), "");
                if (!entry.getKey().isBlank() && !sub.isEmpty()) {
                    linkedOAuth.put(entry.getKey().trim().toLowerCase(java.util.Locale.ROOT), sub);
                }
            }
        }
        Map<String, Integer> factionWins = new java.util.LinkedHashMap<>();
        AttributeValue fwAttr = item.get("factionWins");
        if (fwAttr != null && fwAttr.hasM()) {
            for (Map.Entry<String, AttributeValue> entry : fwAttr.m().entrySet()) {
                int v = (int) parseLong(entry.getValue(), 0L);
                if (!entry.getKey().isBlank() && v > 0) {
                    factionWins.put(entry.getKey().trim().toUpperCase(java.util.Locale.ROOT), v);
                }
            }
        }
        Map<String, Integer> factionLosses = new java.util.LinkedHashMap<>();
        AttributeValue flAttr = item.get("factionLosses");
        if (flAttr != null && flAttr.hasM()) {
            for (Map.Entry<String, AttributeValue> entry : flAttr.m().entrySet()) {
                int v = (int) parseLong(entry.getValue(), 0L);
                if (!entry.getKey().isBlank() && v > 0) {
                    factionLosses.put(entry.getKey().trim().toUpperCase(java.util.Locale.ROOT), v);
                }
            }
        }
        int runTrophies = (int) parseLong(item.get("runTrophies"), 0L);
        return new PlayerProfileRecord(
                playerId, displayName, createdAt, updatedAt,
                played, won, lost, chapters, tutorialComplete,
                constructed, draft, ownedVariants, selectedVariants,
                cosmeticBalance, ownedCosmetics, equippedTheme, equippedCardBack, equippedEmote, storeTxs,
                email, passwordHash, linkedOAuth,
                factionWins, factionLosses, runTrophies);
    }

    @Override
    public Optional<PlayerProfileRecord> findByEmail(String normalizedEmail) {
        if (normalizedEmail == null || normalizedEmail.isBlank()) {
            return Optional.empty();
        }
        String key = normalizedEmail.trim().toLowerCase(java.util.Locale.ROOT);
        software.amazon.awssdk.services.dynamodb.model.ScanResponse resp = client.scan(
                software.amazon.awssdk.services.dynamodb.model.ScanRequest.builder()
                        .tableName(tableName)
                        .filterExpression("email = :email")
                        .expressionAttributeValues(Collections.singletonMap(":email", AttributeValue.fromS(key)))
                        .limit(50)
                        .build());
        if (resp.hasItems() && !resp.items().isEmpty()) {
            return Optional.of(fromItem(resp.items().get(0)));
        }
        return Optional.empty();
    }

    @Override
    public Optional<PlayerProfileRecord> findByOAuthProvider(String providerId, String providerSubjectId) {
        if (providerId == null || providerId.isBlank() || providerSubjectId == null || providerSubjectId.isBlank()) {
            return Optional.empty();
        }
        String normProvider = providerId.trim().toLowerCase(java.util.Locale.ROOT);
        String normSub = providerSubjectId.trim();
        Map<String, String> attrNames = Collections.singletonMap("#prov", normProvider);
        Map<String, AttributeValue> attrValues = Collections.singletonMap(":sub", AttributeValue.fromS(normSub));
        software.amazon.awssdk.services.dynamodb.model.ScanResponse resp = client.scan(
                software.amazon.awssdk.services.dynamodb.model.ScanRequest.builder()
                        .tableName(tableName)
                        .filterExpression("linkedOAuthAccounts.#prov = :sub")
                        .expressionAttributeNames(attrNames)
                        .expressionAttributeValues(attrValues)
                        .limit(50)
                        .build());
        if (resp.hasItems() && !resp.items().isEmpty()) {
            return Optional.of(fromItem(resp.items().get(0)));
        }
        return Optional.empty();
    }

    @Override
    public PlayerProfileRecord registerAccount(UUID playerId,
                                               String normalizedEmail,
                                               String passwordHash,
                                               String displayName,
                                               long updatedAtEpochMs) {
        String key = normalizedEmail == null ? "" : normalizedEmail.trim().toLowerCase(java.util.Locale.ROOT);
        synchronized (lockFor(playerId)) {
            Optional<PlayerProfileRecord> owner = findByEmail(key);
            if (owner.isPresent() && !owner.get().playerId.equals(playerId)) {
                throw new IllegalStateException("Email is already registered");
            }
            PlayerProfileRecord current = findById(playerId)
                    .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, displayName, updatedAtEpochMs));
            return upsert(current.withRegisteredCredentials(key, passwordHash, displayName, updatedAtEpochMs));
        }
    }

    @Override
    public PlayerProfileRecord linkOAuthAccount(UUID playerId,
                                                String providerId,
                                                String providerSubjectId,
                                                String displayName,
                                                String optionalEmail,
                                                long updatedAtEpochMs) {
        synchronized (lockFor(playerId)) {
            Optional<PlayerProfileRecord> owner = findByOAuthProvider(providerId, providerSubjectId);
            if (owner.isPresent() && !owner.get().playerId.equals(playerId)) {
                throw new IllegalStateException("OAuth account is already linked to another player");
            }
            PlayerProfileRecord current = findById(playerId)
                    .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, displayName, updatedAtEpochMs));
            return upsert(current.withLinkedOAuth(providerId, providerSubjectId, displayName, optionalEmail, updatedAtEpochMs));
        }
    }

    @Override
    public PlayerProfileRecord updateDisplayName(UUID playerId, String displayName, long updatedAtEpochMs) {
        synchronized (lockFor(playerId)) {
            PlayerProfileRecord current = findById(playerId)
                    .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, displayName, updatedAtEpochMs));
            return upsert(current.withDisplayName(displayName, updatedAtEpochMs));
        }
    }

    private static String parseString(AttributeValue val, String fallback) {
        if (val == null || val.s() == null || val.s().isBlank()) return fallback;
        return val.s();
    }

    private static long parseLong(AttributeValue val, long fallback) {
        if (val == null || val.n() == null) return fallback;
        try {
            return Long.parseLong(val.n());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}

