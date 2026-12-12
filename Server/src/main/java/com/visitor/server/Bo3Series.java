package com.visitor.server;

import com.visitor.game.Bo3SideboardValidator;
import com.visitor.protocol.Types;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ScheduledFuture;

/**
 * Server-authoritative state machine for a Best-of-3 match series ({@code OMEN-BO3-001}).
 *
 * <p>Enforces:
 * <ul>
 *   <li>{@code BO3-1A}: immutable registered main+sideboard pool with combined <=3 copy limit (Constructed).</li>
 *   <li>{@code BO3-2}: deterministic next-game starting player = loser of the immediately preceding game.</li>
 *   <li>{@code BO3-3A}: between-game asymmetric swaps (main >=45, sideboard <=15, exact pool union),
 *       120s timer expiry auto-lock, post-ready lock immutability, and auto-revert to registered decks at match end.</li>
 *   <li>{@code BO3-4A}: Draft Bo3 using the immutable 40-card drafted pool (main 30–40, remaining drafted cards
 *       as sideboard), asymmetric swaps, 120s timer, and auto-revert at match end.</li>
 * </ul>
 */
public final class Bo3Series {

    public static final long DEFAULT_SIDEBOARD_DURATION_MS = 120_000L;
    public static final int WINS_TO_TAKE_SERIES = 2;

    public static final class SeatState {
        public final UUID seatId;
        public final UUID sessionId;
        public final String username;
        public final boolean ai;
        public final UUID runId;
        public final List<String> registeredMainDeck;
        public final List<String> registeredSideboard;
        public final Map<String, Integer> registeredPool;

        private List<String> currentMainDeck;
        private List<String> currentSideboard;
        private int gameWins;
        private boolean ready;

        SeatState(UUID seatId,
                  UUID sessionId,
                  String username,
                  boolean ai,
                  UUID runId,
                  Bo3SideboardValidator.ValidatedDeckConfig registeredConfig) {
            this.seatId = Objects.requireNonNull(seatId, "seatId");
            this.sessionId = sessionId;
            this.username = username == null ? "" : username;
            this.ai = ai;
            this.runId = runId;
            this.registeredMainDeck = registeredConfig.mainDeck;
            this.registeredSideboard = registeredConfig.sideboard;
            this.registeredPool = registeredConfig.combinedPool;
            this.currentMainDeck = registeredConfig.mainDeck;
            this.currentSideboard = registeredConfig.sideboard;
            this.gameWins = 0;
            this.ready = false;
        }

        public List<String> getCurrentMainDeck() {
            return currentMainDeck;
        }

        public List<String> getCurrentSideboard() {
            return currentSideboard;
        }

        public String[] getCurrentMainDeckArray() {
            return currentMainDeck.toArray(new String[0]);
        }

        public String[] getCurrentSideboardArray() {
            return currentSideboard.toArray(new String[0]);
        }

        public int getGameWins() {
            return gameWins;
        }

        public boolean isReady() {
            return ready;
        }
    }

    public static final class SubmissionResult {
        public final boolean accepted;
        public final String errorMessage;
        public final boolean bothReady;

        SubmissionResult(boolean accepted, String errorMessage, boolean bothReady) {
            this.accepted = accepted;
            this.errorMessage = errorMessage == null ? "" : errorMessage;
            this.bothReady = bothReady;
        }
    }

    public final UUID seriesId;
    public final Types.GameType seriesType;
    public final boolean isDraft;
    public final boolean isAiSeries;
    public final SeatState seat1;
    public final SeatState seat2;
    public final long startedAtEpochMs;

    private Types.SeriesPhase phase = Types.SeriesPhase.SERIES_PHASE_PLAYING;
    private int currentGameNumber = 1;
    private UUID currentGameMatchId;
    private long currentGameStartedAtEpochMs;
    private final List<UUID> gameMatchIds = new java.util.ArrayList<>();
    private UUID nextStartingPlayerId;
    private UUID seriesWinnerSeatId;
    private long sideboardDeadlineEpochMs;
    private ScheduledFuture<?> sideboardTimerFuture;
    private final Map<UUID, GameEndpointInterface> connections = new LinkedHashMap<>();
    private final Map<UUID, GameEndpointInterface> spectatorConnections = new LinkedHashMap<>();
    private final Map<UUID, Types.GameStateP> lastSnapshots = new LinkedHashMap<>();
    private boolean revertedToRegistered;

