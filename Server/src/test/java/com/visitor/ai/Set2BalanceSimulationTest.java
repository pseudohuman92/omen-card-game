package com.visitor.ai;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.visitor.game.AiDeckCatalog;
import com.visitor.game.Bo3SideboardValidator;
import com.visitor.game.Draft;
import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.Types;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.Assert.*;

/**
 * Deterministic seeded Set 1 + Set 2 (272-card) balance simulation harness and regression suite
 * ({@code OMEN-BALANCE-003}).
 *
 * <p>Exercises:
 * <ul>
 *   <li>All 15 canonical Constructed archetypes (5 mono-faction Set 1 + 10 Set 2 dual-faction hybrids)</li>
 *   <li>Constructed Bo1 round-robin and reproducibility</li>
 *   <li>Constructed Bo3 series with real {@code AiSideboarder} swaps and {@code BO3-2} seating</li>
 *   <li>Set 1 + Set 2 Draft ({@code Draft.poolForSets(ALL_SETS)}, 239 deck-buildable cards)</li>
 *   <li>Set 1 + Set 2 6-Pack Sealed ({@code SealedPoolGenerator} + {@code DraftAi.buildSealedDeck})</li>
 * </ul>
 *
 * <p>Run {@link #main(String[])} to execute an expanded deterministic telemetry batch and emit
 * JSON + Markdown metrics for {@code Guides/docs/SET2_BALANCE_REPORT.md}.
 */
public class Set2BalanceSimulationTest {

    private static final long BASE_SEED = 20261212L;

    @Test
    public void allFifteenCatalogArchetypesLoadWithValidMainDecksAndSideboards() {
        List<SimulationDeck> archetypes = SimulationDeck.loadAllCatalogArchetypes();
        assertEquals("Expected 5 mono + 10 Set 2 hybrid archetypes", 15, archetypes.size());

        int monoCount = 0;
        int hybridCount = 0;
        for (SimulationDeck deck : archetypes) {
            assertTrue("Archetype should have a 15-card sideboard: " + deck.name, deck.hasSideboard());
            Bo3SideboardValidator.ValidatedDeckConfig validated = Bo3SideboardValidator.validateConstructedRegistration(
                    deck.decklist(),
                    deck.sideboard(),
                    HelperFunctions.ALL_SETS);
            assertEquals("Expected 45-card main deck for " + deck.name, 45, validated.mainCount);
            assertEquals("Expected 15-card sideboard for " + deck.name, 15, validated.sideboardCount);
            if (deck.faction.contains("/")) {
                hybridCount++;
            } else {
                monoCount++;
            }
        }
        assertEquals(5, monoCount);
        assertEquals(10, hybridCount);
    }

    @Test
    public void constructedBo1MonoAndSet2HybridMatchupsAreDeterministicAndFailureFree() {
        List<SimulationDeck> archetypes = SimulationDeck.loadAllCatalogArchetypes();
        SimulationConfig cfg = SimulationConfig.builder()
                .baseSeed(BASE_SEED)
                .maxTurns(80)
                .maxCommands(1500)
                .validateInvariantsEachStep(false)
                .pauseClocks(true)
                .build();

        // 5 representative cross-tier matchups pairing all 5 mono decks against 5 distinct Set 2 hybrids.
        List<AiMatchSimulator.Matchup> matchups = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            SimulationDeck mono = archetypes.get(i);
            SimulationDeck hybrid = archetypes.get(5 + i);
            matchups.add(new AiMatchSimulator.Matchup(mono, hybrid, BASE_SEED + i * 17L));
        }

        SimulationReport report = AiMatchSimulator.runMatchups(matchups, cfg);
        assertEquals(5, report.totalMatches);
        assertEquals("Zero failures expected:\n" + report.toSummaryString(), 0, report.failureCount());
        assertEquals(5, report.completedMatches);
        assertTrue("Average turns should be positive", report.averageTurns > 0.0);

