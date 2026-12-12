package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.Types;
import com.visitor.server.DraftEndpoint;

import javax.websocket.EncodeException;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import static java.util.UUID.randomUUID;
import static java.util.logging.Level.SEVERE;

/**
 * Runs the two-player draft independently of a live match. Each round offers
 * three cards, each player takes one, then the remaining offers are swapped
 * for a second pick. Completed picks populate decks used for the later game.
 */
public class Draft {
    private static final Logger LOG = Logger.getLogger(Draft.class.getName());
    public static final List<String> cardClasses = HelperFunctions.getClassesInPackage("com.visitor.sets." + HelperFunctions.COLLECTION_SET).stream()
            .filter(name -> !Deck.isGeneratedOnly(name)).collect(Collectors.toUnmodifiableList());

    /** Builds the qualified {@code set.ClassName} draft pool for the given set codes. */
    public static List<String> poolForSets(java.util.Collection<String> sets) {
        java.util.Collection<String> targetSets = (sets == null || sets.isEmpty())
                ? List.of(HelperFunctions.COLLECTION_SET)
                : sets;
        java.util.List<String> pool = new java.util.ArrayList<>();
        for (String setCode : targetSets) {
            if (setCode == null || setCode.isBlank()) continue;
            String normalized = setCode.trim().toLowerCase(java.util.Locale.ROOT);
            for (String name : HelperFunctions.getClassesInPackage("com.visitor.sets." + normalized)) {
                String qualified = normalized + "." + name;
                if (!Deck.isGeneratedOnly(qualified)) {
                    pool.add(qualified);
                }
            }
        }
        return java.util.Collections.unmodifiableList(pool);
    }

