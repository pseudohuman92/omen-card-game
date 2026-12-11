package com.visitor;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.visitor.ai.AiMatchSimulator;
import com.visitor.ai.MatchSimulationResult;
import com.visitor.ai.SimulationConfig;
import com.visitor.ai.SimulationDeck;
import com.visitor.ai.SimulationReport;
import com.visitor.game.parts.MatchReplayVerifier;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Consolidated regression suite for the deterministic seeded AI-vs-AI simulation harness
 * ({@link AiMatchSimulator}, {@link SimulationDeck}, {@link SimulationReport}).
 */
public class AiSimulationHarnessTest {

    @Rule
    public final TemporaryFolder tempFolder = new TemporaryFolder();

    @Test
    public void defaultFactionDecksLoadAllFiveFactionsAsValidConstructedDecks() throws Exception {
        List<SimulationDeck> decks = SimulationDeck.loadDefaultFactionDecks();
        assertEquals("Expected 5 representative faction decks", 5, decks.size());

        Set<String> factions = new LinkedHashSet<>();
        for (SimulationDeck deck : decks) {
            factions.add(deck.faction);
            assertTrue("Decklist should not be empty: " + deck.name, deck.decklist().length > 0);
        }
        assertEquals(new LinkedHashSet<>(SimulationDeck.ALL_FACTIONS), factions);
    }

    @Test
    public void fiveFactionSeededBatchRunsCleanlyWithStructuredTelemetry() throws Exception {
        List<SimulationDeck> decks = SimulationDeck.loadDefaultFactionDecks();
        Path failureDir = tempFolder.newFolder("five-faction-failures").toPath();

        // 3 seeded matchups covering all 5 factions (Blue, Green, Purple, Red, Yellow).
        List<AiMatchSimulator.Matchup> matchups = java.util.Arrays.asList(
                new AiMatchSimulator.Matchup(decks.get(0), decks.get(1), 20261211L), // Blue vs Green
                new AiMatchSimulator.Matchup(decks.get(2), decks.get(3), 20261212L), // Purple vs Red
                new AiMatchSimulator.Matchup(decks.get(4), decks.get(0), 20261213L)); // Yellow vs Blue

        SimulationConfig config = SimulationConfig.builder()
                .baseSeed(20261211L)
                .maxTurns(80)
                .maxCommands(1500)
                .validateInvariantsEachStep(true)
                .pauseClocks(true)
                .failureReplayDir(failureDir)
                .build();

        SimulationReport report = AiMatchSimulator.runMatchups(matchups, config);

        assertEquals("5-faction batch runs 3 seeded matches", 3, report.totalMatches);
        assertEquals("Zero illegal AI actions expected:\n" + report.toSummaryString(),
                0, report.illegalActions);
        assertEquals("Zero invariant violations expected:\n" + report.toSummaryString(),
                0, report.invariantViolations);
        assertEquals("Zero uncaught exceptions expected:\n" + report.toSummaryString(),
                0, report.exceptions);
        assertEquals("Zero stalls expected:\n" + report.toSummaryString(),
                0, report.stalls);
        assertEquals("All 3 matches should complete cleanly", 3, report.completedMatches);
        assertFalse(report.hasFailures());

        assertTrue("Average turns should be positive", report.averageTurns > 0.0);
        assertTrue("Average commands should be positive", report.averageCommands > 0.0);
        assertFalse("Card play frequency telemetry should be populated", report.cardPlayFrequency.isEmpty());
        assertFalse("Card study frequency telemetry should be populated", report.cardStudyFrequency.isEmpty());

        assertEquals("Telemetry should include all 5 factions", 5, report.factionStats.size());
        for (String faction : SimulationDeck.ALL_FACTIONS) {
            SimulationReport.DeckStats stats = report.statsForFaction(faction);
            assertNotNull("Missing telemetry for faction " + faction, stats);
            assertTrue("Each faction must play at least 1 match", stats.matches >= 1);
            assertEquals(0, stats.stalls);
            assertEquals(0, stats.errors);
        }

        assertTrue("Caveat should distinguish AI heuristics from card balance",
                report.telemetryCaveat.contains("AiStrategy") && report.telemetryCaveat.contains("balance"));

        String summary = report.toSummaryString();
        assertTrue(summary.contains("OMEN AI-vs-AI Simulation Report"));
        assertTrue(summary.contains("Top Played Cards:"));

        JsonObject json = JsonParser.parseString(report.toJson()).getAsJsonObject();
        assertEquals(3, json.get("totalMatches").getAsInt());
        assertEquals(5, json.getAsJsonArray("factionStats").size());
        assertTrue(json.getAsJsonObject("cardPlayFrequency").size() > 0);
    }

