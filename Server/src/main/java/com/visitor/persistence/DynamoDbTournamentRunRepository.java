package com.visitor.persistence;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * DynamoDB implementation of {@link TournamentRunRepository} backed by table {@code <prefix>runs}
 * (PK: {@code playerId}, SK: {@code runId}) using optimistic-concurrency version checks for atomic
 * match settlement, between-match Draft deck updates, and resignations.
 */
public final class DynamoDbTournamentRunRepository implements TournamentRunRepository {
    private static final int MAX_OPTIMISTIC_RETRIES = 6;

    private final DynamoDbClient client;
    private final String tableName;

    public DynamoDbTournamentRunRepository(DynamoDbClient client, String tableName) {
        this.client = Objects.requireNonNull(client, "client");
        this.tableName = Objects.requireNonNull(tableName, "tableName");
    }

    @Override
    public TournamentRunRecord save(TournamentRunRecord run) {
        Objects.requireNonNull(run, "run");
        client.putItem(PutItemRequest.builder()
                .tableName(tableName)
                .item(toItem(run))
                .build());
        return run;
    }

    @Override
    public Optional<TournamentRunRecord> findById(UUID playerId, UUID runId) {
        if (playerId == null || runId == null) return Optional.empty();
        GetItemResponse response = client.getItem(GetItemRequest.builder()
                .tableName(tableName)
                .key(key(playerId, runId))
                .build());
        if (!response.hasItem() || response.item().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(fromItem(response.item()));
    }

    @Override
    public List<TournamentRunRecord> listByPlayer(UUID playerId) {
        if (playerId == null) return Collections.emptyList();
        QueryResponse response = client.query(QueryRequest.builder()
                .tableName(tableName)
                .keyConditionExpression("playerId = :pid")
                .expressionAttributeValues(Collections.singletonMap(":pid", AttributeValue.fromS(playerId.toString())))
                .build());
        if (!response.hasItems() || response.items().isEmpty()) {
            return Collections.emptyList();
        }
        List<TournamentRunRecord> result = new ArrayList<>(response.items().size());
        for (Map<String, AttributeValue> item : response.items()) {
            result.add(fromItem(item));
        }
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
        return updateAtomically(playerId, runId,
                existing -> existing.withMatchResult(matchId, won, completedAtEpochMs));
    }

    @Override
    public Optional<TournamentRunRecord> updateActiveDraftDeck(UUID playerId,
                                                               UUID runId,
                                                               List<String> normalizedActiveDeck,
                                                               long updatedAtEpochMs) {
        if (playerId == null || runId == null) return Optional.empty();
        return updateAtomically(playerId, runId,
                existing -> existing.withUpdatedDraftDeck(normalizedActiveDeck, updatedAtEpochMs));
    }

    @Override
    public Optional<TournamentRunRecord> resignRun(UUID playerId, UUID runId, long resignedAtEpochMs) {
        if (playerId == null || runId == null) return Optional.empty();
        return updateAtomically(playerId, runId, existing -> existing.withResigned(resignedAtEpochMs));
    }

    private Optional<TournamentRunRecord> updateAtomically(UUID playerId,
                                                           UUID runId,
                                                           Function<TournamentRunRecord, TournamentRunRecord> mutator) {
        for (int attempt = 0; attempt < MAX_OPTIMISTIC_RETRIES; attempt++) {
            Optional<TournamentRunRecord> currentOpt = findById(playerId, runId);
            if (!currentOpt.isPresent()) {
                return Optional.empty();
            }
            TournamentRunRecord current = currentOpt.get();
            TournamentRunRecord updated = mutator.apply(current);
            if (updated == current) {
                return Optional.of(current);
            }
            try {
                client.putItem(PutItemRequest.builder()
                        .tableName(tableName)
                        .item(toItem(updated))
                        .conditionExpression("#ver = :expectedVersion")
                        .expressionAttributeNames(Collections.singletonMap("#ver", "version"))
                        .expressionAttributeValues(Collections.singletonMap(
                                ":expectedVersion", AttributeValue.fromN(Integer.toString(current.version))))
                        .build());
                return Optional.of(updated);
            } catch (ConditionalCheckFailedException retry) {
                // Concurrent update won the race; re-read and re-evaluate idempotently.
            }
        }
        throw new IllegalStateException("Exceeded optimistic concurrency retries updating runId=" + runId);
    }

    private static Map<String, AttributeValue> key(UUID playerId, UUID runId) {
        Map<String, AttributeValue> k = new HashMap<>(2);
        k.put("playerId", AttributeValue.fromS(playerId.toString()));
        k.put("runId", AttributeValue.fromS(runId.toString()));
        return k;
    }

    private static Map<String, AttributeValue> toItem(TournamentRunRecord run) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("playerId", AttributeValue.fromS(run.playerId.toString()));
        item.put("runId", AttributeValue.fromS(run.runId.toString()));
        item.put("format", AttributeValue.fromS(run.format.name()));
        item.put("status", AttributeValue.fromS(run.status.name()));
        item.put("wins", AttributeValue.fromN(Integer.toString(run.wins)));
        item.put("losses", AttributeValue.fromN(Integer.toString(run.losses)));
        item.put("activeDeck", toStringList(run.activeDeck));
        item.put("draftPool", toStringList(run.draftPool));
        item.put("sideboard", toStringList(run.sideboard));
        item.put("bestOfThree", AttributeValue.fromBool(run.bestOfThree));
        item.put("matchIds", toStringList(run.matchIds));
        if (run.sourceDraftId != null) {
            item.put("sourceDraftId", AttributeValue.fromS(run.sourceDraftId.toString()));
        }
        item.put("createdAtEpochMs", AttributeValue.fromN(Long.toString(run.createdAtEpochMs)));
        item.put("updatedAtEpochMs", AttributeValue.fromN(Long.toString(run.updatedAtEpochMs)));
        item.put("completedAtEpochMs", AttributeValue.fromN(Long.toString(run.completedAtEpochMs)));
        item.put("version", AttributeValue.fromN(Integer.toString(run.version)));
        return item;
    }