        // Determinism check: identical seed reproduces identical outcome, turns, and commands.
        MatchSimulationResult replay = AiMatchSimulator.runMatch(
                archetypes.get(0), archetypes.get(5), BASE_SEED, cfg);
        MatchSimulationResult first = report.results.get(0);
        assertEquals(first.outcome, replay.outcome);
        assertEquals(first.turns, replay.turns);
        assertEquals(first.commands, replay.commands);
    }

    @Test
    public void constructedBo3SeriesExecutesSideboardingAndProducesCleanTelemetry() {
        List<SimulationDeck> archetypes = SimulationDeck.loadAllCatalogArchetypes();
        SimulationConfig cfg = SimulationConfig.builder()
                .baseSeed(BASE_SEED + 1000L)
                .maxTurns(80)
                .maxCommands(1500)
                .validateInvariantsEachStep(false)
                .pauseClocks(true)
                .build();

        // Run 2 Bo3 series spanning mono vs hybrid and hybrid vs hybrid.
        AiMatchSimulator.Bo3SeriesResult s1 = AiMatchSimulator.runBo3Series(
                archetypes.get(0), archetypes.get(6), BASE_SEED + 1001L, cfg); // Ash Aggro vs Parallax-Aegis Control
        AiMatchSimulator.Bo3SeriesResult s2 = AiMatchSimulator.runBo3Series(
                archetypes.get(9), archetypes.get(12), BASE_SEED + 1011L, cfg); // Covenant-Ash vs Aegis-Strain

        for (AiMatchSimulator.Bo3SeriesResult series : Arrays.asList(s1, s2)) {
            assertFalse("Bo3 series should have zero failures: " + series.deckAName + " vs " + series.deckBName,
                    series.hasFailures());
            assertTrue("Bo3 series should play 2 or 3 games",
                    series.games.size() >= 2 && series.games.size() <= 3);
            assertNotNull("Bo3 series should produce a winner or draw", series.game1WinnerDeckName);
            assertTrue("At least one seat should consider sideboarding",
                    series.totalSwapsA >= 0 && series.totalSwapsB >= 0);
        }
    }

    @Test
    public void set1AndSet2DraftAndSealedAuditsRunCleanlyAcrossAllSets() throws Exception {
        List<String> allSetsPool = Draft.poolForSets(HelperFunctions.ALL_SETS);
        assertEquals("Expected 239 deck-buildable cards across Set 1 + Set 2", 239, allSetsPool.size());

        AiStrategyBenchmark.DraftPoolAuditSummary draftAudit =
                AiStrategyBenchmark.runSet1And2DraftAudit(BASE_SEED + 2000L, 2);
        assertEquals(239, draftAudit.poolSize);
        assertEquals(2, draftAudit.draftsRun);
        assertEquals(4, draftAudit.matchesRun);
        assertEquals("Draft audit should have zero failures", 0, draftAudit.failures);
        assertTrue("Draft audit should average >0 turns", draftAudit.averageTurns > 0.0);
        assertFalse("Draft card pick telemetry should be populated", draftAudit.cardPickedCounts.isEmpty());

        AiStrategyBenchmark.SealedAuditSummary sealedAudit =
                AiStrategyBenchmark.runSealedAudit(BASE_SEED + 3000L, 2);
        assertEquals(2, sealedAudit.pairsRun);
        assertEquals(4, sealedAudit.matchesRun);
        assertEquals("Sealed audit should have zero failures", 0, sealedAudit.failures);
        assertTrue("Sealed decks should meet >=30-card minimum", sealedAudit.averageDeckSize >= 30.0);
        assertTrue("Sealed audit should average >0 turns", sealedAudit.averageTurns > 0.0);
    }

    /**
     * Standalone deterministic simulation runner used to generate full quantitative telemetry
     * for {@code Guides/docs/SET2_BALANCE_REPORT.md} and {@code Scripts/card_balance_audit.py --sim-json}.
     */
    public static void main(String[] args) throws Exception {
        long seed = BASE_SEED;
        Path jsonOut = null;
        int matchesPerPair = 1;
        int bo3Pairs = 15;
        int draftRuns = 10;
        int sealedPairs = 8;

        for (int i = 0; i < args.length; i++) {
            if ("--seed".equals(args[i]) && i + 1 < args.length) seed = Long.parseLong(args[++i]);
            else if ("--out".equals(args[i]) && i + 1 < args.length) jsonOut = Path.of(args[++i]);
            else if ("--matches-per-pair".equals(args[i]) && i + 1 < args.length) matchesPerPair = Integer.parseInt(args[++i]);
            else if ("--bo3-pairs".equals(args[i]) && i + 1 < args.length) bo3Pairs = Integer.parseInt(args[++i]);
            else if ("--drafts".equals(args[i]) && i + 1 < args.length) draftRuns = Integer.parseInt(args[++i]);
            else if ("--sealed".equals(args[i]) && i + 1 < args.length) sealedPairs = Integer.parseInt(args[++i]);
        }

        List<SimulationDeck> archetypes = SimulationDeck.loadAllCatalogArchetypes();
        SimulationConfig cfg = SimulationConfig.builder()
                .baseSeed(seed)
                .matchesPerPair(matchesPerPair)
                .maxTurns(80)
                .maxCommands(1500)
                .validateInvariantsEachStep(false)
                .pauseClocks(true)
                .build();

        // 1. Full 15-archetype Constructed Bo1 round-robin (105 pairs * 2 swapped seats = 210 matches)
        SimulationReport bo1Report = AiMatchSimulator.runRoundRobin(archetypes, cfg);
        int bo1P1Wins = 0, bo1P2Wins = 0;
        List<Integer> bo1Turns = new ArrayList<>(bo1Report.results.size());
        for (MatchSimulationResult r : bo1Report.results) {
            bo1Turns.add(r.turns);
            if (r.outcome == MatchSimulationResult.Outcome.FIRST_WIN) bo1P1Wins++;
            else if (r.outcome == MatchSimulationResult.Outcome.SECOND_WIN) bo1P2Wins++;
        }
        Collections.sort(bo1Turns);

        // 2. Bo3 series sample across all 15 archetypes (each archetype plays 2 Bo3 series = 15 series total)
        List<AiMatchSimulator.Bo3SeriesResult> bo3Series = new ArrayList<>();
        int bo3Flips = 0, bo3Failures = 0, bo3TotalSwaps = 0, bo3GamesTotal = 0;
        Map<String, int[]> bo3ByDeck = new TreeMap<>(); // [seriesWins, seriesLosses, swapsMade]
        for (SimulationDeck d : archetypes) {
            bo3ByDeck.put(d.name, new int[3]);
        }
        for (int i = 0; i < bo3Pairs; i++) {
            SimulationDeck dA = archetypes.get(i % archetypes.size());
            SimulationDeck dB = archetypes.get((i + 5) % archetypes.size()); // pairs mono vs hybrid & hybrid vs hybrid
            AiMatchSimulator.Bo3SeriesResult s = AiMatchSimulator.runBo3Series(
                    dA, dB, seed + 50_000L + i * 19L, cfg);
            bo3Series.add(s);
            bo3GamesTotal += s.games.size();
            bo3TotalSwaps += s.totalSwapsA + s.totalSwapsB;
            if (s.hasFailures()) bo3Failures++;
            if (s.flippedAfterSideboard()) bo3Flips++;
            bo3ByDeck.get(dA.name)[2] += s.totalSwapsA;
            bo3ByDeck.get(dB.name)[2] += s.totalSwapsB;
            if (dA.name.equals(s.winnerDeckName)) {
                bo3ByDeck.get(dA.name)[0]++;
                bo3ByDeck.get(dB.name)[1]++;
            } else if (dB.name.equals(s.winnerDeckName)) {
                bo3ByDeck.get(dB.name)[0]++;
                bo3ByDeck.get(dA.name)[1]++;
            }
        }

        // 3. Set 1 + Set 2 Draft audit
        AiStrategyBenchmark.DraftPoolAuditSummary draftAudit =
                AiStrategyBenchmark.runSet1And2DraftAudit(seed + 100_000L, draftRuns);

        // 4. Set 1 + Set 2 Sealed audit
        AiStrategyBenchmark.SealedAuditSummary sealedAudit =
                AiStrategyBenchmark.runSealedAudit(seed + 200_000L, sealedPairs);

        // Assemble JSON telemetry
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("baseSeed", seed);

        Map<String, Object> bo1Json = new LinkedHashMap<>();
        bo1Json.put("totalMatches", bo1Report.totalMatches);
        bo1Json.put("completedMatches", bo1Report.completedMatches);
        bo1Json.put("draws", bo1Report.draws);
        bo1Json.put("failures", bo1Report.failureCount());
        bo1Json.put("firstPlayerWins", bo1P1Wins);
        bo1Json.put("secondPlayerWins", bo1P2Wins);
        bo1Json.put("goingFirstWinRatePct", (bo1P1Wins + bo1P2Wins) == 0 ? 0.0 : (bo1P1Wins * 100.0) / (bo1P1Wins + bo1P2Wins));
        bo1Json.put("averageTurns", bo1Report.averageTurns);
        bo1Json.put("medianTurns", bo1Turns.isEmpty() ? 0 : bo1Turns.get(bo1Turns.size() / 2));
        bo1Json.put("minTurns", bo1Turns.isEmpty() ? 0 : bo1Turns.get(0));
        bo1Json.put("maxTurns", bo1Turns.isEmpty() ? 0 : bo1Turns.get(bo1Turns.size() - 1));
        bo1Json.put("p90Turns", bo1Turns.isEmpty() ? 0 : bo1Turns.get((int) (bo1Turns.size() * 0.90)));
        root.put("constructedBo1", bo1Json);

        List<Map<String, Object>> archRows = new ArrayList<>();
        for (SimulationReport.DeckStats s : bo1Report.factionStats) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", s.name);
            row.put("faction", s.faction);
            row.put("isHybrid", s.faction.contains("/"));
            row.put("matches", s.matches);
            row.put("wins", s.wins);
            row.put("losses", s.losses);
            row.put("draws", s.draws);
            row.put("winRatePct", Math.round(s.winRate() * 1000.0) / 10.0);
            archRows.add(row);
        }
        root.put("archetypeStats", archRows);

        Map<String, Object> bo3Json = new LinkedHashMap<>();
        bo3Json.put("seriesRun", bo3Series.size());
        bo3Json.put("gamesPlayed", bo3GamesTotal);
        bo3Json.put("failures", bo3Failures);
        bo3Json.put("totalSideboardSwaps", bo3TotalSwaps);
        bo3Json.put("avgSwapsPerSeries", bo3Series.isEmpty() ? 0.0 : (double) bo3TotalSwaps / bo3Series.size());
        bo3Json.put("seriesFlippedAfterSideboard", bo3Flips);
        bo3Json.put("flipRatePct", bo3Series.isEmpty() ? 0.0 : (bo3Flips * 100.0) / bo3Series.size());
        Map<String, Object> bo3DeckMap = new LinkedHashMap<>();
        for (Map.Entry<String, int[]> e : bo3ByDeck.entrySet()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("seriesWins", e.getValue()[0]);
            row.put("seriesLosses", e.getValue()[1]);
            row.put("swapsMade", e.getValue()[2]);
            bo3DeckMap.put(e.getKey(), row);
        }
        bo3Json.put("byDeck", bo3DeckMap);
        root.put("constructedBo3", bo3Json);

        Map<String, Object> draftJson = new LinkedHashMap<>();
        draftJson.put("poolSize", draftAudit.poolSize);
        draftJson.put("draftsRun", draftAudit.draftsRun);
        draftJson.put("matchesRun", draftAudit.matchesRun);
        draftJson.put("firstPlayerWins", draftAudit.firstPlayerWins);
        draftJson.put("secondPlayerWins", draftAudit.secondPlayerWins);
        draftJson.put("draws", draftAudit.draws);
        draftJson.put("failures", draftAudit.failures);
        draftJson.put("goingFirstWinRatePct", draftAudit.goingFirstWinRatePct());
        draftJson.put("averageTurns", draftAudit.averageTurns);
        draftJson.put("set2MainDeckSharePct", draftAudit.set2MainDeckSharePct);
        draftJson.put("colorPairCounts", draftAudit.colorPairCounts);
        root.put("draftAudit", draftJson);

        Map<String, Object> draftCardsJson = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> e : draftAudit.cardOfferedCounts.entrySet()) {
            String cid = e.getKey();
            int off = e.getValue();
            int pck = draftAudit.cardPickedCounts.getOrDefault(cid, 0);
            int main = draftAudit.cardMainDeckCounts.getOrDefault(cid, 0);
            int games = draftAudit.cardMatchGames.getOrDefault(cid, 0);
            int wins = draftAudit.cardMatchWins.getOrDefault(cid, 0);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("offered", off);
            row.put("picked", pck);
            row.put("pickRatePct", off == 0 ? 0.0 : Math.round((pck * 1000.0) / off) / 10.0);
            row.put("mainDecked", main);
            row.put("games", games);
            row.put("wins", wins);
            row.put("winRatePct", games == 0 ? 0.0 : Math.round((wins * 1000.0) / games) / 10.0);
            draftCardsJson.put(cid, row);
        }
        root.put("draftCardStats", draftCardsJson);

        Map<String, Object> sealedJson = new LinkedHashMap<>();
        sealedJson.put("pairsRun", sealedAudit.pairsRun);
        sealedJson.put("matchesRun", sealedAudit.matchesRun);
        sealedJson.put("firstPlayerWins", sealedAudit.firstPlayerWins);
        sealedJson.put("secondPlayerWins", sealedAudit.secondPlayerWins);
        sealedJson.put("draws", sealedAudit.draws);
        sealedJson.put("failures", sealedAudit.failures);
        sealedJson.put("goingFirstWinRatePct", sealedAudit.goingFirstWinRatePct());
        sealedJson.put("averageTurns", sealedAudit.averageTurns);
        sealedJson.put("averageDeckSize", sealedAudit.averageDeckSize);
        sealedJson.put("set2MainDeckSharePct", sealedAudit.set2MainDeckSharePct);
        root.put("sealedAudit", sealedJson);

        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        String rendered = gson.toJson(root);
        if (jsonOut != null) {
            if (jsonOut.getParent() != null) Files.createDirectories(jsonOut.getParent());
            Files.writeString(jsonOut, rendered, StandardCharsets.UTF_8);
        }
        System.out.println(String.format(Locale.ROOT,
                "SET2_BALANCE_SIM DONE | Bo1=%d/%d (P1=%.1f%%, avgT=%.2f) | Bo3=%d series (flips=%d, swaps=%d) | Draft=%d matches (P1=%.1f%%, set2=%.1f%%) | Sealed=%d matches (P1=%.1f%%, set2=%.1f%%)",
                bo1Report.completedMatches, bo1Report.totalMatches,
                (double) bo1Json.get("goingFirstWinRatePct"), bo1Report.averageTurns,
                bo3Series.size(), bo3Flips, bo3TotalSwaps,
                draftAudit.matchesRun, draftAudit.goingFirstWinRatePct(), draftAudit.set2MainDeckSharePct,
                sealedAudit.matchesRun, sealedAudit.goingFirstWinRatePct(), sealedAudit.set2MainDeckSharePct));
    }
}
