package com.visitor.ai;

import com.visitor.card.Card;
import com.visitor.game.AiStrategy;
import com.visitor.game.Draft;
import com.visitor.game.DraftAi;
import com.visitor.game.Player;
import com.visitor.game.parts.Game;
import com.visitor.protocol.Types;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Reproducible paired-seed benchmark runner comparing {@link AiStrategy.StrategyProfile#IMPROVED}
 * against {@link AiStrategy.StrategyProfile#BASELINE} across all 5 faction decks, plus seeded
 * {@link DraftAi} quality and head-to-head drafted-deck benchmarks.
 */
public final class AiStrategyBenchmark {
    private static final Logger LOG = Logger.getLogger(AiStrategyBenchmark.class.getName());

    public static final class PairedMatchSummary {
        public final int totalMatches;
        public final int improvedWins;
        public final int baselineWins;
        public final int draws;
        public final int improvedP1Wins;
        public final int improvedP2Wins;
        public final int illegalActions;
        public final int invariantViolations;
        public final int stalls;
        public final int exceptions;
        public final double averageTurns;
        public final double averageCommands;
        public final double averageMatchMillis;
        public final double averageDecisionMillis;
        public final Map<String, int[]> factionWinLoss; // [improvedWins, baselineWins, draws]

        public PairedMatchSummary(
                int totalMatches, int improvedWins, int baselineWins, int draws,
                int improvedP1Wins, int improvedP2Wins,
                int illegalActions, int invariantViolations, int stalls, int exceptions,
                double averageTurns, double averageCommands,
                double averageMatchMillis, double averageDecisionMillis,
                Map<String, int[]> factionWinLoss) {
            this.totalMatches = totalMatches;
            this.improvedWins = improvedWins;
            this.baselineWins = baselineWins;
            this.draws = draws;
            this.improvedP1Wins = improvedP1Wins;
            this.improvedP2Wins = improvedP2Wins;
            this.illegalActions = illegalActions;
            this.invariantViolations = invariantViolations;
            this.stalls = stalls;
            this.exceptions = exceptions;
            this.averageTurns = averageTurns;
            this.averageCommands = averageCommands;
            this.averageMatchMillis = averageMatchMillis;
            this.averageDecisionMillis = averageDecisionMillis;
            this.factionWinLoss = factionWinLoss;
        }

        public double improvedWinRate() {
            int decisive = improvedWins + baselineWins;
            return decisive == 0 ? 0.0 : (improvedWins * 100.0) / decisive;
        }

        public String toReportString() {
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("Paired-Seed Match Benchmark (%d matches): IMPROVED %d - %d BASELINE (%d draws) | Win Rate: %.1f%%%n",
                    totalMatches, improvedWins, baselineWins, draws, improvedWinRate()));
            sb.append(String.format("  Seats: IMPROVED as P1 = %d wins, IMPROVED as P2 = %d wins%n",
                    improvedP1Wins, improvedP2Wins));
            sb.append(String.format("  Safety: illegal=%d, invariantViolations=%d, stalls=%d, exceptions=%d%n",
                    illegalActions, invariantViolations, stalls, exceptions));
            sb.append(String.format("  Perf: avgTurns=%.2f, avgCommands=%.1f, avgMatchMs=%.1f, avgDecisionMs=%.3f%n",
                    averageTurns, averageCommands, averageMatchMillis, averageDecisionMillis));
            for (Map.Entry<String, int[]> e : factionWinLoss.entrySet()) {
                int[] wl = e.getValue();
                sb.append(String.format("  Faction %-6s: IMPROVED %d - %d BASELINE (%d draws)%n",
                        e.getKey(), wl[0], wl[1], wl[2]));
            }
            return sb.toString();
        }
    }

    public static final class DraftBenchmarkSummary {
        public final int draftsRun;
        public final double improvedAvgDeckSize;
        public final double baselineAvgDeckSize;
        public final double improvedOnColorPct;
        public final double baselineOnColorPct;
        public final double improvedEarlyCurvePct;
        public final double baselineEarlyCurvePct;
        public final double improvedUnitPct;
        public final double baselineUnitPct;
        public final int improvedTwoColorCount;
        public final int baselineTwoColorCount;
        public final int headToHeadMatches;
        public final int improvedDraftDeckWins;
        public final int baselineDraftDeckWins;
        public final int headToHeadFailures;

        public DraftBenchmarkSummary(
                int draftsRun,
                double improvedAvgDeckSize, double baselineAvgDeckSize,
                double improvedOnColorPct, double baselineOnColorPct,
                double improvedEarlyCurvePct, double baselineEarlyCurvePct,
                double improvedUnitPct, double baselineUnitPct,
                int improvedTwoColorCount, int baselineTwoColorCount,
                int headToHeadMatches, int improvedDraftDeckWins, int baselineDraftDeckWins,
                int headToHeadFailures) {
            this.draftsRun = draftsRun;
            this.improvedAvgDeckSize = improvedAvgDeckSize;
            this.baselineAvgDeckSize = baselineAvgDeckSize;
            this.improvedOnColorPct = improvedOnColorPct;
            this.baselineOnColorPct = baselineOnColorPct;
            this.improvedEarlyCurvePct = improvedEarlyCurvePct;
            this.baselineEarlyCurvePct = baselineEarlyCurvePct;
            this.improvedUnitPct = improvedUnitPct;
            this.baselineUnitPct = baselineUnitPct;
            this.improvedTwoColorCount = improvedTwoColorCount;
            this.baselineTwoColorCount = baselineTwoColorCount;
            this.headToHeadMatches = headToHeadMatches;
            this.improvedDraftDeckWins = improvedDraftDeckWins;
            this.baselineDraftDeckWins = baselineDraftDeckWins;
            this.headToHeadFailures = headToHeadFailures;
        }

        public String toReportString() {
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("Draft AI Quality Benchmark (%d seeded 20-round drafts):%n", draftsRun));
            sb.append(String.format("  Avg Deck Size:   IMPROVED=%.1f vs BASELINE=%.1f%n",
                    improvedAvgDeckSize, baselineAvgDeckSize));
            sb.append(String.format("  On-Color %%:      IMPROVED=%.1f%% vs BASELINE=%.1f%%%n",
                    improvedOnColorPct, baselineOnColorPct));
            sb.append(String.format("  Early Curve <=3: IMPROVED=%.1f%% vs BASELINE=%.1f%%%n",
                    improvedEarlyCurvePct, baselineEarlyCurvePct));
            sb.append(String.format("  Unit Density:    IMPROVED=%.1f%% vs BASELINE=%.1f%%%n",
                    improvedUnitPct, baselineUnitPct));
            sb.append(String.format("  2-Color Commits: IMPROVED=%d/%d vs BASELINE=%d/%d%n",
                    improvedTwoColorCount, draftsRun, baselineTwoColorCount, draftsRun));
            sb.append(String.format("  Head-to-Head Drafted Decks (%d matches, both played by IMPROVED AiStrategy): "
                            + "IMPROVED-drafted %d - %d BASELINE-drafted (failures=%d)%n",
                    headToHeadMatches, improvedDraftDeckWins, baselineDraftDeckWins, headToHeadFailures));
            return sb.toString();
        }
    }

    private AiStrategyBenchmark() {}

    /**
     * Run paired-seed {@code IMPROVED} vs {@code BASELINE} matches across {@code decks}.
     * For every pair {@code (deckA, deckB)} and seed {@code s}, runs BOTH:
     * <ol>
     *   <li>{@code IMPROVED} as P1 ({@code deckA}) vs {@code BASELINE} as P2 ({@code deckB}) on seed {@code s}</li>
     *   <li>{@code BASELINE} as P1 ({@code deckA}) vs {@code IMPROVED} as P2 ({@code deckB}) on seed {@code s}</li>
     * </ol>
     */
    public static PairedMatchSummary runPairedMatchBenchmark(
            List<SimulationDeck> decks,
            long baseSeed,
            int seedsPerPair,
            boolean includeMirrors,
            boolean validateInvariantsEachStep) {
        SimulationConfig config = SimulationConfig.builder()
                .baseSeed(baseSeed)
                .maxTurns(80)
                .maxCommands(1500)
                .validateInvariantsEachStep(validateInvariantsEachStep)
                .pauseClocks(true)
                .build();

        int totalMatches = 0;
        int improvedWins = 0;
        int baselineWins = 0;
        int draws = 0;
        int improvedP1Wins = 0;
        int improvedP2Wins = 0;
        int illegalActions = 0;
        int invariantViolations = 0;
        int stalls = 0;
        int exceptions = 0;
        long totalTurns = 0;
        long totalCommands = 0;
        long totalMillis = 0;

        Map<String, int[]> factionWinLoss = new LinkedHashMap<>();
        for (SimulationDeck d : decks) {
            factionWinLoss.putIfAbsent(d.faction, new int[3]);
        }

        long seed = baseSeed;
        for (int i = 0; i < decks.size(); i++) {
            int jStart = includeMirrors ? i : i + 1;
            for (int j = jStart; j < decks.size(); j++) {
                SimulationDeck dA = decks.get(i);
                SimulationDeck dB = decks.get(j);
                for (int r = 0; r < seedsPerPair; r++) {
                    long matchSeed = seed++;

                    // Seat 1: IMPROVED (P1, dA) vs BASELINE (P2, dB)
                    MatchSimulationResult r1 = AiMatchSimulator.runMatch(
                            dA, dB, matchSeed, config,
                            AiStrategy.StrategyProfile.IMPROVED, AiStrategy.StrategyProfile.BASELINE);
                    totalMatches++;
                    totalTurns += r1.turns;
                    totalCommands += r1.commands;
                    totalMillis += r1.elapsedMillis;
                    if (r1.outcome == MatchSimulationResult.Outcome.FIRST_WIN) {
                        improvedWins++;
                        improvedP1Wins++;
                        factionWinLoss.get(dA.faction)[0]++;
                    } else if (r1.outcome == MatchSimulationResult.Outcome.SECOND_WIN) {
                        baselineWins++;
                        factionWinLoss.get(dA.faction)[1]++;
                    } else if (r1.outcome == MatchSimulationResult.Outcome.DRAW) {
                        draws++;
                        factionWinLoss.get(dA.faction)[2]++;
                    } else {
                        LOG.warning("[BENCH-FAIL-R1] " + dA.faction + " vs " + dB.faction + " seed=" + matchSeed + " " + r1.outcome + ": " + r1.failureReason);
                        if (r1.outcome == MatchSimulationResult.Outcome.ILLEGAL_ACTION) illegalActions++;
                        else if (r1.outcome == MatchSimulationResult.Outcome.INVARIANT_VIOLATION) invariantViolations++;
                        else if (r1.isStall()) stalls++;
                        else exceptions++;
                    }

                    // Seat 2 (exact same seed & decks, swapped AI profiles):
                    // BASELINE (P1, dA) vs IMPROVED (P2, dB)
                    MatchSimulationResult r2 = AiMatchSimulator.runMatch(
                            dA, dB, matchSeed, config,
                            AiStrategy.StrategyProfile.BASELINE, AiStrategy.StrategyProfile.IMPROVED);
                    totalMatches++;
                    totalTurns += r2.turns;
                    totalCommands += r2.commands;
                    totalMillis += r2.elapsedMillis;
                    if (r2.outcome == MatchSimulationResult.Outcome.SECOND_WIN) {
                        improvedWins++;
                        improvedP2Wins++;
                        factionWinLoss.get(dB.faction)[0]++;
                    } else if (r2.outcome == MatchSimulationResult.Outcome.FIRST_WIN) {
                        baselineWins++;
                        factionWinLoss.get(dB.faction)[1]++;
                    } else if (r2.outcome == MatchSimulationResult.Outcome.DRAW) {
                        draws++;
                        factionWinLoss.get(dB.faction)[2]++;
                    } else {
                        LOG.warning("[BENCH-FAIL-R2] " + dA.faction + " vs " + dB.faction + " seed=" + matchSeed + " " + r2.outcome + ": " + r2.failureReason);
                        if (r2.outcome == MatchSimulationResult.Outcome.ILLEGAL_ACTION) illegalActions++;
                        else if (r2.outcome == MatchSimulationResult.Outcome.INVARIANT_VIOLATION) invariantViolations++;
                        else if (r2.isStall()) stalls++;
                        else exceptions++;
                    }
                }
            }
        }

        double avgTurns = totalMatches == 0 ? 0.0 : (double) totalTurns / totalMatches;
        double avgCommands = totalMatches == 0 ? 0.0 : (double) totalCommands / totalMatches;
        double avgMatchMs = totalMatches == 0 ? 0.0 : (double) totalMillis / totalMatches;
        double avgDecisionMs = totalCommands == 0 ? 0.0 : (double) totalMillis / totalCommands;

        return new PairedMatchSummary(
                totalMatches, improvedWins, baselineWins, draws,
                improvedP1Wins, improvedP2Wins,
                illegalActions, invariantViolations, stalls, exceptions,
                avgTurns, avgCommands, avgMatchMs, avgDecisionMs, factionWinLoss);
    }

    /**
     * Run seeded 20-round drafts comparing {@link DraftAi.StrategyProfile#IMPROVED} against
     * {@link DraftAi.StrategyProfile#BASELINE} on identical randomized pack sequences, then pit
     * the resulting drafted decks head-to-head using {@link AiMatchSimulator}.
     */
    public static DraftBenchmarkSummary runDraftBenchmark(long baseSeed, int numDrafts) throws Exception {
        double impSizeSum = 0, baseSizeSum = 0;
        double impOnColorSum = 0, baseOnColorSum = 0;
        double impEarlySum = 0, baseEarlySum = 0;
        double impUnitSum = 0, baseUnitSum = 0;
        int impTwoColor = 0, baseTwoColor = 0;
        int h2hMatches = 0, impWins = 0, baseWins = 0, h2hFailures = 0;

        SimulationConfig matchCfg = SimulationConfig.builder()
                .maxTurns(80)
                .maxCommands(1500)
                .validateInvariantsEachStep(false)
                .pauseClocks(true)
                .build();

        for (int d = 0; d < numDrafts; d++) {
            long draftSeed = baseSeed + d * 101L;
            Game dummyGame = new Game(draftSeed);
            Player p1 = new Player(dummyGame, "ImpDrafter", new String[0]);
            Player p2 = new Player(dummyGame, "BaseDrafter", new String[0]);
            dummyGame.addPlayers(p1, p2);
            dummyGame.stopActiveClock();
            p1.clock.interrupt();
            p2.clock.interrupt();

            try {
                DraftAi impAi = new DraftAi(DraftAi.StrategyProfile.IMPROVED);
                DraftAi baseAi = new DraftAi(DraftAi.StrategyProfile.BASELINE);
                List<Card> impPool = new ArrayList<>();
                List<Card> basePool = new ArrayList<>();
                Random rng = new Random(draftSeed);

                for (int round = 0; round < Draft.TOTAL_ROUNDS; round++) {
                    List<String> packClasses = sampleDistinctClasses(rng, 3);
                    // Both AIs see the exact same 3-card pack independently for apples-to-apples drafting.
                    List<Card> impPack1 = instantiatePack(packClasses, dummyGame, p1.getId());
                    Card impPick1 = impAi.choose(impPack1, impPool, round);
                    impPool.add(impPick1);
                    List<Card> impPack2 = new ArrayList<>(impPack1);
                    impPack2.remove(impPick1);
                    Card impPick2 = impAi.choose(impPack2, impPool, round);
                    impPool.add(impPick2);

                    List<Card> basePack1 = instantiatePack(packClasses, dummyGame, p2.getId());
                    Card basePick1 = baseAi.choose(basePack1, basePool, round);
                    basePool.add(basePick1);
                    List<Card> basePack2 = new ArrayList<>(basePack1);
                    basePack2.remove(basePick1);
                    Card basePick2 = baseAi.choose(basePack2, basePool, round);
                    basePool.add(basePick2);
                }

                List<Card> impBuilt = impAi.buildDeck(impPool);
                List<Card> baseBuilt = baseAi.buildDeck(basePool);

                impSizeSum += impBuilt.size();
                baseSizeSum += baseBuilt.size();
                if (impAi.getCommittedColors().size() == 2) impTwoColor++;
                if (baseAi.getCommittedColors().size() == 2) baseTwoColor++;

                impOnColorSum += onColorPercent(impBuilt, bestTwoOrThreePalette(impBuilt));
                baseOnColorSum += onColorPercent(baseBuilt, bestTwoOrThreePalette(baseBuilt));
                impEarlySum += earlyCurvePercent(impBuilt);
                baseEarlySum += earlyCurvePercent(baseBuilt);
                impUnitSum += unitPercent(impBuilt);
                baseUnitSum += unitPercent(baseBuilt);

                // Paired head-to-head match of the drafted decks (both played by IMPROVED match AI).
                SimulationDeck impDeck = SimulationDeck.of("ImprovedDraft-" + d, "Draft", DraftAi.toDecklistArray(impBuilt));
                SimulationDeck baseDeck = SimulationDeck.of("BaselineDraft-" + d, "Draft", DraftAi.toDecklistArray(baseBuilt));

                MatchSimulationResult m1 = AiMatchSimulator.runMatch(
                        impDeck, baseDeck, draftSeed + 1, matchCfg,
                        AiStrategy.StrategyProfile.IMPROVED, AiStrategy.StrategyProfile.IMPROVED);
                h2hMatches++;
                if (m1.outcome == MatchSimulationResult.Outcome.FIRST_WIN) impWins++;
                else if (m1.outcome == MatchSimulationResult.Outcome.SECOND_WIN) baseWins++;
                else if (m1.isFailure()) {
                    h2hFailures++;
                    LOG.warning("[DRAFT-H2H-FAIL-1] " + m1.outcome + ": " + m1.failureReason);
                }

                MatchSimulationResult m2 = AiMatchSimulator.runMatch(
                        baseDeck, impDeck, draftSeed + 1, matchCfg,
                        AiStrategy.StrategyProfile.IMPROVED, AiStrategy.StrategyProfile.IMPROVED);
                h2hMatches++;
                if (m2.outcome == MatchSimulationResult.Outcome.SECOND_WIN) impWins++;
                else if (m2.outcome == MatchSimulationResult.Outcome.FIRST_WIN) baseWins++;
                else if (m2.isFailure()) {
                    h2hFailures++;
                    LOG.warning("[DRAFT-H2H-FAIL-2] " + m2.outcome + ": " + m2.failureReason);
                }
            } finally {
                dummyGame.close();
            }
        }

        return new DraftBenchmarkSummary(
                numDrafts,
                impSizeSum / numDrafts, baseSizeSum / numDrafts,
                impOnColorSum / numDrafts, baseOnColorSum / numDrafts,
                impEarlySum / numDrafts, baseEarlySum / numDrafts,
                impUnitSum / numDrafts, baseUnitSum / numDrafts,
                impTwoColor, baseTwoColor,
                h2hMatches, impWins, baseWins, h2hFailures);
    }

    private static List<String> sampleDistinctClasses(Random rng, int count) {
        List<String> all = new ArrayList<>(Draft.cardClasses);
        List<String> picked = new ArrayList<>(count);
        while (picked.size() < count && !all.isEmpty()) {
            picked.add(all.remove(rng.nextInt(all.size())));
        }
        return picked;
    }

    @SuppressWarnings("unchecked")
    private static List<Card> instantiatePack(List<String> classNames, Game game, UUID owner) throws Exception {
        List<Card> cards = new ArrayList<>(classNames.size());
        for (String name : classNames) {
            String fqcn;
            if (name.startsWith("com.visitor.sets.")) fqcn = name;
            else if (name.contains(".")) fqcn = "com.visitor.sets." + name;
            else fqcn = "com.visitor.sets.base." + name;
            Class<? extends Card> cls = (Class<? extends Card>) Class.forName(fqcn);
            Constructor<? extends Card> ctor = cls.getConstructor(Game.class, UUID.class);
            cards.add(ctor.newInstance(game, owner));
        }
        return cards;
    }

    private static Set<Types.Knowledge> bestTwoOrThreePalette(List<Card> deck) {
        Types.Knowledge[] colors = {
                Types.Knowledge.PURPLE, Types.Knowledge.GREEN, Types.Knowledge.RED,
                Types.Knowledge.BLUE, Types.Knowledge.YELLOW};
        Set<Types.Knowledge> best = EnumSet.of(colors[0], colors[1]);
        int bestCount = -1;
        for (int i = 0; i < colors.length; i++) {
            for (int j = i + 1; j < colors.length; j++) {
                Set<Types.Knowledge> pair = EnumSet.of(colors[i], colors[j]);
                int c = countOnColor(deck, pair);
                if (c > bestCount) {
                    bestCount = c;
                    best = pair;
                }
            }
        }
        return best;
    }

    private static int countOnColor(List<Card> deck, Set<Types.Knowledge> palette) {
        int count = 0;
        for (Card c : deck) {
            if (palette.containsAll(DraftAi.colors(c))) count++;
        }
        return count;
    }

    private static double onColorPercent(List<Card> deck, Set<Types.Knowledge> palette) {
        if (deck.isEmpty()) return 0.0;
        return (countOnColor(deck, palette) * 100.0) / deck.size();
    }

    private static double earlyCurvePercent(List<Card> deck) {
        if (deck.isEmpty()) return 0.0;
        int early = 0;
        for (Card c : deck) {
            int cost = 0;
            try { cost = Integer.parseInt(c.toCardMessage().build().getPlayable().getCost()); }
            catch (NumberFormatException ignored) {}
            if (cost <= 3) early++;
        }
        return (early * 100.0) / deck.size();
    }

    private static double unitPercent(List<Card> deck) {
        if (deck.isEmpty()) return 0.0;
        int units = 0;
        for (Card c : deck) {
            if (c.types.contains(Card.CardType.Unit)) units++;
        }
        return (units * 100.0) / deck.size();
    }

    /** CLI entry point to run the full paired-seed match & draft benchmark and print exact metrics. */
    public static void main(String[] args) throws Exception {
        long seed = 20261211L;
        int seedsPerPair = 2;
        int numDrafts = 6;
        for (int i = 0; i < args.length; i++) {
            if ("--seed".equals(args[i]) && i + 1 < args.length) seed = Long.parseLong(args[++i]);
            else if ("--seeds-per-pair".equals(args[i]) && i + 1 < args.length) seedsPerPair = Integer.parseInt(args[++i]);
            else if ("--drafts".equals(args[i]) && i + 1 < args.length) numDrafts = Integer.parseInt(args[++i]);
        }

        List<SimulationDeck> decks = SimulationDeck.loadDefaultFactionDecks();
        PairedMatchSummary matchSummary = runPairedMatchBenchmark(decks, seed, seedsPerPair, true, false);
        LOG.info(matchSummary.toReportString());

        DraftBenchmarkSummary draftSummary = runDraftBenchmark(seed, numDrafts);
        LOG.info(draftSummary.toReportString());
    }
}
