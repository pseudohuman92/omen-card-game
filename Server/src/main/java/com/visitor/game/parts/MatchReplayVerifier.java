package com.visitor.game.parts;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.protobuf.util.JsonFormat;
import com.visitor.card.Card;
import com.visitor.game.IllegalGameActionException;
import com.visitor.game.Player;
import com.visitor.game.events.PendingOptionalReplacement;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types;
import com.visitor.server.GameEndpointInterface;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static com.visitor.game.IllegalGameActionException.parseId;

/**
 * Parses a {@link MatchRecorder} JSONL log and deterministically replays the match from its
 * recorded seed, initial player decklists, and canonical ordered player commands, proving
 * identical game state snapshots, ordered decks, and terminal outcome.
 */
public final class MatchReplayVerifier {
    private static final JsonFormat.Parser JSON_PARSER = JsonFormat.parser().ignoringUnknownFields();
    private static final long STEP_TIMEOUT_SECONDS = 10L;

    private MatchReplayVerifier() {}

    public static final class RecordedCommand {
        public final long sequence;
        public final UUID sender;
        public final ClientGameMessage message;

        public RecordedCommand(long sequence, UUID sender, ClientGameMessage message) {
            this.sequence = sequence;
            this.sender = Objects.requireNonNull(sender, "sender");
            this.message = Objects.requireNonNull(message, "message");
        }
    }

    public static final class RecordedSnapshot {
        public final long sequence;
        public final Types.GameStateP state;
        public final List<Types.CardP> firstDeck;
        public final List<Types.CardP> secondDeck;

        public RecordedSnapshot(long sequence, Types.GameStateP state,
                                List<Types.CardP> firstDeck, List<Types.CardP> secondDeck) {
            this.sequence = sequence;
            this.state = Objects.requireNonNull(state, "state");
            this.firstDeck = Collections.unmodifiableList(new ArrayList<>(firstDeck));
            this.secondDeck = Collections.unmodifiableList(new ArrayList<>(secondDeck));
        }
    }

    public static final class RecordedMatch {
        public final UUID matchId;
        public final long seed;
        public final UUID initialTurnPlayerId;
        public final UUID firstPlayerId;
        public final String firstPlayerName;
        public final String[] firstDecklist;
        public final List<Types.CardP> firstStartingDeck;
        public final UUID secondPlayerId;
        public final String secondPlayerName;
        public final String[] secondDecklist;
        public final List<Types.CardP> secondStartingDeck;
        public final List<RecordedCommand> commands;
        public final List<RecordedSnapshot> snapshots;
        public final UUID winnerId;

        public RecordedMatch(UUID matchId, long seed, UUID initialTurnPlayerId,
                             UUID firstPlayerId, String firstPlayerName, String[] firstDecklist,
                             List<Types.CardP> firstStartingDeck,
                             UUID secondPlayerId, String secondPlayerName, String[] secondDecklist,
                             List<Types.CardP> secondStartingDeck,
                             List<RecordedCommand> commands, List<RecordedSnapshot> snapshots,
                             UUID winnerId) {
            this.matchId = matchId;
            this.seed = seed;
            this.initialTurnPlayerId = initialTurnPlayerId;
            this.firstPlayerId = firstPlayerId;
            this.firstPlayerName = firstPlayerName;
            this.firstDecklist = Arrays.copyOf(firstDecklist, firstDecklist.length);
            this.firstStartingDeck = Collections.unmodifiableList(new ArrayList<>(firstStartingDeck));
            this.secondPlayerId = secondPlayerId;
            this.secondPlayerName = secondPlayerName;
            this.secondDecklist = Arrays.copyOf(secondDecklist, secondDecklist.length);
            this.secondStartingDeck = Collections.unmodifiableList(new ArrayList<>(secondStartingDeck));
            this.commands = Collections.unmodifiableList(new ArrayList<>(commands));
            this.snapshots = Collections.unmodifiableList(new ArrayList<>(snapshots));
            this.winnerId = winnerId;
        }
    }

    public static final class ReplayResult {
        public final long seed;
        public final UUID matchId;
        public final UUID initialTurnPlayerId;
        public final int commandsReplayed;
        public final Types.GameStateP finalState;
        public final List<Types.CardP> firstDeck;
        public final List<Types.CardP> secondDeck;
        public final int finalTurnCount;
        public final UUID winnerId;

