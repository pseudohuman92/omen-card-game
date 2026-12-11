package com.visitor.persistence;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemResponse;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * DynamoDB implementation of {@link DeckRepository} backed by table {@code <prefix>decks}
 * (PK: {@code playerId}, SK: {@code deckId}).
 */
public final class DynamoDbDeckRepository implements DeckRepository {
    private final DynamoDbClient client;
    private final String tableName;

    public DynamoDbDeckRepository(DynamoDbClient client, String tableName) {
        this.client = Objects.requireNonNull(client, "client");
        this.tableName = Objects.requireNonNull(tableName, "tableName");
    }

    @Override
    public List<SavedDeckRecord> listByPlayer(UUID playerId) {
        if (playerId == null) return Collections.emptyList();
        QueryResponse response = client.query(QueryRequest.builder()
                .tableName(tableName)
                .keyConditionExpression("playerId = :pid")
                .expressionAttributeValues(Collections.singletonMap(":pid", AttributeValue.fromS(playerId.toString())))
                .build());
        if (!response.hasItems() || response.items().isEmpty()) {
            return Collections.emptyList();
        }
        List<SavedDeckRecord> result = new ArrayList<>(response.items().size());
        for (Map<String, AttributeValue> item : response.items()) {
            result.add(fromItem(item));
        }
        result.sort(Comparator.comparingLong((SavedDeckRecord d) -> d.updatedAtEpochMs).reversed()
                .thenComparing(d -> d.deckId.toString()));
        return Collections.unmodifiableList(result);
    }

    @Override
    public Optional<SavedDeckRecord> findById(UUID playerId, UUID deckId) {
        if (playerId == null || deckId == null) return Optional.empty();
        GetItemResponse response = client.getItem(GetItemRequest.builder()
                .tableName(tableName)
                .key(key(playerId, deckId))
                .build());
        if (!response.hasItem() || response.item().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(fromItem(response.item()));
    }

    @Override
    public SavedDeckRecord save(SavedDeckRecord deck) {
        Objects.requireNonNull(deck, "deck");
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("playerId", AttributeValue.fromS(deck.playerId.toString()));
        item.put("deckId", AttributeValue.fromS(deck.deckId.toString()));
        item.put("name", AttributeValue.fromS(deck.name));
        List<AttributeValue> cards = new ArrayList<>(deck.cardEntries.size());
        for (String entry : deck.cardEntries) {
            cards.add(AttributeValue.fromS(entry));
        }
        item.put("cardEntries", AttributeValue.fromL(cards));
        List<AttributeValue> sideboard = new ArrayList<>(deck.sideboardEntries.size());
        for (String entry : deck.sideboardEntries) {
            sideboard.add(AttributeValue.fromS(entry));
        }
        item.put("sideboardEntries", AttributeValue.fromL(sideboard));
        if (!deck.cardVariantSpecs.isEmpty()) {
            Map<String, AttributeValue> variantMap = new HashMap<>(deck.cardVariantSpecs.size());
            for (Map.Entry<String, String> entry : deck.cardVariantSpecs.entrySet()) {
                if (entry.getKey() != null && !entry.getKey().isBlank()
                        && entry.getValue() != null && !entry.getValue().isBlank()) {
                    variantMap.put(entry.getKey(), AttributeValue.fromS(entry.getValue()));
                }
            }
            if (!variantMap.isEmpty()) {
                item.put("cardVariantSpecs", AttributeValue.fromM(variantMap));
            }
        }
        item.put("createdAtEpochMs", AttributeValue.fromN(Long.toString(deck.createdAtEpochMs)));
        item.put("updatedAtEpochMs", AttributeValue.fromN(Long.toString(deck.updatedAtEpochMs)));
        client.putItem(PutItemRequest.builder()
                .tableName(tableName)
                .item(item)
                .build());
        return deck;
    }

    @Override
    public boolean delete(UUID playerId, UUID deckId) {
        if (playerId == null || deckId == null) return false;
        DeleteItemResponse response = client.deleteItem(DeleteItemRequest.builder()
                .tableName(tableName)
                .key(key(playerId, deckId))
                .returnValues(ReturnValue.ALL_OLD)
                .build());
        return response.hasAttributes() && !response.attributes().isEmpty();
    }

    private static Map<String, AttributeValue> key(UUID playerId, UUID deckId) {
        Map<String, AttributeValue> k = new HashMap<>(2);
        k.put("playerId", AttributeValue.fromS(playerId.toString()));
        k.put("deckId", AttributeValue.fromS(deckId.toString()));
        return k;
    }

    private static SavedDeckRecord fromItem(Map<String, AttributeValue> item) {
        UUID playerId = UUID.fromString(item.get("playerId").s());
        UUID deckId = UUID.fromString(item.get("deckId").s());
        String name = item.containsKey("name") && item.get("name").s() != null ? item.get("name").s() : "";
        List<String> entries = new ArrayList<>();
        if (item.containsKey("cardEntries") && item.get("cardEntries").hasL()) {
            for (AttributeValue v : item.get("cardEntries").l()) {
                if (v.s() != null) {
                    entries.add(v.s());
                }
            }
        }
        List<String> sideboard = new ArrayList<>();
        if (item.containsKey("sideboardEntries") && item.get("sideboardEntries").hasL()) {
            for (AttributeValue v : item.get("sideboardEntries").l()) {
                if (v.s() != null) {
                    sideboard.add(v.s());
                }
            }
        }
        Map<String, String> variantSpecs = new java.util.LinkedHashMap<>();
        if (item.containsKey("cardVariantSpecs") && item.get("cardVariantSpecs").hasM()) {
            for (Map.Entry<String, AttributeValue> e : item.get("cardVariantSpecs").m().entrySet()) {
                if (e.getKey() != null && e.getValue() != null && e.getValue().s() != null) {
                    variantSpecs.put(e.getKey(), e.getValue().s());
                }
            }
        }
        long createdAt = parseLong(item.get("createdAtEpochMs"), 0L);
        long updatedAt = parseLong(item.get("updatedAtEpochMs"), createdAt);
        return new SavedDeckRecord(playerId, deckId, name, entries, sideboard, variantSpecs, createdAt, updatedAt);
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
