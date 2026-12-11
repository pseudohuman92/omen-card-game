package com.visitor.persistence;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * DynamoDB implementation of {@link SessionRepository} backed by table {@code <prefix>sessions}
 * (PK: {@code tokenHash}, TTL: {@code expiresAtEpochSec}). Never persists raw session tokens.
 */
public final class DynamoDbSessionRepository implements SessionRepository {
    private final DynamoDbClient client;
    private final String tableName;
    private final LongSupplier clockMillis;

    public DynamoDbSessionRepository(DynamoDbClient client, String tableName, LongSupplier clockMillis) {
        this.client = Objects.requireNonNull(client, "client");
        this.tableName = Objects.requireNonNull(tableName, "tableName");
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
    }

    @Override
    public Optional<SessionRecord> findByTokenHash(String sha256HexToken) {
        if (sha256HexToken == null || sha256HexToken.isEmpty()) return Optional.empty();
        GetItemResponse response = client.getItem(GetItemRequest.builder()
                .tableName(tableName)
                .key(Collections.singletonMap("tokenHash", AttributeValue.fromS(sha256HexToken)))
                .build());
        if (!response.hasItem() || response.item().isEmpty()) {
            return Optional.empty();
        }
        SessionRecord rec = fromItem(response.item());
        long nowSec = clockMillis.getAsLong() / 1000L;
        if (rec.expiresAtEpochSec > 0L && nowSec >= rec.expiresAtEpochSec) {
            return Optional.empty();
        }
        return Optional.of(rec);
    }

    @Override
    public void save(SessionRecord record) {
        Objects.requireNonNull(record, "record");
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("tokenHash", AttributeValue.fromS(record.tokenHashHex));
        item.put("sessionId", AttributeValue.fromS(record.sessionId.toString()));
        item.put("displayName", AttributeValue.fromS(record.displayName));
        item.put("createdAtEpochMs", AttributeValue.fromN(Long.toString(record.createdAtEpochMs)));
        item.put("lastActivityEpochMs", AttributeValue.fromN(Long.toString(record.lastActivityEpochMs)));
        item.put("expiresAtEpochSec", AttributeValue.fromN(Long.toString(record.expiresAtEpochSec)));
        client.putItem(PutItemRequest.builder()
                .tableName(tableName)
                .item(item)
                .build());
    }

    @Override
    public void touchExpiration(String sha256HexToken, long lastActivityEpochMs, long expiresAtEpochSec) {
        if (sha256HexToken == null || sha256HexToken.isEmpty()) return;
        Map<String, AttributeValue> values = new HashMap<>(2);
        values.put(":last", AttributeValue.fromN(Long.toString(lastActivityEpochMs)));
        values.put(":exp", AttributeValue.fromN(Long.toString(expiresAtEpochSec)));
        client.updateItem(UpdateItemRequest.builder()
                .tableName(tableName)
                .key(Collections.singletonMap("tokenHash", AttributeValue.fromS(sha256HexToken)))
                .updateExpression("SET lastActivityEpochMs = :last, expiresAtEpochSec = :exp")
                .expressionAttributeValues(values)
                .build());
    }

    @Override
    public void revokeByTokenHash(String sha256HexToken) {
        if (sha256HexToken == null || sha256HexToken.isEmpty()) return;
        client.deleteItem(DeleteItemRequest.builder()
                .tableName(tableName)
                .key(Collections.singletonMap("tokenHash", AttributeValue.fromS(sha256HexToken)))
                .build());
    }

    private static SessionRecord fromItem(Map<String, AttributeValue> item) {
        String tokenHash = item.get("tokenHash").s();
        UUID sessionId = UUID.fromString(item.get("sessionId").s());
        String displayName = item.containsKey("displayName") && item.get("displayName").s() != null
                ? item.get("displayName").s() : "";
        long createdAt = parseLong(item.get("createdAtEpochMs"), 0L);
        long lastActivity = parseLong(item.get("lastActivityEpochMs"), createdAt);
        long expiresAt = parseLong(item.get("expiresAtEpochSec"), 0L);
        return new SessionRecord(tokenHash, sessionId, displayName, createdAt, lastActivity, expiresAt);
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