        ReplayResult(long seed, UUID matchId, UUID initialTurnPlayerId, int commandsReplayed,
                     Types.GameStateP finalState, List<Types.CardP> firstDeck,
                     List<Types.CardP> secondDeck, int finalTurnCount, UUID winnerId) {
            this.seed = seed;
            this.matchId = matchId;
            this.initialTurnPlayerId = initialTurnPlayerId;
            this.commandsReplayed = commandsReplayed;
            this.finalState = finalState;
            this.firstDeck = Collections.unmodifiableList(new ArrayList<>(firstDeck));
            this.secondDeck = Collections.unmodifiableList(new ArrayList<>(secondDeck));
            this.finalTurnCount = finalTurnCount;
            this.winnerId = winnerId;
        }
    }

    /** Parse a MatchRecorder JSONL file into a structured RecordedMatch. */
    public static RecordedMatch parse(Path logFile) throws IOException {
        List<String> lines = Files.readAllLines(logFile);
        UUID matchId = null;
        Long seed = null;
        UUID initialTurnPlayerId = null;
        UUID firstPlayerId = null;
        String firstPlayerName = null;
        String[] firstDecklist = null;
        List<Types.CardP> firstStartingDeck = Collections.emptyList();
        UUID secondPlayerId = null;
        String secondPlayerName = null;
        String[] secondDecklist = null;
        List<Types.CardP> secondStartingDeck = Collections.emptyList();
        List<RecordedCommand> commands = new ArrayList<>();
        List<RecordedSnapshot> snapshots = new ArrayList<>();
        UUID winnerId = null;

        for (String line : lines) {
            if (line == null || line.isBlank()) continue;
            JsonObject entry = JsonParser.parseString(line).getAsJsonObject();
            String type = entry.get("type").getAsString();
            switch (type) {
                case "start": {
                    matchId = UUID.fromString(entry.get("matchId").getAsString());
                    if (!entry.has("seed")) {
                        throw new IllegalArgumentException("Replay log missing match seed");
                    }
                    seed = entry.get("seed").getAsLong();
                    initialTurnPlayerId = entry.has("turnPlayerId")
                            ? UUID.fromString(entry.get("turnPlayerId").getAsString()) : null;
                    JsonArray players = entry.getAsJsonArray("players");
                    if (players == null || players.size() != 2) {
                        throw new IllegalArgumentException("Replay log start record must have 2 players");
                    }
                    JsonObject p0 = players.get(0).getAsJsonObject();
                    firstPlayerId = UUID.fromString(p0.get("id").getAsString());
                    firstPlayerName = p0.get("name").getAsString();
                    firstDecklist = parseStringArray(p0.getAsJsonArray("decklist"));
                    firstStartingDeck = parseCardList(p0.getAsJsonArray("startingDeck"));

                    JsonObject p1 = players.get(1).getAsJsonObject();
                    secondPlayerId = UUID.fromString(p1.get("id").getAsString());
                    secondPlayerName = p1.get("name").getAsString();
                    secondDecklist = parseStringArray(p1.getAsJsonArray("decklist"));
                    secondStartingDeck = parseCardList(p1.getAsJsonArray("startingDeck"));
                    break;
                }
                case "action": {
                    if (entry.has("sender") && entry.has("message") && entry.get("message").isJsonObject()) {
                        long seq = entry.get("sequence").getAsLong();
                        UUID sender = UUID.fromString(entry.get("sender").getAsString());
                        ClientGameMessage.Builder msg = ClientGameMessage.newBuilder();
                        JSON_PARSER.merge(entry.get("message").toString(), msg);
                        commands.add(new RecordedCommand(seq, sender, msg.build()));
                    }
                    break;
                }
                case "snapshot": {
                    long seq = entry.get("sequence").getAsLong();
                    Types.GameStateP.Builder state = Types.GameStateP.newBuilder();
                    JSON_PARSER.merge(entry.get("state").toString(), state);
                    JsonObject decks = entry.getAsJsonObject("decks");
                    List<Types.CardP> d0 = firstPlayerId != null && decks.has(firstPlayerId.toString())
                            ? parseCardList(decks.getAsJsonArray(firstPlayerId.toString())) : Collections.emptyList();
                    List<Types.CardP> d1 = secondPlayerId != null && decks.has(secondPlayerId.toString())
                            ? parseCardList(decks.getAsJsonArray(secondPlayerId.toString())) : Collections.emptyList();
                    snapshots.add(new RecordedSnapshot(seq, state.build(), d0, d1));
                    break;
                }
                case "end": {
                    winnerId = UUID.fromString(entry.get("winnerId").getAsString());
                    break;
                }
                default:
                    break;
            }
        }
        if (matchId == null || seed == null || firstPlayerId == null || secondPlayerId == null) {
            throw new IllegalArgumentException("Incomplete replay log: missing start record");
        }
        return new RecordedMatch(matchId, seed, initialTurnPlayerId,
                firstPlayerId, firstPlayerName, firstDecklist, firstStartingDeck,
                secondPlayerId, secondPlayerName, secondDecklist, secondStartingDeck,
                commands, snapshots, winnerId);
    }