    private static TournamentRunRecord fromItem(Map<String, AttributeValue> item) {
        UUID playerId = UUID.fromString(item.get("playerId").s());
        UUID runId = UUID.fromString(item.get("runId").s());
        TournamentRunRecord.Format format = TournamentRunRecord.Format.fromString(getString(item, "format", "CONSTRUCTED"));
        TournamentRunRecord.Status status = TournamentRunRecord.Status.fromString(getString(item, "status", "ACTIVE"));
        int wins = (int) parseLong(item.get("wins"), 0L);
        int losses = (int) parseLong(item.get("losses"), 0L);
        List<String> activeDeck = fromStringList(item.get("activeDeck"));
        List<String> draftPool = fromStringList(item.get("draftPool"));
        List<String> sideboard = fromStringList(item.get("sideboard"));
        boolean bestOfThree = item.containsKey("bestOfThree") && Boolean.TRUE.equals(item.get("bestOfThree").bool());
        List<String> matchIds = fromStringList(item.get("matchIds"));
        String sourceDraftRaw = getString(item, "sourceDraftId", "");
        UUID sourceDraftId = sourceDraftRaw.isEmpty() ? null : UUID.fromString(sourceDraftRaw);
        long createdAt = parseLong(item.get("createdAtEpochMs"), 0L);
        long updatedAt = parseLong(item.get("updatedAtEpochMs"), createdAt);
        long completedAt = parseLong(item.get("completedAtEpochMs"), 0L);
        int version = (int) parseLong(item.get("version"), 1L);
        return new TournamentRunRecord(
                runId, playerId, format, status, wins, losses,
                activeDeck, draftPool, matchIds, sourceDraftId,
                createdAt, updatedAt, completedAt, version, sideboard, bestOfThree);
    }

    private static AttributeValue toStringList(List<String> values) {
        List<AttributeValue> list = new ArrayList<>(values.size());
        for (String s : values) {
            list.add(AttributeValue.fromS(s));
        }
        return AttributeValue.fromL(list);
    }

    private static List<String> fromStringList(AttributeValue val) {
        if (val == null || !val.hasL()) return Collections.emptyList();
        List<String> out = new ArrayList<>(val.l().size());
        for (AttributeValue entry : val.l()) {
            if (entry != null && entry.s() != null) {
                out.add(entry.s());
            }
        }
        return out;
    }

    private static String getString(Map<String, AttributeValue> item, String key, String fallback) {
        AttributeValue val = item.get(key);
        return val != null && val.s() != null ? val.s() : fallback;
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
