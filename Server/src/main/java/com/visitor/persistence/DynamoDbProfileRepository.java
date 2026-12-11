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
        return new PlayerProfileRecord(
                playerId, displayName, createdAt, updatedAt,
                played, won, lost, chapters, tutorialComplete);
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