    /** Replay a RecordedMatch from scratch and verify identical opening, final state, decks, winner, and invariants. */
    public static ReplayResult verify(Path logFile) throws Exception {
        return verify(parse(logFile), null, null);
    }

    public static ReplayResult verify(Path logFile, Consumer<Game> beforeStartHook,
                                      Consumer<Game> afterStartHook) throws Exception {
        return verify(parse(logFile), beforeStartHook, afterStartHook);
    }

    public static ReplayResult verify(RecordedMatch recorded, Consumer<Game> beforeStartHook,
                                      Consumer<Game> afterStartHook) throws Exception {
        ReplayResult result = replay(recorded, beforeStartHook, afterStartHook);
        if (!recorded.matchId.equals(result.matchId)) {
            throw new AssertionError("Replay matchId mismatch: expected " + recorded.matchId + " got " + result.matchId);
        }
        if (recorded.initialTurnPlayerId != null && !recorded.initialTurnPlayerId.equals(result.initialTurnPlayerId)) {
            throw new AssertionError("Replay initial turnPlayer mismatch: expected "
                    + recorded.initialTurnPlayerId + " got " + result.initialTurnPlayerId);
        }
        if (!Objects.equals(recorded.winnerId, result.winnerId)) {
            throw new AssertionError("Replay winnerId mismatch: expected "
                    + recorded.winnerId + " got " + result.winnerId);
        }
        if (!recorded.snapshots.isEmpty()) {
            RecordedSnapshot lastRecorded = recorded.snapshots.get(recorded.snapshots.size() - 1);
            assertSnapshotsEqual(lastRecorded.state, result.finalState,
                    lastRecorded.firstDeck, result.firstDeck,
                    lastRecorded.secondDeck, result.secondDeck);
        }
        return result;
    }

    /** Deterministically replay a RecordedMatch from its seed, decklists, and recorded commands. */
    public static ReplayResult replay(RecordedMatch recorded) throws Exception {
        return replay(recorded, null, null);
    }

