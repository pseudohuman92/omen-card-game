package com.visitor.ai;

import com.visitor.game.AiSideboarder;
import com.visitor.game.AiStrategy;
import com.visitor.game.IllegalGameActionException;
import com.visitor.game.Player;
import com.visitor.game.events.PendingOptionalReplacement;
import com.visitor.game.parts.Game;
import com.visitor.game.parts.MatchStateInvariants;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types;
import com.visitor.server.GameEndpointInterface;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;

import static com.visitor.game.IllegalGameActionException.parseId;

/**
 * Unattended, deterministic seeded AI-vs-AI simulation harness built on {@link Game},
 * {@link com.visitor.game.MatchRng}, {@code MatchRecorder},
 * {@link com.visitor.game.parts.MatchReplayVerifier}, and {@link MatchStateInvariants}.
 *
 * <p>Every match runs through the authoritative {@code Game} executor with full replay recording,
 * stall/timeout guards, illegal-action detection, and per-step state + perspective-privacy
 * invariant verification. Any failing match preserves its full JSONL replay evidence so it can
 * be reproduced immediately with {@code MatchReplayVerifier.verify(...)}.
 */
public final class AiMatchSimulator {
    private static final Logger LOG = Logger.getLogger(AiMatchSimulator.class.getName());

    public static final class Matchup {
        public final SimulationDeck firstDeck;
        public final SimulationDeck secondDeck;
        public final long seed;

        public Matchup(SimulationDeck firstDeck, SimulationDeck secondDeck, long seed) {
            this.firstDeck = Objects.requireNonNull(firstDeck, "firstDeck");
            this.secondDeck = Objects.requireNonNull(secondDeck, "secondDeck");
            this.seed = seed;
        }
    }

    private static final class PendingPrompt {
        final UUID targetId;
        final ServerGameMessage message;

        PendingPrompt(UUID targetId, ServerGameMessage message) {
            this.targetId = targetId;
            this.message = message;
        }
    }

    private static final class SimulationEndpoint implements GameEndpointInterface {
        final BlockingQueue<PendingPrompt> prompts = new LinkedBlockingQueue<>();
        final AtomicReference<UUID> winnerId = new AtomicReference<>();

        @Override
        public void send(ServerGameMessage.Builder builder, UUID target) {
            ServerGameMessage msg = builder.build();
            if (isBlockingPrompt(msg)) {
                prompts.add(new PendingPrompt(target, msg));
            }
            if (msg.hasGameEnd() && msg.getGameEnd().getWin()) {
                winnerId.compareAndSet(null, target);
            }
        }

        @Override
        public void close() {}

        @Override
        public void resendLastMessage(UUID target) {}
    }

    public static final class Bo3SeriesResult {
        public final long baseSeed;
        public final String deckAName;
        public final String deckAFaction;
        public final String deckBName;
        public final String deckBFaction;
        public final int winsA;
        public final int winsB;
        public final int draws;
        public final int failures;
        public final String winnerDeckName;
        public final String winnerFaction;
        public final String game1WinnerDeckName;
        public final int totalSwapsA;
        public final int totalSwapsB;
        public final List<MatchSimulationResult> games;

        public Bo3SeriesResult(
                long baseSeed,
                String deckAName,
                String deckAFaction,
                String deckBName,
                String deckBFaction,
                int winsA,
                int winsB,
                int draws,
                int failures,
                String winnerDeckName,
                String winnerFaction,
                String game1WinnerDeckName,
                int totalSwapsA,
                int totalSwapsB,
                List<MatchSimulationResult> games) {
            this.baseSeed = baseSeed;
            this.deckAName = deckAName;
            this.deckAFaction = deckAFaction;
            this.deckBName = deckBName;
            this.deckBFaction = deckBFaction;
            this.winsA = winsA;
            this.winsB = winsB;
            this.draws = draws;
            this.failures = failures;
            this.winnerDeckName = winnerDeckName;
            this.winnerFaction = winnerFaction;
            this.game1WinnerDeckName = game1WinnerDeckName;
            this.totalSwapsA = totalSwapsA;
            this.totalSwapsB = totalSwapsB;
            this.games = Collections.unmodifiableList(new ArrayList<>(games));
        }

        public boolean hasFailures() {
            return failures > 0;
        }

