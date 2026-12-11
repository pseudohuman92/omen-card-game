package com.visitor.persistence;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Immutable post-match summary persisted after terminal match settlement. */
public final class MatchSummaryRecord {
    public final UUID matchId;
    public final String gameType;
    public final long matchSeed;
    public final long startedAtEpochMs;
    public final long endedAtEpochMs;
    public final int turnCount;
    public final UUID winnerPlayerId;
    public final String endReason;
    public final List<UUID> participantPlayerIds;
    public final Map<String, String> participantNames;
    public final String replayPointer;
    public final long expiresAtEpochSec;
    public final Map<String, MatchRankDeltaRecord> rankDeltas;

    public MatchSummaryRecord(UUID matchId,
                              String gameType,
                              long matchSeed,
                              long startedAtEpochMs,
                              long endedAtEpochMs,
                              int turnCount,
                              UUID winnerPlayerId,
                              String endReason,
                              List<UUID> participantPlayerIds,
                              Map<String, String> participantNames,
                              String replayPointer,
                              long expiresAtEpochSec) {
        this(matchId, gameType, matchSeed, startedAtEpochMs, endedAtEpochMs,
                turnCount, winnerPlayerId, endReason, participantPlayerIds,
                participantNames, replayPointer, expiresAtEpochSec, Collections.emptyMap());
    }

    public MatchSummaryRecord(UUID matchId,
                              String gameType,
                              long matchSeed,
                              long startedAtEpochMs,
                              long endedAtEpochMs,
                              int turnCount,
                              UUID winnerPlayerId,
                              String endReason,
                              List<UUID> participantPlayerIds,
                              Map<String, String> participantNames,
                              String replayPointer,
                              long expiresAtEpochSec,
                              Map<String, MatchRankDeltaRecord> rankDeltas) {
        this.matchId = Objects.requireNonNull(matchId, "matchId");
        this.gameType = gameType == null ? "UNKNOWN" : gameType;
        this.matchSeed = matchSeed;
        this.startedAtEpochMs = startedAtEpochMs;
        this.endedAtEpochMs = endedAtEpochMs;
        this.turnCount = Math.max(0, turnCount);
        this.winnerPlayerId = winnerPlayerId;
        this.endReason = endReason == null ? "" : endReason;
        this.participantPlayerIds = participantPlayerIds == null || participantPlayerIds.isEmpty()
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(participantPlayerIds));
        this.participantNames = participantNames == null || participantNames.isEmpty()
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(participantNames));
        this.replayPointer = replayPointer;
        this.expiresAtEpochSec = expiresAtEpochSec;
        this.rankDeltas = rankDeltas == null || rankDeltas.isEmpty()
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(rankDeltas));
    }

    public MatchSummaryRecord withReplayPointer(String newReplayPointer) {
        return new MatchSummaryRecord(
                matchId,
                gameType,
                matchSeed,
                startedAtEpochMs,
                endedAtEpochMs,
                turnCount,
                winnerPlayerId,
                endReason,
                participantPlayerIds,
                participantNames,
                newReplayPointer,
                expiresAtEpochSec,
                rankDeltas);
    }
}