    public Bo3Series(UUID seriesId,
                     Types.GameType seriesType,
                     boolean isDraft,
                     SeatState seat1,
                     SeatState seat2,
                     long startedAtEpochMs) {
        this.seriesId = Objects.requireNonNull(seriesId, "seriesId");
        this.seriesType = Objects.requireNonNull(seriesType, "seriesType");
        this.isDraft = isDraft;
        this.seat1 = Objects.requireNonNull(seat1, "seat1");
        this.seat2 = Objects.requireNonNull(seat2, "seat2");
        this.isAiSeries = seat1.ai || seat2.ai;
        this.startedAtEpochMs = startedAtEpochMs;
        this.currentGameMatchId = UUID.randomUUID();
        this.currentGameStartedAtEpochMs = startedAtEpochMs;
        this.gameMatchIds.add(this.currentGameMatchId);
    }

    public static boolean isBo3GameType(Types.GameType type) {
        return type == Types.GameType.BO3_CONSTRUCTED
                || type == Types.GameType.AI_BO3_CONSTRUCTED
                || type == Types.GameType.P2_BO3_DRAFT_GAME
                || type == Types.GameType.AI_BO3_DRAFT_GAME;
    }

    public static boolean isBo3PvpGameType(Types.GameType type) {
        return type == Types.GameType.BO3_CONSTRUCTED
                || type == Types.GameType.P2_BO3_DRAFT_GAME;
    }

    public static boolean isBo3AiGameType(Types.GameType type) {
        return type == Types.GameType.AI_BO3_CONSTRUCTED
                || type == Types.GameType.AI_BO3_DRAFT_GAME;
    }

    public SeatState getSeat(UUID seatId) {
        if (seatId == null) return null;
        if (seat1.seatId.equals(seatId)) return seat1;
        if (seat2.seatId.equals(seatId)) return seat2;
        return null;
    }

    public SeatState getOpponent(UUID seatId) {
        if (seatId == null) return null;
        if (seat1.seatId.equals(seatId)) return seat2;
        if (seat2.seatId.equals(seatId)) return seat1;
        return null;
    }

    public boolean hasSeat(UUID seatId) {
        return getSeat(seatId) != null;
    }

    public UUID getSeatIdForSession(UUID sessionId) {
        if (sessionId == null) return null;
        if (sessionId.equals(seat1.sessionId)) return seat1.seatId;
        if (sessionId.equals(seat2.sessionId)) return seat2.seatId;
        return null;
    }

    public boolean ownsSession(UUID sessionId) {
        return getSeatIdForSession(sessionId) != null;
    }

    public UUID getAiSeatId() {
        if (seat1.ai) return seat1.seatId;
        if (seat2.ai) return seat2.seatId;
        return null;
    }

    public synchronized Types.SeriesPhase getPhase() {
        return phase;
    }

    public synchronized boolean isPlaying() {
        return phase == Types.SeriesPhase.SERIES_PHASE_PLAYING;
    }

    public synchronized boolean isSideboarding() {
        return phase == Types.SeriesPhase.SERIES_PHASE_SIDEBOARDING;
    }

    public synchronized boolean isCompleted() {
        return phase == Types.SeriesPhase.SERIES_PHASE_COMPLETED;
    }

    public synchronized int getCurrentGameNumber() {
        return currentGameNumber;
    }

    public synchronized UUID getCurrentGameMatchId() {
        return currentGameMatchId;
    }

    public synchronized long getCurrentGameStartedAtEpochMs() {
        return currentGameStartedAtEpochMs;
    }

    public synchronized List<UUID> getGameMatchIds() {
        return Collections.unmodifiableList(new java.util.ArrayList<>(gameMatchIds));
    }

    public synchronized UUID getNextStartingPlayerId() {
        return nextStartingPlayerId;
    }

    public synchronized UUID getSeriesWinnerSeatId() {
        return seriesWinnerSeatId;
    }

    public synchronized long getSideboardDeadlineEpochMs() {
        return sideboardDeadlineEpochMs;
    }

    public synchronized boolean isRevertedToRegistered() {
        return revertedToRegistered;
    }

    public synchronized void setConnection(UUID seatId, GameEndpointInterface endpoint) {
        if (seatId == null || endpoint == null || !hasSeat(seatId)) return;
        GameEndpointInterface previous = connections.get(seatId);
        connections.put(seatId, endpoint);
        if (previous != null && previous != endpoint) {
            previous.closeReplaced();
        }
    }

