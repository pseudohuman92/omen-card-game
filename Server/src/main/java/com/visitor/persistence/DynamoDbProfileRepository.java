package com.visitor.persistence;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * DynamoDB implementation of {@link ProfileRepository} backed by table {@code <prefix>profiles}
 * (PK: {@code playerId}).
 */
public final class DynamoDbProfileRepository implements ProfileRepository {
    private final DynamoDbClient client;
    private final String tableName;

    public DynamoDbProfileRepository(DynamoDbClient client, String tableName) {
        this.client = Objects.requireNonNull(client, "client");
        this.tableName = Objects.requireNonNull(tableName, "tableName");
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
                    AttributeValue.fromSs(new java.util.ArrayList<>(profile.tutorialCompletedChapters)));
        }
        putRankAttributes(item, "constructed", profile.constructedRank);
        putRankAttributes(item, "draft", profile.draftRank);
        if (!profile.ownedCardVariants.isEmpty()) {
            item.put("ownedCardVariants",
                    AttributeValue.fromSs(new java.util.ArrayList<>(profile.ownedCardVariants)));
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
        PlayerProfileRecord base = findById(playerId)
                .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, "", updatedAtEpochMs));
        upsert(base.withCardVariantPreference(canonicalCardId, encodedSpec, updatedAtEpochMs));
    }

    @Override
    public void grantCardVariantOwnership(UUID playerId, String ownershipKey, long updatedAtEpochMs) {
        if (playerId == null || ownershipKey == null || ownershipKey.isBlank()) return;
        PlayerProfileRecord base = findById(playerId)
                .orElseGet(() -> PlayerProfileRecord.newProfile(playerId, "", updatedAtEpochMs));
        upsert(base.withOwnedCardVariant(ownershipKey, updatedAtEpochMs));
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
        return new PlayerProfileRecord(
                playerId, displayName, createdAt, updatedAt,
                played, won, lost, chapters, tutorialComplete,
                constructed, draft, ownedVariants, selectedVariants);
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
