package com.visitor.persistence;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Immutable domain record for a persistent player profile. */
public final class PlayerProfileRecord {
    public final UUID playerId;
    public final String displayName;
    public final long createdAtEpochMs;
    public final long updatedAtEpochMs;
    public final int matchesPlayed;
    public final int matchesWon;
    public final int matchesLost;
    public final Set<String> tutorialCompletedChapters;
    public final boolean tutorialComplete;
    public final PlayerRankRecord constructedRank;
    public final PlayerRankRecord draftRank;

    public PlayerProfileRecord(UUID playerId,
                               String displayName,
                               long createdAtEpochMs,
                               long updatedAtEpochMs,
                               int matchesPlayed,
                               int matchesWon,
                               int matchesLost,
                               Set<String> tutorialCompletedChapters,
                               boolean tutorialComplete) {
        this(playerId, displayName, createdAtEpochMs, updatedAtEpochMs,
                matchesPlayed, matchesWon, matchesLost,
                tutorialCompletedChapters, tutorialComplete,
                PlayerRankRecord.initial(), PlayerRankRecord.initial());
    }

    public PlayerProfileRecord(UUID playerId,
                               String displayName,
                               long createdAtEpochMs,
                               long updatedAtEpochMs,
                               int matchesPlayed,
                               int matchesWon,
                               int matchesLost,
                               Set<String> tutorialCompletedChapters,
                               boolean tutorialComplete,
                               PlayerRankRecord constructedRank,
                               PlayerRankRecord draftRank) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.displayName = displayName == null ? "" : displayName;
        this.createdAtEpochMs = createdAtEpochMs;
        this.updatedAtEpochMs = updatedAtEpochMs;
        this.matchesPlayed = Math.max(0, matchesPlayed);
        this.matchesWon = Math.max(0, matchesWon);
        this.matchesLost = Math.max(0, matchesLost);
        this.tutorialCompletedChapters = tutorialCompletedChapters == null || tutorialCompletedChapters.isEmpty()
                ? Collections.emptySet()
                : Collections.unmodifiableSet(new LinkedHashSet<>(tutorialCompletedChapters));
        this.tutorialComplete = tutorialComplete;
        this.constructedRank = constructedRank == null ? PlayerRankRecord.initial() : constructedRank;
        this.draftRank = draftRank == null ? PlayerRankRecord.initial() : draftRank;
    }

    public static PlayerProfileRecord newProfile(UUID playerId, String displayName, long nowEpochMs) {
        return new PlayerProfileRecord(playerId, displayName, nowEpochMs, nowEpochMs,
                0, 0, 0, Collections.emptySet(), false,
                PlayerRankRecord.initial(), PlayerRankRecord.initial());
    }

    public PlayerProfileRecord withMatchOutcome(boolean won, long completedAtEpochMs) {
        return new PlayerProfileRecord(
                playerId,
                displayName,
                createdAtEpochMs,
                Math.max(updatedAtEpochMs, completedAtEpochMs),
                matchesPlayed + 1,
                matchesWon + (won ? 1 : 0),
                matchesLost + (won ? 0 : 1),
                tutorialCompletedChapters,
                tutorialComplete,
                constructedRank,
                draftRank);
    }

    public PlayerProfileRecord withTutorialChapterCompleted(String scenarioId,
                                                            boolean complete,
                                                            long nowEpochMs) {
        Set<String> updated = new LinkedHashSet<>(tutorialCompletedChapters);
        if (scenarioId != null && !scenarioId.isEmpty()) {
            updated.add(scenarioId);
        }
        return new PlayerProfileRecord(
                playerId,
                displayName,
                createdAtEpochMs,
                Math.max(updatedAtEpochMs, nowEpochMs),
                matchesPlayed,
                matchesWon,
                matchesLost,
                updated,
                this.tutorialComplete || complete,
                constructedRank,
                draftRank);
    }

    public PlayerProfileRecord withConstructedRank(PlayerRankRecord updatedRank, long nowEpochMs) {
        return new PlayerProfileRecord(
                playerId,
                displayName,
                createdAtEpochMs,
                Math.max(updatedAtEpochMs, nowEpochMs),
                matchesPlayed,
                matchesWon,
                matchesLost,
                tutorialCompletedChapters,
                tutorialComplete,
                updatedRank == null ? constructedRank : updatedRank,
                draftRank);
    }

    public PlayerProfileRecord withDraftRank(PlayerRankRecord updatedRank, long nowEpochMs) {
        return new PlayerProfileRecord(
                playerId,
                displayName,
                createdAtEpochMs,
                Math.max(updatedAtEpochMs, nowEpochMs),
                matchesPlayed,
                matchesWon,
                matchesLost,
                tutorialCompletedChapters,
                tutorialComplete,
                constructedRank,
                updatedRank == null ? draftRank : updatedRank);
    }
}