        public boolean flippedAfterSideboard() {
            return game1WinnerDeckName != null
                    && winnerDeckName != null
                    && !game1WinnerDeckName.equals(winnerDeckName);
        }
    }

    private static final class MatchWithSnapshots {
        final MatchSimulationResult result;
        final Types.GameStateP lastFirstSnapshot;
        final Types.GameStateP lastSecondSnapshot;

        MatchWithSnapshots(MatchSimulationResult result,
                           Types.GameStateP lastFirstSnapshot,
                           Types.GameStateP lastSecondSnapshot) {
            this.result = result;
            this.lastFirstSnapshot = lastFirstSnapshot;
            this.lastSecondSnapshot = lastSecondSnapshot;
        }
    }

    private AiMatchSimulator() {}

    /** Run a single deterministic seeded AI-vs-AI match using the default improved strategy for both seats. */
    public static MatchSimulationResult runMatch(
            SimulationDeck firstDeck,
            SimulationDeck secondDeck,
            long seed,
            SimulationConfig config) {
        return runMatch(firstDeck, secondDeck, seed, config,
                AiStrategy.StrategyProfile.IMPROVED, AiStrategy.StrategyProfile.IMPROVED);
    }

    /**
     * Run a single deterministic seeded AI-vs-AI match with explicit per-seat strategy profiles
     * (enabling paired-seed {@code IMPROVED} vs {@code BASELINE} benchmarking).
     */
    public static MatchSimulationResult runMatch(
            SimulationDeck firstDeck,
            SimulationDeck secondDeck,
            long seed,
            SimulationConfig config,
            AiStrategy.StrategyProfile firstProfile,
            AiStrategy.StrategyProfile secondProfile) {
        return runMatchWithSnapshots(firstDeck, secondDeck, seed, config, firstProfile, secondProfile).result;
    }

    /**
     * Run a deterministic Best-of-3 series between {@code deckA} and {@code deckB} with
     * between-game {@link AiSideboarder} swaps and OMEN {@code BO3-2} loser-goes-first seating.
     */
    public static Bo3SeriesResult runBo3Series(
            SimulationDeck deckA,
            SimulationDeck deckB,
            long baseSeed,
            SimulationConfig config) {
        return runBo3Series(deckA, deckB, baseSeed, config, false,
                AiStrategy.StrategyProfile.IMPROVED, AiStrategy.StrategyProfile.IMPROVED);
    }

    public static Bo3SeriesResult runBo3Series(
            SimulationDeck deckA,
            SimulationDeck deckB,
            long baseSeed,
            SimulationConfig config,
            boolean isLimited,
            AiStrategy.StrategyProfile profileA,
            AiStrategy.StrategyProfile profileB) {
        Objects.requireNonNull(deckA, "deckA");
        Objects.requireNonNull(deckB, "deckB");
        Objects.requireNonNull(config, "config");

        SimulationDeck curA = deckA;
        SimulationDeck curB = deckB;
        int winsA = 0;
        int winsB = 0;
        int draws = 0;
        int failures = 0;
        int totalSwapsA = 0;
        int totalSwapsB = 0;
        String game1Winner = null;
        boolean aGoesFirst = true;
        List<MatchSimulationResult> games = new ArrayList<>(3);

        for (int gameIdx = 0; gameIdx < 3 && winsA < 2 && winsB < 2; gameIdx++) {
            long gameSeed = baseSeed + gameIdx;
            MatchWithSnapshots played = aGoesFirst
                    ? runMatchWithSnapshots(curA, curB, gameSeed, config, profileA, profileB)
                    : runMatchWithSnapshots(curB, curA, gameSeed, config, profileB, profileA);
            MatchSimulationResult r = played.result;
            games.add(r);

            Types.GameStateP snapA = aGoesFirst ? played.lastFirstSnapshot : played.lastSecondSnapshot;
            Types.GameStateP snapB = aGoesFirst ? played.lastSecondSnapshot : played.lastFirstSnapshot;

            if (r.isFailure()) {
                failures++;
                break;
            }
            if (r.outcome == MatchSimulationResult.Outcome.DRAW) {
                draws++;
                aGoesFirst = !aGoesFirst;
            } else {
                boolean aWon = (aGoesFirst && r.outcome == MatchSimulationResult.Outcome.FIRST_WIN)
                        || (!aGoesFirst && r.outcome == MatchSimulationResult.Outcome.SECOND_WIN);
                if (aWon) {
                    winsA++;
                    if (gameIdx == 0) game1Winner = deckA.name;
                    aGoesFirst = false; // BO3-2: loser chooses play/draw (defaults to going first)
                } else {
                    winsB++;
                    if (gameIdx == 0) game1Winner = deckB.name;
                    aGoesFirst = true;
                }
            }

            // Sideboard between games if series continues
            if (winsA < 2 && winsB < 2 && gameIdx < 2) {
                if (curA.hasSideboard()) {
                    AiSideboarder.SideboardPlan planA = AiSideboarder.chooseSideboard(
                            Arrays.asList(curA.decklist()), Arrays.asList(curA.sideboard()), snapA, isLimited);
                    totalSwapsA += planA.swapsMade;
                    curA = curA.withDeckAndSideboard(
                            planA.mainDeck.toArray(new String[0]), planA.sideboard.toArray(new String[0]));
                }
                if (curB.hasSideboard()) {
                    AiSideboarder.SideboardPlan planB = AiSideboarder.chooseSideboard(
                            Arrays.asList(curB.decklist()), Arrays.asList(curB.sideboard()), snapB, isLimited);
                    totalSwapsB += planB.swapsMade;
                    curB = curB.withDeckAndSideboard(
                            planB.mainDeck.toArray(new String[0]), planB.sideboard.toArray(new String[0]));
                }
            }
        }

        String winnerName = null;
        String winnerFaction = null;
        if (winsA > winsB) {
            winnerName = deckA.name;
            winnerFaction = deckA.faction;
        } else if (winsB > winsA) {
            winnerName = deckB.name;
            winnerFaction = deckB.faction;
        }
        return new Bo3SeriesResult(
                baseSeed,
                deckA.name, deckA.faction,
                deckB.name, deckB.faction,
                winsA, winsB, draws, failures,
                winnerName, winnerFaction, game1Winner,
                totalSwapsA, totalSwapsB, games);
    }

