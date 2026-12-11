package com.visitor.ai;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Aggregated telemetry report for a batch of deterministic AI-vs-AI simulation matches.
 * Explicitly separates AI policy performance from underlying card balance.
 */
public final class SimulationReport {
    public static final String TELEMETRY_CAVEAT =
            "Telemetry reflects both current AiStrategy heuristics and deck composition; "
                    + "win rates and card-play frequencies indicate AI behavior and deck synergy "
                    + "rather than pure card balance.";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final class DeckStats {
        public final String name;
        public final String faction;
        public final int matches;
        public final int wins;
        public final int losses;
        public final int draws;
        public final int stalls;
        public final int errors;

        public DeckStats(String name, String faction, int matches, int wins, int losses,
                         int draws, int stalls, int errors) {
            this.name = name;
            this.faction = faction;
            this.matches = matches;
            this.wins = wins;
            this.losses = losses;
            this.draws = draws;
            this.stalls = stalls;
            this.errors = errors;
        }

        public double winRate() {
            int decided = wins + losses + draws;
            return decided == 0 ? 0.0 : (double) wins / decided;
        }
    }

    public final long baseSeed;
    public final int totalMatches;
    public final int completedMatches;
    public final int draws;
    public final int stalls;
    public final int illegalActions;
    public final int invariantViolations;
    public final int exceptions;
    public final double averageTurns;
    public final double averageCommands;
    public final long totalElapsedMillis;
    public final String telemetryCaveat;
    public final List<DeckStats> factionStats;
    public final Map<String, Integer> cardPlayFrequency;
    public final Map<String, Integer> cardStudyFrequency;
    public final List<MatchSimulationResult> results;

    private SimulationReport(
            long baseSeed,
            int totalMatches,
            int completedMatches,
            int draws,
            int stalls,
            int illegalActions,
            int invariantViolations,
            int exceptions,
            double averageTurns,
            double averageCommands,
            long totalElapsedMillis,
            List<DeckStats> factionStats,
            Map<String, Integer> cardPlayFrequency,
            Map<String, Integer> cardStudyFrequency,
            List<MatchSimulationResult> results) {
        this.baseSeed = baseSeed;
        this.totalMatches = totalMatches;
        this.completedMatches = completedMatches;
        this.draws = draws;
        this.stalls = stalls;
        this.illegalActions = illegalActions;
        this.invariantViolations = invariantViolations;
        this.exceptions = exceptions;
        this.averageTurns = averageTurns;
        this.averageCommands = averageCommands;
        this.totalElapsedMillis = totalElapsedMillis;
        this.telemetryCaveat = TELEMETRY_CAVEAT;
        this.factionStats = Collections.unmodifiableList(new ArrayList<>(factionStats));
        this.cardPlayFrequency = Collections.unmodifiableMap(new LinkedHashMap<>(cardPlayFrequency));
        this.cardStudyFrequency = Collections.unmodifiableMap(new LinkedHashMap<>(cardStudyFrequency));
        this.results = Collections.unmodifiableList(new ArrayList<>(results));
    }

    public static SimulationReport fromResults(long baseSeed, List<MatchSimulationResult> results) {
        int total = results.size();
        int completed = 0;
        int draws = 0;
        int stalls = 0;
        int illegals = 0;
        int invariants = 0;
        int exceptions = 0;
        long totalTurns = 0;
        long totalCommands = 0;
        long totalElapsed = 0;

        Map<String, MutableStats> byDeck = new TreeMap<>();
        Map<String, Integer> plays = new LinkedHashMap<>();
        Map<String, Integer> studies = new LinkedHashMap<>();

        for (MatchSimulationResult r : results) {
            totalTurns += r.turns;
            totalCommands += r.commands;
            totalElapsed += r.elapsedMillis;

            MutableStats first = byDeck.computeIfAbsent(
                    r.firstFaction + "::" + r.firstDeckName,
                    k -> new MutableStats(r.firstDeckName, r.firstFaction));
            MutableStats second = byDeck.computeIfAbsent(
                    r.secondFaction + "::" + r.secondDeckName,
                    k -> new MutableStats(r.secondDeckName, r.secondFaction));
            first.matches++;
            second.matches++;

            switch (r.outcome) {
                case FIRST_WIN:
                    completed++;
                    first.wins++;
                    second.losses++;
                    break;
                case SECOND_WIN:
                    completed++;
                    second.wins++;
                    first.losses++;
                    break;
                case DRAW:
                    completed++;
                    draws++;
                    first.draws++;
                    second.draws++;
                    break;
                case STALL_MAX_COMMANDS:
                case STALL_MAX_TURNS:
                    stalls++;
                    first.stalls++;
                    second.stalls++;
                    break;
                case ILLEGAL_ACTION:
                    illegals++;
                    first.errors++;
                    second.errors++;
                    break;
                case INVARIANT_VIOLATION:
                    invariants++;
                    first.errors++;
                    second.errors++;
                    break;
                case EXCEPTION:
                    exceptions++;
                    first.errors++;
                    second.errors++;
                    break;
            }

            r.cardPlayCounts.forEach((card, count) -> plays.merge(card, count, Integer::sum));
            r.cardStudyCounts.forEach((card, count) -> studies.merge(card, count, Integer::sum));
        }

        List<DeckStats> statsList = new ArrayList<>(byDeck.size());
        for (MutableStats ms : byDeck.values()) {
            statsList.add(new DeckStats(
                    ms.name, ms.faction, ms.matches, ms.wins, ms.losses, ms.draws, ms.stalls, ms.errors));
        }

        double avgTurns = total == 0 ? 0.0 : (double) totalTurns / total;
        double avgCommands = total == 0 ? 0.0 : (double) totalCommands / total;

        return new SimulationReport(
                baseSeed,
                total,
                completed,
                draws,
                stalls,
                illegals,
                invariants,
                exceptions,
                avgTurns,
                avgCommands,
                totalElapsed,
                statsList,
                sortByCountDesc(plays),
                sortByCountDesc(studies),
                results);
    }

