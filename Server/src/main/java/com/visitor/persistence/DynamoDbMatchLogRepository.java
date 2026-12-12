package com.visitor.persistence;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * DynamoDB implementation of {@link MatchLogRepository} backed by table {@code <prefix>matches}
 * (PK: {@code matchId}, SK: {@code recordType}).
 *
 * <p>Stores match summary at {@code (PK=<matchId>, SK=SUMMARY)}, player-history index items at
 * {@code (PK=PLAYER#<playerId>, SK=MATCH#<zeroPaddedEndedAtMs>#<matchId>)} for single-query
 * descending recent-match lookup without GSI duplication, and delegates compressed replay payloads
 * to {@link ReplayBlobStore}.
 */
public final class DynamoDbMatchLogRepository implements MatchLogRepository {
    static final String SUMMARY_SK = "SUMMARY";
    static final String PLAYER_PK_PREFIX = "PLAYER#";
    static final String MATCH_SK_PREFIX = "MATCH#";

    private final DynamoDbClient client;
    private final String tableName;
    private final ReplayBlobStore replayBlobStore;
    private final LongSupplier clockMillis;

    public DynamoDbMatchLogRepository(DynamoDbClient client,
                                      String tableName,
                                      ReplayBlobStore replayBlobStore,
                                      LongSupplier clockMillis) {
        this.client = Objects.requireNonNull(client, "client");
        this.tableName = Objects.requireNonNull(tableName, "tableName");
        this.replayBlobStore = Objects.requireNonNull(replayBlobStore, "replayBlobStore");
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
    }

    @Override
    public void saveMatchSummary(MatchSummaryRecord summary) {
        Objects.requireNonNull(summary, "summary");
        Map<String, AttributeValue> summaryItem = toSummaryAttributes(summary);
        summaryItem.put("matchId", AttributeValue.fromS(summary.matchId.toString()));
        summaryItem.put("recordType", AttributeValue.fromS(SUMMARY_SK));
        client.putItem(PutItemRequest.builder()
                .tableName(tableName)
                .item(summaryItem)
                .build());

        for (UUID playerId : summary.participantPlayerIds) {
            if (playerId == null) continue;
            Map<String, AttributeValue> playerIndexItem = toSummaryAttributes(summary);
            playerIndexItem.put("matchId", AttributeValue.fromS(PLAYER_PK_PREFIX + playerId));
            playerIndexItem.put("recordType", AttributeValue.fromS(playerMatchSortKey(summary.endedAtEpochMs, summary.matchId)));
            playerIndexItem.put("realMatchId", AttributeValue.fromS(summary.matchId.toString()));
            client.putItem(PutItemRequest.builder()
                    .tableName(tableName)
                    .item(playerIndexItem)
                    .build());
        }
    }

    @Override
    public Optional<MatchSummaryRecord> findMatchSummary(UUID matchId) {
        if (matchId == null) return Optional.empty();
        Map<String, AttributeValue> key = new HashMap<>(2);
        key.put("matchId", AttributeValue.fromS(matchId.toString()));
        key.put("recordType", AttributeValue.fromS(SUMMARY_SK));
        GetItemResponse response = client.getItem(GetItemRequest.builder()
                .tableName(tableName)
                .key(key)
                .build());
        if (!response.hasItem() || response.item().isEmpty()) {
            return Optional.empty();
        }
        MatchSummaryRecord rec = fromItem(response.item());
        if (isExpired(rec)) {
            return Optional.empty();
        }
        return Optional.of(rec);
    }

    @Override
    public List<MatchSummaryRecord> listRecentMatchesForPlayer(UUID playerId, int limit) {
        if (playerId == null || limit <= 0) return Collections.emptyList();
        Map<String, AttributeValue> values = new HashMap<>(2);
        values.put(":pk", AttributeValue.fromS(PLAYER_PK_PREFIX + playerId));
        values.put(":prefix", AttributeValue.fromS(MATCH_SK_PREFIX));
        QueryResponse response = client.query(QueryRequest.builder()
                .tableName(tableName)
                .keyConditionExpression("matchId = :pk AND begins_with(recordType, :prefix)")
                .expressionAttributeValues(values)
                .scanIndexForward(false)
                .limit(limit)
                .build());
        if (!response.hasItems() || response.items().isEmpty()) {
            return Collections.emptyList();
        }
        List<MatchSummaryRecord> results = new ArrayList<>(response.items().size());
        for (Map<String, AttributeValue> item : response.items()) {
            MatchSummaryRecord rec = fromItem(item);
            if (!isExpired(rec)) {
                results.add(rec);
            }
        }
        return Collections.unmodifiableList(results);
    }

    @Override
    public String saveReplay(UUID matchId, byte[] gzippedJsonl, long expiresAtEpochSec) {
        return replayBlobStore.saveReplayBlob(matchId, gzippedJsonl, expiresAtEpochSec);
    }

    @Override
    public Optional<byte[]> loadReplay(UUID matchId) {
        return replayBlobStore.loadReplayBlob(matchId);
    }

    static String playerMatchSortKey(long endedAtEpochMs, UUID matchId) {
        return String.format(Locale.ROOT, "%s%016d#%s", MATCH_SK_PREFIX, Math.max(0L, endedAtEpochMs), matchId);
    }

    private boolean isExpired(MatchSummaryRecord rec) {
        long nowSec = clockMillis.getAsLong() / 1000L;
        return rec.expiresAtEpochSec > 0L && nowSec >= rec.expiresAtEpochSec;
    }

    private static Map<String, AttributeValue> toSummaryAttributes(MatchSummaryRecord summary) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("realMatchId", AttributeValue.fromS(summary.matchId.toString()));
        item.put("gameType", AttributeValue.fromS(summary.gameType));
        item.put("matchSeed", AttributeValue.fromN(Long.toString(summary.matchSeed)));
        item.put("startedAtEpochMs", AttributeValue.fromN(Long.toString(summary.startedAtEpochMs)));
        item.put("endedAtEpochMs", AttributeValue.fromN(Long.toString(summary.endedAtEpochMs)));
        item.put("turnCount", AttributeValue.fromN(Integer.toString(summary.turnCount)));
        if (summary.winnerPlayerId != null) {
            item.put("winnerPlayerId", AttributeValue.fromS(summary.winnerPlayerId.toString()));
        }
        if (summary.endReason != null && !summary.endReason.isEmpty()) {
            item.put("endReason", AttributeValue.fromS(summary.endReason));
        }
        if (!summary.participantPlayerIds.isEmpty()) {
            List<AttributeValue> pids = new ArrayList<>(summary.participantPlayerIds.size());
            for (UUID pid : summary.participantPlayerIds) {
                pids.add(AttributeValue.fromS(pid.toString()));
            }
            item.put("participantPlayerIds", AttributeValue.fromL(pids));
        }
        if (!summary.participantNames.isEmpty()) {
            Map<String, AttributeValue> namesMap = new LinkedHashMap<>();
            for (Map.Entry<String, String> e : summary.participantNames.entrySet()) {
                namesMap.put(e.getKey(), AttributeValue.fromS(e.getValue() == null ? "" : e.getValue()));
            }
            item.put("participantNames", AttributeValue.fromM(namesMap));
        }
        if (summary.replayPointer != null && !summary.replayPointer.isEmpty()) {
            item.put("replayPointer", AttributeValue.fromS(summary.replayPointer));
        }
        if (summary.expiresAtEpochSec > 0L) {
            item.put("expiresAtEpochSec", AttributeValue.fromN(Long.toString(summary.expiresAtEpochSec)));
        }
        if (!summary.rankDeltas.isEmpty()) {
            Map<String, AttributeValue> deltasMap = new LinkedHashMap<>();
            for (Map.Entry<String, MatchRankDeltaRecord> entry : summary.rankDeltas.entrySet()) {
                MatchRankDeltaRecord d = entry.getValue();
                if (d == null) continue;
                Map<String, AttributeValue> dm = new LinkedHashMap<>();
                dm.put("ladder", AttributeValue.fromS(d.ladder));
                dm.put("oldRating", AttributeValue.fromN(Integer.toString(d.oldRating)));
                dm.put("newRating", AttributeValue.fromN(Integer.toString(d.newRating)));
                dm.put("delta", AttributeValue.fromN(Integer.toString(d.delta)));
                dm.put("oldTier", AttributeValue.fromS(d.oldTier));
                dm.put("newTier", AttributeValue.fromS(d.newTier));
                deltasMap.put(entry.getKey(), AttributeValue.fromM(dm));
            }
            if (!deltasMap.isEmpty()) {
                item.put("rankDeltas", AttributeValue.fromM(deltasMap));
            }
        }
        if (summary.seriesId != null) {
            item.put("seriesId", AttributeValue.fromS(summary.seriesId.toString()));
        }
        if (summary.gameNumber > 0) {
            item.put("gameNumber", AttributeValue.fromN(Integer.toString(summary.gameNumber)));
        }
        if (!summary.participantFactions.isEmpty()) {
            Map<String, AttributeValue> facMap = new LinkedHashMap<>();
            for (Map.Entry<String, List<String>> e : summary.participantFactions.entrySet()) {
                if (e.getKey() != null && e.getValue() != null && !e.getValue().isEmpty()) {
                    List<AttributeValue> fl = new ArrayList<>(e.getValue().size());
                    for (String f : e.getValue()) {
                        fl.add(AttributeValue.fromS(f));
                    }
                    facMap.put(e.getKey(), AttributeValue.fromL(fl));
                }
            }
            if (!facMap.isEmpty()) {
                item.put("participantFactions", AttributeValue.fromM(facMap));
            }
        }
        return item;
    }

    private static MatchSummaryRecord fromItem(Map<String, AttributeValue> item) {
        String idStr = item.containsKey("realMatchId") && item.get("realMatchId").s() != null
                ? item.get("realMatchId").s()
                : item.get("matchId").s();
        UUID matchId = UUID.fromString(idStr);
        String gameType = item.containsKey("gameType") && item.get("gameType").s() != null
                ? item.get("gameType").s() : "UNKNOWN";
        long matchSeed = parseLong(item.get("matchSeed"), 0L);
        long startedAt = parseLong(item.get("startedAtEpochMs"), 0L);
        long endedAt = parseLong(item.get("endedAtEpochMs"), startedAt);
        int turnCount = (int) parseLong(item.get("turnCount"), 0L);
        UUID winner = item.containsKey("winnerPlayerId") && item.get("winnerPlayerId").s() != null
                ? UUID.fromString(item.get("winnerPlayerId").s()) : null;
        String endReason = item.containsKey("endReason") && item.get("endReason").s() != null
                ? item.get("endReason").s() : "";
        List<UUID> participants = new ArrayList<>();
        if (item.containsKey("participantPlayerIds") && item.get("participantPlayerIds").hasL()) {
            for (AttributeValue v : item.get("participantPlayerIds").l()) {
                if (v.s() != null) {
                    participants.add(UUID.fromString(v.s()));
                }
            }
        }
        Map<String, String> names = new LinkedHashMap<>();
        if (item.containsKey("participantNames") && item.get("participantNames").hasM()) {
            for (Map.Entry<String, AttributeValue> e : item.get("participantNames").m().entrySet()) {
                names.put(e.getKey(), e.getValue().s() == null ? "" : e.getValue().s());
            }
        }
        String replayPointer = item.containsKey("replayPointer") ? item.get("replayPointer").s() : null;
        long expiresAt = parseLong(item.get("expiresAtEpochSec"), 0L);
        Map<String, MatchRankDeltaRecord> rankDeltas = new LinkedHashMap<>();
        if (item.containsKey("rankDeltas") && item.get("rankDeltas").hasM()) {
            for (Map.Entry<String, AttributeValue> entry : item.get("rankDeltas").m().entrySet()) {
                AttributeValue mv = entry.getValue();
                if (mv != null && mv.hasM()) {
                    Map<String, AttributeValue> dm = mv.m();
                    String ladder = dm.containsKey("ladder") && dm.get("ladder").s() != null
                            ? dm.get("ladder").s() : MatchRankDeltaRecord.LADDER_CONSTRUCTED;
                    int oldRating = (int) parseLong(dm.get("oldRating"), PlayerRankRecord.DEFAULT_RATING);
                    int newRating = (int) parseLong(dm.get("newRating"), PlayerRankRecord.DEFAULT_RATING);
                    int delta = (int) parseLong(dm.get("delta"), newRating - oldRating);
                    String oldTier = dm.containsKey("oldTier") && dm.get("oldTier").s() != null
                            ? dm.get("oldTier").s() : "";
                    String newTier = dm.containsKey("newTier") && dm.get("newTier").s() != null
                            ? dm.get("newTier").s() : "";
                    rankDeltas.put(entry.getKey(), new MatchRankDeltaRecord(
                            ladder, oldRating, newRating, delta, oldTier, newTier));
                }
            }
        }
        UUID seriesId = item.containsKey("seriesId") && item.get("seriesId").s() != null
                ? UUID.fromString(item.get("seriesId").s()) : null;
        int gameNumber = (int) parseLong(item.get("gameNumber"), 0L);
        Map<String, List<String>> participantFactions = new LinkedHashMap<>();
        if (item.containsKey("participantFactions") && item.get("participantFactions").hasM()) {
            for (Map.Entry<String, AttributeValue> e : item.get("participantFactions").m().entrySet()) {
                if (e.getValue() != null && e.getValue().hasL()) {
                    List<String> fl = new ArrayList<>();
                    for (AttributeValue fv : e.getValue().l()) {
                        if (fv.s() != null && !fv.s().isBlank()) {
                            fl.add(fv.s());
                        }
                    }
                    if (!fl.isEmpty()) {
                        participantFactions.put(e.getKey(), fl);
                    }
                }
            }
        }
        return new MatchSummaryRecord(
                matchId, gameType, matchSeed, startedAt, endedAt, turnCount,
                winner, endReason, participants, names, replayPointer, expiresAt, rankDeltas,
                seriesId, gameNumber, participantFactions);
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