    private static final java.util.concurrent.ConcurrentHashMap<List<String>, double[]> NORMALIZED_WEIGHT_CACHE =
            new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Computes deterministic per-card collation weights for {@code pool} so every 2-color hybrid
     * pair present in the pool has identical total pair weight (equal to the smallest hybrid pair
     * size, e.g. 7 in Set 1+2 so Purple/Red's 14 hybrids each weigh 0.5). Mono-color, colorless,
     * and 3+/5-color cards retain weight {@code 1.0}.
     */
    public static double[] normalizedPoolWeights(List<String> pool) {
        List<String> key = List.copyOf(pool);
        return NORMALIZED_WEIGHT_CACHE.computeIfAbsent(key, Draft::computeNormalizedPoolWeights);
    }

    private static double[] computeNormalizedPoolWeights(List<String> pool) {
        double[] weights = new double[pool.size()];
        java.util.Arrays.fill(weights, 1.0);
        if (pool.isEmpty()) return weights;

        Game dummy = new Game(0L);
        try {
            Player owner = new Player(dummy, "CollationProbe", new String[0]);
            Player other = new Player(dummy, "CollationProbe2", new String[0]);
            dummy.addPlayers(owner, other);
            dummy.stopActiveClock();
            owner.clock.interrupt();
            other.clock.interrupt();

            @SuppressWarnings("unchecked")
            java.util.Set<Types.Knowledge>[] cardPairs = new java.util.Set[pool.size()];
            Map<java.util.Set<Types.Knowledge>, Integer> pairCounts = new HashMap<>();

            for (int i = 0; i < pool.size(); i++) {
                Card c = HelperFunctions.createCard(dummy, owner.getId(), pool.get(i));
                if (c == null) continue;
                java.util.EnumSet<Types.Knowledge> colors = java.util.EnumSet.noneOf(Types.Knowledge.class);
                for (Map.Entry<Types.Knowledge, Integer> e : c.knowledge.entrySet()) {
                    if (e.getKey() != Types.Knowledge.NONE && e.getValue() != null && e.getValue() > 0) {
                        colors.add(e.getKey());
                    }
                }
                if (colors.isEmpty() && c.types.contains(Card.CardType.Tome) && c.text != null) {
                    if (c.text.contains("{B}")) colors.add(Types.Knowledge.BLUE);
                    if (c.text.contains("{G}")) colors.add(Types.Knowledge.GREEN);
                    if (c.text.contains("{P}")) colors.add(Types.Knowledge.PURPLE);
                    if (c.text.contains("{R}")) colors.add(Types.Knowledge.RED);
                    if (c.text.contains("{Y}")) colors.add(Types.Knowledge.YELLOW);
                }
                if (colors.size() == 2) {
                    cardPairs[i] = colors;
                    pairCounts.merge(colors, 1, Integer::sum);
                }
            }

            int minPairCount = Integer.MAX_VALUE;
            for (int cnt : pairCounts.values()) {
                if (cnt > 0 && cnt < minPairCount) {
                    minPairCount = cnt;
                }
            }
            if (minPairCount < Integer.MAX_VALUE) {
                for (int i = 0; i < pool.size(); i++) {
                    if (cardPairs[i] != null) {
                        int pairCount = pairCounts.get(cardPairs[i]);
                        weights[i] = (double) minPairCount / pairCount;
                    }
                }
            }
        } finally {
            dummy.close();
        }
        return weights;
    }

    /**
     * Samples {@code count} distinct qualified card class names from {@code pool} without
     * replacement using pair-normalized hybrid collation weights.
     */
    public static List<String> sampleNormalizedPack(
            List<String> pool, int count, java.util.function.DoubleSupplier nextDouble) {
        if (count < 0 || count > pool.size()) {
            throw new IllegalArgumentException("Draft pack size exceeds available unique legal cards: " + count);
        }
        double[] weights = normalizedPoolWeights(pool);
        boolean[] used = new boolean[pool.size()];
        double remainingWeight = 0.0;
        for (double w : weights) {
            remainingWeight += w;
        }
        List<String> picked = new java.util.ArrayList<>(count);
        for (int k = 0; k < count; k++) {
            double r = nextDouble.getAsDouble() * remainingWeight;
            double acc = 0.0;
            int chosen = -1;
            int lastUnused = -1;
            for (int i = 0; i < pool.size(); i++) {
                if (used[i]) continue;
                lastUnused = i;
                acc += weights[i];
                if (acc >= r) {
                    chosen = i;
                    break;
                }
            }
            if (chosen < 0) chosen = lastUnused;
            used[chosen] = true;
            remainingWeight = Math.max(0.0, remainingWeight - weights[chosen]);
            picked.add(pool.get(chosen));
        }
        return picked;
    }

    public transient java.util.Map<UUID, DraftEndpoint> connections;
    public transient java.util.Map<UUID, ArrayBlockingQueue<Object>> responses;
    java.util.Map<UUID, Player> players;
    java.util.Map<UUID, ServerGameMessages.ServerGameMessage> lastMessages;
    java.util.Map<UUID, Arraylist<Card>> possiblePicks;
    java.util.Map<UUID, UUID> pendingPickDecisionIds;
    private final java.util.Map<UUID, java.util.concurrent.ScheduledFuture<?>> pendingPickTimers = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.Map<UUID, Long> pickDeadlineEpochMs = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.Map<UUID, Integer> pickTimeoutSeconds = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.Map<UUID, Boolean> lastPickAutoPicked = new java.util.concurrent.ConcurrentHashMap<>();
    UUID id;
    int picksReceived;
    int roundPickCount;
    int roundsCompleted;
    boolean started;
    private boolean closed;
    private volatile long lastActivityMillis;
    private final DraftAi draftAi;
    private final UUID aiPlayerId;
    private final java.util.concurrent.ExecutorService pickExecutor;
    private final java.util.concurrent.ScheduledExecutorService pickTimerExecutor;
    private final List<String> draftPool;
    private final Types.CardFormat cardFormat;
    private final MatchRng draftRng;
    private volatile java.util.function.LongSupplier clockMillis = System::currentTimeMillis;
    private volatile long fixedPickTimeoutMillisOverride = -1L;

    // Card factories and protobuf legality fields require a Game even before play starts.
    private final Game game = new Game(); //Dummy game

    public static final int TOTAL_ROUNDS = 20;
    public static final int INITIAL_PICK_TIMEOUT_SECONDS = 45;
    public static final int FINAL_PICK_TIMEOUT_SECONDS = 15;

    public Draft(String playerName1, String playerName2) {
        this(playerName1, playerName2, false, Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, MatchRng.randomSeed());
    }

    public Draft(String playerName1, String playerName2, boolean secondPlayerIsAi) {
        this(playerName1, playerName2, secondPlayerIsAi, Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, MatchRng.randomSeed());
    }

    public Draft(String playerName1, String playerName2, boolean secondPlayerIsAi, Types.CardFormat cardFormat) {
        this(playerName1, playerName2, secondPlayerIsAi, cardFormat, MatchRng.randomSeed());
    }

    public Draft(String playerName1, String playerName2, boolean secondPlayerIsAi,
                 Types.CardFormat cardFormat, long rngSeed) {
        this(playerName1, playerName2, secondPlayerIsAi, CardFormatRules.legalSetsFor(cardFormat), rngSeed);
    }

    public Draft(String playerName1, String playerName2, boolean secondPlayerIsAi, java.util.Collection<String> legalSets) {
        this(playerName1, playerName2, secondPlayerIsAi, legalSets, MatchRng.randomSeed());
    }

    public Draft(String playerName1, String playerName2, boolean secondPlayerIsAi,
                 java.util.Collection<String> legalSets, long rngSeed) {
        this.draftRng = new MatchRng(rngSeed);
        id = randomUUID();
        draftPool = poolForSets(legalSets);
        this.cardFormat = (legalSets != null && legalSets.contains(HelperFunctions.SET2_CODE))
                ? Types.CardFormat.CARD_FORMAT_EXPANDED_ALL
                : Types.CardFormat.CARD_FORMAT_SET1_STANDARD;
        players = new java.util.LinkedHashMap<>();
        connections = new java.util.LinkedHashMap<>();
        lastMessages = new java.util.LinkedHashMap<>();
        possiblePicks = new java.util.LinkedHashMap<>();
        pendingPickDecisionIds = new java.util.LinkedHashMap<>();
        responses = new java.util.LinkedHashMap<>();
        started = false;
        closed = false;
        lastActivityMillis = System.currentTimeMillis();
        picksReceived = 0;
        roundPickCount = 0;
        roundsCompleted = 0;


        Player player1 = new Player(game, playerName1, new String[0]);
        Player player2 = new Player(game, playerName2, new String[0]);
        draftAi = secondPlayerIsAi ? new DraftAi() : null;
        aiPlayerId = secondPlayerIsAi ? player2.getId() : null;
        players.put(player1.getId(), player1);
        players.put(player2.getId(), player2);
        responses.put(player1.getId(), new ArrayBlockingQueue<>(1));
        responses.put(player2.getId(), new ArrayBlockingQueue<>(1));
        // Candidate serialization evaluates legality flags against this game.
        game.addPlayers(player1, player2);
        game.stopActiveClock();
        player1.clock.interrupt();
        player2.clock.interrupt();
        this.pickExecutor = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "omen-draft-" + id);
            t.setDaemon(true);
            return t;
        });
        this.pickTimerExecutor = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "omen-draft-timer-" + id);
            t.setDaemon(true);
            return t;
        });
    }

    public long getRngSeed() {
        return draftRng.seed();
    }

    public void setClockMillis(java.util.function.LongSupplier clockMillis) {
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
    }

    /** Overrides per-pick timer duration in milliseconds for deterministic fast tests (<=0 restores 45s->15s). */
    public void setFixedPickTimeoutMillisForTest(long timeoutMillis) {
        this.fixedPickTimeoutMillisOverride = timeoutMillis;
    }

    /** Computes server-authoritative draft pick timeout scaling smoothly from 45s (pick 1) to 15s (pick 40). */
    public static int computePickTimeoutSeconds(int roundZeroBased, int pickInRoundZeroBased) {
        int totalPicks = TOTAL_ROUNDS * 2;
        int pickIndex = Math.max(0, Math.min(totalPicks - 1, roundZeroBased * 2 + pickInRoundZeroBased));
        double fraction = pickIndex / (double) (totalPicks - 1);
        return (int) Math.round(INITIAL_PICK_TIMEOUT_SECONDS
                - (INITIAL_PICK_TIMEOUT_SECONDS - FINAL_PICK_TIMEOUT_SECONDS) * fraction);
    }

    public List<String> getDraftPool() {
        return draftPool;
    }

    /** Serializes inbound draft pick commands on this draft's single daemon thread ({@code D5 / SEC-07}). */
    public void executePick(Runnable task) {
        if (closed || task == null || pickExecutor.isShutdown()) {
            return;
        }
        try {
            pickExecutor.execute(task);
        } catch (java.util.concurrent.RejectedExecutionException ignored) {
            // Draft closed concurrently.
        }
    }

    public void startDraft() {
        started = true;
        touch();
        startDraftRound();
    }

    private void startDraftRound() {
        // New offers are created for both players at the start of every round.
        LOG.fine(() -> "Starting draft round draftId=" + id + " round=" + (roundsCompleted + 1));
        possiblePicks.clear();
        players.keySet().forEach(playerId ->
                possiblePicks.put(playerId, getRandomCards(playerId, 3))
        );
        LOG.fine(() -> "Sending first picks draftId=" + id + " round=" + (roundsCompleted + 1));
        possiblePicks.forEach(this::pick);
    }

    private Arraylist<Card> getRandomCards(UUID playerId, int count) {
        if (count < 0 || count > draftPool.size())
            throw new IllegalArgumentException("Draft pack size exceeds available unique legal cards: " + count);
        Arraylist<Card> cards = new Arraylist<>();
        LOG.finer(() -> "Draft pack selection draftId=" + id + " playerId=" + playerId + " poolSize=" + draftPool.size());
        List<String> chosenClasses = sampleNormalizedPack(draftPool, count, draftRng::nextDouble);
        for (String cls : chosenClasses) {
            cards.add(HelperFunctions.createCard(game, playerId, cls));
        }

        LOG.finer(() -> "Generated draft pack draftId=" + id + " playerId=" + playerId + " classes=" + chosenClasses + " cards=" + cards);
        return cards;
    }

    private void swapPossiblePicks() {
        UUID arbitraryPlayer = possiblePicks.keySet().iterator().next();
        Arraylist<Card> tempCards = possiblePicks.get(arbitraryPlayer);
        java.util.Map<UUID, Arraylist<Card>> tempPossiblePicks = new java.util.LinkedHashMap<>();

        tempPossiblePicks.put(arbitraryPlayer, possiblePicks.get(getOpponentId(arbitraryPlayer)));
        tempPossiblePicks.put(getOpponentId(arbitraryPlayer), tempCards);
        possiblePicks = tempPossiblePicks;
    }

    public void processPicks() {
        // Wait for one validated response per player, then move selected cards
        // from the current offer into the corresponding draft deck.
        responses.forEach((playerId, response) -> {
            UUID pickedCardId = null;
            try {
                pickedCardId = (UUID) response.take();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                LOG.log(SEVERE, "Interrupted waiting for draft pick draftId=" + id + " playerId=" + playerId, e);
            }

            final UUID selectedId = pickedCardId;
            Card pickedCard = possiblePicks.get(playerId).stream()
                    .filter(c -> c.getId().equals(selectedId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Picked card not found: " + selectedId));
            possiblePicks.get(playerId).remove(pickedCard);
            players.get(playerId).deck.putIn(pickedCard);
        });

        roundPickCount++;
        continueDraft();
    }

    private void continueDraft() {
        // The first pick passes leftovers across the table; the second ends the round.
        if (roundPickCount == 1) {
            LOG.fine(() -> "Swapping draft offers and sending second picks draftId=" + id + " round=" + (roundsCompleted + 1));
            swapPossiblePicks();
            possiblePicks.forEach(this::pick);
        } else {
            roundPickCount = 0;
            LOG.fine(() -> "Ending draft round draftId=" + id + " round=" + (roundsCompleted + 1));

            roundsCompleted++;
            if (roundsCompleted < TOTAL_ROUNDS) {
                startDraftRound();
            } else {
                players.keySet().forEach(this::sendCompleted);
            }
        }
    }

    private void pick(UUID playerId, Arraylist<Card> cards) {
        UUID decisionId = draftRng.nextUuid();
        pendingPickDecisionIds.put(playerId, decisionId);
        if (playerId.equals(aiPlayerId)) {
            Card choice = draftAi.choose(cards, players.get(playerId).deck, roundsCompleted);
            draftPick(playerId, choice.getId(), decisionId);
            return;
        }
        int timeoutSec = computePickTimeoutSeconds(roundsCompleted, roundPickCount);
        long timeoutMs = fixedPickTimeoutMillisOverride > 0L
                ? fixedPickTimeoutMillisOverride
                : timeoutSec * 1000L;
        long nowMs = clockMillis.getAsLong();
        long deadlineMs = nowMs + timeoutMs;
        pickTimeoutSeconds.put(playerId, timeoutSec);
        pickDeadlineEpochMs.put(playerId, deadlineMs);

        cancelPickTimer(playerId);
        if (!closed && !pickTimerExecutor.isShutdown()) {
            java.util.concurrent.ScheduledFuture<?> future = pickTimerExecutor.schedule(
                    () -> executePick(() -> autoPickIfPending(playerId, decisionId)),
                    timeoutMs,
                    TimeUnit.MILLISECONDS);
            pendingPickTimers.put(playerId, future);
        }

        ServerGameMessages.PickCard.Builder builder = ServerGameMessages.PickCard.newBuilder()
                .addAllCandidates(cards.transform(c -> c.toCardMessage().build()))
                .setMessageP("Pick a card to draft.")
                .setDraft(toDraftState(playerId, false))
                .setDecisionId(decisionId.toString());
        send(playerId, ServerGameMessages.ServerGameMessage.newBuilder().setPickCard(builder));
    }

    /** Deterministic MatchRng auto-pick invoked when a human player's pick timer expires. */
    synchronized void autoPickIfPending(UUID playerId, UUID expectedDecisionId) {
        if (closed || !started || roundsCompleted >= TOTAL_ROUNDS) {
            return;
        }
        UUID currentDecision = pendingPickDecisionIds.get(playerId);
        if (currentDecision == null || !currentDecision.equals(expectedDecisionId)) {
            return;
        }
        Arraylist<Card> candidates = possiblePicks.get(playerId);
        if (candidates == null || candidates.isEmpty()) {
            return;
        }
        Card chosen = candidates.get(draftRng.nextInt(candidates.size()));
        lastPickAutoPicked.put(playerId, Boolean.TRUE);
        LOG.info(() -> "Draft pick timer expired; deterministic MatchRng auto-pick draftId=" + id
                + " playerId=" + playerId + " card=" + chosen.name);
        draftPickInternal(playerId, chosen.getId(), expectedDecisionId, true);
    }

    private void cancelPickTimer(UUID playerId) {
        java.util.concurrent.ScheduledFuture<?> prev = pendingPickTimers.remove(playerId);
        if (prev != null) {
            prev.cancel(false);
        }
    }

    private void sendCompleted(UUID playerId) {
        cancelPickTimer(playerId);
        pendingPickDecisionIds.remove(playerId);
        pickDeadlineEpochMs.remove(playerId);
        ServerGameMessages.PickCard.Builder builder = ServerGameMessages.PickCard.newBuilder()
                .setMessageP("Draft Completed.").setDraft(toDraftState(playerId, true));
        send(playerId, ServerGameMessages.ServerGameMessage.newBuilder().setPickCard(builder));
    }

    private void send(UUID playerId, ServerGameMessages.ServerGameMessage.Builder builder) {
        try {
            setLastMessage(playerId, builder.build());
            DraftEndpoint e = connections.get(playerId);
            if (e != null) {
                e.send(builder);
            } else {
                LOG.warning(() -> "Draft connection not found draftId=" + id + " playerId=" + playerId);
            }
        } catch (IOException | EncodeException ex) {
            LOG.log(SEVERE, "Failed to send draft message draftId=" + id + " playerId=" + playerId, ex);
        }
    }

    /**
     * Connection Methods
     * To deal with client connections
     */
    public synchronized void addConnection(UUID playerId, DraftEndpoint connection) {
        if (closed) {
            if (connection != null) connection.close();
            return;
        }
        touch();
        DraftEndpoint previous = connections.get(playerId);
        connections.put(playerId, connection);
        if (previous != null && previous != connection) {
            previous.closeReplaced();
        }
        if (!started && (connections.keySet().size() > 1
                || (aiPlayerId != null && connections.containsKey(getOpponentId(aiPlayerId))))) {
            startDraft();
        }
    }

    public synchronized void removeConnection(UUID playerId, DraftEndpoint connection) {
        connections.remove(playerId, connection);
    }

    public synchronized boolean hasAnyConnectedHuman() {
        for (UUID seatId : connections.keySet()) {
            if (aiPlayerId == null || !aiPlayerId.equals(seatId)) {
                return true;
            }
        }
        return false;
    }

    public void touch() {
        lastActivityMillis = clockMillis.getAsLong();
    }

    public void touch(long nowMillis) {
        lastActivityMillis = nowMillis;
    }

    public long getLastActivityMillis() {
        return lastActivityMillis;
    }

    public synchronized boolean isClosed() {
        return closed;
    }

    public boolean hasHumanPlayer(String username) {
        if (username == null) return false;
        for (Player p : players.values()) {
            if ((aiPlayerId == null || !aiPlayerId.equals(p.getId())) && username.equals(p.username)) {
                return true;
            }
        }
        return false;
    }

    public List<String> getHumanPlayerNames() {
        List<String> names = new java.util.ArrayList<>();
        for (Player p : players.values()) {
            if (aiPlayerId == null || !aiPlayerId.equals(p.getId())) {
                names.add(p.username);
            }
        }
        return names;
    }

    public UUID getHumanPlayerId(String username) {
        if (username == null) return null;
        for (Player p : players.values()) {
            if ((aiPlayerId == null || !aiPlayerId.equals(p.getId())) && username.equals(p.username)) {
                return p.getId();
            }
        }
        return null;
    }

    /** Releases connections, buffered state, timers, and the dummy match executor for deterministic eviction. */
    public synchronized void close() {
        if (closed) return;
        closed = true;
        for (java.util.concurrent.ScheduledFuture<?> f : pendingPickTimers.values()) {
            if (f != null) f.cancel(false);
        }
        pendingPickTimers.clear();
        pickDeadlineEpochMs.clear();
        pickTimeoutSeconds.clear();
        lastPickAutoPicked.clear();
        pickTimerExecutor.shutdownNow();
        pickExecutor.shutdownNow();
        for (DraftEndpoint endpoint : new java.util.ArrayList<>(connections.values())) {
            if (endpoint != null) {
                endpoint.closeForShutdown();
            }
        }
        connections.clear();
        possiblePicks.clear();
        pendingPickDecisionIds.clear();
        lastMessages.clear();
        responses.clear();
        game.close();
    }

    public boolean awaitExecutorTermination(long timeout, TimeUnit unit) throws InterruptedException {
        boolean gameDone = game.awaitExecutorTermination(timeout, unit);
        boolean pickDone = pickExecutor.awaitTermination(timeout, unit);
        boolean timerDone = pickTimerExecutor.awaitTermination(timeout, unit);
        return gameDone && pickDone && timerDone;
    }

    public void setLastMessage(UUID playerId, ServerGameMessages.ServerGameMessage lastMessage) {
        lastMessages.put(playerId, lastMessage);
    }

    public ServerGameMessages.ServerGameMessage getLastMessage(UUID playerId) {
        ServerGameMessages.ServerGameMessage msg = lastMessages.get(playerId);
        if (msg != null && msg.hasPickCard() && !msg.getPickCard().getDraft().getCompleted()) {
            Long deadline = pickDeadlineEpochMs.get(playerId);
            if (deadline != null && deadline > 0L) {
                int remainingSec = (int) Math.max(0L, (deadline - clockMillis.getAsLong() + 999L) / 1000L);
                ServerGameMessages.PickCard.Builder pc = msg.getPickCard().toBuilder();
                pc.setDraft(pc.getDraft().toBuilder()
                        .setPickDeadlineEpochMs(deadline)
                        .setPickRemainingSeconds(remainingSec));
                return msg.toBuilder().setPickCard(pc).build();
            }
        }
        return msg;
    }

    public UUID getId() {
        return id;
    }

    /** True only for a participant whose seat was created with this draft. */
    public boolean isPlayer(UUID playerId) {
        return players.containsKey(playerId);
    }

    public boolean isAiDraft() {
        return aiPlayerId != null;
    }

    public boolean isCompleted() {
        return roundsCompleted >= TOTAL_ROUNDS;
    }

    public String[] getDecklist(String playerName) {
        UUID playerId = getPlayerId(playerName);
        if (playerId == null) throw new IllegalArgumentException("Unknown draft player");
        return players.get(playerId).deck.toDeckList().toArray(new String[0]);
    }

    /** Validate a built deck against this player's drafted pool. */
    public String[] buildDecklist(String playerName, String[] selection) {
        touch();
        String[] pool = getDecklist(playerName);
        if (selection == null) throw new IllegalArgumentException("Draft deck selection is missing");
        Map<String, Integer> available = new HashMap<>();
        for (String line : pool) {
            String[] parts = line.split(";", 2);
            available.put(parts[1], Integer.parseInt(parts[0]));
        }
        Map<String, Integer> chosen = new HashMap<>();
        int count = 0;
        for (String line : selection) {
            String[] parts = line.split(";", 2);
            if (parts.length != 2) throw new IllegalArgumentException("Malformed draft deck entry");
            int quantity;
            try { quantity = Integer.parseInt(parts[0]); }
            catch (NumberFormatException e) { throw new IllegalArgumentException("Malformed draft deck quantity", e); }
            com.visitor.card.CardVariantRegistry.ParsedDeckCardToken parsed =
                    com.visitor.card.CardVariantRegistry.parseDeckCardToken(parts[1]);
            String canonicalKey = parsed.rawCardName.trim();
            if (quantity < 1 || !available.containsKey(canonicalKey))
                throw new IllegalArgumentException("Card is not in the drafted pool");
            chosen.merge(canonicalKey, quantity, Integer::sum);
            if (chosen.get(canonicalKey) > available.get(canonicalKey))
                throw new IllegalArgumentException("Too many copies of a drafted card");
            count += quantity;
        }
        if (count < 30 || count > 40)
            throw new IllegalArgumentException("Draft deck must contain 30 to 40 cards");
        return chosen.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(entry -> entry.getValue() + ";" + entry.getKey()).toArray(String[]::new);
    }

    public String[] getAiDecklist() {
        if (aiPlayerId == null) throw new IllegalStateException("Draft has no AI player");
        Deck aiDeck = players.get(aiPlayerId).deck;
        if (draftAi != null && aiDeck.size() >= DraftAi.MIN_DRAFT_DECK_SIZE) {
            return draftAi.buildDecklist(aiDeck);
        }
        return aiDeck.toDeckList().toArray(new String[0]);
    }

    public DraftAi getDraftAi() {
        return draftAi;
    }

    public UUID getOpponentId(UUID playerId) {
        for (UUID id : players.keySet()) {
            if (!id.equals(playerId)) {
                return id;
            }
        }
        return null;
    }

    public Types.CardFormat getCardFormat() {
        return cardFormat;
    }

    public Types.DraftState.Builder toDraftState(UUID playerId, boolean completed) {
        Types.DraftState.Builder b =
                Types.DraftState.newBuilder()
                        .setId(id.toString())
                        .setPlayerId(playerId.toString())
                        .addAllDecklist(players.get(playerId).deck.toDeckList())
                        .setCompleted(completed)
                        .setRoundNumber(Math.min(TOTAL_ROUNDS, roundsCompleted + 1))
                        .setPickInRound(roundPickCount + 1)
                        .setCardFormat(cardFormat);
        if (!completed) {
            Long deadline = pickDeadlineEpochMs.get(playerId);
            Integer timeoutSec = pickTimeoutSeconds.get(playerId);
            if (deadline != null && deadline > 0L) {
                int remainingSec = (int) Math.max(0L, (deadline - clockMillis.getAsLong() + 999L) / 1000L);
                b.setPickDeadlineEpochMs(deadline);
                b.setPickRemainingSeconds(remainingSec);
            }
            if (timeoutSec != null && timeoutSec > 0) {
                b.setPickTimeoutSeconds(timeoutSec);
            }
        }
        Boolean autoPicked = lastPickAutoPicked.get(playerId);
        if (Boolean.TRUE.equals(autoPicked)) {
            b.setAutoPicked(true);
        }
        return b;
    }

    public Types.DraftState.Builder toDraftState(String playerName, boolean completed) {
        return toDraftState(getPlayerId(playerName), completed);
    }

    private UUID getPlayerId(String playerName) {
        for (Player p : players.values()) {
            if (p.username.equals(playerName)) {
                return p.getId();
            }
        }
        return null;
    }

    public synchronized void draftPick(UUID playerId, UUID cardId, UUID decisionId) {
        draftPickInternal(playerId, cardId, decisionId, false);
    }

    private synchronized void draftPickInternal(UUID playerId, UUID cardId, UUID decisionId, boolean isAutoPick) {
        if (closed || !started || roundsCompleted >= TOTAL_ROUNDS || cardId == null || decisionId == null) return;
        touch();
        UUID expectedDecisionId = pendingPickDecisionIds.get(playerId);
        if (expectedDecisionId == null || !expectedDecisionId.equals(decisionId)) return;
        Arraylist<Card> candidates = possiblePicks.get(playerId);
        ArrayBlockingQueue<Object> response = responses.get(playerId);
        if (candidates == null || response == null) return;
        boolean offered = candidates.stream().anyMatch(card -> card.getId().equals(cardId));
        if (!offered || !response.offer(cardId)) return;
        cancelPickTimer(playerId);
        pendingPickDecisionIds.remove(playerId);
        if (!isAutoPick) {
            lastPickAutoPicked.put(playerId, Boolean.FALSE);
        }
        picksReceived++;
        if (picksReceived == 2) {
            picksReceived = 0;
            processPicks();
        }
    }
}