    private static MatchWithSnapshots runMatchWithSnapshots(
            SimulationDeck firstDeck,
            SimulationDeck secondDeck,
            long seed,
            SimulationConfig config,
            AiStrategy.StrategyProfile firstProfile,
            AiStrategy.StrategyProfile secondProfile) {
        Objects.requireNonNull(firstDeck, "firstDeck");
        Objects.requireNonNull(secondDeck, "secondDeck");
        Objects.requireNonNull(config, "config");
        AiStrategy.StrategyProfile p1Profile = firstProfile == null
                ? AiStrategy.StrategyProfile.IMPROVED : firstProfile;
        AiStrategy.StrategyProfile p2Profile = secondProfile == null
                ? AiStrategy.StrategyProfile.IMPROVED : secondProfile;

        long startNanos = System.nanoTime();
        Map<String, Integer> cardPlayCounts = new LinkedHashMap<>();
        Map<String, Integer> cardStudyCounts = new LinkedHashMap<>();
        int commands = 0;
        int promptResponses = 0;

        Path tempReplayFile = null;
        Game game = new Game(seed);
        UUID matchId = game.getId();
        SimulationEndpoint endpoint = new SimulationEndpoint();

        MatchSimulationResult.Outcome outcome = null;
        String failureReason = null;
        UUID winnerId = null;
        Player first = null;
        Player second = null;
        Types.GameStateP lastFirstSnapshot = null;
        Types.GameStateP lastSecondSnapshot = null;

        try {
            tempReplayFile = Files.createTempFile("omen-ai-sim-" + seed + "-", ".jsonl");
            game.enableRecording(tempReplayFile);

            first = new Player(game, firstDeck.name + " (P1)", firstDeck.decklist());
            second = new Player(game, secondDeck.name + " (P2)", secondDeck.decklist());

            game.addPlayers(first, second);

            final Player p1 = first;
            final Player p2 = second;
            game.executeControl(() -> {
                game.addConnection(p1.getId(), endpoint);
                game.addConnection(p2.getId(), endpoint);
                if (config.pauseClocks) {
                    p1.clock.pause();
                    p2.clock.pause();
                    game.stopActiveClock();
                }
            }).get(config.stepTimeoutSeconds, TimeUnit.SECONDS);

            if (config.validateInvariantsEachStep) {
                validateInvariants(game, config.stepTimeoutSeconds);
            }

            while (!game.isEnded()) {
                if (commands >= config.maxCommands) {
                    outcome = MatchSimulationResult.Outcome.STALL_MAX_COMMANDS;
                    failureReason = "Exceeded maxCommands limit (" + config.maxCommands
                            + ") at turn " + game.currentGlobalTurn();
                    break;
                }
                if (game.currentGlobalTurn() > config.maxTurns) {
                    outcome = MatchSimulationResult.Outcome.STALL_MAX_TURNS;
                    failureReason = "Exceeded maxTurns limit (" + config.maxTurns
                            + ") after " + commands + " commands";
                    break;
                }

                // Handle any suspended optional replacement before querying normal priority state.
                PendingOptionalReplacement pendingOpt = pendingOptional(game, config.stepTimeoutSeconds);
                if (pendingOpt != null) {
                    ServerGameMessage optMsg = ServerGameMessage.newBuilder()
                            .setOptionalReplacementChoice(ServerGameMessages.OptionalReplacementChoice.newBuilder()
                                    .setDecisionId(pendingOpt.decisionId().toString())
                                    .setAbilityId(pendingOpt.abilityId().toString())
                                    .setAbilityText(pendingOpt.approvedText() == null ? "" : pendingOpt.approvedText()))
                            .build();
                    AiStrategy.StrategyProfile optProfile = pendingOpt.controllerId().equals(first.getId())
                            ? p1Profile : p2Profile;
                    ClientGameMessage optReply = AiStrategy.respond(optMsg, pendingOpt.controllerId(), optProfile);
                    if (optReply == null || !optReply.hasOptionalReplacementChoiceResponse()) {
                        outcome = MatchSimulationResult.Outcome.ILLEGAL_ACTION;
                        failureReason = "AI failed to answer optional replacement decision " + pendingOpt.decisionId();
                        break;
                    }
                    dispatchOptionalReplacement(game, pendingOpt.controllerId(), optReply, config.stepTimeoutSeconds);
                    commands++;
                    promptResponses++;
                    if (config.validateInvariantsEachStep) {
                        validateInvariants(game, config.stepTimeoutSeconds);
                    }
                    continue;
                }

                // Capture authoritative actor perspective on the control lane.
                AtomicReference<UUID> actorRef = new AtomicReference<>();
                AtomicReference<Types.GameStateP> stateRef = new AtomicReference<>();
                game.executeControl(() -> {
                    if (game.isEnded()) return;
                    UUID ap = game.activePlayer;
                    actorRef.set(ap);
                    if (ap != null) {
                        stateRef.set(game.toGameState(ap, false).build());
                    }
                }).get(config.stepTimeoutSeconds, TimeUnit.SECONDS);

                if (game.isEnded()) break;
                UUID actor = actorRef.get();
                Types.GameStateP actorState = stateRef.get();
                if (actor == null || actorState == null) {
                    outcome = MatchSimulationResult.Outcome.INVARIANT_VIOLATION;
                    failureReason = "Active player or state snapshot was null before match ended";
                    break;
                }

                if (actor.equals(first.getId())) {
                    lastFirstSnapshot = actorState;
                } else {
                    lastSecondSnapshot = actorState;
                }

                Map<String, String> handIdToName = indexHandNames(actorState);
                ServerGameMessage updateMsg = ServerGameMessage.newBuilder()
                        .setUpdateGameStateP(ServerGameMessages.UpdateGameStateP.newBuilder()
                                .setGame(actorState))
                        .build();

                AiStrategy.StrategyProfile actorProfile = actor.equals(first.getId()) ? p1Profile : p2Profile;
                ClientGameMessage decision = AiStrategy.respond(updateMsg, actor, actorProfile);
                if (decision == null) {
                    decision = ClientGameMessage.newBuilder()
                            .setPass(ClientGameMessages.Pass.newBuilder())
                            .build();
                }

                endpoint.prompts.clear();
                AtomicReference<IllegalGameActionException> illegalRef = new AtomicReference<>();
                final ClientGameMessage submitted = decision;
                CompletableFuture<Void> actionFuture = game.executeAction(() -> {
                    if (game.isEnded()) return;
                    try {
                        game.addToHistory(actor, submitted);
                        applyActionMessage(game, actor, submitted);
                        if (!game.isEnded() && game.pendingRegisteredOptionalDecision() == null) {
                            game.placeCompletedTriggersAtCheckpoint();
                            game.updatePlayers();
                        }
                    } catch (IllegalGameActionException illegal) {
                        illegalRef.set(illegal);
                    }
                });
                commands++;

                // Pump any blocking decision prompts while the action thread awaits a response.
                final PendingPrompt actionDone = new PendingPrompt(null, null);
                actionFuture.whenComplete((v, err) -> endpoint.prompts.add(actionDone));
                long stepDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(config.stepTimeoutSeconds);
                while (!actionFuture.isDone()) {
                    long remainingNanos = stepDeadline - System.nanoTime();
                    if (remainingNanos <= 0) {
                        outcome = MatchSimulationResult.Outcome.STALL_MAX_COMMANDS;
                        failureReason = "Timed out waiting for action " + submitted.getPayloadCase()
                                + " after " + config.stepTimeoutSeconds + "s";
                        break;
                    }
                    PendingPrompt prompt = endpoint.prompts.poll(
                            Math.min(remainingNanos, TimeUnit.MILLISECONDS.toNanos(50)), TimeUnit.NANOSECONDS);
                    if (prompt == null || prompt == actionDone) {
                        continue;
                    }
                    if (commands >= config.maxCommands) {
                        outcome = MatchSimulationResult.Outcome.STALL_MAX_COMMANDS;
                        failureReason = "Exceeded maxCommands limit (" + config.maxCommands
                                + ") during interactive prompt " + prompt.message.getPayloadCase();
                        break;
                    }
                    AiStrategy.StrategyProfile promptProfile = prompt.targetId.equals(first.getId())
                            ? p1Profile : p2Profile;
                    ClientGameMessage reply = AiStrategy.respond(prompt.message, prompt.targetId, promptProfile);
                    if (reply == null) {
                        outcome = MatchSimulationResult.Outcome.ILLEGAL_ACTION;
                        failureReason = "AI returned null for mandatory prompt "
                                + prompt.message.getPayloadCase();
                        break;
                    }
                    game.executeControl(() -> {
                        if (!game.isEnded() && game.acceptResponse(prompt.targetId, reply)) {
                            game.addToHistory(prompt.targetId, reply);
                        }
                    }).get(config.stepTimeoutSeconds, TimeUnit.SECONDS);
                    commands++;
                    promptResponses++;
                }

                if (outcome != null) {
                    // Abort blocked action cleanly by closing game in finally block.
                    break;
                }

                // Surface any uncaught runtime exception from the action lane.
                actionFuture.get(config.stepTimeoutSeconds, TimeUnit.SECONDS);

                if (illegalRef.get() != null) {
                    outcome = MatchSimulationResult.Outcome.ILLEGAL_ACTION;
                    failureReason = "Illegal AI action " + submitted.getPayloadCase()
                            + ": " + illegalRef.get().getMessage();
                    break;
                }

                recordCardTelemetry(submitted, handIdToName, cardPlayCounts, cardStudyCounts);

                if (config.validateInvariantsEachStep) {
                    validateInvariants(game, config.stepTimeoutSeconds);
                }
            }

            if (outcome == null) {
                // Match ended normally; perform final invariant check and classify winner.
                MatchStateInvariants.validate(game);
                winnerId = game.getWinnerId() != null ? game.getWinnerId() : endpoint.winnerId.get();
                if (winnerId == null) {
                    outcome = MatchSimulationResult.Outcome.DRAW;
                } else if (winnerId.equals(first.getId())) {
                    outcome = MatchSimulationResult.Outcome.FIRST_WIN;
                } else if (winnerId.equals(second.getId())) {
                    outcome = MatchSimulationResult.Outcome.SECOND_WIN;
                } else {
                    outcome = MatchSimulationResult.Outcome.EXCEPTION;
                    failureReason = "Unknown winnerId: " + winnerId;
                }
            }
        } catch (InvariantViolationException ive) {
            outcome = MatchSimulationResult.Outcome.INVARIANT_VIOLATION;
            failureReason = ive.getMessage();
        } catch (ExecutionException ee) {
            Throwable cause = ee.getCause() != null ? ee.getCause() : ee;
            if (cause instanceof IllegalGameActionException) {
                outcome = MatchSimulationResult.Outcome.ILLEGAL_ACTION;
                failureReason = cause.getMessage();
            } else {
                outcome = MatchSimulationResult.Outcome.EXCEPTION;
                failureReason = cause.getClass().getSimpleName() + ": " + cause.getMessage();
            }
        } catch (Throwable t) {
            outcome = MatchSimulationResult.Outcome.EXCEPTION;
            failureReason = t.getClass().getSimpleName() + ": " + t.getMessage();
        } finally {
            game.close();
        }

        int finalTurns = game.currentGlobalTurn();
        long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);