    public synchronized GameEndpointInterface getConnection(UUID seatId) {
        return seatId == null ? null : connections.get(seatId);
    }

    public UUID getOpponentSeatId(UUID seatId) {
        SeatState opp = getOpponent(seatId);
        return opp == null ? null : opp.seatId;
    }

    public synchronized void removeConnection(UUID seatId, GameEndpointInterface expected) {
        if (seatId != null) {
            connections.remove(seatId, expected);
        }
    }

    public synchronized void captureConnections(Map<UUID, GameEndpointInterface> liveConnections) {
        if (liveConnections == null) return;
        for (Map.Entry<UUID, GameEndpointInterface> entry : liveConnections.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null && hasSeat(entry.getKey())) {
                connections.put(entry.getKey(), entry.getValue());
            }
        }
    }

    public synchronized Map<UUID, GameEndpointInterface> snapshotConnections() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(connections));
    }

    public synchronized void clearConnections() {
        connections.clear();
    }

    public synchronized void addSpectatorConnection(UUID spectatorSessionId, GameEndpointInterface endpoint) {
        if (spectatorSessionId == null || endpoint == null) return;
        GameEndpointInterface previous = spectatorConnections.put(spectatorSessionId, endpoint);
        if (previous != null && previous != endpoint) {
            previous.closeReplaced();
        }
    }

    public synchronized void removeSpectatorConnection(UUID spectatorSessionId, GameEndpointInterface expected) {
        if (spectatorSessionId == null) return;
        if (expected == null) {
            spectatorConnections.remove(spectatorSessionId);
        } else {
            spectatorConnections.remove(spectatorSessionId, expected);
        }
    }

    public synchronized void captureSpectatorConnections(Map<UUID, GameEndpointInterface> liveSpectators) {
        if (liveSpectators == null) return;
        for (Map.Entry<UUID, GameEndpointInterface> entry : liveSpectators.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                spectatorConnections.put(entry.getKey(), entry.getValue());
            }
        }
    }

    public synchronized Map<UUID, GameEndpointInterface> snapshotSpectatorConnections() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(spectatorConnections));
    }

    public synchronized void clearSpectatorConnections() {
        spectatorConnections.clear();
    }

    public synchronized int getSpectatorCount() {
        return spectatorConnections.size();
    }

    /** Public-only series metadata for spectators (seat1=player, seat2=opponent, zero deck info). */
    public synchronized Types.SeriesStateP toSpectatorSeriesStateProto() {
        return toSeriesStateProto(seat1.seatId);
    }

    /** Minimal redacted placeholder snapshot used when a spectator joins during between-game sideboarding. */
    public synchronized Types.GameStateP toSpectatorPlaceholderGameState() {
        return Types.GameStateP.newBuilder()
                .setId(seriesId.toString())
                .setPhase(Types.Phase.NOPHASE)
                .setPlayer(Types.Player.newBuilder()
                        .setId(seat1.seatId.toString())
                        .setUsername(seat1.username))
                .setOpponent(Types.Player.newBuilder()
                        .setId(seat2.seatId.toString())
                        .setUsername(seat2.username))
                .build();
    }

    public synchronized void recordLastSnapshot(UUID seatId, Types.GameStateP state) {
        if (seatId != null && state != null) {
            lastSnapshots.put(seatId, state);
        }
    }

    public synchronized Types.GameStateP getLastSnapshot(UUID seatId) {
        return lastSnapshots.get(seatId);
    }

    public synchronized void setSideboardTimerFuture(ScheduledFuture<?> future, long deadlineEpochMs) {
        cancelSideboardTimer();
        this.sideboardTimerFuture = future;
        this.sideboardDeadlineEpochMs = deadlineEpochMs;
    }

    public synchronized void cancelSideboardTimer() {
        if (sideboardTimerFuture != null) {
            sideboardTimerFuture.cancel(false);
            sideboardTimerFuture = null;
        }
    }

    /**
     * Records the winner of the just-finished game.
     *
     * @return {@code true} if the Bo3 series is now complete (winner reached 2 game wins),
     *         or {@code false} if the series transitions into between-game sideboarding.
     */
    public synchronized boolean recordGameOutcome(UUID gameWinnerSeatId) {
        if (phase == Types.SeriesPhase.SERIES_PHASE_COMPLETED) {
            return true;
        }
        SeatState winner = getSeat(gameWinnerSeatId);
        SeatState loser = getOpponent(gameWinnerSeatId);
        if (winner == null || loser == null) {
            throw new IllegalArgumentException("Unknown game winner seat: " + gameWinnerSeatId);
        }
        winner.gameWins++;
        // BO3-2: Loser of the previous game automatically plays first in the next game.
        this.nextStartingPlayerId = loser.seatId;

        if (winner.gameWins >= WINS_TO_TAKE_SERIES) {
            this.seriesWinnerSeatId = winner.seatId;
            this.phase = Types.SeriesPhase.SERIES_PHASE_COMPLETED;
            cancelSideboardTimer();
            revertDecksToRegistered();
            return true;
        }

        this.phase = Types.SeriesPhase.SERIES_PHASE_SIDEBOARDING;
        seat1.ready = false;
        seat2.ready = false;
        return false;
    }

    /** Immediately forfeits the entire Bo3 series for {@code forfeitingSeatId} and reverts decks. */
    public synchronized boolean forfeitSeries(UUID forfeitingSeatId) {
        if (phase == Types.SeriesPhase.SERIES_PHASE_COMPLETED) {
            return false;
        }
        SeatState forfeiter = getSeat(forfeitingSeatId);
        SeatState opponent = getOpponent(forfeitingSeatId);
        if (forfeiter == null || opponent == null) {
            return false;
        }
        this.seriesWinnerSeatId = opponent.seatId;
        this.phase = Types.SeriesPhase.SERIES_PHASE_COMPLETED;
        cancelSideboardTimer();
        revertDecksToRegistered();
        return true;
    }

    /** Auto-reverts both seats' active decks back to their registered original Main + Sideboard (BO3-3A / BO3-4A). */
    public synchronized void revertDecksToRegistered() {
        seat1.currentMainDeck = seat1.registeredMainDeck;
        seat1.currentSideboard = seat1.registeredSideboard;
        seat1.ready = false;
        seat2.currentMainDeck = seat2.registeredMainDeck;
        seat2.currentSideboard = seat2.registeredSideboard;
        seat2.ready = false;
        revertedToRegistered = true;
    }

    /** Validates and applies a player's between-game sideboard submission (BO3-3A / BO3-4A). */
    public synchronized SubmissionResult submitSideboard(UUID seatId,
                                                         List<String> submittedMain,
                                                         List<String> submittedSideboard,
                                                         boolean ready) {
        SeatState seat = getSeat(seatId);
        if (seat == null) {
            return new SubmissionResult(false, "Unknown series participant.", false);
        }
        if (phase != Types.SeriesPhase.SERIES_PHASE_SIDEBOARDING) {
            return new SubmissionResult(false, "Sideboarding is not currently active.", false);
        }
        if (seat.ready) {
            return new SubmissionResult(false, "Sideboard is already locked in for the next game.", false);
        }
        Bo3SideboardValidator.ValidatedDeckConfig validated;
        try {
            validated = Bo3SideboardValidator.validateBetweenGameSubmission(
                    seat.registeredPool, isDraft, submittedMain, submittedSideboard);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return new SubmissionResult(false, ex.getMessage(), false);
        }
        seat.currentMainDeck = validated.mainDeck;
        seat.currentSideboard = validated.sideboard;
        if (ready) {
            seat.ready = true;
        }
        boolean bothReady = seat1.ready && seat2.ready;
        if (bothReady) {
            cancelSideboardTimer();
        }
        return new SubmissionResult(true, "", bothReady);
    }

    /**
     * Handles 120-second sideboard timer expiry cleanly: locks any unready seat's latest valid
     * configuration (falling back to registered original deck if needed).
     *
     * @return {@code true} if the series should immediately transition to {@code expectedNextGameNumber}.
     */
    public synchronized boolean handleSideboardTimeout(int expectedNextGameNumber) {
        if (phase != Types.SeriesPhase.SERIES_PHASE_SIDEBOARDING
                || (currentGameNumber + 1) != expectedNextGameNumber) {
            return false;
        }
        ensureValidLockedConfig(seat1);
        ensureValidLockedConfig(seat2);
        this.sideboardTimerFuture = null;
        return true;
    }

    private void ensureValidLockedConfig(SeatState seat) {
        if (seat.ready) {
            return;
        }
        try {
            Bo3SideboardValidator.ValidatedDeckConfig verified = Bo3SideboardValidator.validateBetweenGameSubmission(
                    seat.registeredPool, isDraft, seat.currentMainDeck, seat.currentSideboard);
            seat.currentMainDeck = verified.mainDeck;
            seat.currentSideboard = verified.sideboard;
        } catch (RuntimeException ex) {
            seat.currentMainDeck = seat.registeredMainDeck;
            seat.currentSideboard = seat.registeredSideboard;
        }
        seat.ready = true;
    }

    /** Transitions from {@code SERIES_PHASE_SIDEBOARDING} into the next live game. */
    public synchronized int beginNextGame() {
        return beginNextGame(System.currentTimeMillis());
    }

    /** Transitions from {@code SERIES_PHASE_SIDEBOARDING} into the next live game with explicit clock timestamp. */
    public synchronized int beginNextGame(long nowEpochMs) {
        cancelSideboardTimer();
        this.currentGameNumber++;
        this.currentGameMatchId = UUID.randomUUID();
        this.currentGameStartedAtEpochMs = nowEpochMs;
        this.gameMatchIds.add(this.currentGameMatchId);
        this.phase = Types.SeriesPhase.SERIES_PHASE_PLAYING;
        this.sideboardDeadlineEpochMs = 0L;
        seat1.ready = false;
        seat2.ready = false;
        return this.currentGameNumber;
    }

    public synchronized Types.SeriesStateP toSeriesStateProto(UUID perspectiveSeatId) {
        SeatState self = getSeat(perspectiveSeatId);
        SeatState opp = getOpponent(perspectiveSeatId);
        if (self == null || opp == null) {
            self = seat1;
            opp = seat2;
        }
        boolean complete = (phase == Types.SeriesPhase.SERIES_PHASE_COMPLETED);
        boolean selfWonSeries = complete && self.seatId.equals(seriesWinnerSeatId);
        return Types.SeriesStateP.newBuilder()
                .setSeriesId(seriesId.toString())
                .setSeriesType(seriesType)
                .setBestOf(3)
                .setCurrentGameNumber(currentGameNumber)
                .setPlayerWins(self.gameWins)
                .setOpponentWins(opp.gameWins)
                .setPhase(phase)
                .setNextStartingPlayerId(nextStartingPlayerId != null ? nextStartingPlayerId.toString() : "")
                .setSeriesComplete(complete)
                .setSeriesWin(selfWonSeries)
                .build();
    }

    public synchronized Types.SideboardStateP toSideboardStateProto(UUID perspectiveSeatId,
                                                                    long nowEpochMs,
                                                                    boolean rejected,
                                                                    String errorMessage) {
        SeatState self = getSeat(perspectiveSeatId);
        SeatState opp = getOpponent(perspectiveSeatId);
        if (self == null || opp == null) {
            throw new IllegalArgumentException("Unknown sideboard perspective seat: " + perspectiveSeatId);
        }
        int remainingSec = sideboardDeadlineEpochMs <= 0L
                ? 0
                : (int) Math.max(0L, (sideboardDeadlineEpochMs - nowEpochMs + 999L) / 1000L);
        return Types.SideboardStateP.newBuilder()
                .setSeriesId(seriesId.toString())
                .setNextGameNumber(currentGameNumber + 1)
                .setPlayerWins(self.gameWins)
                .setOpponentWins(opp.gameWins)
                .addAllCurrentMainDeck(self.currentMainDeck)
                .addAllCurrentSideboard(self.currentSideboard)
                .addAllRegisteredMainDeck(self.registeredMainDeck)
                .addAllRegisteredSideboard(self.registeredSideboard)
                .setMinMainDeckSize(isDraft ? Bo3SideboardValidator.DRAFT_MIN_MAIN : Bo3SideboardValidator.CONSTRUCTED_MIN_MAIN)
                .setMaxMainDeckSize(isDraft ? Bo3SideboardValidator.DRAFT_MAX_MAIN : 0)
                .setMaxSideboardSize(isDraft ? Bo3SideboardValidator.DRAFT_MAX_SIDEBOARD : Bo3SideboardValidator.CONSTRUCTED_MAX_SIDEBOARD)
                .setMaxCopiesPerCard(isDraft ? 0 : Bo3SideboardValidator.CONSTRUCTED_MAX_COPIES)
                .setIsDraft(isDraft)
                .setDeadlineEpochMs(sideboardDeadlineEpochMs)
                .setRemainingSeconds(remainingSec)
                .setPlayerReady(self.ready)
                .setOpponentReady(opp.ready)
                .setYouPlayFirstNext(self.seatId.equals(nextStartingPlayerId))
                .setErrorMessage(errorMessage == null ? "" : errorMessage)
                .setRejected(rejected)
                .build();
    }
}
