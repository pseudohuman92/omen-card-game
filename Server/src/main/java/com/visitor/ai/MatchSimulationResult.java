package com.visitor.ai;

import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Structured outcome, duration, card-usage telemetry, and optional preserved replay evidence
 * for a single deterministic seeded AI-vs-AI match.
 */
public final class MatchSimulationResult {

    public enum Outcome {
        FIRST_WIN,
        SECOND_WIN,
        DRAW,
        STALL_MAX_COMMANDS,
        STALL_MAX_TURNS,
        ILLEGAL_ACTION,
        INVARIANT_VIOLATION,
        EXCEPTION
    }

    public final long seed;
    public final UUID matchId;
    public final String firstDeckName;
    public final String firstFaction;
    public final String secondDeckName;
    public final String secondFaction;
    public final Outcome outcome;
    public final String winnerDeckName;
    public final String winnerFaction;
    public final UUID winnerId;
    public final int turns;
    public final int commands;
    public final int promptResponses;
    public final long elapsedMillis;
    public final Map<String, Integer> cardPlayCounts;
    public final Map<String, Integer> cardStudyCounts;
    public final String failureReason;
    public final Path preservedReplayFile;
    public final String failureReplayJsonl;

    public MatchSimulationResult(
            long seed,
            UUID matchId,
            String firstDeckName,
            String firstFaction,
            String secondDeckName,
            String secondFaction,
            Outcome outcome,
            String winnerDeckName,
            String winnerFaction,
            UUID winnerId,
            int turns,
            int commands,
            int promptResponses,
            long elapsedMillis,
            Map<String, Integer> cardPlayCounts,
            Map<String, Integer> cardStudyCounts,
            String failureReason,
            Path preservedReplayFile,
            String failureReplayJsonl) {
        this.seed = seed;
        this.matchId = matchId;
        this.firstDeckName = firstDeckName;
        this.firstFaction = firstFaction;
        this.secondDeckName = secondDeckName;
        this.secondFaction = secondFaction;
        this.outcome = outcome;
        this.winnerDeckName = winnerDeckName;
        this.winnerFaction = winnerFaction;
        this.winnerId = winnerId;
        this.turns = turns;
        this.commands = commands;
        this.promptResponses = promptResponses;
        this.elapsedMillis = elapsedMillis;
        this.cardPlayCounts = Collections.unmodifiableMap(new LinkedHashMap<>(cardPlayCounts));
        this.cardStudyCounts = Collections.unmodifiableMap(new LinkedHashMap<>(cardStudyCounts));
        this.failureReason = failureReason;
        this.preservedReplayFile = preservedReplayFile;
        this.failureReplayJsonl = failureReplayJsonl;
    }

    public boolean isFailure() {
        return outcome != Outcome.FIRST_WIN
                && outcome != Outcome.SECOND_WIN
                && outcome != Outcome.DRAW;
    }

    public boolean isStall() {
        return outcome == Outcome.STALL_MAX_COMMANDS || outcome == Outcome.STALL_MAX_TURNS;
    }

    public boolean hasFailureReplay() {
        return failureReplayJsonl != null && !failureReplayJsonl.isBlank();
    }
}