    @Test
    public void identicalSeedProducesIdenticalWinnerTurnsCommandsAndTelemetry() throws Exception {
        List<SimulationDeck> decks = SimulationDeck.loadDefaultFactionDecks();
        SimulationDeck blue = findFaction(decks, "Blue");
        SimulationDeck red = findFaction(decks, "Red");

        SimulationConfig config = SimulationConfig.builder()
                .maxTurns(80)
                .maxCommands(1500)
                .validateInvariantsEachStep(false)
                .pauseClocks(true)
                .build();

        long seed = 90012026L;
        MatchSimulationResult run1 = AiMatchSimulator.runMatch(blue, red, seed, config);
        MatchSimulationResult run2 = AiMatchSimulator.runMatch(blue, red, seed, config);

        assertFalse("Run 1 failed: " + run1.failureReason, run1.isFailure());
        assertFalse("Run 2 failed: " + run2.failureReason, run2.isFailure());
        assertEquals(run1.matchId, run2.matchId);
        assertEquals(run1.outcome, run2.outcome);
        assertEquals(run1.winnerId, run2.winnerId);
        assertEquals(run1.winnerDeckName, run2.winnerDeckName);
        assertEquals(run1.winnerFaction, run2.winnerFaction);
        assertEquals(run1.turns, run2.turns);
        assertEquals(run1.commands, run2.commands);
        assertEquals(run1.promptResponses, run2.promptResponses);
        assertEquals(run1.cardPlayCounts, run2.cardPlayCounts);
        assertEquals(run1.cardStudyCounts, run2.cardStudyCounts);
    }

    @Test
    public void maxCommandsStallPreservesReproducibleReplayEvidence() throws Exception {
        List<SimulationDeck> decks = SimulationDeck.loadDefaultFactionDecks();
        SimulationDeck green = findFaction(decks, "Green");
        SimulationDeck purple = findFaction(decks, "Purple");
        Path failureDir = tempFolder.newFolder("stall-cmd-replays").toPath();

        SimulationConfig tightConfig = SimulationConfig.builder()
                .maxTurns(80)
                .maxCommands(15)
                .validateInvariantsEachStep(true)
                .pauseClocks(true)
                .failureReplayDir(failureDir)
                .build();

        long seed = 44556677L;
        MatchSimulationResult stalled = AiMatchSimulator.runMatch(green, purple, seed, tightConfig);

        assertEquals(MatchSimulationResult.Outcome.STALL_MAX_COMMANDS, stalled.outcome);
        assertTrue(stalled.isFailure());
        assertTrue(stalled.isStall());
        assertNotNull(stalled.failureReason);
        assertTrue(stalled.failureReason.contains("maxCommands"));
        assertTrue("Failure replay JSONL must be preserved in memory", stalled.hasFailureReplay());
        assertNotNull("Failure replay file must be persisted to failureReplayDir", stalled.preservedReplayFile);
        assertTrue(Files.exists(stalled.preservedReplayFile));
        assertTrue(Files.size(stalled.preservedReplayFile) > 0);

        // Prove the preserved failure replay is immediately reproducible via MatchReplayVerifier.
        MatchReplayVerifier.ReplayResult verified = MatchReplayVerifier.verify(stalled.preservedReplayFile);
        assertEquals(seed, verified.seed);
        assertEquals(stalled.matchId, verified.matchId);
        assertTrue("Replayed failure log must contain recorded commands", verified.commandsReplayed > 0);
        assertNull("Stalled match has no terminal winner", verified.winnerId);
    }

    @Test
    public void maxTurnsStallPreservesReproducibleReplayEvidence() throws Exception {
        List<SimulationDeck> decks = SimulationDeck.loadDefaultFactionDecks();
        SimulationDeck yellow = findFaction(decks, "Yellow");
        SimulationDeck red = findFaction(decks, "Red");
        Path failureDir = tempFolder.newFolder("stall-turn-replays").toPath();

        SimulationConfig tightTurns = SimulationConfig.builder()
                .maxTurns(1)
                .maxCommands(500)
                .validateInvariantsEachStep(true)
                .pauseClocks(true)
                .failureReplayDir(failureDir)
                .build();

        long seed = 77889900L;
        MatchSimulationResult stalled = AiMatchSimulator.runMatch(yellow, red, seed, tightTurns);

        assertEquals(MatchSimulationResult.Outcome.STALL_MAX_TURNS, stalled.outcome);
        assertTrue(stalled.isFailure());
        assertTrue(stalled.isStall());
        assertNotNull(stalled.failureReason);
        assertTrue(stalled.failureReason.contains("maxTurns"));
        assertTrue(stalled.hasFailureReplay());
        assertNotNull(stalled.preservedReplayFile);

        MatchReplayVerifier.ReplayResult verified = MatchReplayVerifier.verify(stalled.preservedReplayFile);
        assertEquals(seed, verified.seed);
        assertEquals(stalled.matchId, verified.matchId);
    }

    private static SimulationDeck findFaction(List<SimulationDeck> decks, String faction) {
        return decks.stream()
                .filter(d -> d.faction.equalsIgnoreCase(faction))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing faction deck: " + faction));
    }
}