        String failureReplayJsonl = null;
        Path preservedReplayFile = null;
        boolean failed = outcome != MatchSimulationResult.Outcome.FIRST_WIN
                && outcome != MatchSimulationResult.Outcome.SECOND_WIN
                && outcome != MatchSimulationResult.Outcome.DRAW;

        if (tempReplayFile != null && Files.exists(tempReplayFile)) {
            if (failed) {
                try {
                    failureReplayJsonl = Files.readString(tempReplayFile, StandardCharsets.UTF_8);
                    if (config.failureReplayDir != null) {
                        Files.createDirectories(config.failureReplayDir);
                        String fileName = String.format("failure-seed-%d-%s-%s.jsonl",
                                seed, outcome.name().toLowerCase(), matchId);
                        Path target = config.failureReplayDir.resolve(fileName);
                        Files.copy(tempReplayFile, target, StandardCopyOption.REPLACE_EXISTING);
                        preservedReplayFile = target;
                    }
                } catch (IOException ignored) {
                    // Best-effort replay preservation.
                }
            }
            try {
                Files.deleteIfExists(tempReplayFile);
            } catch (IOException ignored) {
                // Best-effort temp cleanup.
            }
        }

        String winnerDeckName = null;
        String winnerFaction = null;
        if (outcome == MatchSimulationResult.Outcome.FIRST_WIN) {
            winnerDeckName = firstDeck.name;
            winnerFaction = firstDeck.faction;
        } else if (outcome == MatchSimulationResult.Outcome.SECOND_WIN) {
            winnerDeckName = secondDeck.name;
            winnerFaction = secondDeck.faction;
        }