    public static ReplayResult replay(RecordedMatch recorded, Consumer<Game> beforeStartHook,
                                      Consumer<Game> afterStartHook) throws Exception {
        Game game = new Game(recorded.seed);
        ReplayEndpoint endpoint = new ReplayEndpoint();
        try {
            if (beforeStartHook != null) beforeStartHook.accept(game);
            Player first = new Player(game, recorded.firstPlayerName, recorded.firstDecklist);
            Player second = new Player(game, recorded.secondPlayerName, recorded.secondDecklist);
            if (!recorded.firstPlayerId.equals(first.getId()) || !recorded.secondPlayerId.equals(second.getId())) {
                throw new AssertionError("Deterministic player ID mismatch on replay");
            }
            game.addPlayers(first, second);

            game.executeControl(() -> {
                game.addConnection(first.getId(), endpoint);
                game.addConnection(second.getId(), endpoint);
            }).get(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS);

            // Verify opening shuffled deck order (5 drawn to hand + remaining deck == startingDeck).
            verifyOpeningDeckOrder(recorded.firstStartingDeck, first);
            verifyOpeningDeckOrder(recorded.secondStartingDeck, second);
            UUID initialTurnPlayer = game.turnPlayer;

            if (afterStartHook != null) afterStartHook.accept(game);

            CompletableFuture<Void> inFlightAction = null;
            List<RecordedCommand> commands = recorded.commands;
            for (int i = 0; i < commands.size(); i++) {
                RecordedCommand cmd = commands.get(i);
                ClientGameMessage message = cmd.message;
                UUID sender = cmd.sender;

                if (isBlockingDecisionResponse(message)) {
                    // Wait for the in-flight action to publish its interactive decision prompt,
                    // then deliver the recorded response on the control lane.
                    waitForPromptOrDone(endpoint, inFlightAction);
                    game.executeControl(() -> {
                        if (!game.isEnded()) {
                            game.acceptResponse(sender, message);
                        }
                    }).get(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                    boolean nextIsPromptResponse = (i + 1 < commands.size())
                            && isBlockingDecisionResponse(commands.get(i + 1).message);
                    if (!nextIsPromptResponse && inFlightAction != null) {
                        inFlightAction.get(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                        inFlightAction = null;
                    }
                } else if (message.hasOptionalReplacementChoiceResponse()) {
                    if (inFlightAction != null) {
                        waitForPromptOrDone(endpoint, inFlightAction);
                        if (inFlightAction.isDone()) {
                            inFlightAction.get(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                            inFlightAction = null;
                        }
                    }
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
                        if (next != null) {
                            game.publishOptionalReplacementChoice(next);
                        } else if (!game.isEnded() && !game.hasEnclosingActionInProgress()) {
                            game.placeCompletedTriggersAtCheckpoint();
                            game.updatePlayers();
                        }
                    }).get(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                    boolean nextIsFollowupDecision = (i + 1 < commands.size())
                            && (isBlockingDecisionResponse(commands.get(i + 1).message)
                            || commands.get(i + 1).message.hasOptionalReplacementChoiceResponse());
                    if (!nextIsFollowupDecision && inFlightAction != null) {
                        inFlightAction.get(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                        inFlightAction = null;
                    }
                } else if (message.hasConcede()) {
                    if (inFlightAction != null) {
                        inFlightAction.get(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                        inFlightAction = null;
                    }
                    game.executeControl(() -> {
                        if (!game.isEnded() && game.isPlayer(sender)) {
                            game.gameEnd(sender, false, com.visitor.protocol.ServerGameMessages.GameEndReason.GAME_END_CONCEDE);
                        }
                    }).get(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                } else {
                    if (inFlightAction != null) {
                        inFlightAction.get(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                        inFlightAction = null;
                    }
                    endpoint.prompts.clear();
                    inFlightAction = game.executeAction(() -> {
                        if (game.isEnded()) return;
                        try {
                            applyActionMessage(game, sender, message);
                            if (!game.isEnded() && game.pendingRegisteredOptionalDecision() == null) {
                                game.placeCompletedTriggersAtCheckpoint();
                                game.updatePlayers();
                            }
                        } catch (IllegalGameActionException ignored) {
                            // Mirrors GameServer.takeGameAction: rejected illegal actions leave state unchanged.
                        }
                    });
                    boolean nextIsPromptResponse = (i + 1 < commands.size())
                            && isBlockingDecisionResponse(commands.get(i + 1).message);
                    if (!nextIsPromptResponse) {
                        inFlightAction.get(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                        inFlightAction = null;
                    }
                }
            }
            if (inFlightAction != null) {
                inFlightAction.get(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            }

            // Capture final state snapshot, decks, turn count, and invariants on the match owner thread
            // (or directly if the match already closed upon gameEnd).
            AtomicReference<Types.GameStateP> finalStateRef = new AtomicReference<>();
            AtomicReference<List<Types.CardP>> firstDeckRef = new AtomicReference<>();
            AtomicReference<List<Types.CardP>> secondDeckRef = new AtomicReference<>();
            AtomicReference<Integer> turnCountRef = new AtomicReference<>();
            Runnable capture = () -> {
                if (!game.isEnded()) {
                    game.validateMatchStateInvariants();
                    game.validatePerspectivePrivacyInvariants();
                } else {
                    MatchStateInvariants.validate(game);
                }
                Types.GameStateP.Builder state = game.toGameState(first.getId(), false);
                state.getOpponentBuilder().clearHand().addAllHand(second.toPlayerMessage(true).getHandList());
                finalStateRef.set(normalizeState(state.build()));
                firstDeckRef.set(snapshotDeck(first));
                secondDeckRef.set(snapshotDeck(second));
                turnCountRef.set(game.currentGlobalTurn());
            };
            if (game.isEnded()) {
                capture.run();
            } else {
                game.executeControl(capture).get(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            }

            UUID winnerId = game.getWinnerId() != null ? game.getWinnerId() : endpoint.winnerId.get();
            return new ReplayResult(
                    game.getMatchSeed(),
                    game.getId(),
                    initialTurnPlayer,
                    commands.size(),
                    finalStateRef.get(),
                    firstDeckRef.get(),
                    secondDeckRef.get(),
                    turnCountRef.get(),
                    winnerId);
        } finally {
            game.close();
        }
    }

    /** Normalize wall-clock fields so live and replayed GameStateP snapshots compare strictly. */
    public static Types.GameStateP normalizeState(Types.GameStateP state) {
        Types.GameStateP.Builder b = state.toBuilder();
        b.getPlayerBuilder().setTime(0);
        b.getOpponentBuilder().setTime(0);
        return b.build();
    }

    public static void assertSnapshotsEqual(Types.GameStateP expectedState, Types.GameStateP actualState,
                                            List<Types.CardP> expectedFirstDeck, List<Types.CardP> actualFirstDeck,
                                            List<Types.CardP> expectedSecondDeck, List<Types.CardP> actualSecondDeck) {
        Types.GameStateP normExpected = normalizeState(expectedState);
        Types.GameStateP normActual = normalizeState(actualState);
        if (!normExpected.equals(normActual)) {
            throw new AssertionError("Replay GameStateP mismatch:\nEXPECTED:\n" + normExpected
                    + "\nACTUAL:\n" + normActual);
        }
        if (!expectedFirstDeck.equals(actualFirstDeck)) {
            throw new AssertionError("Replay first-player deck order mismatch: expected "
                    + expectedFirstDeck.size() + " cards, got " + actualFirstDeck.size());
        }
        if (!expectedSecondDeck.equals(actualSecondDeck)) {
            throw new AssertionError("Replay second-player deck order mismatch: expected "
                    + expectedSecondDeck.size() + " cards, got " + actualSecondDeck.size());
        }
    }

    private static void verifyOpeningDeckOrder(List<Types.CardP> expectedStartingDeck, Player player) {
        if (expectedStartingDeck.isEmpty()) return;
        List<Card> combined = new ArrayList<>(player.hand.size() + player.deck.size());
        combined.addAll(player.hand);
        combined.addAll(player.deck);
        if (combined.size() != expectedStartingDeck.size()) {
            throw new AssertionError("Opening deck size mismatch for " + player.username
                    + ": expected " + expectedStartingDeck.size() + " got " + combined.size());
        }
        for (int i = 0; i < expectedStartingDeck.size(); i++) {
            Types.CardP expected = expectedStartingDeck.get(i);
            Card actual = combined.get(i);
            if (!expected.getId().equals(actual.getId().toString()) || !expected.getName().equals(actual.name)) {
                throw new AssertionError("Opening deck order mismatch for " + player.username
                        + " at index " + i + ": expected " + expected.getName() + "(" + expected.getId()
                        + ") got " + actual.name + "(" + actual.getId() + ")");
            }
        }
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
                throw new IllegalGameActionException("Unexpected replay game command: " + message.getPayloadCase());
        }
    }

    private static boolean isBlockingDecisionResponse(ClientGameMessage message) {
        switch (message.getPayloadCase()) {
            case ORDERCARDSRESPONSE:
            case SELECTFROMRESPONSE:
            case SELECTXVALUERESPONSE:
            case ASSIGNDAMAGERESPONSE:
            case SELECTKNOWLEDGERESPONSE:
                return true;
            default:
                return false;
        }
    }

    private static void waitForPromptOrDone(ReplayEndpoint endpoint, CompletableFuture<Void> inFlightAction)
            throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(STEP_TIMEOUT_SECONDS);
        while (System.nanoTime() < deadline) {
            if (endpoint.prompts.poll(20, TimeUnit.MILLISECONDS) != null) return;
            if (inFlightAction == null || inFlightAction.isDone()) return;
        }
    }

    private static List<Types.CardP> snapshotDeck(Player player) {
        List<Types.CardP> cards = new ArrayList<>(player.deck.size());
        for (Card card : player.deck) {
            cards.add(card.toCardMessage().build());
        }
        return cards;
    }

    private static String[] parseStringArray(JsonArray array) {
        if (array == null) return new String[0];
        String[] result = new String[array.size()];
        for (int i = 0; i < array.size(); i++) {
            result[i] = array.get(i).getAsString();
        }
        return result;
    }

    private static List<Types.CardP> parseCardList(JsonArray array) throws IOException {
        if (array == null) return Collections.emptyList();
        List<Types.CardP> cards = new ArrayList<>(array.size());
        for (JsonElement element : array) {
            Types.CardP.Builder card = Types.CardP.newBuilder();
            JSON_PARSER.merge(element.toString(), card);
            cards.add(card.build());
        }
        return cards;
    }

    private static final class ReplayEndpoint implements GameEndpointInterface {
        final BlockingQueue<ServerGameMessage> prompts = new LinkedBlockingQueue<>();
        final AtomicReference<UUID> winnerId = new AtomicReference<>();

        @Override
        public void send(ServerGameMessage.Builder builder, UUID target) {
            ServerGameMessage message = builder.build();
            if (message.hasSelectFrom() || message.hasOrderCards() || message.hasSelectXValue()
                    || message.hasAssignDamage() || message.hasSelectKnowledge()
                    || message.hasOptionalReplacementChoice()) {
                prompts.add(message);
            }
            if (message.hasGameEnd() && message.getGameEnd().getWin()) {
                winnerId.compareAndSet(null, target);
            }
        }

        @Override
        public void close() {}

        @Override
        public void resendLastMessage(UUID target) {}
    }
}
