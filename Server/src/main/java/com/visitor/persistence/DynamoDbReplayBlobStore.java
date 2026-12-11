package com.visitor.persistence;

import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.logging.Logger;

/**
 * DynamoDB {@link ReplayBlobStore} implementation ({@code D2 Option A}) storing Gzipped match
 * replay payloads in native Binary ({@code B}) chunks up to {@link #CHUNK_SIZE_BYTES} (256 KB)
 * under {@code SK = REPLAY#0001..NNNN} with 30-day TTL ({@code expiresAtEpochSec}).
 */
public final class DynamoDbReplayBlobStore implements ReplayBlobStore {
    private static final Logger LOG = Logger.getLogger(DynamoDbReplayBlobStore.class.getName());
    public static final int CHUNK_SIZE_BYTES = 256 * 1024;
    public static final int MAX_CHUNKS = 8; // 2 MB compressed (~16-20 MB raw JSONL)
    static final String REPLAY_SK_PREFIX = "REPLAY#";

    private final DynamoDbClient client;
    private final String tableName;
    private final LongSupplier clockMillis;

    public DynamoDbReplayBlobStore(DynamoDbClient client, String tableName, LongSupplier clockMillis) {
        this.client = Objects.requireNonNull(client, "client");
        this.tableName = Objects.requireNonNull(tableName, "tableName");
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
    }

    @Override
    public String saveReplayBlob(UUID matchId, byte[] gzippedPayload, long expiresAtEpochSec) {
        if (matchId == null || gzippedPayload == null || gzippedPayload.length == 0) {
            return null;
        }
        int totalChunks = (gzippedPayload.length + CHUNK_SIZE_BYTES - 1) / CHUNK_SIZE_BYTES;
        if (totalChunks > MAX_CHUNKS) {
            LOG.warning(() -> "Replay payload exceeds max chunk limit matchId=" + matchId
                    + " bytes=" + gzippedPayload.length + " maxChunks=" + MAX_CHUNKS);
            return null;
        }
        String matchIdStr = matchId.toString();
        for (int i = 0; i < totalChunks; i++) {
            int start = i * CHUNK_SIZE_BYTES;
            int end = Math.min(gzippedPayload.length, start + CHUNK_SIZE_BYTES);
            byte[] slice = Arrays.copyOfRange(gzippedPayload, start, end);
            Map<String, AttributeValue> item = new HashMap<>();
            item.put("matchId", AttributeValue.fromS(matchIdStr));
            item.put("recordType", AttributeValue.fromS(chunkSortKey(i + 1)));
            item.put("chunkIndex", AttributeValue.fromN(Integer.toString(i + 1)));
            item.put("totalChunks", AttributeValue.fromN(Integer.toString(totalChunks)));
            item.put("payload", AttributeValue.fromB(SdkBytes.fromByteArray(slice)));
            if (expiresAtEpochSec > 0L) {
                item.put("expiresAtEpochSec", AttributeValue.fromN(Long.toString(expiresAtEpochSec)));
            }
            client.putItem(PutItemRequest.builder()
                    .tableName(tableName)
                    .item(item)
                    .build());
        }
        return "dynamodb:chunks:" + totalChunks;
    }

    @Override
    public Optional<byte[]> loadReplayBlob(UUID matchId) {
        if (matchId == null) return Optional.empty();
        Map<String, AttributeValue> values = new HashMap<>(2);
        values.put(":mid", AttributeValue.fromS(matchId.toString()));
        values.put(":prefix", AttributeValue.fromS(REPLAY_SK_PREFIX));
        QueryResponse response = client.query(QueryRequest.builder()
                .tableName(tableName)
                .keyConditionExpression("matchId = :mid AND begins_with(recordType, :prefix)")
                .expressionAttributeValues(values)
                .scanIndexForward(true)
                .build());
        if (!response.hasItems() || response.items().isEmpty()) {
            return Optional.empty();
        }
        long nowSec = clockMillis.getAsLong() / 1000L;
        List<Map<String, AttributeValue>> items = new ArrayList<>(response.items());
        items.sort(Comparator.comparingInt(it -> (int) parseLong(it.get("chunkIndex"), 0L)));
        int expectedTotal = (int) parseLong(items.get(0).get("totalChunks"), items.size());
        if (expectedTotal <= 0 || items.size() != expectedTotal) {
            return Optional.empty();
        }
        ByteArrayOutputStream assembled = new ByteArrayOutputStream();
        for (int i = 0; i < items.size(); i++) {
            Map<String, AttributeValue> item = items.get(i);
            long expires = parseLong(item.get("expiresAtEpochSec"), 0L);
            if (expires > 0L && nowSec >= expires) {
                return Optional.empty();
            }
            int idx = (int) parseLong(item.get("chunkIndex"), -1L);
            if (idx != i + 1 || !item.containsKey("payload") || item.get("payload").b() == null) {
                return Optional.empty();
            }
            byte[] chunkBytes = item.get("payload").b().asByteArray();
            assembled.write(chunkBytes, 0, chunkBytes.length);
        }
        return Optional.of(assembled.toByteArray());
    }

    @Override
    public void deleteReplayBlob(UUID matchId) {
        if (matchId == null) return;
        Map<String, AttributeValue> values = new HashMap<>(2);
        values.put(":mid", AttributeValue.fromS(matchId.toString()));
        values.put(":prefix", AttributeValue.fromS(REPLAY_SK_PREFIX));
        QueryResponse response = client.query(QueryRequest.builder()
                .tableName(tableName)
                .keyConditionExpression("matchId = :mid AND begins_with(recordType, :prefix)")
                .expressionAttributeValues(values)
                .build());
        if (!response.hasItems()) return;
        for (Map<String, AttributeValue> item : response.items()) {
            Map<String, AttributeValue> key = new HashMap<>(2);
            key.put("matchId", item.get("matchId"));
            key.put("recordType", item.get("recordType"));
            client.deleteItem(DeleteItemRequest.builder()
                    .tableName(tableName)
                    .key(key)
                    .build());
        }
    }

    static String chunkSortKey(int oneBasedIndex) {
        return String.format(Locale.ROOT, "%s%04d", REPLAY_SK_PREFIX, oneBasedIndex);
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