        MatchSimulationResult result = new MatchSimulationResult(
                seed,
                matchId,
                firstDeck.name,
                firstDeck.faction,
                secondDeck.name,
                secondDeck.faction,
                outcome,
                winnerDeckName,
                winnerFaction,
                winnerId,
                finalTurns,
                commands,
                promptResponses,
                elapsedMillis,
                cardPlayCounts,
                cardStudyCounts,
                failureReason,
                preservedReplayFile,
                failureReplayJsonl);
        return new MatchWithSnapshots(result, lastFirstSnapshot, lastSecondSnapshot);
    }

    /** Run a round-robin batch across all unordered pairs of {@code decks}. */
    public static SimulationReport runRoundRobin(List<SimulationDeck> decks, SimulationConfig config) {
        Objects.requireNonNull(decks, "decks");
        Objects.requireNonNull(config, "config");
        if (decks.size() < 2) {
            throw new IllegalArgumentException("Round-robin simulation requires at least 2 decks");
        }
        List<Matchup> matchups = new ArrayList<>();
        long nextSeed = config.baseSeed;
        for (int i = 0; i < decks.size(); i++) {
            for (int j = i + 1; j < decks.size(); j++) {
                for (int round = 0; round < config.matchesPerPair; round++) {
                    boolean swap = (round % 2) == 1;
                    SimulationDeck d1 = swap ? decks.get(j) : decks.get(i);
                    SimulationDeck d2 = swap ? decks.get(i) : decks.get(j);
                    matchups.add(new Matchup(d1, d2, nextSeed++));
                }
            }
        }
        return runMatchups(matchups, config);
    }

    /** Run an explicit list of deterministic matchups and aggregate telemetry. */
    public static SimulationReport runMatchups(List<Matchup> matchups, SimulationConfig config) {
        Objects.requireNonNull(matchups, "matchups");
        Objects.requireNonNull(config, "config");
        List<MatchSimulationResult> results = new ArrayList<>(matchups.size());
        for (Matchup matchup : matchups) {
            results.add(runMatch(matchup.firstDeck, matchup.secondDeck, matchup.seed, config));
        }
        return SimulationReport.fromResults(config.baseSeed, results);
    }

    /**
     * Unattended CLI entry point for running seeded 5-faction AI-vs-AI simulations.
     *
     * <p>Options:
     * <ul>
     *   <li>{@code --decks-dir <path>} (default: auto-detected {@code Client/decks})</li>
     *   <li>{@code --seed <long>} (default: {@value SimulationConfig#DEFAULT_BASE_SEED})</li>
     *   <li>{@code --matches-per-pair <int>} (default: 1)</li>
     *   <li>{@code --max-turns <int>} (default: {@value SimulationConfig#DEFAULT_MAX_TURNS})</li>
     *   <li>{@code --max-commands <int>} (default: {@value SimulationConfig#DEFAULT_MAX_COMMANDS})</li>
     *   <li>{@code --failure-dir <path>} (optional directory for preserved failure replays)</li>
     *   <li>{@code --json} (emit JSON telemetry instead of text summary)</li>
     * </ul>
     */
    public static void main(String[] args) throws Exception {
        Path decksDir = null;
        Path outputFile = null;
        SimulationConfig.Builder cfg = SimulationConfig.builder();
        boolean jsonOutput = false;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--decks-dir":
                    decksDir = Path.of(requireArg(args, ++i, "--decks-dir"));
                    break;
                case "--seed":
                    cfg.baseSeed(Long.parseLong(requireArg(args, ++i, "--seed")));
                    break;
                case "--matches-per-pair":
                    cfg.matchesPerPair(Integer.parseInt(requireArg(args, ++i, "--matches-per-pair")));
                    break;
                case "--max-turns":
                    cfg.maxTurns(Integer.parseInt(requireArg(args, ++i, "--max-turns")));
                    break;
                case "--max-commands":
                    cfg.maxCommands(Integer.parseInt(requireArg(args, ++i, "--max-commands")));
                    break;
                case "--failure-dir":
                    cfg.failureReplayDir(Path.of(requireArg(args, ++i, "--failure-dir")));
                    break;
                case "--out":
                    outputFile = Path.of(requireArg(args, ++i, "--out"));
                    break;
                case "--json":
                    jsonOutput = true;
                    break;
                default:
                    throw new IllegalArgumentException("Unknown argument: " + args[i]);
            }
        }

        List<SimulationDeck> decks = decksDir != null
                ? SimulationDeck.loadFactionDecks(decksDir)
                : SimulationDeck.loadDefaultFactionDecks();
        SimulationReport report = runRoundRobin(decks, cfg.build());
        String rendered = jsonOutput ? report.toJson() : report.toSummaryString();
        if (outputFile != null) {
            if (outputFile.getParent() != null) {
                Files.createDirectories(outputFile.getParent());
            }
            Files.writeString(outputFile, rendered, StandardCharsets.UTF_8);
        }
        LOG.info(rendered);
        if (report.hasFailures()) {
            System.exit(1);
        }
    }

    private static String requireArg(String[] args, int index, String flag) {
        if (index >= args.length) {
            throw new IllegalArgumentException("Missing value for " + flag);
        }
        return args[index];
    }

    private static void validateInvariants(Game game, long timeoutSeconds) throws Exception {
        try {
            if (game.isEnded()) {
                MatchStateInvariants.validate(game);
            } else {
                game.executeControl(() -> {
                    if (game.isEnded()) {
                        MatchStateInvariants.validate(game);
                    } else {
                        game.validateMatchStateInvariants();
                        game.validatePerspectivePrivacyInvariants();
                    }
                }).get(timeoutSeconds, TimeUnit.SECONDS);
            }
        } catch (ExecutionException ee) {
            Throwable cause = ee.getCause() != null ? ee.getCause() : ee;
            throw new InvariantViolationException(cause.getMessage(), cause);
        } catch (IllegalStateException | AssertionError e) {
            throw new InvariantViolationException(e.getMessage(), e);
        }
    }

    private static PendingOptionalReplacement pendingOptional(Game game, long timeoutSeconds)
            throws InterruptedException, ExecutionException, TimeoutException {
        AtomicReference<PendingOptionalReplacement> ref = new AtomicReference<>();
        game.executeControl(() -> {
            if (!game.isEnded()) {
                ref.set(game.pendingRegisteredOptionalDecision());
            }
        }).get(timeoutSeconds, TimeUnit.SECONDS);
        return ref.get();
    }

    private static void dispatchOptionalReplacement(
            Game game, UUID sender, ClientGameMessage message, long timeoutSeconds)
            throws InterruptedException, ExecutionException, TimeoutException {
        game.executeControl(() -> {
            if (game.isEnded()) return;
            ClientGameMessages.OptionalReplacementChoiceResponse choice =
                    message.getOptionalReplacementChoiceResponse();
            PendingOptionalReplacement.Answer answer;
            switch (choice.getAnswer()) {
                case OPTIONAL_REPLACEMENT_APPLY:
                    answer = PendingOptionalReplacement.Answer.APPLY;
                    break;
                case OPTIONAL_REPLACEMENT_DECLINE:
                    answer = PendingOptionalReplacement.Answer.DECLINE;
                    break;
                default:
                    throw new IllegalArgumentException("Missing optional replacement answer");
            }
            PendingOptionalReplacement next = game.answerRegisteredOptionalReplacement(
                    sender, parseId(choice.getDecisionId()), parseId(choice.getAbilityId()), answer);
            game.addToHistory(sender, message);
            if (next != null) {
                game.publishOptionalReplacementChoice(next);
            } else if (!game.isEnded() && !game.hasEnclosingActionInProgress()) {
                game.placeCompletedTriggersAtCheckpoint();
                game.updatePlayers();
            }
        }).get(timeoutSeconds, TimeUnit.SECONDS);
    }

    private static void applyActionMessage(Game game, UUID sender, ClientGameMessage message) {
        switch (message.getPayloadCase()) {
            case PLAYCARD:
                game.playCard(sender, parseId(message.getPlayCard().getCardId()),
                        message.getPlayCard().getUseFreePlay(),
                        new Arraylist<>(message.getPlayCard().getTargetsList()));
                break;
            case ACTIVATECARD:
                game.activateCard(sender, parseId(message.getActivateCard().getCardId()),
                        parseId(message.getActivateCard().getAbilityId()),
                        new Arraylist<>(message.getActivateCard().getTargetsList()));
                break;
            case STUDYCARD:
                Types.Knowledge knowledge = message.getStudyCard().getSelectedKnowledge();
                CounterMap<Types.Knowledge> gain = new CounterMap<>();
                if (knowledge != Types.Knowledge.NONE) gain.add(knowledge, 1);
                game.studyCard(sender, parseId(message.getStudyCard().getCardId()), true, gain);
                break;
            case PASS:
                game.pass(sender);
                break;
            case KEEP:
                game.keep(sender);
                break;
            case REDRAW:
                game.redraw(sender);
                break;
            case SELECTATTACKERS:
                game.selectAttackers(sender,
                        message.getSelectAttackers().getAttackersList().toArray(new Types.AttackerAssignment[0]));
                break;
            case SELECTBLOCKERS:
                game.selectBlockers(sender,
                        message.getSelectBlockers().getBlockersList().toArray(new Types.BlockerAssignment[0]));
                break;
            default:
                throw new IllegalGameActionException("Unexpected AI game command: " + message.getPayloadCase());
        }
    }

    private static boolean isBlockingPrompt(ServerGameMessage message) {
        return message.hasSelectFrom()
                || message.hasOrderCards()
                || message.hasSelectXValue()
                || message.hasAssignDamage()
                || message.hasSelectKnowledge()
                || message.hasPickCard();
    }

    private static Map<String, String> indexHandNames(Types.GameStateP state) {
        if (state.getPlayer().getHandCount() == 0) {
            return Collections.emptyMap();
        }
        Map<String, String> map = new HashMap<>();
        for (Types.CardP card : state.getPlayer().getHandList()) {
            map.put(card.getId(), card.getName());
        }
        return map;
    }

    private static void recordCardTelemetry(
            ClientGameMessage submitted,
            Map<String, String> handIdToName,
            Map<String, Integer> cardPlayCounts,
            Map<String, Integer> cardStudyCounts) {
        if (submitted.hasPlayCard()) {
            String name = handIdToName.getOrDefault(
                    submitted.getPlayCard().getCardId(), submitted.getPlayCard().getCardId());
            cardPlayCounts.merge(name, 1, Integer::sum);
        } else if (submitted.hasStudyCard()) {
            String name = handIdToName.getOrDefault(
                    submitted.getStudyCard().getCardId(), submitted.getStudyCard().getCardId());
            cardStudyCounts.merge(name, 1, Integer::sum);
        }
    }

    private static final class InvariantViolationException extends Exception {
        InvariantViolationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