    public int failureCount() {
        return stalls + illegalActions + invariantViolations + exceptions;
    }

    public boolean hasFailures() {
        return failureCount() > 0;
    }

    public DeckStats statsForFaction(String faction) {
        for (DeckStats stats : factionStats) {
            if (stats.faction.equalsIgnoreCase(faction)) {
                return stats;
            }
        }
        return null;
    }

    public String toSummaryString() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT,
                "OMEN AI-vs-AI Simulation Report (baseSeed=%d)%n", baseSeed));
        sb.append(String.format(Locale.ROOT,
                "Matches: %d | Completed: %d | Draws: %d | Stalls: %d | Illegal: %d | Invariants: %d | Exceptions: %d%n",
                totalMatches, completedMatches, draws, stalls, illegalActions, invariantViolations, exceptions));
        sb.append(String.format(Locale.ROOT,
                "Avg Turns: %.2f | Avg Commands: %.2f | Total Wall Time: %d ms%n",
                averageTurns, averageCommands, totalElapsedMillis));
        sb.append("Note: ").append(telemetryCaveat).append(System.lineSeparator());
        sb.append("Faction / Deck Win Rates:").append(System.lineSeparator());
        for (DeckStats s : factionStats) {
            sb.append(String.format(Locale.ROOT,
                    "  %-8s %-14s W:%2d L:%2d D:%2d Stall:%2d Err:%2d WinRate:%5.1f%%%n",
                    s.faction, s.name, s.wins, s.losses, s.draws, s.stalls, s.errors, s.winRate() * 100.0));
        }
        sb.append("Top Played Cards:").append(System.lineSeparator());
        int shown = 0;
        for (Map.Entry<String, Integer> e : cardPlayFrequency.entrySet()) {
            if (shown++ >= 10) break;
            sb.append(String.format(Locale.ROOT, "  %-28s %d%n", e.getKey(), e.getValue()));
        }
        if (hasFailures()) {
            sb.append("Failures:").append(System.lineSeparator());
            for (MatchSimulationResult r : results) {
                if (r.isFailure()) {
                    sb.append(String.format(Locale.ROOT,
                            "  seed=%d %s vs %s -> %s (%s) replay=%s%n",
                            r.seed, r.firstDeckName, r.secondDeckName, r.outcome,
                            r.failureReason,
                            r.preservedReplayFile != null ? r.preservedReplayFile : "in-memory"));
                }
            }
        }
        return sb.toString();
    }

    public String toJson() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("baseSeed", baseSeed);
        root.put("totalMatches", totalMatches);
        root.put("completedMatches", completedMatches);
        root.put("draws", draws);
        root.put("stalls", stalls);
        root.put("illegalActions", illegalActions);
        root.put("invariantViolations", invariantViolations);
        root.put("exceptions", exceptions);
        root.put("averageTurns", averageTurns);
        root.put("averageCommands", averageCommands);
        root.put("totalElapsedMillis", totalElapsedMillis);
        root.put("telemetryCaveat", telemetryCaveat);
        List<Map<String, Object>> factionsJson = new ArrayList<>();
        for (DeckStats s : factionStats) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("faction", s.faction);
            row.put("deckName", s.name);
            row.put("matches", s.matches);
            row.put("wins", s.wins);
            row.put("losses", s.losses);
            row.put("draws", s.draws);
            row.put("stalls", s.stalls);
            row.put("errors", s.errors);
            row.put("winRate", s.winRate());
            factionsJson.add(row);
        }
        root.put("factionStats", factionsJson);
        root.put("cardPlayFrequency", cardPlayFrequency);
        root.put("cardStudyFrequency", cardStudyFrequency);
        return GSON.toJson(root);
    }

    private static Map<String, Integer> sortByCountDesc(Map<String, Integer> input) {
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(input.entrySet());
        entries.sort(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue)
                .reversed()
                .thenComparing(Map.Entry::getKey));
        Map<String, Integer> sorted = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : entries) {
            sorted.put(entry.getKey(), entry.getValue());
        }
        return sorted;
    }

    private static final class MutableStats {
        final String name;
        final String faction;
        int matches;
        int wins;
        int losses;
        int draws;
        int stalls;
        int errors;

        MutableStats(String name, String faction) {
            this.name = name;
            this.faction = faction;
        }
    }
}
