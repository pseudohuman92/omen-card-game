package com.visitor.server;

import com.visitor.game.AiPlayer;
import com.visitor.game.Bo3SideboardValidator;
import com.visitor.game.Deck;
import com.visitor.game.Draft;
import com.visitor.game.EmoteRegistry;
import com.visitor.game.Player;
import com.visitor.game.IllegalGameActionException;
import com.visitor.game.parts.Game;
import com.visitor.game.tutorial.TutorialScenarioCatalog;
import com.visitor.game.tutorial.TutorialSession;
import com.visitor.game.tutorial.TutorialStepGuard;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.persistence.AsyncMatchLogWriter;
import com.visitor.persistence.MatchRankDeltaRecord;
import com.visitor.persistence.MatchSummaryRecord;
import com.visitor.persistence.PersistenceConfig;
import com.visitor.persistence.PersistenceFactory;
import com.visitor.persistence.PersistenceProvider;
import com.visitor.persistence.PlayerProfileRecord;
import com.visitor.persistence.PlayerRankRecord;
import com.visitor.persistence.SavedDeckRecord;
import com.visitor.persistence.TournamentRunRecord;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ClientGameMessages.TutorialControl;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.ServerGameMessages.TutorialStateUpdate;
import com.visitor.protocol.ServerMessages;
import com.visitor.protocol.ServerMessages.LoginResponse;
import com.visitor.protocol.ServerMessages.NewGame;
import com.visitor.protocol.ServerMessages.ServerMessage;
import com.visitor.protocol.Types;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;

import javax.websocket.EncodeException;
import javax.websocket.Session;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;
import java.util.logging.Logger;

import static com.visitor.game.IllegalGameActionException.parseId;

import static com.visitor.protocol.Types.GameType.AI_BO1_CONSTRUCTED;
import static com.visitor.protocol.Types.GameType.AI_VS_AI;
import static com.visitor.protocol.Types.GameType.TUTORIAL;
import static java.util.logging.Level.SEVERE;

/**
 * Coordinates profile connections, matchmaking queues, drafts, and live matches. WebSocket
 * endpoints decode packets; this class routes each match command to that match's owner thread.
 * The maps identify sessions, while legality and state mutation remain inside Game.
 */
public class GameServer {

    private static final Logger LOG = Logger.getLogger(GameServer.class.getName());
    public static final long DEFAULT_DRAFT_TTL_MILLIS = 30L * 60L * 1000L;
    public static final long DEFAULT_TUTORIAL_TTL_MILLIS = 15L * 60L * 1000L;
    public static final long DEFAULT_SHUTDOWN_TIMEOUT_MILLIS = 5_000L;
    public static final int MAX_SPECTATORS_PER_MATCH = 32;

    public static final class GameMetadata {
        public final Types.GameType gameType;
        public final java.util.Map<UUID, UUID> seatOwners;
        public final UUID spectatorOwnerSessionId;
        public final java.util.Map<UUID, UUID> seatRunIds;
        public final boolean privateMatch;
        public final boolean allowSpectators;
        public final String roomCode;
        public final long startedAtEpochMs;

        GameMetadata(Types.GameType gameType, java.util.Map<UUID, UUID> seatOwners, UUID spectatorOwnerSessionId) {
            this(gameType, seatOwners, spectatorOwnerSessionId, Collections.emptyMap(), false, false, "");
        }

        GameMetadata(Types.GameType gameType, java.util.Map<UUID, UUID> seatOwners,
                     UUID spectatorOwnerSessionId, java.util.Map<UUID, UUID> seatRunIds) {
            this(gameType, seatOwners, spectatorOwnerSessionId, seatRunIds, false, false, "");
        }

        GameMetadata(Types.GameType gameType, java.util.Map<UUID, UUID> seatOwners,
                     UUID spectatorOwnerSessionId, java.util.Map<UUID, UUID> seatRunIds,
                     boolean privateMatch, boolean allowSpectators, String roomCode) {
            this.gameType = gameType;
            this.seatOwners = seatOwners == null
                    ? Collections.emptyMap()
                    : Collections.unmodifiableMap(new java.util.HashMap<>(seatOwners));
            this.spectatorOwnerSessionId = spectatorOwnerSessionId;
            this.seatRunIds = seatRunIds == null || seatRunIds.isEmpty()
                    ? Collections.emptyMap()
                    : Collections.unmodifiableMap(new java.util.HashMap<>(seatRunIds));
            this.privateMatch = privateMatch;
            this.allowSpectators = allowSpectators;
            this.roomCode = roomCode == null ? "" : roomCode;
            this.startedAtEpochMs = System.currentTimeMillis();
        }

        public boolean isRunMatch() {
            return !seatRunIds.isEmpty();
        }
    }

    private static final class MatchRankSettlement {
        final Map<UUID, Types.RankUpdateP> updatesBySeatId;
        final Map<String, MatchRankDeltaRecord> deltasByPlayerId;

        MatchRankSettlement(Map<UUID, Types.RankUpdateP> updatesBySeatId,
                            Map<String, MatchRankDeltaRecord> deltasByPlayerId) {
            this.updatesBySeatId = updatesBySeatId;
            this.deltasByPlayerId = deltasByPlayerId;
        }
    }

    private static final class MatchRunSettlement {
        final Map<UUID, Types.RunStateP> updatesBySeatId;

        MatchRunSettlement(Map<UUID, Types.RunStateP> updatesBySeatId) {
            this.updatesBySeatId = updatesBySeatId;
        }
    }

    public static final long DEFAULT_DRAFT_RECONNECT_GRACE_MILLIS =
            Math.max(0L, Long.getLong("omen.draftReconnectGraceMillis", 60_000L));
    public static final long DEFAULT_PVP_DISCONNECT_GRACE_MILLIS =
            Math.max(100L, Long.getLong("omen.pvpDisconnectGraceMillis", 90_000L));
    public static final long DEFAULT_COMPLETED_BO3_TTL_MILLIS =
            Math.max(1_000L, Long.getLong("omen.completedBo3TtlMillis", 15L * 60L * 1000L));
    private static final long DEFAULT_HYGIENE_SWEEP_INTERVAL_MILLIS =
            Math.max(1_000L, Long.getLong("omen.hygieneSweepIntervalMillis", 30_000L));
    private static final int MAX_FAILED_LOGINS_PER_WINDOW = 5;
    private static final long FAILED_LOGIN_WINDOW_MILLIS = 60_000L;

    private final PersistenceConfig persistenceConfig;
    private final PersistenceProvider persistenceProvider;
    private final AsyncMatchLogWriter asyncMatchLogWriter;
    private final ThreadPoolExecutor outboundExecutor;
    private final SessionRegistry sessionRegistry;
    public ConcurrentMap<String, GeneralEndpoint> playerConnections;
    final ConcurrentMap<UUID, GeneralEndpoint> sessionConnections;
    public ConcurrentMap<UUID, Game> games;
    final ConcurrentMap<UUID, GameMetadata> gameMetadata;
    public final ConcurrentMap<UUID, Bo3Series> bo3Series = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, Bo3Series> completedBo3Series = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, Long> completedBo3SeriesTimestamps = new ConcurrentHashMap<>();
    public ConcurrentMap<UUID, Draft> drafts;
    final ConcurrentMap<UUID, java.util.Map<UUID, UUID>> draftSeatOwners;
    public ConcurrentMap<UUID, TutorialSession> tutorialSessions;
    final ConcurrentMap<UUID, UUID> tutorialOwners;
    private ConcurrentMap<UUID, GameEndpointInterface> tutorialEndpoints;
    public Arraylist<String> chatLog;
    public static final class SealedPoolRecord {
        public final UUID poolId;
        public final UUID ownerSessionId;
        public final Types.CardFormat cardFormat;
        public final List<String> poolCards;
        public final long seed;
        public final long createdAtEpochMs;

        public SealedPoolRecord(UUID poolId, UUID ownerSessionId, Types.CardFormat cardFormat,
                                List<String> poolCards, long seed, long createdAtEpochMs) {
            this.poolId = poolId;
            this.ownerSessionId = ownerSessionId;
            this.cardFormat = cardFormat;
            this.poolCards = Collections.unmodifiableList(new ArrayList<>(poolCards));
            this.seed = seed;
            this.createdAtEpochMs = createdAtEpochMs;
        }

        public Types.SealedPoolP toProto() {
            return Types.SealedPoolP.newBuilder()
                    .setPoolId(poolId.toString())
                    .setCardFormat(cardFormat)
                    .addAllPoolCards(poolCards)
                    .setSeed(seed)
                    .setCreatedAtEpochMs(createdAtEpochMs)
                    .build();
        }
    }

    private static final class RunModeMeta {
        final Types.RunFormat protoFormatOverride;
        final Types.CardFormat cardFormat;
        final Types.AiDifficulty aiDifficulty;
        final boolean vsAi;

        RunModeMeta(Types.RunFormat protoFormatOverride, Types.CardFormat cardFormat,
                    Types.AiDifficulty aiDifficulty, boolean vsAi) {
            this.protoFormatOverride = protoFormatOverride;
            this.cardFormat = com.visitor.game.CardFormatRules.normalize(cardFormat);
            this.aiDifficulty = com.visitor.game.CardFormatRules.normalizeDifficulty(aiDifficulty);
            this.vsAi = vsAi;
        }
    }

    public final ConcurrentMap<UUID, SealedPoolRecord> sealedPools = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, RunModeMeta> runModeMetadata = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, com.visitor.game.AiStrategy.StrategyProfile> matchAiProfiles = new ConcurrentHashMap<>();
    public Arraylist<QueuePlayer> Bo1ConstructedQueue;
    public Arraylist<QueuePlayer> Bo3ConstructedQueue;
    public Arraylist<QueuePlayer> P2DraftQueue;
    public Arraylist<QueuePlayer> SealedBo1Queue;
    public Arraylist<QueuePlayer> SealedBo3Queue;
    public Map<UUID, QueuePlayer> P2DraftGameQueue;
    public Map<UUID, QueuePlayer> P2Bo3DraftGameQueue;
    private volatile LongSupplier clockMillis = System::currentTimeMillis;
    private volatile long sideboardDurationMillis = Bo3Series.DEFAULT_SIDEBOARD_DURATION_MS;
    private final RankedMatchmakingQueue constructedMatchmaker;
    private final RankedMatchmakingQueue bo3ConstructedMatchmaker;
    private final RankedMatchmakingQueue draftMatchmaker;
    private final RankedMatchmakingQueue sealedBo1Matchmaker;
    private final RankedMatchmakingQueue sealedBo3Matchmaker;
    private final RunMatchmakingQueue constructedRunMatchmaker;
    private final RunMatchmakingQueue draftRunMatchmaker;
    private final RunMatchmakingQueue constructedBo3RunMatchmaker;
    private final RunMatchmakingQueue draftBo3RunMatchmaker;
    private final PrivateLobbyManager privateLobbyManager;
    private final EmoteRateLimiter emoteRateLimiter;
    private final IpConnectionLimiter ipConnectionLimiter = new IpConnectionLimiter();
    private final QueueDodgeTracker queueDodgeTracker;
    private final OAuthProviderRegistry oauthProviderRegistry;
    private final ConcurrentMap<String, java.util.Deque<Long>> failedAccountLogins = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, ScheduledFuture<?>> draftReconnectGraceFutures = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, ScheduledFuture<?>> pvpDisconnectGraceFutures = new ConcurrentHashMap<>();
    private final com.visitor.store.CosmeticStoreService cosmeticStoreService;
    private final ScheduledExecutorService matchmakingSweepExecutor;
    private final ScheduledExecutorService bo3TimerExecutor;
    private final ScheduledExecutorService hygieneExecutor;
    private final ConcurrentMap<UUID, MatchRankSettlement> matchRankSettlements = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, MatchRunSettlement> matchRunSettlements = new ConcurrentHashMap<>();
    private final Set<String> claimedDraftSeats = ConcurrentHashMap.newKeySet();
    private volatile long draftTtlMillis = DEFAULT_DRAFT_TTL_MILLIS;
    private volatile long tutorialTtlMillis = DEFAULT_TUTORIAL_TTL_MILLIS;
    private volatile long draftReconnectGraceMillis = DEFAULT_DRAFT_RECONNECT_GRACE_MILLIS;
    private volatile long pvpDisconnectGraceMillis = DEFAULT_PVP_DISCONNECT_GRACE_MILLIS;
    private volatile long completedBo3TtlMillis = DEFAULT_COMPLETED_BO3_TTL_MILLIS;
    private final long startedAtEpochMs;
    private final AtomicBoolean shuttingDown = new AtomicBoolean(false);
    private final AtomicReference<Thread> shutdownHook = new AtomicReference<>();

    public GameServer() {
        this(System.currentTimeMillis());
    }

    GameServer(long startedAtEpochMs) {
        this(startedAtEpochMs, PersistenceConfig.fromEnvironment(), null);
    }

    public GameServer(long startedAtEpochMs, PersistenceConfig persistenceConfig, PersistenceProvider persistenceProvider) {
        this.startedAtEpochMs = startedAtEpochMs;
        this.persistenceConfig = persistenceConfig == null ? PersistenceConfig.fromEnvironment() : persistenceConfig;
        this.persistenceProvider = persistenceProvider != null
                ? persistenceProvider
                : PersistenceFactory.create(this.persistenceConfig);
        this.asyncMatchLogWriter = new AsyncMatchLogWriter(
                this.persistenceProvider.matchLogs(),
                this.persistenceProvider.profiles(),
                this.persistenceConfig.matchQueueCapacity);
        this.outboundExecutor = OutboundFrameSender.createDispatcherPool("omen-outbound");
        this.sessionRegistry = new SessionRegistry(this.persistenceProvider.sessions());
        this.oauthProviderRegistry = OAuthProviderRegistry.fromEnvironment(() -> this.clockMillis.getAsLong());
        playerConnections = new ConcurrentHashMap<>();
        sessionConnections = new ConcurrentHashMap<>();
        chatLog = new Arraylist<>();
        games = new ConcurrentHashMap<>();
        gameMetadata = new ConcurrentHashMap<>();
        drafts = new ConcurrentHashMap<>();
        draftSeatOwners = new ConcurrentHashMap<>();
        tutorialSessions = new ConcurrentHashMap<>();
        tutorialOwners = new ConcurrentHashMap<>();
        tutorialEndpoints = new ConcurrentHashMap<>();
        Bo1ConstructedQueue = new Arraylist<>();
        Bo3ConstructedQueue = new Arraylist<>();
        P2DraftQueue = new Arraylist<>();
        SealedBo1Queue = new Arraylist<>();
        SealedBo3Queue = new Arraylist<>();
        P2DraftGameQueue = new LinkedHashMap<>();
        P2Bo3DraftGameQueue = new LinkedHashMap<>();
        this.constructedMatchmaker = new RankedMatchmakingQueue(Bo1ConstructedQueue, () -> this.clockMillis.getAsLong());
        this.bo3ConstructedMatchmaker = new RankedMatchmakingQueue(Bo3ConstructedQueue, () -> this.clockMillis.getAsLong());
        this.draftMatchmaker = new RankedMatchmakingQueue(P2DraftQueue, () -> this.clockMillis.getAsLong());
        this.sealedBo1Matchmaker = new RankedMatchmakingQueue(SealedBo1Queue, () -> this.clockMillis.getAsLong());
        this.sealedBo3Matchmaker = new RankedMatchmakingQueue(SealedBo3Queue, () -> this.clockMillis.getAsLong());
        this.constructedRunMatchmaker = new RunMatchmakingQueue(TournamentRunRecord.Format.CONSTRUCTED, () -> this.clockMillis.getAsLong());
        this.draftRunMatchmaker = new RunMatchmakingQueue(TournamentRunRecord.Format.DRAFT, () -> this.clockMillis.getAsLong());
        this.constructedBo3RunMatchmaker = new RunMatchmakingQueue(TournamentRunRecord.Format.CONSTRUCTED, () -> this.clockMillis.getAsLong());
        this.draftBo3RunMatchmaker = new RunMatchmakingQueue(TournamentRunRecord.Format.DRAFT, () -> this.clockMillis.getAsLong());
        this.privateLobbyManager = new PrivateLobbyManager(() -> this.clockMillis.getAsLong());
        this.emoteRateLimiter = new EmoteRateLimiter(() -> this.clockMillis.getAsLong());
        this.queueDodgeTracker = new QueueDodgeTracker(() -> this.clockMillis.getAsLong());
        this.cosmeticStoreService = new com.visitor.store.CosmeticStoreService(
                this.persistenceProvider.profiles(), () -> this.clockMillis.getAsLong());
        this.bo3TimerExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "omen-bo3-sideboard-timer");
            t.setDaemon(true);
            return t;
        });
        this.matchmakingSweepExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "omen-matchmaking-sweep");
            t.setDaemon(true);
            return t;
        });
        this.hygieneExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "omen-hygiene-sweep");
            t.setDaemon(true);
            return t;
        });
        this.matchmakingSweepExecutor.scheduleWithFixedDelay(() -> {
            if (!shuttingDown.get()) {
                try {
                    tryPairQueuedPlayers();
                    evictExpiredPrivateLobbies();
                } catch (RuntimeException ex) {
                    LOG.log(Level.WARNING, "Matchmaking sweep error", ex);
                }
            }
        }, 2000L, 2000L, TimeUnit.MILLISECONDS);
        this.hygieneExecutor.scheduleWithFixedDelay(() -> {
            if (!shuttingDown.get()) {
                try {
                    runHygieneSweep(clockMillis.getAsLong());
                } catch (RuntimeException ex) {
                    LOG.log(Level.WARNING, "Hygiene sweep error", ex);
                }
            }
        }, DEFAULT_HYGIENE_SWEEP_INTERVAL_MILLIS, DEFAULT_HYGIENE_SWEEP_INTERVAL_MILLIS, TimeUnit.MILLISECONDS);
    }

    public void setClockMillis(LongSupplier clockMillis) {
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
        this.privateLobbyManager.setClockMillis(this.clockMillis);
    }

    public PrivateLobbyManager getPrivateLobbyManager() {
        return privateLobbyManager;
    }

    public void setPrivateLobbyTtlMillis(long ttlMillis) {
        privateLobbyManager.setLobbyTtlMillis(ttlMillis);
    }

    public EmoteRateLimiter getEmoteRateLimiter() {
        return emoteRateLimiter;
    }

    public com.visitor.store.CosmeticStoreService getCosmeticStoreService() {
        return cosmeticStoreService;
    }

    public void setSideboardDurationMillis(long durationMillis) {
        this.sideboardDurationMillis = Math.max(50L, durationMillis);
    }

    public long getSideboardDurationMillis() {
        return sideboardDurationMillis;
    }

    public Bo3Series getBo3Series(UUID seriesId) {
        return seriesId == null ? null : bo3Series.get(seriesId);
    }

    public Bo3Series getCompletedBo3Series(UUID seriesId) {
        return seriesId == null ? null : completedBo3Series.get(seriesId);
    }

    public RunMatchmakingQueue getConstructedRunMatchmaker() {
        return constructedRunMatchmaker;
    }

    public RunMatchmakingQueue getDraftRunMatchmaker() {
        return draftRunMatchmaker;
    }

    public Executor getOutboundExecutor() {
        return outboundExecutor;
    }

    public OutboundFrameSender newOutboundSender(Session session, String contextLabel) {
        OutboundFrameSender sender = new OutboundFrameSender(session, outboundExecutor, contextLabel);
        sender.startKeepalive(
                EndpointSecuritySupport.keepaliveScheduler(),
                EndpointSecuritySupport.keepaliveIntervalMillis());
        return sender;
    }

    public SessionRegistry getSessionRegistry() {
        return sessionRegistry;
    }

    public PersistenceProvider getPersistenceProvider() {
        return persistenceProvider;
    }

    public AsyncMatchLogWriter getAsyncMatchLogWriter() {
        return asyncMatchLogWriter;
    }

    public String getPersistenceBackendName() {
        return persistenceProvider.backendName();
    }

    public boolean isPersistenceHealthy() {
        return persistenceProvider.isHealthy();
    }

    public long getStartedAtEpochMs() {
        return startedAtEpochMs;
    }

    public long getUptimeSeconds(long nowEpochMs) {
        return Math.max(0L, (nowEpochMs - startedAtEpochMs) / 1000L);
    }

    public int getActiveMatchCount() {
        return games.size();
    }

    public int getActiveDraftCount() {
        return drafts.size();
    }

    public int getActiveConnectionCount() {
        return playerConnections.size() + sessionConnections.size();
    }

    public int getActiveBo3SeriesCount() {
        return bo3Series.size();
    }

    public int getCompletedBo3SeriesCount() {
        return completedBo3Series.size();
    }

    public int getBo1ConstructedQueueDepth() {
        return Bo1ConstructedQueue.size();
    }

    public int getBo3ConstructedQueueDepth() {
        return Bo3ConstructedQueue.size();
    }

    public int getP2DraftQueueDepth() {
        return P2DraftQueue.size();
    }

    public int getP2DraftGameQueueDepth() {
        return P2DraftGameQueue.size();
    }

    public int getP2Bo3DraftGameQueueDepth() {
        return P2Bo3DraftGameQueue.size();
    }

    public int getRunQueueTotalDepth() {
        return constructedRunMatchmaker.size()
                + draftRunMatchmaker.size()
                + constructedBo3RunMatchmaker.size()
                + draftBo3RunMatchmaker.size();
    }

    public int getActivePrivateLobbyCount() {
        return privateLobbyManager.activeLobbyCount();
    }

    public int getMatchLogPendingCount() {
        return asyncMatchLogWriter.pendingCount();
    }

    public int getMatchLogFlushedCount() {
        return asyncMatchLogWriter.flushedCount();
    }

    public int getMatchLogDroppedCount() {
        return asyncMatchLogWriter.droppedCount();
    }

    public int getMatchLogFailedCount() {
        return asyncMatchLogWriter.failedCount();
    }

    public void setDraftReconnectGraceMillis(long graceMillis) {
        this.draftReconnectGraceMillis = Math.max(0L, graceMillis);
    }

    public void setPvpDisconnectGraceMillis(long graceMillis) {
        this.pvpDisconnectGraceMillis = Math.max(50L, graceMillis);
    }

    public void setCompletedBo3TtlMillis(long ttlMillis) {
        this.completedBo3TtlMillis = Math.max(100L, ttlMillis);
    }

    public QueueDodgeTracker getQueueDodgeTracker() {
        return queueDodgeTracker;
    }

    public IpConnectionLimiter getIpConnectionLimiter() {
        return ipConnectionLimiter;
    }

    public boolean tryAcquireIpConnection(String clientIp) {
        return ipConnectionLimiter.tryAcquire(clientIp);
    }

    public void releaseIpConnection(String clientIp) {
        ipConnectionLimiter.release(clientIp);
    }

    /** Executes periodic TTL hygiene across sessions, drafts, tutorials, completed Bo3 series, and rate-limit buckets. */
    public synchronized int runHygieneSweep(long nowMillis) {
        int evicted = 0;
        evicted += sessionRegistry.evictExpired();
        evicted += evictAbandonedDrafts(nowMillis);
        evicted += evictAbandonedTutorials(nowMillis);
        evicted += evictExpiredCompletedBo3Series(nowMillis);
        ipConnectionLimiter.evictIdle();
        queueDodgeTracker.evictExpired();
        return evicted;
    }

    static final int MAX_COMPLETED_BO3_SERIES = 512;

    private synchronized void recordCompletedBo3Series(UUID seriesId, Bo3Series series) {
        if (seriesId == null || series == null) {
            return;
        }
        long now = clockMillis.getAsLong();
        evictExpiredCompletedBo3Series(now);
        completedBo3Series.put(seriesId, series);
        completedBo3SeriesTimestamps.put(seriesId, now);
        while (completedBo3Series.size() > MAX_COMPLETED_BO3_SERIES) {
            UUID oldestId = null;
            long oldestTs = Long.MAX_VALUE;
            for (Map.Entry<UUID, Long> entry : completedBo3SeriesTimestamps.entrySet()) {
                if (entry.getValue() < oldestTs) {
                    oldestTs = entry.getValue();
                    oldestId = entry.getKey();
                }
            }
            if (oldestId == null) {
                break;
            }
            completedBo3SeriesTimestamps.remove(oldestId);
            completedBo3Series.remove(oldestId);
        }
    }

    public synchronized int evictExpiredCompletedBo3Series(long nowMillis) {
        int evicted = 0;
        for (Map.Entry<UUID, Long> entry : new ArrayList<>(completedBo3SeriesTimestamps.entrySet())) {
            if (nowMillis - entry.getValue() >= completedBo3TtlMillis) {
                completedBo3SeriesTimestamps.remove(entry.getKey());
                if (completedBo3Series.remove(entry.getKey()) != null) {
                    evicted++;
                }
            }
        }
        return evicted;
    }

    public boolean isReady() {
        return !shuttingDown.get() && persistenceProvider.isHealthy();
    }

    public boolean isShuttingDown() {
        return shuttingDown.get();
    }

    /** Registers a JVM shutdown hook for SIGTERM graceful draining if not already installed. */
    public Thread installShutdownHook() {
        return installShutdownHook(DEFAULT_SHUTDOWN_TIMEOUT_MILLIS);
    }

    public Thread installShutdownHook(long timeoutMillis) {
        Thread existing = shutdownHook.get();
        if (existing != null) {
            return existing;
        }
        Thread hook = createShutdownHookThread(timeoutMillis);
        if (shutdownHook.compareAndSet(null, hook)) {
            try {
                Runtime.getRuntime().addShutdownHook(hook);
            } catch (IllegalStateException ignored) {
                shutdownHook.compareAndSet(hook, null);
                shutdown(timeoutMillis);
            }
            return hook;
        }
        return shutdownHook.get();
    }

    public boolean uninstallShutdownHook() {
        Thread hook = shutdownHook.getAndSet(null);
        if (hook == null) {
            return false;
        }
        try {
            return Runtime.getRuntime().removeShutdownHook(hook);
        } catch (IllegalStateException ignored) {
            // Already running inside JVM shutdown sequence.
            return false;
        }
    }

    Thread createShutdownHookThread(long timeoutMillis) {
        return new Thread(() -> {
            ShutdownReport report = shutdown(timeoutMillis);
            LOG.info(() -> "SIGTERM shutdown hook completed " + report);
        }, "omen-server-shutdown");
    }

    public ShutdownReport shutdown() {
        return shutdown(DEFAULT_SHUTDOWN_TIMEOUT_MILLIS);
    }

    /**
     * Gracefully drains active matches and drafts, awaits {@link com.visitor.game.MatchExecutor}
     * termination within {@code timeoutMillis}, and closes all active WebSocket connections.
     */
    public ShutdownReport shutdown(long timeoutMillis) {
        long effectiveTimeout = Math.max(1L, timeoutMillis);
        if (!shuttingDown.compareAndSet(false, true)) {
            return new ShutdownReport(true, 0, 0, 0, 0, true, 0L);
        }

        long startNanos = System.nanoTime();
        long deadlineNanos = startNanos + TimeUnit.MILLISECONDS.toNanos(effectiveTimeout);
        List<Game> activeGames;
        List<Draft> activeDrafts;
        List<GeneralEndpoint> activeProfiles;

        List<Bo3Series> activeBo3;

        synchronized (this) {
            matchmakingSweepExecutor.shutdownNow();
            bo3TimerExecutor.shutdownNow();
            hygieneExecutor.shutdownNow();
            for (ScheduledFuture<?> f : draftReconnectGraceFutures.values()) {
                if (f != null) f.cancel(false);
            }
            draftReconnectGraceFutures.clear();
            for (ScheduledFuture<?> f : pvpDisconnectGraceFutures.values()) {
                if (f != null) f.cancel(false);
            }
            pvpDisconnectGraceFutures.clear();
            privateLobbyManager.clear();
            matchRankSettlements.clear();
            matchRunSettlements.clear();
            constructedRunMatchmaker.clear();
            draftRunMatchmaker.clear();
            constructedBo3RunMatchmaker.clear();
            draftBo3RunMatchmaker.clear();
            claimedDraftSeats.clear();
            Bo1ConstructedQueue.clear();
            Bo3ConstructedQueue.clear();
            P2DraftQueue.clear();
            P2DraftGameQueue.clear();
            P2Bo3DraftGameQueue.clear();
            activeBo3 = new ArrayList<>(bo3Series.values());
            bo3Series.clear();
            completedBo3Series.clear();
            completedBo3SeriesTimestamps.clear();
            activeGames = new ArrayList<>(games.values());
            games.clear();
            gameMetadata.clear();
            activeDrafts = new ArrayList<>(drafts.values());
            drafts.clear();
            draftSeatOwners.clear();
            tutorialSessions.clear();
            tutorialOwners.clear();
            for (GameEndpointInterface ep : new ArrayList<>(tutorialEndpoints.values())) {
                try {
                    ep.closeImmediately();
                } catch (RuntimeException ignored) {
                }
            }
            tutorialEndpoints.clear();
            Set<GeneralEndpoint> uniqueProfiles = Collections.newSetFromMap(new IdentityHashMap<>());
            uniqueProfiles.addAll(playerConnections.values());
            uniqueProfiles.addAll(sessionConnections.values());
            activeProfiles = new ArrayList<>(uniqueProfiles);
            playerConnections.clear();
            sessionConnections.clear();
            sessionRegistry.clear();
        }

        LOG.info(() -> "Initiating graceful shutdown activeMatches=" + activeGames.size()
                + " activeDrafts=" + activeDrafts.size()
                + " activeConnections=" + activeProfiles.size()
                + " timeoutMs=" + effectiveTimeout);

        int closedMatchSockets = 0;
        for (Bo3Series series : activeBo3) {
            series.cancelSideboardTimer();
            Set<GameEndpointInterface> seriesEps = Collections.newSetFromMap(new IdentityHashMap<>());
            seriesEps.addAll(series.snapshotConnections().values());
            seriesEps.addAll(series.snapshotSpectatorConnections().values());
            series.clearConnections();
            series.clearSpectatorConnections();
            for (GameEndpointInterface ep : seriesEps) {
                if (ep == null) continue;
                try {
                    ep.closeImmediately();
                    closedMatchSockets++;
                } catch (RuntimeException e) {
                    LOG.log(SEVERE, "Error closing Bo3 socket during shutdown seriesId=" + series.seriesId, e);
                }
            }
        }
        for (Game game : activeGames) {
            closedMatchSockets += closeGameSockets(game);
            try {
                game.close();
            } catch (RuntimeException e) {
                LOG.log(SEVERE, "Error closing match during shutdown matchId=" + game.getId(), e);
            }
        }

        for (Draft draft : activeDrafts) {
            try {
                draft.close();
            } catch (RuntimeException e) {
                LOG.log(SEVERE, "Error closing draft during shutdown draftId=" + draft.getId(), e);
            }
        }

        int closedProfileConnections = 0;
        for (GeneralEndpoint profile : activeProfiles) {
            try {
                profile.closeForShutdown();
                closedProfileConnections++;
            } catch (RuntimeException e) {
                LOG.log(SEVERE, "Error closing profile socket during shutdown", e);
            }
        }

        boolean allExecutorsTerminated = true;
        int terminatedExecutors = 0;
        for (Game game : activeGames) {
            if (awaitGameTermination(game, deadlineNanos)) {
                terminatedExecutors++;
            } else {
                allExecutorsTerminated = false;
                LOG.warning(() -> "Match executor did not terminate before deadline matchId=" + game.getId());
            }
        }
        for (Draft draft : activeDrafts) {
            if (!awaitDraftTermination(draft, deadlineNanos)) {
                allExecutorsTerminated = false;
                LOG.warning(() -> "Draft executor did not terminate before deadline draftId=" + draft.getId());
            }
        }

        long remainingFlushNanos = Math.max(TimeUnit.MILLISECONDS.toNanos(100L), deadlineNanos - System.nanoTime());
        AsyncMatchLogWriter.FlushReport flushReport = asyncMatchLogWriter.shutdownAndFlush(remainingFlushNanos);
        outboundExecutor.shutdown();
        try {
            long remainingOutboundNanos = Math.max(TimeUnit.MILLISECONDS.toNanos(50L), deadlineNanos - System.nanoTime());
            if (!outboundExecutor.awaitTermination(remainingOutboundNanos, TimeUnit.NANOSECONDS)) {
                outboundExecutor.shutdownNow();
                if (!outboundExecutor.awaitTermination(250L, TimeUnit.MILLISECONDS)) {
                    allExecutorsTerminated = false;
                    LOG.warning("Outbound frame dispatcher pool did not terminate before deadline");
                }
            }
        } catch (InterruptedException e) {
            outboundExecutor.shutdownNow();
            allExecutorsTerminated = false;
            Thread.currentThread().interrupt();
        }
        try {
            persistenceProvider.close();
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Error closing persistence provider during shutdown", e);
        }

        long durationMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
        ShutdownReport report = new ShutdownReport(
                false,
                activeGames.size(),
                terminatedExecutors,
                activeDrafts.size(),
                closedProfileConnections + closedMatchSockets,
                allExecutorsTerminated,
                durationMillis,
                flushReport.flushedCount,
                flushReport.pendingCount);
        LOG.info(() -> "Graceful shutdown finished " + report);
        return report;
    }

    private int closeGameSockets(Game game) {
        if (game == null) {
            return 0;
        }
        Set<GameEndpointInterface> endpoints = Collections.newSetFromMap(new IdentityHashMap<>());
        try {
            if (game.connections != null) {
                endpoints.addAll(new ArrayList<>(game.connections.values()));
                game.connections.clear();
            }
            endpoints.addAll(new ArrayList<>(game.snapshotSpectatorConnections().values()));
            game.clearSpectatorConnections();
        } catch (RuntimeException ignored) {
            // Best-effort snapshot if the match thread is concurrently mutating connections.
        }
        int closedCount = 0;
        for (GameEndpointInterface endpoint : endpoints) {
            if (endpoint == null) continue;
            try {
                endpoint.closeImmediately();
                closedCount++;
            } catch (RuntimeException e) {
                LOG.log(SEVERE, "Error closing match socket during shutdown matchId=" + game.getId(), e);
            }
        }
        return closedCount;
    }

    private boolean awaitGameTermination(Game game, long deadlineNanos) {
        long remainingNanos = Math.max(1L, deadlineNanos - System.nanoTime());
        try {
            return game.awaitExecutorTermination(remainingNanos, TimeUnit.NANOSECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private boolean awaitDraftTermination(Draft draft, long deadlineNanos) {
        long remainingNanos = Math.max(1L, deadlineNanos - System.nanoTime());
        try {
            return draft.awaitExecutorTermination(remainingNanos, TimeUnit.NANOSECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public static final class ShutdownReport {
        public final boolean alreadyShutDown;
        public final int closedMatches;
        public final int terminatedExecutors;
        public final int closedDrafts;
        public final int closedSockets;
        public final boolean allExecutorsTerminated;
        public final long durationMillis;
        public final int flushedMatchLogs;
        public final int pendingMatchLogs;

        public ShutdownReport(boolean alreadyShutDown, int closedMatches, int terminatedExecutors,
                              int closedDrafts, int closedSockets, boolean allExecutorsTerminated,
                              long durationMillis) {
            this(alreadyShutDown, closedMatches, terminatedExecutors, closedDrafts, closedSockets,
                    allExecutorsTerminated, durationMillis, 0, 0);
        }

        public ShutdownReport(boolean alreadyShutDown, int closedMatches, int terminatedExecutors,
                              int closedDrafts, int closedSockets, boolean allExecutorsTerminated,
                              long durationMillis, int flushedMatchLogs, int pendingMatchLogs) {
            this.alreadyShutDown = alreadyShutDown;
            this.closedMatches = closedMatches;
            this.terminatedExecutors = terminatedExecutors;
            this.closedDrafts = closedDrafts;
            this.closedSockets = closedSockets;
            this.allExecutorsTerminated = allExecutorsTerminated;
            this.durationMillis = durationMillis;
            this.flushedMatchLogs = flushedMatchLogs;
            this.pendingMatchLogs = pendingMatchLogs;
        }

        @Override
        public String toString() {
            return "alreadyShutDown=" + alreadyShutDown
                    + " closedMatches=" + closedMatches
                    + " terminatedExecutors=" + terminatedExecutors
                    + " closedDrafts=" + closedDrafts
                    + " closedSockets=" + closedSockets
                    + " allExecutorsTerminated=" + allExecutorsTerminated
                    + " flushedMatchLogs=" + flushedMatchLogs
                    + " pendingMatchLogs=" + pendingMatchLogs
                    + " durationMs=" + durationMillis;
        }
    }

    void setDraftTtlMillis(long draftTtlMillis) {
        if (draftTtlMillis <= 0) {
            throw new IllegalArgumentException("Draft TTL must be positive");
        }
        this.draftTtlMillis = draftTtlMillis;
    }

    public synchronized boolean evictDraft(UUID draftId) {
        if (draftId == null) return false;
        P2DraftGameQueue.remove(draftId);
        P2Bo3DraftGameQueue.remove(draftId);
        draftSeatOwners.remove(draftId);
        String prefix = draftId.toString() + ":";
        claimedDraftSeats.removeIf(k -> k.startsWith(prefix));
        Draft removed = drafts.remove(draftId);
        if (removed != null) {
            removed.close();
            return true;
        }
        return false;
    }

    public synchronized int evictAbandonedDrafts(long nowMillis) {
        int evicted = 0;
        for (Draft draft : new ArrayList<>(drafts.values())) {
            if (nowMillis - draft.getLastActivityMillis() >= draftTtlMillis) {
                if (evictDraft(draft.getId())) {
                    evicted++;
                }
            }
        }
        return evicted;
    }

    private Game newRecordedGame() {
        Game game = new Game();
        game.setOwnerServer(this);
        game.enableRecording();
        return game;
    }

    private Game newRecordedGame(UUID fixedGameId) {
        return newRecordedGame(fixedGameId, UUID.randomUUID());
    }

    private Game newRecordedGame(UUID fixedGameId, UUID recordingMatchId) {
        Game game = new Game(fixedGameId);
        game.setOwnerServer(this);
        game.enableRecording(recordingMatchId != null ? recordingMatchId : UUID.randomUUID());
        return game;
    }

    private CompletableFuture<Void> observe(CompletableFuture<Void> future) {
        return future.whenComplete((ignored, failure) -> {
            if (failure != null && !(failure instanceof CancellationException)) {
                if (failure instanceof RejectedExecutionException) {
                    String msg = failure.getMessage();
                    if (msg != null && msg.contains("queue full")) {
                        LOG.warning(() -> "MatchExecutor backpressure rejected task: " + msg);
                    }
                } else {
                    LOG.log(SEVERE, "Match task failed", failure);
                }
            }
        });
    }

    /** Run a player command atomically with clock handling and a fresh state update. */
    private CompletableFuture<Void> takeGameAction(UUID gameID, UUID playerId, Consumer<Game> action) {
        Game game = games.get(gameID);
        if (game == null) return CompletableFuture.completedFuture(null);
        return observe(game.executeAction(() -> {
            if (games.get(gameID) != game || !game.isPlayer(playerId)) return;
            game.stopActiveClock();
            try {
                action.accept(game);
                if (!game.isEnded() && game.pendingRegisteredOptionalDecision()==null) {
                    game.placeCompletedTriggersAtCheckpoint();
                    game.updatePlayers();
                }
            } catch (IllegalGameActionException e) {
                LOG.warning(() -> "Rejected game action matchId=" + gameID + " playerId=" + playerId + " reason=" + e.getMessage());
                game.updatePlayer(playerId);
            } catch (CancellationException e) {
                if (!game.isEnded()) throw e;
            } finally {
                if (!game.isEnded() && games.get(gameID) == game) game.startActiveClock();
            }
        }));
    }

    /**
     * Route replies and disconnect-related controls through the control lane; ordinary commands
     * use the action lane so they cannot run inside another action awaiting a choice.
     */
    CompletableFuture<Void> handleGameMessage(UUID gameID, UUID sender, ClientGameMessage message) {
        Bo3Series series = bo3Series.get(gameID);
        if (series != null) {
            if (message.hasSubmitSideboard()) {
                handleSubmitSideboard(series, sender, message.getSubmitSideboard());
                return CompletableFuture.completedFuture(null);
            }
            if (message.hasForfeitSeries()) {
                forfeitBo3Series(series.seriesId, sender, ServerGameMessages.GameEndReason.GAME_END_CONCEDE);
                return CompletableFuture.completedFuture(null);
            }
            if (series.isSideboarding()) {
                if (message.hasConcede()) {
                    forfeitBo3Series(series.seriesId, sender, ServerGameMessages.GameEndReason.GAME_END_CONCEDE);
                } else if (message.hasRequestResync() && series.hasSeat(sender)) {
                    sendSideboardUpdateToSeat(series, sender, false, "");
                } else if (message.hasSendEmote()) {
                    handleBo3SideboardEmote(series, sender, message.getSendEmote());
                }
                return CompletableFuture.completedFuture(null);
            }
        }
        if (message.hasSendEmote()) {
            return handleSendEmote(gameID, sender, message.getSendEmote());
        }
        Game game = games.get(gameID);
        if (game == null) return CompletableFuture.completedFuture(null);
        switch (message.getPayloadCase()) {
            case CONCEDE:
            case ORDERCARDSRESPONSE:
            case SELECTFROMRESPONSE:
            case SELECTXVALUERESPONSE:
            case ASSIGNDAMAGERESPONSE:
            case SELECTKNOWLEDGERESPONSE:
            case OPTIONALREPLACEMENTCHOICERESPONSE:
            case REQUESTRESYNC:
                return observe(game.executeControl(() -> {
                    if (game.isEnded()) return;
                    if (message.hasRequestResync()) {
                        if (game.isPlayer(sender)) {
                            com.visitor.protocol.ClientGameMessages.RequestResync req = message.getRequestResync();
                            game.resyncPlayer(sender, req.getLastKnownRevision(), req.getReason());
                        }
                    } else if (message.hasConcede()) {
                        if (game.isPlayer(sender)) {
                            game.addToHistory(sender, message);
                            game.gameEnd(sender, false, com.visitor.protocol.ServerGameMessages.GameEndReason.GAME_END_CONCEDE);
                        }
                    } else if (message.hasOptionalReplacementChoiceResponse()) {
                        game.stopActiveClock();
                        try {
                            com.visitor.protocol.ClientGameMessages.OptionalReplacementChoiceResponse choice =
                                    message.getOptionalReplacementChoiceResponse();
                            com.visitor.game.events.PendingOptionalReplacement.Answer answer;
                            switch(choice.getAnswer()) {
                                case OPTIONAL_REPLACEMENT_APPLY:
                                    answer=com.visitor.game.events.PendingOptionalReplacement.Answer.APPLY;
                                    break;
                                case OPTIONAL_REPLACEMENT_DECLINE:
                                    answer=com.visitor.game.events.PendingOptionalReplacement.Answer.DECLINE;
                                    break;
                                default: throw new IllegalArgumentException("Missing optional replacement answer");
                            }
                            com.visitor.game.events.PendingOptionalReplacement next =
                                    game.answerRegisteredOptionalReplacement(sender,
                                            parseId(choice.getDecisionId()),
                                            parseId(choice.getAbilityId()),answer);
                            game.addToHistory(sender, message);
                            if(next!=null)game.publishOptionalReplacementChoice(next);
                            else if(!game.isEnded() && !game.hasEnclosingActionInProgress()) {
                                game.placeCompletedTriggersAtCheckpoint();
                                game.updatePlayers();
                            }
                        } catch (IllegalArgumentException | IllegalStateException | SecurityException e) {
                            LOG.warning(() -> "Rejected optional replacement response matchId=" + gameID + " playerId=" + sender + " reason=" + e.getMessage());
                        } finally {
                            if(!game.isEnded())game.startActiveClock();
                        }
                    } else {
                        if (game.acceptResponse(sender, message)) {
                            game.addToHistory(sender, message);
                        }
                    }
                }));
            default:
                return takeGameAction(gameID, sender, current -> {
                    current.addToHistory(sender, message);
                    switch (message.getPayloadCase()) {
                        case PLAYCARD:
                            current.playCard(sender, parseId(message.getPlayCard().getCardId()),
                                    message.getPlayCard().getUseFreePlay(),
                                    new Arraylist<>(message.getPlayCard().getTargetsList()));
                            break;
                        case ACTIVATECARD:
                            current.activateCard(sender, parseId(message.getActivateCard().getCardId()),
                                    parseId(message.getActivateCard().getAbilityId()),
                                    new Arraylist<>(message.getActivateCard().getTargetsList()));
                            break;
                        case STUDYCARD:
                            Types.Knowledge knowledge = message.getStudyCard().getSelectedKnowledge();
                            CounterMap<Types.Knowledge> gain = new CounterMap<>();
                            if (knowledge != Types.Knowledge.NONE) gain.add(knowledge, 1);
                            current.studyCard(sender, parseId(message.getStudyCard().getCardId()), true, gain);
                            break;
                        case PASS: current.pass(sender); break;
                        case KEEP: current.keep(sender); break;
                        case REDRAW: current.redraw(sender); break;
                        case SELECTATTACKERS:
                            current.selectAttackers(sender, message.getSelectAttackers().getAttackersList().toArray(new Types.AttackerAssignment[0]));
                            break;
                        case SELECTBLOCKERS:
                            current.selectBlockers(sender, message.getSelectBlockers().getBlockersList().toArray(new Types.BlockerAssignment[0]));
                            break;
                        default: throw new IllegalGameActionException("Unexpected game command");
                    }
                });
        }
    }

    /**
     * Validate and relay an in-match emote without ever throwing/disconnecting on invalid IDs,
     * non-participants, ended games, or rate-limit rejections.
     */
    private boolean canSeatUseEmote(UUID matchOrSeriesId, UUID seatId, String emoteId) {
        if (!EmoteRegistry.isValidFormat(emoteId)) {
            return false;
        }
        if (EmoteRegistry.canUse(emoteId, null)) {
            return true;
        }
        UUID ownerSessionId = seatId;
        GameMetadata meta = matchOrSeriesId == null ? null : gameMetadata.get(matchOrSeriesId);
        if (meta != null && meta.seatOwners.containsKey(seatId)) {
            ownerSessionId = meta.seatOwners.get(seatId);
        }
        return cosmeticStoreService.canUseEmote(ownerSessionId, emoteId);
    }

    private CompletableFuture<Void> handleSendEmote(UUID gameID, UUID sender, ClientGameMessages.SendEmote request) {
        if (gameID == null || sender == null || request == null) {
            return CompletableFuture.completedFuture(null);
        }
        String emoteId = request.getEmoteId();
        if (!canSeatUseEmote(gameID, sender, emoteId)) {
            LOG.fine(() -> "Ignored unknown/unauthorized emote matchId=" + gameID + " playerId=" + sender);
            return CompletableFuture.completedFuture(null);
        }
        Game game = games.get(gameID);
        if (game == null || game.isEnded()) {
            return CompletableFuture.completedFuture(null);
        }
        return observe(game.executeControl(() -> {
            if (game.isEnded() || !game.isPlayer(sender)) {
                return;
            }
            EmoteRateLimiter.Decision decision = emoteRateLimiter.tryAcquire(gameID, sender);
            if (!decision.allowed) {
                LOG.fine(() -> "Rate-limited emote matchId=" + gameID + " playerId=" + sender
                        + " reason=" + decision.reason + " retryAfterMs=" + decision.retryAfterMs);
                return;
            }
            game.broadcastEmote(sender, emoteId, decision.sentAtMs);
        }));
    }

    private void handleBo3SideboardEmote(Bo3Series series, UUID sender, ClientGameMessages.SendEmote request) {
        if (series == null || sender == null || request == null || !series.hasSeat(sender)) {
            return;
        }
        String emoteId = request.getEmoteId();
        if (!canSeatUseEmote(series.seriesId, sender, emoteId)) {
            return;
        }
        EmoteRateLimiter.Decision decision = emoteRateLimiter.tryAcquire(series.seriesId, sender);
        if (!decision.allowed) {
            return;
        }
        ServerGameMessage event = ServerGameMessage.newBuilder()
                .setEmoteEvent(ServerGameMessages.EmoteEvent.newBuilder()
                        .setSenderId(sender.toString())
                        .setEmoteId(emoteId)
                        .setSentAtMs(decision.sentAtMs))
                .build();
        for (Map.Entry<UUID, GameEndpointInterface> entry : series.snapshotConnections().entrySet()) {
            deliverBo3EndpointMessage(entry.getValue(), event.toBuilder(), entry.getKey());
        }
    }

    CompletableFuture<Void> activateCard(UUID gameID, UUID playerId, UUID cardID, UUID abilityId, Arraylist<Types.TargetSelection> targets) {
        return takeGameAction(gameID, playerId, game -> game.activateCard(playerId, cardID, abilityId, targets));
    }

    CompletableFuture<Void> concede(UUID gameID, UUID playerId) {
        return handleGameMessage(gameID, playerId, ClientGameMessage.newBuilder()
                .setConcede(com.visitor.protocol.ClientGameMessages.Concede.newBuilder()).build());
    }

    CompletableFuture<Void> redraw(UUID gameID, UUID playerId) {
        return takeGameAction(gameID, playerId, game -> game.redraw(playerId));
    }

    CompletableFuture<Void> keep(UUID gameID, UUID playerId) {
        return takeGameAction(gameID, playerId, game -> game.keep(playerId));
    }

    CompletableFuture<Void> pass(UUID gameID, UUID playerId) {
        return takeGameAction(gameID, playerId, game -> game.pass(playerId));
    }

    CompletableFuture<Void> studyCard(UUID gameID, UUID playerId, UUID cardID, CounterMap<Types.Knowledge> knowledge) {
        return takeGameAction(gameID, playerId, game -> game.studyCard(playerId, cardID, true, knowledge));
    }

    CompletableFuture<Void> playCard(UUID gameID, UUID playerId, UUID cardID, Arraylist<Types.TargetSelection> targets) {
        return takeGameAction(gameID, playerId, game -> game.playCard(playerId, cardID, targets));
    }

    CompletableFuture<Void> selectAttackers(UUID gameID, UUID playerId, Types.AttackerAssignment[] attackers) {
        return takeGameAction(gameID, playerId, game -> game.selectAttackers(playerId, attackers));
    }

    CompletableFuture<Void> selectBlockers(UUID gameID, UUID playerId, Types.BlockerAssignment[] blockers) {
        return takeGameAction(gameID, playerId, game -> game.selectBlockers(playerId, blockers));
    }

    ServerGameMessage getLastMessage(UUID gameID, UUID playerId) {
        Bo3Series series = bo3Series.get(gameID);
        if (series != null && series.isSideboarding() && series.hasSeat(playerId)) {
            return ServerGameMessage.newBuilder()
                    .setSideboardUpdate(ServerGameMessages.SideboardUpdate.newBuilder()
                            .setState(series.toSideboardStateProto(playerId, clockMillis.getAsLong(), false, "")))
                    .build();
        }
        Game game = games.get(gameID);
        return game == null ? null : game.getLastMessage(playerId);
    }

    synchronized void addAuthenticatedConnection(SessionRegistry.SessionRecord record,
                                                 String rawToken,
                                                 GeneralEndpoint connection) {
        if (record == null || connection == null) {
            return;
        }
        if (isShuttingDown()) {
            LOG.warning(() -> "Rejected profile connection during shutdown sessionId=" + record.sessionId);
            connection.closeForShutdown();
            return;
        }
        GeneralEndpoint previous = sessionConnections.put(record.sessionId, connection);
        if (previous != null && previous != connection) {
            previous.closeReplaced();
        }
        PlayerProfileRecord profile = ensureGuestProfile(record.sessionId, record.displayName);
        UUID ownedGameId = null;
        UUID ownedPlayerId = null;
        Types.GameType ownedGameType = Types.GameType.NOGAME;
        String ownedAiId = "";
        String ownedSeriesId = "";
        for (java.util.Map.Entry<UUID, GameMetadata> entry : gameMetadata.entrySet()) {
            UUID gid = entry.getKey();
            Game game = games.get(gid);
            Bo3Series activeSeries = bo3Series.get(gid);
            boolean gameActive = (game != null && !game.isEnded())
                    || (activeSeries != null && !activeSeries.isCompleted());
            if (!gameActive) {
                continue;
            }
            for (java.util.Map.Entry<UUID, UUID> seat : entry.getValue().seatOwners.entrySet()) {
                if (record.sessionId.equals(seat.getValue())) {
                    ownedGameId = gid;
                    ownedPlayerId = seat.getKey();
                    ownedGameType = entry.getValue().gameType != null
                            ? entry.getValue().gameType : Types.GameType.NOGAME;
                    if (activeSeries != null && !activeSeries.isCompleted()) {
                        ownedSeriesId = gid.toString();
                        if (activeSeries.getAiSeatId() != null) {
                            ownedAiId = activeSeries.getAiSeatId().toString();
                        }
                    } else if (game != null) {
                        UUID aiSeat = game.getOpponentId(ownedPlayerId);
                        if (aiSeat != null && game.isAiPlayer(aiSeat)) {
                            ownedAiId = aiSeat.toString();
                        }
                    }
                    break;
                }
            }
            if (ownedGameId != null) {
                break;
            }
        }
        if (ownedGameId == null) {
            for (Draft draft : drafts.values()) {
                if (draft.isClosed() || draft.isCompleted()) {
                    continue;
                }
                java.util.Map<UUID, UUID> owners = draftSeatOwners.get(draft.getId());
                if (owners == null) {
                    continue;
                }
                for (java.util.Map.Entry<UUID, UUID> seat : owners.entrySet()) {
                    if (record.sessionId.equals(seat.getValue())) {
                        ownedGameId = draft.getId();
                        ownedPlayerId = seat.getKey();
                        ownedGameType = draft.isAiDraft() ? Types.GameType.AI_DRAFT : Types.GameType.P2_DRAFT;
                        cancelDraftReconnectGrace(draft.getId());
                        break;
                    }
                }
                if (ownedGameId != null) {
                    break;
                }
            }
        }
        PlayerRankRecord constructedRank = profile != null ? profile.constructedRank : PlayerRankRecord.initial();
        PlayerRankRecord draftRank = profile != null ? profile.draftRank : PlayerRankRecord.initial();
        List<Types.RunStateP> activeRunProtos = new ArrayList<>();
        try {
            for (TournamentRunRecord run : persistenceProvider.runs().listActiveByPlayer(record.sessionId)) {
                activeRunProtos.add(toProtoRun(run));
            }
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "Failed to load active tournament runs sessionId=" + record.sessionId, ex);
        }
        List<Types.CardVariantPreferenceP> variantPrefs = toVariantPreferenceProtos(profile);
        Set<String> ownedVariants = profile != null ? profile.allEntitlementKeys() : Collections.emptySet();
        int shardBalance = profile != null ? profile.cosmeticCurrencyBalance : 0;
        List<String> ownedCosmetics = cosmeticStoreService.computeOwnedItemIds(profile);
        String equippedTheme = profile != null ? profile.equippedThemeId : PlayerProfileRecord.DEFAULT_THEME_ID;
        String equippedCardBack = profile != null ? profile.equippedCardBackId : PlayerProfileRecord.DEFAULT_CARD_BACK_ID;
        String effectiveDisplayName = (profile != null && !profile.displayName.isBlank())
                ? profile.displayName : record.displayName;
        boolean isRegistered = profile != null && profile.isRegistered();
        String accountEmail = isRegistered ? profile.email : "";
        java.util.Collection<String> linkedProviders = profile != null
                ? profile.linkedOAuthAccounts.keySet()
                : Collections.emptyList();
        try {
            connection.send(ServerMessage.newBuilder().setLoginResponse(LoginResponse.newBuilder()
                    .setGameId(ownedGameId != null ? ownedGameId.toString() : "")
                    .setPlayerId(ownedPlayerId != null ? ownedPlayerId.toString() : "")
                    .setSessionToken(rawToken != null ? rawToken : "")
                    .setSessionId(record.sessionId.toString())
                    .setDisplayName(effectiveDisplayName)
                    .setConstructedRank(RatingCalculator.toProto(constructedRank))
                    .setDraftRank(RatingCalculator.toProto(draftRank))
                    .addAllActiveRuns(activeRunProtos)
                    .addAllSelectedCardVariants(variantPrefs)
                    .addAllOwnedCardVariants(ownedVariants)
                    .setCosmeticCurrencyBalance(shardBalance)
                    .addAllOwnedCosmetics(ownedCosmetics)
                    .setEquippedThemeId(equippedTheme)
                    .setEquippedCardBackId(equippedCardBack)
                    .setGameType(ownedGameType)
                    .setAiId(ownedAiId)
                    .setSeriesId(ownedSeriesId)
                    .setIsRegistered(isRegistered)
                    .setAccountEmail(accountEmail)
                    .addAllLinkedProviders(linkedProviders)));
        } catch (IOException | EncodeException ex) {
            LOG.log(SEVERE, "Failed to send login response sessionId=" + record.sessionId, ex);
        }
    }

    private static List<Types.CardVariantPreferenceP> toVariantPreferenceProtos(PlayerProfileRecord profile) {
        if (profile == null || profile.selectedCardVariants.isEmpty()) {
            return Collections.emptyList();
        }
        Set<String> entitlements = profile.allEntitlementKeys();
        List<Types.CardVariantPreferenceP> out = new ArrayList<>(profile.selectedCardVariants.size());
        for (Map.Entry<String, String> entry : profile.selectedCardVariants.entrySet()) {
            String canonical = com.visitor.card.CardVariantRegistry.resolveCanonicalId(entry.getKey());
            com.visitor.card.CardVariantRegistry.CardVariantSpec decoded =
                    com.visitor.card.CardVariantRegistry.CardVariantSpec.decodeStorageValue(entry.getValue());
            com.visitor.card.CardVariantRegistry.CardVariantSpec normalized =
                    com.visitor.card.CardVariantRegistry.normalizeForCard(
                            canonical, decoded.artVariantId, decoded.foilStyle,
                            decoded.textless, decoded.parallaxEnabled,
                            profile.playerId, entitlements);
            if (!normalized.isStandard()) {
                out.add(normalized.toPreferenceProto(canonical));
            }
        }
        return out;
    }

    public Map<String, com.visitor.card.CardVariantRegistry.CardVariantSpec> resolvePlayerVariantMap(UUID sessionId) {
        if (sessionId == null) {
            return Collections.emptyMap();
        }
        try {
            PlayerProfileRecord profile = persistenceProvider.profiles().findById(sessionId).orElse(null);
            if (profile == null || profile.selectedCardVariants.isEmpty()) {
                return Collections.emptyMap();
            }
            Set<String> entitlements = profile.allEntitlementKeys();
            Map<String, com.visitor.card.CardVariantRegistry.CardVariantSpec> resolved = new LinkedHashMap<>();
            for (Map.Entry<String, String> entry : profile.selectedCardVariants.entrySet()) {
                String canonical = com.visitor.card.CardVariantRegistry.resolveCanonicalId(entry.getKey());
                com.visitor.card.CardVariantRegistry.CardVariantSpec decoded =
                        com.visitor.card.CardVariantRegistry.CardVariantSpec.decodeStorageValue(entry.getValue());
                com.visitor.card.CardVariantRegistry.CardVariantSpec normalized =
                        com.visitor.card.CardVariantRegistry.normalizeForCard(
                                canonical, decoded.artVariantId, decoded.foilStyle,
                                decoded.textless, decoded.parallaxEnabled,
                                sessionId, entitlements);
                if (!normalized.isStandard()) {
                    resolved.put(canonical, normalized);
                }
            }
            return resolved;
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "Failed to resolve card variants for sessionId=" + sessionId, ex);
            return Collections.emptyMap();
        }
    }

    private void applyPlayerCosmetics(Player player, UUID sessionId) {
        if (player == null || sessionId == null) {
            return;
        }
        Map<String, com.visitor.card.CardVariantRegistry.CardVariantSpec> prefs = resolvePlayerVariantMap(sessionId);
        if (!prefs.isEmpty()) {
            player.applyCardVariantPreferences(prefs);
        }
    }

    public ServerMessages.GetCollectionResponse.Builder buildCollectionResponse(UUID sessionId) {
        PlayerProfileRecord profile = sessionId == null ? null
                : persistenceProvider.profiles().findById(sessionId).orElse(null);
        Map<String, com.visitor.card.CardVariantRegistry.CardVariantSpec> prefs = resolvePlayerVariantMap(sessionId);
        ServerMessages.GetCollectionResponse.Builder response = ServerMessages.GetCollectionResponse.newBuilder();
        for (com.visitor.card.Card card : com.visitor.helpers.HelperFunctions.getCollection()) {
            com.visitor.card.CardVariantRegistry.CardVariantSpec spec = prefs.get(card.getCanonicalCardId());
            if (spec != null && !spec.isStandard()) {
                card.setCosmeticVariant(spec);
            }
            response.addCards(card.toCardMessage().build());
        }
        response.addAllAvailableVariants(com.visitor.card.CardVariantRegistry.toCatalogProtos());
        response.addAllSelectedVariants(toVariantPreferenceProtos(profile));
        return response;
    }

    public synchronized void applyBatchVariantPreferences(UUID sessionId,
                                                          List<Types.CardVariantPreferenceP> preferences) {
        if (sessionId == null || preferences == null || preferences.isEmpty()) {
            return;
        }
        long now = clockMillis.getAsLong();
        PlayerProfileRecord profile = persistenceProvider.profiles().findById(sessionId).orElse(null);
        Set<String> owned = profile != null ? profile.allEntitlementKeys() : Collections.emptySet();
        int limit = Math.min(preferences.size(), 128);
        for (int i = 0; i < limit; i++) {
            Types.CardVariantPreferenceP pref = preferences.get(i);
            if (pref == null || pref.getCardId() == null || pref.getCardId().isBlank()) continue;
            String canonical = com.visitor.card.CardVariantRegistry.resolveCanonicalId(pref.getCardId());
            com.visitor.card.CardVariantRegistry.CardVariantSpec normalized =
                    com.visitor.card.CardVariantRegistry.normalizeForCard(
                            canonical, pref.getArtVariantId(), pref.getFoilStyle(),
                            pref.getTextless(), pref.getParallaxEnabled(), sessionId, owned);
            persistenceProvider.profiles().updateCardVariantPreference(
                    sessionId, canonical, normalized.encodeStorageValue(), now);
        }
    }

    /**
     * Loads the persistent profile for {@code sessionId}, or initializes a new guest profile with
     * {@link com.visitor.store.CosmeticStoreService#resolveGuestStartingShards()} (999,999 by default).
     */
    public synchronized PlayerProfileRecord ensureGuestProfile(UUID sessionId, String displayName) {
        if (sessionId == null) {
            return null;
        }
        try {
            PlayerProfileRecord existing = persistenceProvider.profiles().findById(sessionId).orElse(null);
            if (existing != null) {
                return existing;
            }
            long now = clockMillis.getAsLong();
            int startingShards = com.visitor.store.CosmeticStoreService.resolveGuestStartingShards();
            return persistenceProvider.profiles().upsert(
                    PlayerProfileRecord.newGuestProfile(sessionId, displayName == null ? "" : displayName, now, startingShards));
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "Failed to ensure player profile sessionId=" + sessionId, ex);
            return null;
        }
    }

    public synchronized void setCardVariantPreference(UUID sessionId,
                                                      String username,
                                                      String rawCardId,
                                                      String rawArtVariantId,
                                                      Types.FoilStyle rawFoilStyle) {
        setCardVariantPreference(sessionId, username, rawCardId, rawArtVariantId, rawFoilStyle, false, false);
    }

    public synchronized void setCardVariantPreference(UUID sessionId,
                                                      String username,
                                                      String rawCardId,
                                                      String rawArtVariantId,
                                                      Types.FoilStyle rawFoilStyle,
                                                      boolean rawTextless,
                                                      boolean rawParallaxEnabled) {
        if (sessionId == null) {
            return;
        }
        long now = clockMillis.getAsLong();
        PlayerProfileRecord profile = ensureGuestProfile(sessionId, username);
        if (profile == null) {
            profile = PlayerProfileRecord.newProfile(sessionId, username == null ? "" : username, now);
        }
        String canonical = com.visitor.card.CardVariantRegistry.resolveCanonicalId(rawCardId);
        boolean rejected = false;
        String errorMessage = "";
        if (canonical.isBlank() || !canonical.contains(".")) {
            rejected = true;
            errorMessage = "Unknown card identifier.";
        } else {
            Set<String> entitlements = profile.allEntitlementKeys();
            boolean ownedOk = com.visitor.card.CardVariantRegistry.isSelectionOwned(
                    canonical, rawArtVariantId, rawFoilStyle, rawTextless, rawParallaxEnabled,
                    sessionId, entitlements);
            com.visitor.card.CardVariantRegistry.CardVariantSpec normalized =
                    com.visitor.card.CardVariantRegistry.normalizeForCard(
                            canonical, rawArtVariantId, rawFoilStyle, rawTextless, rawParallaxEnabled,
                            sessionId, entitlements);
            persistenceProvider.profiles().updateCardVariantPreference(
                    sessionId, canonical, normalized.encodeStorageValue(), now);
            if (!ownedOk) {
                rejected = true;
                errorMessage = "Requested cosmetic variant is not owned; reverted to standard.";
            }
        }
        PlayerProfileRecord updated = persistenceProvider.profiles().findById(sessionId).orElse(profile);
        sendCardVariantsResponse(sessionId, username, updated, rejected, errorMessage);
    }

    public synchronized void sendCardVariants(UUID sessionId, String username) {
        if (sessionId == null) {
            return;
        }
        PlayerProfileRecord profile = persistenceProvider.profiles().findById(sessionId).orElse(null);
        sendCardVariantsResponse(sessionId, username, profile, false, "");
    }

    private void sendCardVariantsResponse(UUID sessionId,
                                          String username,
                                          PlayerProfileRecord profile,
                                          boolean rejected,
                                          String errorMessage) {
        ServerMessages.CardVariantsResponse.Builder resp = ServerMessages.CardVariantsResponse.newBuilder()
                .addAllSelectedVariants(toVariantPreferenceProtos(profile))
                .addAllOwnedVariants(profile != null ? profile.allEntitlementKeys() : Collections.emptySet())
                .addAllAvailableVariants(com.visitor.card.CardVariantRegistry.toCatalogProtos())
                .setRejected(rejected)
                .setErrorMessage(errorMessage == null ? "" : errorMessage);
        sendProfileMessageSafely(sessionId, username,
                ServerMessage.newBuilder().setCardVariantsResponse(resp),
                "card variants update");
    }

    public synchronized ServerMessages.StoreCatalogResponse sendStoreCatalog(UUID sessionId, String username) {
        if (sessionId == null) {
            return null;
        }
        ensureGuestProfile(sessionId, username);
        ServerMessages.StoreCatalogResponse response = cosmeticStoreService.buildCatalogResponse(sessionId);
        sendProfileMessageSafely(sessionId, username,
                ServerMessage.newBuilder().setStoreCatalogResponse(response),
                "store catalog response");
        return response;
    }

    public synchronized ServerMessages.PurchaseResult purchaseCosmetic(
            UUID sessionId,
            String username,
            com.visitor.protocol.ClientMessages.PurchaseCosmetic req) {
        if (sessionId == null || req == null) {
            return null;
        }
        ensureGuestProfile(sessionId, username);
        ServerMessages.PurchaseResult result = cosmeticStoreService.purchase(
                sessionId,
                req.getItemId(),
                req.getIdempotencyKey(),
                req.getProviderId(),
                req.getExternalReceipt());
        sendProfileMessageSafely(sessionId, username,
                ServerMessage.newBuilder().setPurchaseResult(result),
                "store purchase result");
        return result;
    }

    public synchronized ServerMessages.EquipCosmeticResponse equipCosmetic(
            UUID sessionId,
            String username,
            com.visitor.protocol.ClientMessages.EquipCosmetic req) {
        if (sessionId == null || req == null) {
            return null;
        }
        ensureGuestProfile(sessionId, username);
        ServerMessages.EquipCosmeticResponse response = cosmeticStoreService.equip(
                sessionId,
                req.getItemId(),
                req.getTargetCardId());
        sendProfileMessageSafely(sessionId, username,
                ServerMessage.newBuilder().setEquipCosmeticResponse(response),
                "equip cosmetic response");
        return response;
    }

    synchronized void removeAuthenticatedConnection(UUID sessionId, GeneralEndpoint connection) {
        if (sessionId == null || sessionConnections.get(sessionId) != connection) {
            return;
        }
        sessionConnections.remove(sessionId, connection);
        privateLobbyManager.cancelByHostSession(sessionId);
        constructedRunMatchmaker.removeBySession(sessionId);
        draftRunMatchmaker.removeBySession(sessionId);
        constructedBo3RunMatchmaker.removeBySession(sessionId);
        draftBo3RunMatchmaker.removeBySession(sessionId);
        boolean dodgedPvpQueue = false;
        for (int i = 0; i < Bo1ConstructedQueue.size(); i++) {
            QueuePlayer p = Bo1ConstructedQueue.get(i);
            if (sessionId.equals(p.sessionId)) {
                Bo1ConstructedQueue.remove(p);
                dodgedPvpQueue = true;
                i--;
            }
        }
        for (int i = 0; i < Bo3ConstructedQueue.size(); i++) {
            QueuePlayer p = Bo3ConstructedQueue.get(i);
            if (sessionId.equals(p.sessionId)) {
                Bo3ConstructedQueue.remove(p);
                dodgedPvpQueue = true;
                i--;
            }
        }
        for (int i = 0; i < P2DraftQueue.size(); i++) {
            QueuePlayer p = P2DraftQueue.get(i);
            if (sessionId.equals(p.sessionId)) {
                P2DraftQueue.remove(p);
                dodgedPvpQueue = true;
                i--;
            }
        }
        if (dodgedPvpQueue) {
            queueDodgeTracker.recordQueueDodge(sessionId);
        }
        P2DraftGameQueue.entrySet().removeIf(entry -> sessionId.equals(entry.getValue().sessionId));
        P2Bo3DraftGameQueue.entrySet().removeIf(entry -> sessionId.equals(entry.getValue().sessionId));
        for (Draft draft : new ArrayList<>(drafts.values())) {
            java.util.Map<UUID, UUID> owners = draftSeatOwners.get(draft.getId());
            if (owners != null && owners.containsValue(sessionId)) {
                if (!hasAnyConnectedDraftOwner(draft, owners)) {
                    scheduleDraftReconnectGraceEviction(draft.getId());
                }
            }
        }
        evictAbandonedDrafts(clockMillis.getAsLong());
    }

    private boolean hasAnyConnectedDraftOwner(Draft draft, java.util.Map<UUID, UUID> owners) {
        if (draft == null || draft.isClosed()) return false;
        if (draft.hasAnyConnectedHuman()) return true;
        if (owners != null) {
            for (UUID ownerSession : owners.values()) {
                if (ownerSession != null && sessionConnections.containsKey(ownerSession)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void cancelDraftReconnectGrace(UUID draftId) {
        if (draftId == null) return;
        ScheduledFuture<?> prev = draftReconnectGraceFutures.remove(draftId);
        if (prev != null) {
            prev.cancel(false);
        }
    }

    private void scheduleDraftReconnectGraceEviction(UUID draftId) {
        if (draftId == null || isShuttingDown()) return;
        long graceMs = this.draftReconnectGraceMillis;
        if (graceMs <= 0L) {
            evictDraft(draftId);
            return;
        }
        if (draftReconnectGraceFutures.containsKey(draftId)) {
            return;
        }
        if (hygieneExecutor.isShutdown()) {
            return;
        }
        ScheduledFuture<?> future = hygieneExecutor.schedule(() -> {
            draftReconnectGraceFutures.remove(draftId);
            synchronized (GameServer.this) {
                Draft draft = drafts.get(draftId);
                java.util.Map<UUID, UUID> owners = draftSeatOwners.get(draftId);
                if (draft != null && !draft.isClosed() && !hasAnyConnectedDraftOwner(draft, owners)) {
                    LOG.info(() -> "Draft reconnect grace expired; evicting draftId=" + draftId);
                    evictDraft(draftId);
                }
            }
        }, graceMs, TimeUnit.MILLISECONDS);
        ScheduledFuture<?> existing = draftReconnectGraceFutures.putIfAbsent(draftId, future);
        if (existing != null) {
            future.cancel(false);
        }
    }

    private GeneralEndpoint resolveProfileConnection(UUID sessionId, String username) {
        if (sessionId != null) {
            return sessionConnections.get(sessionId);
        }
        return username == null ? null : playerConnections.get(username);
    }

    private void sendProfileMessageSafely(UUID sessionId, String username, ServerMessage.Builder message, String context) {
        GeneralEndpoint conn = resolveProfileConnection(sessionId, username);
        if (conn == null) {
            LOG.warning(() -> "Profile connection unavailable for " + context);
            return;
        }
        try {
            conn.send(message);
        } catch (IOException | EncodeException ex) {
            LOG.log(SEVERE, "Could not send profile notification for " + context, ex);
        }
    }

    /** Explicit logout: revokes current device token (or all tokens for account when {@code allDevices=true}). */
    public synchronized void handleLogout(UUID sessionId, String tokenHashHex, boolean allDevices, GeneralEndpoint connection) {
        if (sessionId == null) {
            return;
        }
        if (allDevices) {
            sessionRegistry.invalidate(sessionId);
        } else if (tokenHashHex != null && !tokenHashHex.isEmpty()) {
            sessionRegistry.revokeTokenHash(tokenHashHex);
        } else {
            sessionRegistry.invalidate(sessionId);
        }
        removeAuthenticatedConnection(sessionId, connection);
        if (connection != null) {
            try {
                connection.send(ServerMessage.newBuilder().setLogoutResponse(
                        ServerMessages.LogoutResponse.newBuilder()
                                .setSuccess(true)
                                .setStatusMessage(allDevices ? "Logged out from all devices." : "Logged out.")));
            } catch (IOException | EncodeException ex) {
                LOG.log(Level.FINE, "Could not send LogoutResponse sessionId=" + sessionId, ex);
            }
        }
    }

    /** Upgrades an authenticated guest profile to a registered email/password account (salted PBKDF2). */
    public synchronized ServerMessages.AccountResponse upgradeGuestAccount(UUID sessionId,
                                                                           String currentDisplayName,
                                                                           String rawEmail,
                                                                           String password,
                                                                           String requestedDisplayName,
                                                                           GeneralEndpoint connection) {
        if (sessionId == null) {
            return sendAccountError(connection, "Authentication required.");
        }
        String normalizedEmail = normalizeAndValidateEmail(rawEmail);
        if (normalizedEmail == null) {
            return sendAccountError(connection, "Please enter a valid email address.");
        }
        if (password == null || password.length() < 8 || password.length() > 128) {
            return sendAccountError(connection, "Password must be 8 to 128 characters.");
        }
        String nextName = (requestedDisplayName != null && !requestedDisplayName.isBlank())
                ? EndpointSecuritySupport.sanitizeDisplayName(requestedDisplayName, sessionId)
                : EndpointSecuritySupport.sanitizeDisplayName(currentDisplayName, sessionId);
        String passwordHash = PasswordHasher.hash(password);
        long now = clockMillis.getAsLong();
        PlayerProfileRecord updated;
        try {
            updated = persistenceProvider.profiles().registerAccount(
                    sessionId, normalizedEmail, passwordHash, nextName, now);
        } catch (IllegalStateException dup) {
            return sendAccountError(connection, "An account with that email already exists.");
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "Failed to register account sessionId=" + sessionId, ex);
            return sendAccountError(connection, "Could not upgrade account right now.");
        }
        sessionRegistry.updateDisplayName(sessionId, updated.displayName);
        if (connection != null) {
            connection.updatePlayerName(updated.displayName);
        }
        ServerMessages.AccountResponse resp = ServerMessages.AccountResponse.newBuilder()
                .setSuccess(true)
                .setDisplayName(updated.displayName)
                .setEmail(updated.email)
                .setIsRegistered(true)
                .setSessionId(sessionId.toString())
                .addAllLinkedProviders(updated.linkedOAuthAccounts.keySet())
                .build();
        sendAccountResponse(connection, resp);
        return resp;
    }

    /** Authenticates a registered email/password account and issues a fresh per-device session token. */
    public synchronized SessionRegistry.IssuedSession authenticateRegisteredAccount(String rawEmail,
                                                                                    String password,
                                                                                    GeneralEndpoint connection) {
        String normalizedEmail = normalizeAndValidateEmail(rawEmail);
        if (normalizedEmail == null || password == null || password.isEmpty()) {
            sendAccountError(connection, "Invalid email or password.");
            return null;
        }
        if (isAccountLoginThrottled(normalizedEmail)) {
            sendAccountError(connection, "Too many failed login attempts. Please wait a minute.");
            return null;
        }
        java.util.Optional<PlayerProfileRecord> found = persistenceProvider.profiles().findByEmail(normalizedEmail);
        if (found.isEmpty() || !found.get().isRegistered()
                || !PasswordHasher.verify(password, found.get().passwordHash)) {
            recordFailedAccountLogin(normalizedEmail);
            sendAccountError(connection, "Invalid email or password.");
            return null;
        }
        failedAccountLogins.remove(normalizedEmail);
        PlayerProfileRecord profile = found.get();
        SessionRegistry.IssuedSession issued = sessionRegistry.createSessionForPlayer(
                profile.playerId, profile.displayName);
        ServerMessages.AccountResponse resp = ServerMessages.AccountResponse.newBuilder()
                .setSuccess(true)
                .setDisplayName(profile.displayName)
                .setEmail(profile.email)
                .setIsRegistered(true)
                .setSessionToken(issued.rawToken)
                .setSessionId(profile.playerId.toString())
                .addAllLinkedProviders(profile.linkedOAuthAccounts.keySet())
                .build();
        sendAccountResponse(connection, resp);
        return issued;
    }

    /** Updates an authenticated player's sanitized display name across profile and active sessions. */
    public synchronized ServerMessages.AccountResponse updateDisplayName(UUID sessionId,
                                                                         String requestedDisplayName,
                                                                         GeneralEndpoint connection) {
        if (sessionId == null) {
            return sendAccountError(connection, "Authentication required.");
        }
        if (requestedDisplayName == null || requestedDisplayName.trim().isEmpty()) {
            return sendAccountError(connection, "Display name cannot be empty.");
        }
        String sanitized = EndpointSecuritySupport.sanitizeDisplayName(requestedDisplayName, sessionId);
        long now = clockMillis.getAsLong();
        PlayerProfileRecord updated = persistenceProvider.profiles().updateDisplayName(sessionId, sanitized, now);
        sessionRegistry.updateDisplayName(sessionId, updated.displayName);
        if (connection != null) {
            connection.updatePlayerName(updated.displayName);
        }
        ServerMessages.AccountResponse resp = ServerMessages.AccountResponse.newBuilder()
                .setSuccess(true)
                .setDisplayName(updated.displayName)
                .setEmail(updated.email)
                .setIsRegistered(updated.isRegistered())
                .setSessionId(sessionId.toString())
                .addAllLinkedProviders(updated.linkedOAuthAccounts.keySet())
                .build();
        sendAccountResponse(connection, resp);
        return resp;
    }

    public OAuthProviderRegistry getOAuthProviderRegistry() {
        return oauthProviderRegistry;
    }

    /** Sends the server-advertised authentication provider list (with fresh CSRF states for enabled providers). */
    public ServerMessages.AuthProvidersResponse handleGetAuthProviders(GeneralEndpoint connection) {
        ServerMessages.AuthProvidersResponse resp = oauthProviderRegistry.buildProvidersResponse();
        if (connection != null) {
            try {
                connection.send(ServerMessage.newBuilder().setAuthProvidersResponse(resp));
            } catch (IOException | EncodeException ex) {
                LOG.log(Level.FINE, "Could not send AuthProvidersResponse", ex);
            }
        }
        return resp;
    }

    /**
     * Authenticates or links a federated OAuth provider after verifying the CSRF {@code state} token
     * and exchanging the authorization code via {@link OAuthProviderRegistry}.
     */
    public synchronized SessionRegistry.IssuedSession authenticateOAuth(UUID currentSessionId,
                                                                        String rawProviderId,
                                                                        String authorizationCode,
                                                                        String state,
                                                                        String redirectUri,
                                                                        String requestedDisplayName,
                                                                        GeneralEndpoint connection) {
        String providerId = OAuthProviderRegistry.normalizeProviderId(rawProviderId);
        java.util.Optional<OAuthProviderRegistry.OAuthProvider> providerOpt = oauthProviderRegistry.getProvider(providerId);
        if (providerOpt.isEmpty()) {
            sendAccountError(connection, "Unsupported login provider.");
            return null;
        }
        OAuthProviderRegistry.OAuthProvider provider = providerOpt.get();
        if (!provider.isEnabled()) {
            sendAccountError(connection, provider.statusMessage());
            return null;
        }
        if (!oauthProviderRegistry.consumeAndValidateState(providerId, state)) {
            sendAccountError(connection, "Invalid or expired OAuth state token. Please try signing in again.");
            return null;
        }
        OAuthProviderRegistry.OAuthIdentity identity;
        try {
            identity = provider.exchangeCode(authorizationCode, redirectUri);
        } catch (OAuthProviderRegistry.OAuthExchangeException ex) {
            sendAccountError(connection, ex.getMessage());
            return null;
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "OAuth exchange failed for provider=" + providerId, ex);
            sendAccountError(connection, "Could not complete " + provider.displayName() + " sign-in.");
            return null;
        }

        long now = clockMillis.getAsLong();
        PlayerProfileRecord profile;
        java.util.Optional<PlayerProfileRecord> existingByOAuth =
                persistenceProvider.profiles().findByOAuthProvider(identity.providerId, identity.subjectId);
        if (existingByOAuth.isPresent()) {
            profile = existingByOAuth.get();
        } else {
            UUID targetPlayerId = null;
            if (currentSessionId != null) {
                // Link provider onto the currently authenticated guest or registered profile, preserving progress.
                targetPlayerId = currentSessionId;
            } else if (!identity.email.isEmpty()) {
                java.util.Optional<PlayerProfileRecord> byEmail = persistenceProvider.profiles().findByEmail(identity.email);
                if (byEmail.isPresent()) {
                    targetPlayerId = byEmail.get().playerId;
                }
            }
            if (targetPlayerId == null) {
                targetPlayerId = UUID.randomUUID();
            }
            String preferredName = (requestedDisplayName != null && !requestedDisplayName.isBlank())
                    ? requestedDisplayName
                    : identity.displayName;
            String sanitizedName = EndpointSecuritySupport.sanitizeDisplayName(preferredName, targetPlayerId);
            try {
                profile = persistenceProvider.profiles().linkOAuthAccount(
                        targetPlayerId,
                        identity.providerId,
                        identity.subjectId,
                        sanitizedName,
                        identity.email,
                        now);
            } catch (IllegalStateException conflict) {
                sendAccountError(connection, "That " + provider.displayName() + " account is already linked to another player.");
                return null;
            }
        }

        SessionRegistry.IssuedSession issued = sessionRegistry.createSessionForPlayer(
                profile.playerId, profile.displayName);
        if (connection != null) {
            connection.updatePlayerName(profile.displayName);
        }
        ServerMessages.AccountResponse resp = ServerMessages.AccountResponse.newBuilder()
                .setSuccess(true)
                .setDisplayName(profile.displayName)
                .setEmail(profile.email)
                .setIsRegistered(true)
                .setSessionToken(issued.rawToken)
                .setSessionId(profile.playerId.toString())
                .addAllLinkedProviders(profile.linkedOAuthAccounts.keySet())
                .build();
        sendAccountResponse(connection, resp);
        return issued;
    }

    private boolean isAccountLoginThrottled(String normalizedEmail) {
        java.util.Deque<Long> attempts = failedAccountLogins.get(normalizedEmail);
        if (attempts == null) return false;
        long cutoff = clockMillis.getAsLong() - FAILED_LOGIN_WINDOW_MILLIS;
        while (!attempts.isEmpty() && attempts.peekFirst() <= cutoff) {
            attempts.pollFirst();
        }
        return attempts.size() >= MAX_FAILED_LOGINS_PER_WINDOW;
    }

    private void recordFailedAccountLogin(String normalizedEmail) {
        long now = clockMillis.getAsLong();
        java.util.Deque<Long> attempts = failedAccountLogins.computeIfAbsent(
                normalizedEmail, k -> new java.util.ArrayDeque<>());
        long cutoff = now - FAILED_LOGIN_WINDOW_MILLIS;
        while (!attempts.isEmpty() && attempts.peekFirst() <= cutoff) {
            attempts.pollFirst();
        }
        attempts.addLast(now);
    }

    private static String normalizeAndValidateEmail(String rawEmail) {
        if (rawEmail == null) return null;
        String trimmed = rawEmail.trim().toLowerCase(java.util.Locale.ROOT);
        if (trimmed.length() < 5 || trimmed.length() > 120 || trimmed.contains(" ")) {
            return null;
        }
        int at = trimmed.indexOf('@');
        if (at <= 0 || at != trimmed.lastIndexOf('@') || at >= trimmed.length() - 3) {
            return null;
        }
        String domain = trimmed.substring(at + 1);
        int dot = domain.lastIndexOf('.');
        if (dot <= 0 || dot >= domain.length() - 1) {
            return null;
        }
        return trimmed;
    }

    private ServerMessages.AccountResponse sendAccountError(GeneralEndpoint connection, String errorMessage) {
        ServerMessages.AccountResponse resp = ServerMessages.AccountResponse.newBuilder()
                .setSuccess(false)
                .setErrorMessage(errorMessage == null ? "Account error." : errorMessage)
                .build();
        sendAccountResponse(connection, resp);
        return resp;
    }

    private void sendAccountResponse(GeneralEndpoint connection, ServerMessages.AccountResponse resp) {
        if (connection == null) return;
        try {
            connection.send(ServerMessage.newBuilder().setAccountResponse(resp));
        } catch (IOException | EncodeException ex) {
            LOG.log(Level.FINE, "Could not send AccountResponse", ex);
        }
    }

    CompletableFuture<Void> addAuthenticatedGameConnection(UUID gameID, UUID playerId, UUID sessionId,
                                                           GameEndpointInterface connection) {
        Game game = games.get(gameID);
        Bo3Series series = bo3Series.get(gameID);
        GameMetadata meta = gameMetadata.get(gameID);
        boolean validType = meta != null && isPvpMatchType(meta.gameType);
        boolean exists = game != null || (series != null && !series.isCompleted());
        if (sessionId == null || !exists || meta == null || isShuttingDown()
                || !validType
                || !sessionId.equals(meta.seatOwners.get(playerId))) {
            connection.closeUnauthorized();
            return CompletableFuture.completedFuture(null);
        }
        cancelPvpDisconnectGrace(gameID, playerId, true);
        return addGameConnections(gameID, connection, playerId);
    }

    private static boolean isPvpMatchType(Types.GameType type) {
        return type == Types.GameType.BO1_CONSTRUCTED
                || type == Types.GameType.P2_DRAFT_GAME
                || type == Types.GameType.BO3_CONSTRUCTED
                || type == Types.GameType.P2_BO3_DRAFT_GAME;
    }

    private static boolean isPvpQueueType(Types.GameType type) {
        return isPvpMatchType(type) || type == Types.GameType.P2_DRAFT;
    }

    CompletableFuture<Void> addAuthenticatedAiConnection(UUID gameID, UUID playerId, UUID aiId, UUID sessionId,
                                                         GameEndpointInterface connection) {
        Game game = games.get(gameID);
        Bo3Series series = bo3Series.get(gameID);
        GameMetadata meta = gameMetadata.get(gameID);
        boolean validType = meta != null && (meta.gameType == AI_BO1_CONSTRUCTED
                || meta.gameType == Types.GameType.AI_DRAFT_GAME
                || meta.gameType == Types.GameType.AI_BO3_CONSTRUCTED
                || meta.gameType == Types.GameType.AI_BO3_DRAFT_GAME);
        boolean aiValid = (game != null && game.isAiPlayer(aiId))
                || (series != null && !series.isCompleted() && aiId != null && aiId.equals(series.getAiSeatId()));
        if (sessionId == null || meta == null || isShuttingDown()
                || !validType
                || !sessionId.equals(meta.seatOwners.get(playerId))
                || !aiValid) {
            connection.closeUnauthorized();
            return CompletableFuture.completedFuture(null);
        }
        return addGameConnections(gameID, connection, playerId, aiId);
    }

    CompletableFuture<Void> addAuthenticatedAiVsAiConnection(UUID gameID, UUID playerId, UUID aiId, UUID sessionId,
                                                             GameEndpointInterface connection) {
        Game game = games.get(gameID);
        GameMetadata meta = gameMetadata.get(gameID);
        if (sessionId == null || game == null || meta == null || isShuttingDown()
                || meta.gameType != AI_VS_AI
                || !sessionId.equals(meta.spectatorOwnerSessionId)
                || playerId == null || aiId == null || playerId.equals(aiId)
                || !game.isAiPlayer(playerId)
                || !game.isAiPlayer(aiId)) {
            connection.closeUnauthorized();
            return CompletableFuture.completedFuture(null);
        }
        return addGameConnections(gameID, connection, playerId, aiId);
    }

    CompletableFuture<Void> addGameConnections(UUID gameID, GameEndpointInterface connection, UUID... players) {
        if (isShuttingDown()) {
            connection.close();
            return CompletableFuture.completedFuture(null);
        }
        Bo3Series series = bo3Series.get(gameID);
        if (series != null && series.isSideboarding()) {
            for (UUID player : players) {
                if (!series.hasSeat(player)) {
                    connection.close();
                    return CompletableFuture.completedFuture(null);
                }
            }
            for (UUID player : players) {
                series.setConnection(player, connection);
            }
            for (UUID player : players) {
                Bo3Series.SeatState seat = series.getSeat(player);
                if (seat != null && !seat.ai) {
                    try {
                        connection.resendLastMessage(player);
                    } catch (IOException | EncodeException e) {
                        LOG.log(SEVERE, "Could not resume sideboarding connection seriesId=" + gameID + " playerId=" + player, e);
                    }
                }
            }
            return CompletableFuture.completedFuture(null);
        }
        Game game = games.get(gameID);
        if (game == null) {
            connection.close();
            return CompletableFuture.completedFuture(null);
        }
        return observe(game.executeControl(() -> {
            if (game.isEnded()) { connection.close(); return; }
            for (UUID player : players) {
                if (!game.isPlayer(player)) { connection.close(); return; }
            }
            for (UUID player : players) {
                game.addConnection(player, connection);
                if (series != null) {
                    series.setConnection(player, connection);
                }
            }
            for (UUID player : players) {
                try {
                    connection.resendLastMessage(player);
                } catch (IOException | EncodeException e) {
                    LOG.log(SEVERE, "Could not resume connection matchId=" + gameID + " playerId=" + player, e);
                }
            }
        }));
    }

    CompletableFuture<Void> removeGameConnection(UUID gameID, UUID playerId, GameEndpointInterface expected) {
        Bo3Series series = bo3Series.get(gameID);
        if (series != null) {
            series.removeConnection(playerId, expected);
        }
        Game game = games.get(gameID);
        GameMetadata meta = gameMetadata.get(gameID);
        boolean isPvp = meta != null && isPvpMatchType(meta.gameType);
        if (game == null) {
            if (isPvp && series != null && !series.isCompleted() && series.isSideboarding()
                    && series.getConnection(playerId) == null) {
                schedulePvpDisconnectGrace(gameID, playerId);
            }
            return CompletableFuture.completedFuture(null);
        }
        return observe(game.executeControl(() -> {
            game.removeConnection(playerId, expected);
            if (isPvp && !game.isEnded() && !isShuttingDown() && game.connections.get(playerId) == null) {
                schedulePvpDisconnectGrace(gameID, playerId);
            }
        }));
    }

    private static String disconnectKey(UUID gameID, UUID playerId) {
        return gameID + ":" + playerId;
    }

    private void cancelPvpDisconnectGrace(UUID gameID, UUID playerId, boolean notifyOpponent) {
        if (gameID == null || playerId == null) return;
        ScheduledFuture<?> prev = pvpDisconnectGraceFutures.remove(disconnectKey(gameID, playerId));
        if (prev != null) {
            prev.cancel(false);
            if (notifyOpponent) {
                notifyOpponentConnectionStatus(gameID, playerId, false, 0L, 0, "Opponent reconnected.");
            }
        }
    }

    private void schedulePvpDisconnectGrace(UUID gameID, UUID playerId) {
        if (gameID == null || playerId == null || isShuttingDown() || hygieneExecutor.isShutdown()) {
            return;
        }
        String key = disconnectKey(gameID, playerId);
        if (pvpDisconnectGraceFutures.containsKey(key)) {
            return;
        }
        long graceMs = this.pvpDisconnectGraceMillis;
        long nowMs = clockMillis.getAsLong();
        long deadlineMs = nowMs + graceMs;
        int remainingSec = (int) Math.max(1L, (graceMs + 999L) / 1000L);
        ScheduledFuture<?> future = hygieneExecutor.schedule(
                () -> executePvpDisconnectForfeit(gameID, playerId),
                graceMs,
                TimeUnit.MILLISECONDS);
        ScheduledFuture<?> existing = pvpDisconnectGraceFutures.putIfAbsent(key, future);
        if (existing != null) {
            future.cancel(false);
            return;
        }
        notifyOpponentConnectionStatus(gameID, playerId, true, deadlineMs, remainingSec,
                "Opponent disconnected. Auto-forfeit in " + remainingSec + "s if they do not reconnect.");
    }

    private void executePvpDisconnectForfeit(UUID gameID, UUID playerId) {
        pvpDisconnectGraceFutures.remove(disconnectKey(gameID, playerId));
        if (isShuttingDown()) return;
        GameMetadata meta = gameMetadata.get(gameID);
        UUID ownerSessionId = meta != null ? meta.seatOwners.get(playerId) : null;
        Bo3Series series = bo3Series.get(gameID);
        if (series != null && !series.isCompleted()) {
            if (series.getConnection(playerId) != null) {
                return;
            }
            Game activeGame = games.get(gameID);
            if (activeGame != null && activeGame.connections.get(playerId) != null) {
                return;
            }
            if (ownerSessionId != null) {
                queueDodgeTracker.recordDisconnectForfeit(ownerSessionId);
            }
            LOG.info(() -> "PvP Bo3 disconnect grace expired; forfeiting seriesId=" + gameID + " playerId=" + playerId);
            forfeitBo3Series(gameID, playerId, ServerGameMessages.GameEndReason.GAME_END_DISCONNECT);
            return;
        }
        Game game = games.get(gameID);
        if (game == null || game.isEnded()) {
            return;
        }
        observe(game.executeControl(() -> {
            if (game.isEnded() || game.connections.get(playerId) != null) {
                return;
            }
            if (ownerSessionId != null) {
                queueDodgeTracker.recordDisconnectForfeit(ownerSessionId);
            }
            LOG.info(() -> "PvP match disconnect grace expired; forfeiting matchId=" + gameID + " playerId=" + playerId);
            game.gameEnd(playerId, false, ServerGameMessages.GameEndReason.GAME_END_DISCONNECT);
        }));
    }

    private void notifyOpponentConnectionStatus(UUID gameID, UUID subjectPlayerId,
                                                boolean disconnected, long deadlineEpochMs,
                                                int remainingSeconds, String statusMessage) {
        ServerGameMessage.Builder msg = ServerGameMessage.newBuilder()
                .setConnectionStatusUpdate(ServerGameMessages.ConnectionStatusUpdate.newBuilder()
                        .setPlayerId(subjectPlayerId.toString())
                        .setDisconnected(disconnected)
                        .setForfeitDeadlineEpochMs(deadlineEpochMs)
                        .setRemainingSeconds(remainingSeconds)
                        .setStatusMessage(statusMessage == null ? "" : statusMessage));
        Bo3Series series = bo3Series.get(gameID);
        if (series != null && series.isSideboarding()) {
            UUID oppId = series.getOpponentSeatId(subjectPlayerId);
            GameEndpointInterface oppConn = oppId == null ? null : series.getConnection(oppId);
            if (oppConn != null) {
                try {
                    oppConn.send(msg, oppId);
                } catch (IOException | EncodeException ignored) {
                }
            }
            return;
        }
        Game game = games.get(gameID);
        if (game == null || game.isEnded()) return;
        UUID oppId = game.getOpponentId(subjectPlayerId);
        GameEndpointInterface oppConn = oppId == null ? null : game.connections.get(oppId);
        if (oppConn != null) {
            try {
                oppConn.send(msg, oppId);
            } catch (IOException | EncodeException ignored) {
            }
        }
    }

    private void registerGame(Game game, GameMetadata metadata, Runnable notifyPlayers) {
        // Registration precedes notification so a client can immediately open its match socket.
        games.put(game.getId(), game);
        if (metadata != null) {
            gameMetadata.put(game.getId(), metadata);
        }
        observe(game.executeControl(() -> { if (!game.isEnded()) notifyPlayers.run(); }));
    }

    public com.visitor.game.AiStrategy.StrategyProfile getAiStrategyProfile(UUID gameId) {
        if (gameId == null) return com.visitor.game.AiStrategy.StrategyProfile.IMPROVED;
        return matchAiProfiles.getOrDefault(gameId, com.visitor.game.AiStrategy.StrategyProfile.IMPROVED);
    }

    public synchronized SealedPoolRecord openSealedPool(UUID sessionId, String username, Types.CardFormat cardFormat) {
        if (isShuttingDown()) return null;
        Types.CardFormat normalized = com.visitor.game.CardFormatRules.normalize(cardFormat);
        long seed = com.visitor.game.MatchRng.randomSeed();
        com.visitor.game.SealedPoolGenerator.GeneratedPool generated =
                com.visitor.game.SealedPoolGenerator.generate(normalized, seed);
        SealedPoolRecord record = new SealedPoolRecord(
                UUID.randomUUID(), sessionId, normalized, generated.canonicalEntries,
                seed, clockMillis.getAsLong());
        sealedPools.put(record.poolId, record);
        LOG.info(() -> "Opened 6-pack Sealed pool poolId=" + record.poolId
                + " format=" + normalized + " cards=" + generated.totalCards
                + " sessionId=" + sessionId);
        sendProfileMessageSafely(sessionId, username,
                ServerMessage.newBuilder().setSealedPoolResponse(
                        ServerMessages.SealedPoolResponse.newBuilder()
                                .setPool(record.toProto())
                                .setRejected(false)),
                "sealed pool " + record.poolId);
        return record;
    }

    /**
     * Universal queue cancellation ({@code OMEN-MODES-001}): removes a session from
     * {@code BO1_CONSTRUCTED}, {@code BO3_CONSTRUCTED}, {@code P2_DRAFT}, draft game queues,
     * and Sealed queues without dropping the player's WebSocket connection.
     */
    public synchronized ServerMessages.CancelQueueResponse cancelQueue(
            UUID sessionId, String username, Types.GameType requestedType) {
        boolean cancelAll = (requestedType == null || requestedType == Types.GameType.NOGAME);
        boolean removed = false;
        Types.GameType cancelledType = requestedType == null ? Types.GameType.NOGAME : requestedType;

        if (cancelAll || requestedType == Types.GameType.BO1_CONSTRUCTED) {
            if (removeFromQueueList(Bo1ConstructedQueue, sessionId, username)) {
                removed = true;
                cancelledType = Types.GameType.BO1_CONSTRUCTED;
            }
        }
        if (cancelAll || requestedType == Types.GameType.BO3_CONSTRUCTED) {
            if (removeFromQueueList(Bo3ConstructedQueue, sessionId, username)) {
                removed = true;
                cancelledType = Types.GameType.BO3_CONSTRUCTED;
            }
        }
        if (cancelAll || requestedType == Types.GameType.P2_DRAFT) {
            if (removeFromQueueList(P2DraftQueue, sessionId, username)) {
                removed = true;
                cancelledType = Types.GameType.P2_DRAFT;
            }
        }
        if (cancelAll || requestedType == Types.GameType.P2_DRAFT_GAME) {
            if (removeFromDraftGameQueue(P2DraftGameQueue, sessionId, username)) {
                removed = true;
                cancelledType = Types.GameType.P2_DRAFT_GAME;
            }
        }
        if (cancelAll || requestedType == Types.GameType.P2_BO3_DRAFT_GAME) {
            if (removeFromDraftGameQueue(P2Bo3DraftGameQueue, sessionId, username)) {
                removed = true;
                cancelledType = Types.GameType.P2_BO3_DRAFT_GAME;
            }
        }
        if (cancelAll || requestedType == Types.GameType.SEALED_BO1) {
            if (removeFromQueueList(SealedBo1Queue, sessionId, username)) {
                removed = true;
                cancelledType = Types.GameType.SEALED_BO1;
            }
        }
        if (cancelAll || requestedType == Types.GameType.SEALED_BO3) {
            if (removeFromQueueList(SealedBo3Queue, sessionId, username)) {
                removed = true;
                cancelledType = Types.GameType.SEALED_BO3;
            }
        }
        final boolean wasRemoved = removed;
        LOG.info(() -> "CancelQueue sessionId=" + sessionId + " requested=" + requestedType
                + " cancelled=" + wasRemoved);
        return ServerMessages.CancelQueueResponse.newBuilder()
                .setCancelled(removed)
                .setGameType(cancelledType)
                .setStatusMessage(removed ? "Removed from matchmaking queue." : "No active queue entry found.")
                .build();
    }

    private static boolean removeFromQueueList(Arraylist<QueuePlayer> queue, UUID sessionId, String username) {
        if (queue == null || queue.isEmpty()) return false;
        boolean removed = false;
        for (int i = queue.size() - 1; i >= 0; i--) {
            if (queue.get(i).isSamePlayer(sessionId, username)) {
                queue.remove(i);
                removed = true;
            }
        }
        return removed;
    }

    private static boolean removeFromDraftGameQueue(Map<UUID, QueuePlayer> queue, UUID sessionId, String username) {
        if (queue == null || queue.isEmpty()) return false;
        boolean removed = false;
        java.util.Iterator<Map.Entry<UUID, QueuePlayer>> it = queue.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, QueuePlayer> e = it.next();
            if (e.getValue() != null && e.getValue().isSamePlayer(sessionId, username)) {
                it.remove();
                removed = true;
            }
        }
        return removed;
    }

    synchronized void joinQueue(String username, Types.GameType gameType, String[] decklist, String[] aiDecklist, UUID draftId) {
        joinQueue(null, username, gameType, decklist, new String[0], aiDecklist, new String[0], draftId, "",
                Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, Types.AiDifficulty.AI_DIFFICULTY_STANDARD, null);
    }

    synchronized void joinQueue(String username, Types.GameType gameType, String[] decklist, String[] aiDecklist, UUID draftId, String tutorialScenarioId) {
        joinQueue(null, username, gameType, decklist, new String[0], aiDecklist, new String[0], draftId, tutorialScenarioId,
                Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, Types.AiDifficulty.AI_DIFFICULTY_STANDARD, null);
    }

    synchronized void joinQueue(UUID sessionId, String username, Types.GameType gameType, String[] decklist,
                                String[] aiDecklist, UUID draftId, String tutorialScenarioId) {
        joinQueue(sessionId, username, gameType, decklist, new String[0], aiDecklist, new String[0], draftId, tutorialScenarioId,
                Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, Types.AiDifficulty.AI_DIFFICULTY_STANDARD, null);
    }

    synchronized void joinQueue(UUID sessionId, String username, Types.GameType gameType,
                                String[] decklist, String[] sideboard,
                                String[] aiDecklist, String[] aiSideboard,
                                UUID draftId, String tutorialScenarioId) {
        joinQueue(sessionId, username, gameType, decklist, sideboard, aiDecklist, aiSideboard, draftId, tutorialScenarioId,
                Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, Types.AiDifficulty.AI_DIFFICULTY_STANDARD, null);
    }

    synchronized void joinQueue(UUID sessionId, String username, Types.GameType gameType,
                                String[] decklist, String[] sideboard,
                                String[] aiDecklist, String[] aiSideboard,
                                UUID draftId, String tutorialScenarioId,
                                Types.CardFormat cardFormat, Types.AiDifficulty aiDifficulty,
                                UUID sealedPoolId) {
        if (isShuttingDown()) {
            LOG.warning(() -> "Rejected queue join during shutdown player=" + EndpointSecuritySupport.sanitizeForLog(username)
                    + " gameType=" + gameType);
            return;
        }
        if (decklist != null && decklist.length > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES) {
            throw new IllegalArgumentException("Decklist exceeds maximum allowed entry count");
        }
        if (sideboard != null && sideboard.length > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES) {
            throw new IllegalArgumentException("Sideboard exceeds maximum allowed entry count");
        }
        if (aiDecklist != null && aiDecklist.length > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES) {
            throw new IllegalArgumentException("AI decklist exceeds maximum allowed entry count");
        }
        if (aiSideboard != null && aiSideboard.length > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES) {
            throw new IllegalArgumentException("AI sideboard exceeds maximum allowed entry count");
        }
        if (sessionId != null) {
            enforceSessionConcurrencyLimits(sessionId, gameType);
            if (isPvpQueueType(gameType)) {
                long cooldownMs = queueDodgeTracker.remainingCooldownMillis(sessionId);
                if (cooldownMs > 0L) {
                    long sec = Math.max(1L, (cooldownMs + 999L) / 1000L);
                    throw new IllegalArgumentException("Queue cooldown active: please wait " + sec + "s");
                }
            }
        }
        Types.CardFormat format = com.visitor.game.CardFormatRules.normalize(cardFormat);
        Types.AiDifficulty difficulty = com.visitor.game.CardFormatRules.normalizeDifficulty(aiDifficulty);
        switch (gameType) {
            case AI_BO1_CONSTRUCTED:
                startAiGame(sessionId, username, decklist, aiDecklist, format, difficulty);
                break;
            case AI_BO3_CONSTRUCTED:
                startAiBo3Game(sessionId, username, decklist, sideboard, aiDecklist, aiSideboard, format, difficulty);
                break;
            case AI_VS_AI:
                startAiVsAiGame(sessionId, username, decklist, aiDecklist, format);
                break;
            case BO1_CONSTRUCTED:
                join1Bo1ConstructedQueue(sessionId, username, decklist, format);
                break;
            case BO3_CONSTRUCTED:
                joinBo3ConstructedQueue(sessionId, username, decklist, sideboard, format);
                break;
            case P2_DRAFT:
                joinP2DraftQueue(sessionId, username, format);
                break;
            case AI_DRAFT:
                startAiDraft(sessionId, username, format);
                break;
            case P2_DRAFT_GAME:
                joinP2DraftGameQueue(sessionId, draftId, username, decklist);
                break;
            case P2_BO3_DRAFT_GAME:
                joinP2Bo3DraftGameQueue(sessionId, draftId, username, decklist, sideboard);
                break;
            case AI_DRAFT_GAME:
                startAiDraftGame(sessionId, draftId, username, decklist, difficulty);
                break;
            case AI_BO3_DRAFT_GAME:
                startAiBo3DraftGame(sessionId, draftId, username, decklist, sideboard, difficulty);
                break;
            case SEALED_BO1:
                joinSealedQueue(sessionId, username, sealedPoolId, decklist, sideboard, format, false);
                break;
            case SEALED_BO3:
                joinSealedQueue(sessionId, username, sealedPoolId, decklist, sideboard, format, true);
                break;
            case AI_SEALED_BO1:
                startAiSealedGame(sessionId, username, sealedPoolId, decklist, sideboard, format, difficulty, false);
                break;
            case AI_SEALED_BO3:
                startAiSealedGame(sessionId, username, sealedPoolId, decklist, sideboard, format, difficulty, true);
                break;
            case TUTORIAL:
                startTutorialGame(sessionId, username, tutorialScenarioId);
                break;
        }
    }

    private void enforceSessionConcurrencyLimits(UUID sessionId, Types.GameType requestedType) {
        for (java.util.Map.Entry<UUID, GameMetadata> entry : new ArrayList<>(gameMetadata.entrySet())) {
            UUID gid = entry.getKey();
            Game game = games.get(gid);
            Bo3Series series = bo3Series.get(gid);
            boolean active = (game != null && !game.isEnded()) || (series != null && !series.isCompleted());
            if (!active) {
                gameMetadata.remove(gid, entry.getValue());
                continue;
            }
            GameMetadata meta = entry.getValue();
            boolean ownsSeat = meta.seatOwners.containsValue(sessionId);
            boolean ownsSpectator = sessionId.equals(meta.spectatorOwnerSessionId);
            if (!ownsSeat && !ownsSpectator) {
                continue;
            }
            boolean isPvp = meta.gameType == Types.GameType.BO1_CONSTRUCTED
                    || meta.gameType == Types.GameType.P2_DRAFT_GAME
                    || meta.gameType == Types.GameType.BO3_CONSTRUCTED
                    || meta.gameType == Types.GameType.P2_BO3_DRAFT_GAME;
            if (isPvp) {
                throw new IllegalArgumentException("Session already has an active match");
            }
            // Replace prior solo match cleanly so a session cannot spawn unbounded solo matches.
            if (meta.gameType == TUTORIAL) {
                endTutorialSession(gid);
            } else if (series != null) {
                abortSoloBo3Series(gid);
            } else {
                removeGame(gid, null);
            }
        }
        if (requestedType == Types.GameType.P2_DRAFT) {
            for (Draft draft : new ArrayList<>(drafts.values())) {
                if (draft.isCompleted() || draft.isClosed()) continue;
                java.util.Map<UUID, UUID> owners = draftSeatOwners.get(draft.getId());
                if (owners != null && owners.containsValue(sessionId)) {
                    throw new IllegalArgumentException("Session already has an active draft");
                }
            }
        }
    }

    private boolean sessionOwnsDraft(UUID sessionId, UUID draftId) {
        if (sessionId == null) return true;
        java.util.Map<UUID, UUID> owners = draftSeatOwners.get(draftId);
        return owners != null && owners.containsValue(sessionId);
    }

    private void joinP2DraftGameQueue(UUID sessionId, UUID draftId, String username, String[] decklist) {
        Draft draft = drafts.get(draftId);
        if (draft == null || !draft.isCompleted() || !sessionOwnsDraft(sessionId, draftId)) return;
        try { decklist = draft.buildDecklist(username, decklist); }
        catch (IllegalArgumentException e) {
            LOG.warning(() -> "Rejected draft deck draftId=" + draftId + " player=" + EndpointSecuritySupport.sanitizeForLog(username)
                    + " reason=" + e.getMessage());
            return;
        }
        if (!P2DraftGameQueue.containsKey(draftId)) {
            LOG.info(() -> "Queued player=" + EndpointSecuritySupport.sanitizeForLog(username) + " queue=P2_DRAFT_GAME draftId=" + draftId);
            P2DraftGameQueue.put(draftId, new QueuePlayer(username, decklist, sessionId));
        } else {
            QueuePlayer queued = P2DraftGameQueue.get(draftId);
            if ((sessionId != null && sessionId.equals(queued.sessionId))
                    || (sessionId == null && queued.username.equals(username))) {
                return;
            }
            QueuePlayer waitingPlayer = P2DraftGameQueue.remove(draftId);
            Game game = newRecordedGame();
            LOG.info(() -> "Starting match matchId=" + game.getId() + " type=P2_DRAFT_GAME draftId=" + draftId
                    + " players=" + EndpointSecuritySupport.sanitizeForLog(waitingPlayer.username)
                    + "," + EndpointSecuritySupport.sanitizeForLog(username));
            game.addToHistory("Game Type: Draft");
            game.addToHistory(waitingPlayer.username + ":\n" + Arrays.toString(waitingPlayer.decklist));
            game.addToHistory(username + ":\n" + Arrays.toString(decklist));
            Player p1 = new Player(game, waitingPlayer.username, waitingPlayer.decklist);
            Player p2 = new Player(game, username, decklist);
            applyPlayerCosmetics(p1, waitingPlayer.sessionId);
            applyPlayerCosmetics(p2, sessionId);
            game.addPlayers(p1, p2);
            java.util.Map<UUID, UUID> owners = new java.util.HashMap<>();
            if (waitingPlayer.sessionId != null) owners.put(p1.getId(), waitingPlayer.sessionId);
            if (sessionId != null) owners.put(p2.getId(), sessionId);
            PrivateLobbyManager.PrivateDraftSettings privateDraft =
                    privateLobbyManager.consumePrivateDraftSettings(draftId);
            boolean isPrivate = privateDraft != null;
            boolean allowSpec = isPrivate && privateDraft.allowSpectators;
            String roomCode = isPrivate ? privateDraft.roomCode : "";
            evictDraft(draftId);
            if (!roomCode.isEmpty()) {
                privateLobbyManager.registerActiveMatch(roomCode, game.getId());
            }
            GameMetadata meta = new GameMetadata(
                    Types.GameType.P2_DRAFT_GAME, owners, null, Collections.emptyMap(),
                    isPrivate, allowSpec, roomCode);
            registerGame(game, meta, () -> {
                sendProfileMessageSafely(waitingPlayer.sessionId, waitingPlayer.username,
                        ServerMessage.newBuilder().setNewGame(NewGame.newBuilder()
                                .setGameType(Types.GameType.P2_DRAFT_GAME)
                                .setGame(game.toGameState(p1.getId(), false))
                                .setRoomCode(roomCode)
                                .setAllowSpectators(allowSpec)
                                .setIsPrivate(isPrivate)
                                .setIsSpectator(false)),
                        "draft match " + game.getId());
                sendProfileMessageSafely(sessionId, username,
                        ServerMessage.newBuilder().setNewGame(NewGame.newBuilder()
                                .setGameType(Types.GameType.P2_DRAFT_GAME)
                                .setGame(game.toGameState(p2.getId(), false))
                                .setRoomCode(roomCode)
                                .setAllowSpectators(allowSpec)
                                .setIsPrivate(isPrivate)
                                .setIsSpectator(false)),
                        "draft match " + game.getId());
            });
        }
    }

    private int resolvePlayerMmr(UUID sessionId, boolean draftLadder) {
        if (sessionId == null) {
            return PlayerRankRecord.DEFAULT_RATING;
        }
        try {
            PlayerProfileRecord profile = persistenceProvider.profiles().findById(sessionId).orElse(null);
            if (profile != null) {
                PlayerRankRecord rank = draftLadder ? profile.draftRank : profile.constructedRank;
                if (rank != null) {
                    return rank.rating;
                }
            }
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "Failed to resolve MMR for sessionId=" + sessionId, ex);
        }
        return PlayerRankRecord.DEFAULT_RATING;
    }

    public synchronized int tryPairQueuedPlayers() {
        int started = 0;
        for (RankedMatchmakingQueue.MatchedPair pair : constructedMatchmaker.matchWaitingPlayers()) {
            startBo1ConstructedMatch(pair.first, pair.second);
            started++;
        }
        for (RankedMatchmakingQueue.MatchedPair pair : bo3ConstructedMatchmaker.matchWaitingPlayers()) {
            startBo3ConstructedMatch(pair.first, pair.second);
            started++;
        }
        for (RankedMatchmakingQueue.MatchedPair pair : draftMatchmaker.matchWaitingPlayers()) {
            startP2Draft(pair.first, pair.second);
            started++;
        }
        for (RunMatchmakingQueue.MatchedRunPair pair : constructedRunMatchmaker.matchWaitingRuns()) {
            if (startRunMatch(pair.first, pair.second)) {
                started++;
            }
        }
        for (RunMatchmakingQueue.MatchedRunPair pair : draftRunMatchmaker.matchWaitingRuns()) {
            if (startRunMatch(pair.first, pair.second)) {
                started++;
            }
        }
        for (RunMatchmakingQueue.MatchedRunPair pair : constructedBo3RunMatchmaker.matchWaitingRuns()) {
            if (startRunMatch(pair.first, pair.second)) {
                started++;
            }
        }
        for (RunMatchmakingQueue.MatchedRunPair pair : draftBo3RunMatchmaker.matchWaitingRuns()) {
            if (startRunMatch(pair.first, pair.second)) {
                started++;
            }
        }
        return started;
    }

    private void joinP2DraftQueue(UUID sessionId, String username, Types.CardFormat cardFormat) {
        evictAbandonedDrafts(clockMillis.getAsLong());
        if (draftMatchmaker.containsPlayer(sessionId, username)) {
            return;
        }
        Types.CardFormat format = com.visitor.game.CardFormatRules.normalize(cardFormat);
        int mmr = resolvePlayerMmr(sessionId, true);
        QueuePlayer incoming = new QueuePlayer(username, null, new String[0], sessionId, mmr,
                clockMillis.getAsLong(), format, null);
        RankedMatchmakingQueue.MatchedPair matched = draftMatchmaker.enqueueAndTryMatch(incoming);
        if (matched == null) {
            LOG.info(() -> "Queued player=" + EndpointSecuritySupport.sanitizeForLog(username)
                    + " queue=P2_DRAFT format=" + format + " mmr=" + mmr);
        } else {
            startP2Draft(matched.first, matched.second);
        }
    }

    private void startP2Draft(QueuePlayer waitingPlayer, QueuePlayer incoming) {
        Types.CardFormat format = com.visitor.game.CardFormatRules.normalize(waitingPlayer.cardFormat);
        Draft draft = new Draft(waitingPlayer.username, incoming.username, false, format);
        drafts.put(draft.getId(), draft);
        java.util.Map<UUID, UUID> seatOwners = new java.util.HashMap<>();
        UUID p1Id = draft.getHumanPlayerId(waitingPlayer.username);
        UUID p2Id = draft.getHumanPlayerId(incoming.username);
        if (p1Id != null && waitingPlayer.sessionId != null) seatOwners.put(p1Id, waitingPlayer.sessionId);
        if (p2Id != null && incoming.sessionId != null) seatOwners.put(p2Id, incoming.sessionId);
        if (!seatOwners.isEmpty()) {
            draftSeatOwners.put(draft.getId(), seatOwners);
        }
        LOG.info(() -> "Starting draft draftId=" + draft.getId() + " type=P2_DRAFT format=" + format + " players="
                + EndpointSecuritySupport.sanitizeForLog(waitingPlayer.username)
                + "," + EndpointSecuritySupport.sanitizeForLog(incoming.username));
        sendProfileMessageSafely(waitingPlayer.sessionId, waitingPlayer.username,
                ServerMessage.newBuilder().setNewDraft(ServerMessages.NewDraft.newBuilder()
                        .setDraft(draft.toDraftState(waitingPlayer.username, false))),
                "draft " + draft.getId());
        sendProfileMessageSafely(incoming.sessionId, incoming.username,
                ServerMessage.newBuilder().setNewDraft(ServerMessages.NewDraft.newBuilder()
                        .setDraft(draft.toDraftState(incoming.username, false))),
                "draft " + draft.getId());
    }

    private void startAiDraft(UUID sessionId, String username, Types.CardFormat cardFormat) {
        evictAbandonedDrafts(System.currentTimeMillis());
        for (Draft existing : new ArrayList<>(drafts.values())) {
            if (!existing.isAiDraft()) continue;
            java.util.Map<UUID, UUID> owners = draftSeatOwners.get(existing.getId());
            boolean matchesSession = sessionId != null && owners != null && owners.containsValue(sessionId);
            boolean matchesLegacy = sessionId == null && existing.hasHumanPlayer(username);
            if (matchesSession || matchesLegacy) {
                evictDraft(existing.getId());
            }
        }
        Types.CardFormat format = com.visitor.game.CardFormatRules.normalize(cardFormat);
        Draft draft = new Draft(username, "Draft AI", true, format);
        drafts.put(draft.getId(), draft);
        if (sessionId != null) {
            UUID humanId = draft.getHumanPlayerId(username);
            if (humanId != null) {
                java.util.Map<UUID, UUID> seatOwners = new java.util.HashMap<>();
                seatOwners.put(humanId, sessionId);
                draftSeatOwners.put(draft.getId(), seatOwners);
            }
        }
        LOG.info(() -> "Starting draft draftId=" + draft.getId() + " type=AI_DRAFT format=" + format + " player="
                + EndpointSecuritySupport.sanitizeForLog(username));
        sendProfileMessageSafely(sessionId, username,
                ServerMessage.newBuilder().setNewDraft(ServerMessages.NewDraft.newBuilder()
                        .setDraft(draft.toDraftState(username, false))),
                "AI draft " + draft.getId());
    }

    private void startAiDraftGame(UUID sessionId, UUID draftId, String username, String[] decklist,
                                  Types.AiDifficulty aiDifficulty) {
        Draft draft = drafts.get(draftId);
        if (draft == null || !draft.isAiDraft() || !draft.isCompleted() || !sessionOwnsDraft(sessionId, draftId)) return;
        String[] humanDeck;
        try {
            humanDeck = draft.buildDecklist(username, decklist);
        } catch (IllegalArgumentException ex) {
            return;
        }
        Types.CardFormat format = draft.getCardFormat();
        Types.AiDifficulty difficulty = com.visitor.game.CardFormatRules.normalizeDifficulty(aiDifficulty);
        String[] aiDeck = draft.getAiDecklist();
        Game game = newRecordedGame();
        matchAiProfiles.put(game.getId(), com.visitor.game.CardFormatRules.toStrategyProfile(difficulty));
        LOG.info(() -> "Starting match matchId=" + game.getId() + " type=AI_DRAFT_GAME draftId=" + draftId
                + " difficulty=" + difficulty + " player=" + EndpointSecuritySupport.sanitizeForLog(username));
        AiPlayer aiPlayer = new AiPlayer(game, "Draft AI", aiDeck);
        Player human = new Player(game, username, humanDeck);
        applyPlayerCosmetics(human, sessionId);
        game.addToHistory("Game Type: AI Draft");
        game.addToHistory(username + ":\n" + Arrays.toString(humanDeck));
        game.addToHistory("Draft AI:\n" + Arrays.toString(aiDeck));
        game.addPlayers(aiPlayer, human);
        java.util.Map<UUID, UUID> owners = new java.util.HashMap<>();
        if (sessionId != null) owners.put(human.getId(), sessionId);
        evictDraft(draftId);
        registerGame(game, new GameMetadata(Types.GameType.AI_DRAFT_GAME, owners, null), () -> {
            sendProfileMessageSafely(sessionId, username,
                    ServerMessage.newBuilder().setNewGame(NewGame.newBuilder()
                            .setGameType(Types.GameType.AI_DRAFT_GAME)
                            .setAiId(aiPlayer.getId().toString())
                            .setCardFormat(format)
                            .setAiDifficulty(difficulty)
                            .setGame(game.toGameState(human.getId(), false))),
                    "AI draft match " + game.getId());
        });
    }

    private void join1Bo1ConstructedQueue(UUID sessionId, String username, String[] decklist, Types.CardFormat cardFormat) {
        Types.CardFormat format = com.visitor.game.CardFormatRules.normalize(cardFormat);
        Deck.validateConstructedDecklist(decklist, format);
        if (constructedMatchmaker.containsPlayer(sessionId, username)) {
            return;
        }
        int mmr = resolvePlayerMmr(sessionId, false);
        QueuePlayer incoming = new QueuePlayer(username, decklist, new String[0], sessionId, mmr,
                clockMillis.getAsLong(), format, null);
        RankedMatchmakingQueue.MatchedPair matched = constructedMatchmaker.enqueueAndTryMatch(incoming);
        if (matched == null) {
            LOG.info(() -> "Queued player=" + EndpointSecuritySupport.sanitizeForLog(username)
                    + " queue=BO1_CONSTRUCTED format=" + format + " mmr=" + mmr);
        } else {
            startBo1ConstructedMatch(matched.first, matched.second);
        }
    }

    private void startBo1ConstructedMatch(QueuePlayer waitingPlayer, QueuePlayer incoming) {
        Types.CardFormat format = com.visitor.game.CardFormatRules.normalize(waitingPlayer.cardFormat);
        Game game = newRecordedGame();
        LOG.info(() -> "Starting match matchId=" + game.getId() + " type=BO1_CONSTRUCTED format=" + format + " players="
                + EndpointSecuritySupport.sanitizeForLog(waitingPlayer.username)
                + "," + EndpointSecuritySupport.sanitizeForLog(incoming.username));
        game.addToHistory("Game Type: Best-of-1 (" + com.visitor.game.CardFormatRules.displayName(format) + ")");
        game.addToHistory(waitingPlayer.username + ":\n" + Arrays.toString(waitingPlayer.decklist));
        game.addToHistory(incoming.username + ":\n" + Arrays.toString(incoming.decklist));
        Player p1 = new Player(game, waitingPlayer.username, waitingPlayer.decklist);
        Player p2 = new Player(game, incoming.username, incoming.decklist);
        applyPlayerCosmetics(p1, waitingPlayer.sessionId);
        applyPlayerCosmetics(p2, incoming.sessionId);
        game.addPlayers(p1, p2);
        java.util.Map<UUID, UUID> owners = new java.util.HashMap<>();
        if (waitingPlayer.sessionId != null) owners.put(p1.getId(), waitingPlayer.sessionId);
        if (incoming.sessionId != null) owners.put(p2.getId(), incoming.sessionId);
        registerGame(game, new GameMetadata(Types.GameType.BO1_CONSTRUCTED, owners, null), () -> {
            sendProfileMessageSafely(waitingPlayer.sessionId, waitingPlayer.username,
                    ServerMessage.newBuilder().setNewGame(NewGame.newBuilder()
                            .setGameType(Types.GameType.BO1_CONSTRUCTED)
                            .setCardFormat(format)
                            .setGame(game.toGameState(p1.getId(), false))),
                    "constructed match " + game.getId());
            sendProfileMessageSafely(incoming.sessionId, incoming.username,
                    ServerMessage.newBuilder().setNewGame(NewGame.newBuilder()
                            .setGameType(Types.GameType.BO1_CONSTRUCTED)
                            .setCardFormat(format)
                            .setGame(game.toGameState(p2.getId(), false))),
                    "constructed match " + game.getId());
        });
    }

    private void startAiGame(UUID sessionId, String username, String[] decklist, String[] aiDecklist,
                             Types.CardFormat cardFormat, Types.AiDifficulty aiDifficulty) {
        Types.CardFormat format = com.visitor.game.CardFormatRules.normalize(cardFormat);
        Types.AiDifficulty difficulty = com.visitor.game.CardFormatRules.normalizeDifficulty(aiDifficulty);
        Deck.validateConstructedDecklist(decklist, format);
        String[] effectiveAiDeck = aiDecklist;
        String aiName = "AI Player";
        if (effectiveAiDeck != null && effectiveAiDeck.length > 0) {
            Deck.validateConstructedDecklist(effectiveAiDeck, format);
        } else {
            com.visitor.game.AiDeckCatalog.ArchetypeDeck archetype =
                    com.visitor.game.AiDeckCatalog.pickForFormat(format, 0);
            effectiveAiDeck = archetype.mainDeckArray();
            aiName = "AI (" + archetype.displayName + ")";
        }
        Game game = newRecordedGame();
        matchAiProfiles.put(game.getId(), com.visitor.game.CardFormatRules.toStrategyProfile(difficulty));
        LOG.info(() -> "Starting match matchId=" + game.getId() + " type=AI_BO1_CONSTRUCTED format=" + format
                + " difficulty=" + difficulty + " player=" + EndpointSecuritySupport.sanitizeForLog(username));
        game.addToHistory("Game Type: AI Best-of-1 (" + com.visitor.game.CardFormatRules.displayName(format) + ")");
        game.addToHistory(username + ":\n" + Arrays.toString(decklist));
        AiPlayer aiPlayer = new AiPlayer(game, aiName, effectiveAiDeck);
        Player human = new Player(game, username, decklist);
        applyPlayerCosmetics(human, sessionId);
        game.addPlayers(aiPlayer, human);
        java.util.Map<UUID, UUID> owners = new java.util.HashMap<>();
        if (sessionId != null) owners.put(human.getId(), sessionId);
        registerGame(game, new GameMetadata(AI_BO1_CONSTRUCTED, owners, null), () -> {
            sendProfileMessageSafely(sessionId, username,
                    ServerMessage.newBuilder().setNewGame(NewGame.newBuilder()
                            .setGameType(AI_BO1_CONSTRUCTED)
                            .setAiId(aiPlayer.getId().toString())
                            .setCardFormat(format)
                            .setAiDifficulty(difficulty)
                            .setGame(game.toGameState(human.getId(), false))),
                    "AI constructed match " + game.getId());
        });
    }

    private void startAiVsAiGame(UUID sessionId, String username, String[] decklist, String[] aiDecklist,
                                 Types.CardFormat cardFormat) {
        Types.CardFormat format = com.visitor.game.CardFormatRules.normalize(cardFormat);
        if (decklist != null && decklist.length > 0) {
            Deck.validateConstructedDecklist(decklist, format);
        }
        if (aiDecklist != null && aiDecklist.length > 0) {
            Deck.validateConstructedDecklist(aiDecklist, format);
        }
        String[] mirrorDeck = decklist == null || decklist.length == 0
                ? com.visitor.game.AiDeckCatalog.pickForFormat(format, 0).mainDeckArray()
                : Arrays.copyOf(decklist, decklist.length);
        Game game = newRecordedGame();
        LOG.info(() -> "Starting match matchId=" + game.getId() + " type=AI_VS_AI format=" + format + " spectator="
                + EndpointSecuritySupport.sanitizeForLog(username));
        AiPlayer first = new AiPlayer(game, "Mirror AI Alpha", mirrorDeck);
        AiPlayer second = new AiPlayer(game, "Mirror AI Omega",
                aiDecklist == null || aiDecklist.length == 0 ? mirrorDeck : aiDecklist);
        game.addToHistory("Game Type: AI vs AI match");
        game.addToHistory("Alpha: " + Arrays.toString(mirrorDeck));
        game.addToHistory("Omega: " + Arrays.toString(aiDecklist == null || aiDecklist.length == 0 ? mirrorDeck : aiDecklist));
        game.addPlayers(first, second);
        registerGame(game, new GameMetadata(AI_VS_AI, Collections.emptyMap(), sessionId), () -> {
            try {
                GeneralEndpoint connection = resolveProfileConnection(sessionId, username);
                if (connection == null) {
                    games.remove(game.getId(), game);
                    gameMetadata.remove(game.getId());
                    game.close();
                    return;
                }
                connection.send(ServerMessage.newBuilder()
                        .setNewGame(NewGame.newBuilder()
                                .setGameType(AI_VS_AI)
                                .setAiId(second.getId().toString())
                                .setCardFormat(format)
                                .setGame(game.toGameState(first.getId(), false))));
            } catch (IOException | EncodeException ex) {
                LOG.log(SEVERE, "Could not start AI mirror match matchId=" + game.getId(), ex);
                games.remove(game.getId(), game);
                gameMetadata.remove(game.getId());
                game.close();
            }
        });
    }

    // ── 6-Pack Sealed Mode (OMEN-MODES-001) ──────────────────────────────────

    private SealedPoolRecord requireOwnedSealedPool(UUID sessionId, UUID sealedPoolId) {
        if (sealedPoolId == null) {
            throw new IllegalArgumentException("Sealed pool ID is required");
        }
        SealedPoolRecord pool = sealedPools.get(sealedPoolId);
        if (pool == null) {
            throw new IllegalArgumentException("Sealed pool not found: " + sealedPoolId);
        }
        if (sessionId != null && pool.ownerSessionId != null && !sessionId.equals(pool.ownerSessionId)) {
            throw new IllegalArgumentException("Sealed pool is not owned by this session");
        }
        return pool;
    }

    private void joinSealedQueue(UUID sessionId, String username, UUID sealedPoolId,
                                 String[] decklist, String[] sideboard,
                                 Types.CardFormat cardFormat, boolean bestOfThree) {
        SealedPoolRecord pool = requireOwnedSealedPool(sessionId, sealedPoolId);
        Bo3SideboardValidator.ValidatedDeckConfig validated = Bo3SideboardValidator.validateSealedRegistration(
                pool.poolCards,
                decklist == null ? Collections.emptyList() : Arrays.asList(decklist),
                sideboard == null ? Collections.emptyList() : Arrays.asList(sideboard));
        RankedMatchmakingQueue matchmaker = bestOfThree ? sealedBo3Matchmaker : sealedBo1Matchmaker;
        if (matchmaker.containsPlayer(sessionId, username)) {
            return;
        }
        int mmr = resolvePlayerMmr(sessionId, true);
        QueuePlayer incoming = new QueuePlayer(
                username,
                validated.mainDeckArray(),
                validated.sideboardArray(),
                sessionId,
                mmr,
                clockMillis.getAsLong(),
                pool.cardFormat,
                pool.poolId);
        RankedMatchmakingQueue.MatchedPair matched = matchmaker.enqueueAndTryMatch(incoming);
        if (matched == null) {
            LOG.info(() -> "Queued player=" + EndpointSecuritySupport.sanitizeForLog(username)
                    + " queue=" + (bestOfThree ? "SEALED_BO3" : "SEALED_BO1")
                    + " format=" + pool.cardFormat + " mmr=" + mmr);
        } else if (bestOfThree) {
            startSealedBo3Match(matched.first, matched.second);
        } else {
            startSealedBo1Match(matched.first, matched.second);
        }
    }

    private void startSealedBo1Match(QueuePlayer first, QueuePlayer second) {
        Types.CardFormat format = com.visitor.game.CardFormatRules.normalize(first.cardFormat);
        Game game = newRecordedGame();
        Player p1 = new Player(game, first.username, first.decklist);
        Player p2 = new Player(game, second.username, second.decklist);
        applyPlayerCosmetics(p1, first.sessionId);
        applyPlayerCosmetics(p2, second.sessionId);
        game.addToHistory("Game Type: 6-Pack Sealed Bo1 (" + com.visitor.game.CardFormatRules.displayName(format) + ")");
        game.addPlayers(p1, p2);
        java.util.Map<UUID, UUID> owners = new java.util.HashMap<>();
        if (first.sessionId != null) owners.put(p1.getId(), first.sessionId);
        if (second.sessionId != null) owners.put(p2.getId(), second.sessionId);
        registerGame(game, new GameMetadata(Types.GameType.SEALED_BO1, owners, null), () -> {
            sendProfileMessageSafely(first.sessionId, first.username,
                    ServerMessage.newBuilder().setNewGame(NewGame.newBuilder()
                            .setGameType(Types.GameType.SEALED_BO1)
                            .setCardFormat(format)
                            .setGame(game.toGameState(p1.getId(), false))),
                    "sealed match " + game.getId());
            sendProfileMessageSafely(second.sessionId, second.username,
                    ServerMessage.newBuilder().setNewGame(NewGame.newBuilder()
                            .setGameType(Types.GameType.SEALED_BO1)
                            .setCardFormat(format)
                            .setGame(game.toGameState(p2.getId(), false))),
                    "sealed match " + game.getId());
        });
    }

    private void startSealedBo3Match(QueuePlayer first, QueuePlayer second) {
        SealedPoolRecord pool1 = sealedPools.get(first.sealedPoolId);
        SealedPoolRecord pool2 = sealedPools.get(second.sealedPoolId);
        Bo3SideboardValidator.ValidatedDeckConfig config1 = Bo3SideboardValidator.validateSealedRegistration(
                pool1.poolCards, Arrays.asList(first.decklist), Arrays.asList(first.sideboard));
        Bo3SideboardValidator.ValidatedDeckConfig config2 = Bo3SideboardValidator.validateSealedRegistration(
                pool2.poolCards, Arrays.asList(second.decklist), Arrays.asList(second.sideboard));
        startBo3Series(
                Types.GameType.SEALED_BO3,
                true,
                first.sessionId, first.username, false, null, config1,
                second.sessionId, second.username, false, null, config2,
                null);
    }

    private void startAiSealedGame(UUID sessionId, String username, UUID sealedPoolId,
                                   String[] decklist, String[] sideboard,
                                   Types.CardFormat cardFormat, Types.AiDifficulty aiDifficulty,
                                   boolean bestOfThree) {
        SealedPoolRecord pool = requireOwnedSealedPool(sessionId, sealedPoolId);
        Types.CardFormat format = pool.cardFormat;
        Types.AiDifficulty difficulty = com.visitor.game.CardFormatRules.normalizeDifficulty(aiDifficulty);
        Bo3SideboardValidator.ValidatedDeckConfig humanConfig = Bo3SideboardValidator.validateSealedRegistration(
                pool.poolCards,
                decklist == null ? Collections.emptyList() : Arrays.asList(decklist),
                sideboard == null ? Collections.emptyList() : Arrays.asList(sideboard));

        com.visitor.game.SealedPoolGenerator.GeneratedPool aiGenerated =
                com.visitor.game.SealedPoolGenerator.generate(format, com.visitor.game.MatchRng.randomSeed());
        String[] aiMain = com.visitor.game.DraftAi.buildSealedDeck(aiGenerated.canonicalEntries);
        List<String> aiSb = Bo3SideboardValidator.deriveDraftSideboard(aiGenerated.canonicalEntries, Arrays.asList(aiMain));
        Bo3SideboardValidator.ValidatedDeckConfig aiConfig = Bo3SideboardValidator.validateSealedRegistration(
                aiGenerated.canonicalEntries, Arrays.asList(aiMain), aiSb);

        if (bestOfThree) {
            Bo3Series series = startBo3Series(
                    Types.GameType.AI_SEALED_BO3,
                    true,
                    null, "Sealed AI", true, null, aiConfig,
                    sessionId, username, false, null, humanConfig,
                    null);
            if (series != null) {
                matchAiProfiles.put(series.seriesId, com.visitor.game.CardFormatRules.toStrategyProfile(difficulty));
            }
            return;
        }
        Game game = newRecordedGame();
        matchAiProfiles.put(game.getId(), com.visitor.game.CardFormatRules.toStrategyProfile(difficulty));
        AiPlayer aiPlayer = new AiPlayer(game, "Sealed AI", aiConfig.mainDeckArray());
        Player human = new Player(game, username, humanConfig.mainDeckArray());
        applyPlayerCosmetics(human, sessionId);
        game.addToHistory("Game Type: AI 6-Pack Sealed Bo1");
        game.addPlayers(aiPlayer, human);
        java.util.Map<UUID, UUID> owners = new java.util.HashMap<>();
        if (sessionId != null) owners.put(human.getId(), sessionId);
        registerGame(game, new GameMetadata(Types.GameType.AI_SEALED_BO1, owners, null), () -> {
            sendProfileMessageSafely(sessionId, username,
                    ServerMessage.newBuilder().setNewGame(NewGame.newBuilder()
                            .setGameType(Types.GameType.AI_SEALED_BO1)
                            .setAiId(aiPlayer.getId().toString())
                            .setCardFormat(format)
                            .setAiDifficulty(difficulty)
                            .setGame(game.toGameState(human.getId(), false))),
                    "AI sealed match " + game.getId());
        });
    }

    // ── Best-of-3 Match Variants & 15-Card Sideboarding (OMEN-BO3-001) ──────

    public boolean isBo3SeriesGame(UUID gameId) {
        return gameId != null && bo3Series.containsKey(gameId);
    }

    private void joinBo3ConstructedQueue(UUID sessionId, String username, String[] decklist, String[] sideboard,
                                         Types.CardFormat cardFormat) {
        Types.CardFormat format = com.visitor.game.CardFormatRules.normalize(cardFormat);
        Bo3SideboardValidator.ValidatedDeckConfig validated =
                Bo3SideboardValidator.validateConstructedRegistration(decklist, sideboard, format);
        if (bo3ConstructedMatchmaker.containsPlayer(sessionId, username)) {
            return;
        }
        int mmr = resolvePlayerMmr(sessionId, false);
        QueuePlayer incoming = new QueuePlayer(
                username,
                validated.mainDeckArray(),
                validated.sideboardArray(),
                sessionId,
                mmr,
                clockMillis.getAsLong(),
                format,
                null);
        RankedMatchmakingQueue.MatchedPair matched = bo3ConstructedMatchmaker.enqueueAndTryMatch(incoming);
        if (matched == null) {
            LOG.info(() -> "Queued player=" + EndpointSecuritySupport.sanitizeForLog(username)
                    + " queue=BO3_CONSTRUCTED format=" + format + " mmr=" + mmr);
        } else {
            startBo3ConstructedMatch(matched.first, matched.second);
        }
    }

    private void startBo3ConstructedMatch(QueuePlayer first, QueuePlayer second) {
        Types.CardFormat format = com.visitor.game.CardFormatRules.normalize(first.cardFormat);
        Bo3SideboardValidator.ValidatedDeckConfig config1 =
                Bo3SideboardValidator.validateConstructedRegistration(first.decklist, first.sideboard, format);
        Bo3SideboardValidator.ValidatedDeckConfig config2 =
                Bo3SideboardValidator.validateConstructedRegistration(second.decklist, second.sideboard, format);
        startBo3Series(
                Types.GameType.BO3_CONSTRUCTED,
                false,
                first.sessionId, first.username, false, null, config1,
                second.sessionId, second.username, false, null, config2,
                null);
    }

    private void startAiBo3Game(UUID sessionId, String username,
                                String[] decklist, String[] sideboard,
                                String[] aiDecklist, String[] aiSideboard,
                                Types.CardFormat cardFormat, Types.AiDifficulty aiDifficulty) {
        Types.CardFormat format = com.visitor.game.CardFormatRules.normalize(cardFormat);
        Types.AiDifficulty difficulty = com.visitor.game.CardFormatRules.normalizeDifficulty(aiDifficulty);
        Bo3SideboardValidator.ValidatedDeckConfig humanConfig =
                Bo3SideboardValidator.validateConstructedRegistration(decklist, sideboard, format);
        String[] effectiveAiMain;
        String[] effectiveAiSb;
        String aiName = "AI Player";
        if (aiDecklist == null || aiDecklist.length == 0) {
            com.visitor.game.AiDeckCatalog.ArchetypeDeck archetype =
                    com.visitor.game.AiDeckCatalog.pickRandomForFormat(format, null);
            effectiveAiMain = archetype.mainDeckArray();
            effectiveAiSb = archetype.sideboardArray();
            aiName = "AI (" + archetype.displayName + ")";
        } else {
            effectiveAiMain = aiDecklist;
            effectiveAiSb = aiSideboard;
        }
        Bo3SideboardValidator.ValidatedDeckConfig aiConfig =
                Bo3SideboardValidator.validateConstructedRegistration(effectiveAiMain, effectiveAiSb, format);
        Bo3Series series = startBo3Series(
                Types.GameType.AI_BO3_CONSTRUCTED,
                false,
                null, aiName, true, null, aiConfig,
                sessionId, username, false, null, humanConfig,
                null);
        if (series != null) {
            matchAiProfiles.put(series.seriesId, com.visitor.game.CardFormatRules.toStrategyProfile(difficulty));
        }
    }

    private void joinP2Bo3DraftGameQueue(UUID sessionId, UUID draftId, String username,
                                         String[] decklist, String[] sideboard) {
        Draft draft = drafts.get(draftId);
        if (draft == null || !draft.isCompleted() || !sessionOwnsDraft(sessionId, draftId)) return;
        Bo3SideboardValidator.ValidatedDeckConfig config;
        try {
            List<String> pool = resolveDraftPoolForSession(draft, draftId, sessionId, username);
            config = Bo3SideboardValidator.validateDraftRegistration(
                    pool,
                    decklist == null ? Collections.emptyList() : Arrays.asList(decklist),
                    sideboard == null ? Collections.emptyList() : Arrays.asList(sideboard));
        } catch (IllegalArgumentException e) {
            LOG.warning(() -> "Rejected Bo3 draft deck draftId=" + draftId
                    + " player=" + EndpointSecuritySupport.sanitizeForLog(username)
                    + " reason=" + e.getMessage());
            return;
        }
        if (!P2Bo3DraftGameQueue.containsKey(draftId)) {
            LOG.info(() -> "Queued player=" + EndpointSecuritySupport.sanitizeForLog(username)
                    + " queue=P2_BO3_DRAFT_GAME draftId=" + draftId);
            P2Bo3DraftGameQueue.put(draftId, new QueuePlayer(
                    username, config.mainDeckArray(), config.sideboardArray(),
                    sessionId, resolvePlayerMmr(sessionId, true), clockMillis.getAsLong()));
        } else {
            QueuePlayer queued = P2Bo3DraftGameQueue.get(draftId);
            if ((sessionId != null && sessionId.equals(queued.sessionId))
                    || (sessionId == null && queued.username.equals(username))) {
                return;
            }
            QueuePlayer waiting = P2Bo3DraftGameQueue.remove(draftId);
            List<String> waitingPool = resolveDraftPoolForSession(draft, draftId, waiting.sessionId, waiting.username);
            Bo3SideboardValidator.ValidatedDeckConfig waitingConfig = Bo3SideboardValidator.validateDraftRegistration(
                    waitingPool,
                    Arrays.asList(waiting.decklist),
                    Arrays.asList(waiting.sideboard));
            PrivateLobbyManager.PrivateDraftSettings privateDraft =
                    privateLobbyManager.consumePrivateDraftSettings(draftId);
            evictDraft(draftId);
            startBo3Series(
                    Types.GameType.P2_BO3_DRAFT_GAME,
                    true,
                    waiting.sessionId, waiting.username, false, null, waitingConfig,
                    sessionId, username, false, null, config,
                    null,
                    privateDraft != null,
                    privateDraft != null && privateDraft.allowSpectators,
                    privateDraft != null ? privateDraft.roomCode : "");
        }
    }

    private void startAiBo3DraftGame(UUID sessionId, UUID draftId, String username,
                                      String[] decklist, String[] sideboard,
                                      Types.AiDifficulty aiDifficulty) {
        Draft draft = drafts.get(draftId);
        if (draft == null || !draft.isAiDraft() || !draft.isCompleted() || !sessionOwnsDraft(sessionId, draftId)) return;
        Bo3SideboardValidator.ValidatedDeckConfig humanConfig;
        Bo3SideboardValidator.ValidatedDeckConfig aiConfig;
        try {
            List<String> humanPool = resolveDraftPoolForSession(draft, draftId, sessionId, username);
            humanConfig = Bo3SideboardValidator.validateDraftRegistration(
                    humanPool,
                    decklist == null ? Collections.emptyList() : Arrays.asList(decklist),
                    sideboard == null ? Collections.emptyList() : Arrays.asList(sideboard));
            String[] aiMain = draft.getAiDecklist();
            String[] aiPool = draft.getDecklist("Draft AI");
            List<String> aiSideboard = Bo3SideboardValidator.deriveDraftSideboard(
                    Arrays.asList(aiPool), Arrays.asList(aiMain));
            aiConfig = Bo3SideboardValidator.validateDraftRegistration(
                    Arrays.asList(aiPool),
                    Arrays.asList(aiMain),
                    aiSideboard);
        } catch (IllegalArgumentException ex) {
            LOG.warning(() -> "Rejected AI Bo3 draft deck draftId=" + draftId + " reason=" + ex.getMessage());
            return;
        }
        Types.AiDifficulty difficulty = com.visitor.game.CardFormatRules.normalizeDifficulty(aiDifficulty);
        evictDraft(draftId);
        Bo3Series series = startBo3Series(
                Types.GameType.AI_BO3_DRAFT_GAME,
                true,
                null, "Draft AI", true, null, aiConfig,
                sessionId, username, false, null, humanConfig,
                null);
        if (series != null) {
            matchAiProfiles.put(series.seriesId, com.visitor.game.CardFormatRules.toStrategyProfile(difficulty));
        }
    }

    private Bo3Series startBo3Series(Types.GameType seriesType,
                                     boolean isDraft,
                                     UUID session1, String username1, boolean ai1, UUID runId1,
                                     Bo3SideboardValidator.ValidatedDeckConfig config1,
                                     UUID session2, String username2, boolean ai2, UUID runId2,
                                     Bo3SideboardValidator.ValidatedDeckConfig config2,
                                     Types.RunFormat runFormatOrNull) {
        return startBo3Series(seriesType, isDraft,
                session1, username1, ai1, runId1, config1,
                session2, username2, ai2, runId2, config2,
                runFormatOrNull, false, false, "");
    }

    private Bo3Series startBo3Series(Types.GameType seriesType,
                                     boolean isDraft,
                                     UUID session1, String username1, boolean ai1, UUID runId1,
                                     Bo3SideboardValidator.ValidatedDeckConfig config1,
                                     UUID session2, String username2, boolean ai2, UUID runId2,
                                     Bo3SideboardValidator.ValidatedDeckConfig config2,
                                     Types.RunFormat runFormatOrNull,
                                     boolean privateMatch,
                                     boolean allowSpectators,
                                     String roomCode) {
        UUID seriesId = UUID.randomUUID();
        UUID seat1Id = UUID.randomUUID();
        UUID seat2Id = UUID.randomUUID();
        String safeRoomCode = roomCode == null ? "" : roomCode;
        Bo3Series.SeatState seat1 = new Bo3Series.SeatState(seat1Id, session1, username1, ai1, runId1, config1);
        Bo3Series.SeatState seat2 = new Bo3Series.SeatState(seat2Id, session2, username2, ai2, runId2, config2);
        Bo3Series series = new Bo3Series(seriesId, seriesType, isDraft, seat1, seat2, clockMillis.getAsLong());
        bo3Series.put(seriesId, series);

        Game game1 = newRecordedGame(seriesId, series.getCurrentGameMatchId());
        LOG.info(() -> "Starting Bo3 series seriesId=" + seriesId + " type=" + seriesType
                + " private=" + privateMatch + " roomCode=" + safeRoomCode
                + " players=" + EndpointSecuritySupport.sanitizeForLog(username1)
                + "," + EndpointSecuritySupport.sanitizeForLog(username2));
        game1.addToHistory("Game Type: Best-of-3 (" + seriesType + ") — Game 1");
        game1.addToHistory(username1 + ":\n" + Arrays.toString(seat1.getCurrentMainDeckArray()));
        game1.addToHistory(username2 + ":\n" + Arrays.toString(seat2.getCurrentMainDeckArray()));

        Player p1 = ai1
                ? new AiPlayer(game1, seat1Id, username1, seat1.getCurrentMainDeckArray())
                : new Player(game1, seat1Id, username1, seat1.getCurrentMainDeckArray());
        Player p2 = ai2
                ? new AiPlayer(game1, seat2Id, username2, seat2.getCurrentMainDeckArray())
                : new Player(game1, seat2Id, username2, seat2.getCurrentMainDeckArray());
        if (!ai1) applyPlayerCosmetics(p1, session1);
        if (!ai2) applyPlayerCosmetics(p2, session2);
        game1.addPlayers(p1, p2);

        Map<UUID, UUID> owners = new LinkedHashMap<>();
        if (session1 != null) owners.put(seat1Id, session1);
        if (session2 != null) owners.put(seat2Id, session2);

        Map<UUID, UUID> runIds = new LinkedHashMap<>();
        if (runId1 != null) runIds.put(seat1Id, runId1);
        if (runId2 != null) runIds.put(seat2Id, runId2);

        if (!safeRoomCode.isEmpty()) {
            privateLobbyManager.registerActiveMatch(safeRoomCode, seriesId);
        }
        GameMetadata meta = new GameMetadata(
                seriesType, owners, null, runIds, privateMatch, allowSpectators, safeRoomCode);

        registerGame(game1, meta, () -> {
            if (!ai1) {
                NewGame.Builder ng1 = NewGame.newBuilder()
                        .setGameType(seriesType)
                        .setGame(game1.toGameState(seat1Id, false))
                        .setSeries(series.toSeriesStateProto(seat1Id))
                        .setRoomCode(safeRoomCode)
                        .setAllowSpectators(allowSpectators)
                        .setIsPrivate(privateMatch)
                        .setIsSpectator(false);
                if (ai2) ng1.setAiId(seat2Id.toString());
                if (runId1 != null) ng1.setRunId(runId1.toString());
                if (runFormatOrNull != null) ng1.setRunFormat(runFormatOrNull);
                sendProfileMessageSafely(session1, username1,
                        ServerMessage.newBuilder().setNewGame(ng1),
                        "Bo3 series " + seriesId);
            }
            if (!ai2) {
                NewGame.Builder ng2 = NewGame.newBuilder()
                        .setGameType(seriesType)
                        .setGame(game1.toGameState(seat2Id, false))
                        .setSeries(series.toSeriesStateProto(seat2Id))
                        .setRoomCode(safeRoomCode)
                        .setAllowSpectators(allowSpectators)
                        .setIsPrivate(privateMatch)
                        .setIsSpectator(false);
                if (ai1) ng2.setAiId(seat1Id.toString());
                if (runId2 != null) ng2.setRunId(runId2.toString());
                if (runFormatOrNull != null) ng2.setRunFormat(runFormatOrNull);
                sendProfileMessageSafely(session2, username2,
                        ServerMessage.newBuilder().setNewGame(ng2),
                        "Bo3 series " + seriesId);
            }
        });
        return series;
    }

    /**
     * Authoritative Bo3 game-end interceptor invoked from {@link com.visitor.game.parts.Messaging#gameEnd}.
     *
     * @return {@code true} if the series continues into between-game sideboarding (keep sockets open),
     *         or {@code false} if the series is now complete (close sockets and finalize match).
     */
    public boolean handleBo3GameEnded(UUID seriesId,
                                      Game finishedGame,
                                      UUID gameWinnerSeatId,
                                      ServerGameMessages.GameEndReason reason,
                                      UUID primarySeatId,
                                      ServerGameMessage primaryEndView,
                                      UUID secondarySeatId,
                                      ServerGameMessage secondaryEndView) {
        Bo3Series series = bo3Series.get(seriesId);
        if (series == null) {
            return false;
        }
        if (primaryEndView != null && primaryEndView.hasGameEnd()) {
            series.recordLastSnapshot(primarySeatId, primaryEndView.getGameEnd().getGame());
        }
        if (secondaryEndView != null && secondaryEndView.hasGameEnd()) {
            series.recordLastSnapshot(secondarySeatId, secondaryEndView.getGameEnd().getGame());
        }
        series.captureConnections(finishedGame.connections);
        Map<UUID, GameEndpointInterface> liveSpectators = finishedGame.snapshotSpectatorConnections();
        series.captureSpectatorConnections(liveSpectators);

        boolean seriesComplete = series.recordGameOutcome(gameWinnerSeatId);
        GameMetadata meta = gameMetadata.get(seriesId);
        String roomCode = meta != null ? meta.roomCode : "";

        ServerGameMessage.Builder primaryBuilder = primaryEndView.toBuilder();
        primaryBuilder.getGameEndBuilder()
                .setSeries(series.toSeriesStateProto(primarySeatId))
                .setSeriesComplete(seriesComplete);

        ServerGameMessage.Builder secondaryBuilder = secondaryEndView.toBuilder();
        secondaryBuilder.getGameEndBuilder()
                .setSeries(series.toSeriesStateProto(secondarySeatId))
                .setSeriesComplete(seriesComplete);

        Types.GameStateP specEndSnap = !liveSpectators.isEmpty()
                ? finishedGame.toSpectatorGameState().build() : null;
        UUID specWinnerId = seriesComplete ? series.getSeriesWinnerSeatId() : gameWinnerSeatId;
        boolean seat1Won = series.seat1.seatId.equals(specWinnerId);

        if (seriesComplete) {
            bo3Series.remove(seriesId, series);
            privateLobbyManager.unregisterActiveMatch(seriesId);
            emoteRateLimiter.clearMatch(seriesId);
            recordCompletedBo3Series(seriesId, series);
            UUID seriesWinnerSeatId = series.getSeriesWinnerSeatId();
            attachFinalBo3Settlements(seriesId, meta, seriesWinnerSeatId,
                    primarySeatId, primaryBuilder, secondarySeatId, secondaryBuilder);
            deliverBo3EndpointMessage(finishedGame.connections.get(primarySeatId), primaryBuilder, primarySeatId);
            deliverBo3EndpointMessage(finishedGame.connections.get(secondarySeatId), secondaryBuilder, secondarySeatId);
            if (specEndSnap != null) {
                ServerGameMessage.Builder specEnd = ServerGameMessage.newBuilder()
                        .setGameEnd(ServerGameMessages.GameEnd.newBuilder()
                                .setGame(specEndSnap)
                                .setWin(seat1Won)
                                .setReason(reason == null ? ServerGameMessages.GameEndReason.GAME_END_UNSPECIFIED : reason)
                                .setSeries(series.toSpectatorSeriesStateProto())
                                .setSeriesComplete(true)
                                .setIsSpectator(true)
                                .setWinnerPlayerId(specWinnerId != null ? specWinnerId.toString() : ""));
                for (Map.Entry<UUID, GameEndpointInterface> entry : liveSpectators.entrySet()) {
                    deliverBo3EndpointMessage(entry.getValue(), specEnd.clone(), entry.getKey());
                }
            }
            series.clearSpectatorConnections();
            return false;
        }

        // Persist intermediate Bo3 game (Game 1 or Game 2) with its own unique matchId linked by seriesId.
        UUID gameMatchId = series.getCurrentGameMatchId();
        int finishedGameNumber = series.getCurrentGameNumber();
        long gameStartedAt = series.getCurrentGameStartedAtEpochMs();
        Map<String, String> participantNames = collectParticipantNames(meta, finishedGame);
        Map<String, List<String>> participantFactions = collectParticipantFactions(meta, finishedGame);
        Map<UUID, List<String>> humanFactions = collectHumanFactions(meta, finishedGame);
        enqueueCompletedMatchLog(
                gameMatchId != null ? gameMatchId : UUID.randomUUID(),
                seriesId,
                finishedGameNumber,
                gameStartedAt,
                meta,
                finishedGame.getMatchSeed(),
                finishedGame.currentGlobalTurn(),
                gameWinnerSeatId,
                reason != null ? reason.name() : "",
                participantNames,
                participantFactions,
                humanFactions,
                finishedGame.getMatchLogPath(),
                false);

        // Series continues into between-game sideboarding on the SAME open WebSockets.
        deliverBo3EndpointMessage(finishedGame.connections.get(primarySeatId), primaryBuilder, primarySeatId);
        deliverBo3EndpointMessage(finishedGame.connections.get(secondarySeatId), secondaryBuilder, secondarySeatId);
        if (specEndSnap != null) {
            ServerGameMessage.Builder specInterEnd = ServerGameMessage.newBuilder()
                    .setGameEnd(ServerGameMessages.GameEnd.newBuilder()
                            .setGame(specEndSnap)
                            .setWin(seat1Won)
                            .setReason(reason == null ? ServerGameMessages.GameEndReason.GAME_END_UNSPECIFIED : reason)
                            .setSeries(series.toSpectatorSeriesStateProto())
                            .setSeriesComplete(false)
                            .setIsSpectator(true)
                            .setWinnerPlayerId(specWinnerId != null ? specWinnerId.toString() : ""));
            for (Map.Entry<UUID, GameEndpointInterface> entry : liveSpectators.entrySet()) {
                deliverBo3EndpointMessage(entry.getValue(), specInterEnd.clone(), entry.getKey());
            }
        }
        games.remove(seriesId, finishedGame);

        performAiBo3Sideboarding(series);
        scheduleBo3SideboardTimer(series);
        sendSideboardUpdateToHumans(series);
        broadcastBo3SideboardSpectatorStatus(series, roomCode);
        return true;
    }

    /** Executes real between-game matchup-aware AI sideboarding for any AI seat in {@code series}. */
    private void performAiBo3Sideboarding(Bo3Series series) {
        if (series == null || series.getPhase() != Types.SeriesPhase.SERIES_PHASE_SIDEBOARDING) {
            return;
        }
        Bo3Series.SeatState[] seats = {series.seat1, series.seat2};
        for (Bo3Series.SeatState seat : seats) {
            if (seat == null || !seat.ai || seat.isReady()) continue;
            Types.GameStateP snapshot = series.getLastSnapshot(seat.seatId);
            com.visitor.game.AiSideboarder.SideboardPlan plan =
                    com.visitor.game.AiSideboarder.chooseSideboard(
                            seat.getCurrentMainDeck(), seat.getCurrentSideboard(), snapshot, series.isDraft);
            Bo3Series.SubmissionResult res = series.submitSideboard(
                    seat.seatId, plan.mainDeck, plan.sideboard, true);
            if (!res.accepted) {
                // Fallback: lock current valid configuration if anything unexpected occurred
                series.submitSideboard(seat.seatId, seat.getCurrentMainDeck(), seat.getCurrentSideboard(), true);
            } else if (plan.swapsMade > 0) {
                LOG.info(() -> "AI sideboarded seriesId=" + series.seriesId + " seat=" + seat.username
                        + " swaps=" + plan.swapsMade);
            }
        }
    }

    private void attachFinalBo3Settlements(UUID seriesId,
                                           GameMetadata meta,
                                           UUID seriesWinnerSeatId,
                                           UUID seatA, ServerGameMessage.Builder builderA,
                                           UUID seatB, ServerGameMessage.Builder builderB) {
        if (meta == null || seriesWinnerSeatId == null) {
            return;
        }
        if (isRankedMatch(meta)) {
            MatchRankSettlement rankSettlement = settlePvpMatchRank(seriesId, meta, seriesWinnerSeatId);
            if (rankSettlement != null) {
                Types.RankUpdateP updA = rankSettlement.updatesBySeatId.get(seatA);
                if (updA != null) builderA.getGameEndBuilder().setRankUpdate(updA);
                Types.RankUpdateP updB = rankSettlement.updatesBySeatId.get(seatB);
                if (updB != null) builderB.getGameEndBuilder().setRankUpdate(updB);
            }
        }
        if (meta.isRunMatch()) {
            MatchRunSettlement runSettlement = settleRunMatch(seriesId, meta, seriesWinnerSeatId);
            if (runSettlement != null) {
                Types.RunStateP runA = runSettlement.updatesBySeatId.get(seatA);
                if (runA != null) builderA.getGameEndBuilder().setRunUpdate(runA);
                Types.RunStateP runB = runSettlement.updatesBySeatId.get(seatB);
                if (runB != null) builderB.getGameEndBuilder().setRunUpdate(runB);
            }
        }
    }

    private void deliverBo3EndpointMessage(GameEndpointInterface endpoint,
                                           ServerGameMessage.Builder builder,
                                           UUID targetSeatId) {
        if (endpoint == null || builder == null || targetSeatId == null) {
            return;
        }
        try {
            endpoint.send(builder, targetSeatId);
        } catch (IOException | EncodeException e) {
            LOG.log(SEVERE, "Failed to deliver Bo3 message targetSeat=" + targetSeatId, e);
        }
    }

    private void handleSubmitSideboard(Bo3Series series, UUID senderSeatId, ClientGameMessages.SubmitSideboard req) {
        if (series == null || senderSeatId == null || req == null) {
            return;
        }
        if (req.getMainDeckCount() > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES
                || req.getSideboardCount() > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES) {
            sendSideboardUpdateToSeat(series, senderSeatId, true, "Sideboard submission exceeds entry limit.");
            return;
        }
        Bo3Series.SubmissionResult result = series.submitSideboard(
                senderSeatId, req.getMainDeckList(), req.getSideboardList(), req.getReady());
        if (!result.accepted) {
            sendSideboardUpdateToSeat(series, senderSeatId, true, result.errorMessage);
            return;
        }
        if (result.bothReady) {
            startNextBo3Game(series);
        } else {
            sendSideboardUpdateToSeat(series, senderSeatId, false, "");
            Bo3Series.SeatState opp = series.getOpponent(senderSeatId);
            if (opp != null && !opp.ai) {
                sendSideboardUpdateToSeat(series, opp.seatId, false, "");
            }
        }
    }

    private void sendSideboardUpdateToHumans(Bo3Series series) {
        if (!series.seat1.ai) {
            sendSideboardUpdateToSeat(series, series.seat1.seatId, false, "");
        }
        if (!series.seat2.ai) {
            sendSideboardUpdateToSeat(series, series.seat2.seatId, false, "");
        }
    }

    private void sendSideboardUpdateToSeat(Bo3Series series, UUID seatId, boolean rejected, String errorMessage) {
        Bo3Series.SeatState seat = series.getSeat(seatId);
        if (seat == null || seat.ai) {
            return;
        }
        GameEndpointInterface ep = series.snapshotConnections().get(seatId);
        if (ep == null) {
            return;
        }
        Types.SideboardStateP state = series.toSideboardStateProto(
                seatId, clockMillis.getAsLong(), rejected, errorMessage);
        deliverBo3EndpointMessage(ep,
                ServerGameMessage.newBuilder()
                        .setSideboardUpdate(ServerGameMessages.SideboardUpdate.newBuilder().setState(state)),
                seatId);
    }

    private void scheduleBo3SideboardTimer(Bo3Series series) {
        long durationMs = sideboardDurationMillis;
        long deadline = clockMillis.getAsLong() + durationMs;
        int expectedNextGame = series.getCurrentGameNumber() + 1;
        ScheduledFuture<?> future = bo3TimerExecutor.schedule(() -> {
            if (!shuttingDown.get() && series.handleSideboardTimeout(expectedNextGame)) {
                startNextBo3Game(series);
            }
        }, durationMs, TimeUnit.MILLISECONDS);
        series.setSideboardTimerFuture(future, deadline);
    }

    /** Deterministic timer expiry trigger for unit tests and clock-driven expiration. */
    public synchronized boolean expireBo3SideboardTimer(UUID seriesId) {
        Bo3Series series = bo3Series.get(seriesId);
        if (series == null || !series.isSideboarding()) {
            return false;
        }
        int expectedNextGame = series.getCurrentGameNumber() + 1;
        if (!series.handleSideboardTimeout(expectedNextGame)) {
            return false;
        }
        startNextBo3Game(series);
        return true;
    }

    private synchronized void startNextBo3Game(Bo3Series series) {
        if (shuttingDown.get() || series == null || bo3Series.get(series.seriesId) != series || !series.isSideboarding()) {
            return;
        }
        int gameNum = series.beginNextGame(clockMillis.getAsLong());
        UUID startingSeatId = series.getNextStartingPlayerId();
        Game nextGame = newRecordedGame(series.seriesId, series.getCurrentGameMatchId());
        LOG.info(() -> "Starting Bo3 Game " + gameNum + " seriesId=" + series.seriesId
                + " starterSeat=" + startingSeatId);
        nextGame.addToHistory("Game Type: Best-of-3 (" + series.seriesType + ") — Game " + gameNum);
        nextGame.addToHistory(series.seat1.username + ":\n" + Arrays.toString(series.seat1.getCurrentMainDeckArray()));
        nextGame.addToHistory(series.seat2.username + ":\n" + Arrays.toString(series.seat2.getCurrentMainDeckArray()));

        Player p1 = series.seat1.ai
                ? new AiPlayer(nextGame, series.seat1.seatId, series.seat1.username, series.seat1.getCurrentMainDeckArray())
                : new Player(nextGame, series.seat1.seatId, series.seat1.username, series.seat1.getCurrentMainDeckArray());
        Player p2 = series.seat2.ai
                ? new AiPlayer(nextGame, series.seat2.seatId, series.seat2.username, series.seat2.getCurrentMainDeckArray())
                : new Player(nextGame, series.seat2.seatId, series.seat2.username, series.seat2.getCurrentMainDeckArray());
        if (!series.seat1.ai) applyPlayerCosmetics(p1, series.seat1.sessionId);
        if (!series.seat2.ai) applyPlayerCosmetics(p2, series.seat2.sessionId);

        // BO3-2: Loser of the immediately preceding game automatically plays first.
        nextGame.addPlayers(p1, p2, startingSeatId);
        games.put(series.seriesId, nextGame);

        Map<UUID, GameEndpointInterface> liveConnections = series.snapshotConnections();
        Map<UUID, GameEndpointInterface> liveSpectators = series.snapshotSpectatorConnections();
        GameMetadata meta = gameMetadata.get(series.seriesId);
        String roomCode = meta != null ? meta.roomCode : "";
        observe(nextGame.executeControl(() -> {
            if (nextGame.isEnded()) {
                return;
            }
            for (Map.Entry<UUID, GameEndpointInterface> entry : liveConnections.entrySet()) {
                nextGame.addConnection(entry.getKey(), entry.getValue());
            }
            UUID aiSeatId = series.getAiSeatId();
            String aiIdStr = aiSeatId != null ? aiSeatId.toString() : "";
            for (Bo3Series.SeatState seat : new Bo3Series.SeatState[]{series.seat1, series.seat2}) {
                GameEndpointInterface ep = liveConnections.get(seat.seatId);
                if (ep == null) {
                    continue;
                }
                ServerGameMessage initialUpdate = nextGame.getLastMessage(seat.seatId);
                if (seat.ai) {
                    if (initialUpdate != null) {
                        deliverBo3EndpointMessage(ep, initialUpdate.toBuilder(), seat.seatId);
                    }
                } else {
                    Types.GameStateP initialState = (initialUpdate != null && initialUpdate.hasUpdateGameStateP())
                            ? initialUpdate.getUpdateGameStateP().getGame()
                            : nextGame.toGameState(seat.seatId, false).setRevision(1L).build();
                    ServerGameMessages.SeriesNextGame.Builder nextMsg = ServerGameMessages.SeriesNextGame.newBuilder()
                            .setSeries(series.toSeriesStateProto(seat.seatId))
                            .setGame(initialState)
                            .setAiId(aiIdStr);
                    deliverBo3EndpointMessage(ep,
                            ServerGameMessage.newBuilder().setSeriesNextGame(nextMsg),
                            seat.seatId);
                }
            }
            if (!liveSpectators.isEmpty()) {
                Types.GameStateP specInitial = nextGame.toSpectatorGameState().setRevision(1L).build();
                Types.SeriesStateP specSeries = series.toSpectatorSeriesStateProto();
                for (Map.Entry<UUID, GameEndpointInterface> entry : liveSpectators.entrySet()) {
                    nextGame.attachSpectatorWithBaseline(entry.getKey(), entry.getValue(), specInitial);
                    ServerGameMessages.SeriesNextGame.Builder specNext = ServerGameMessages.SeriesNextGame.newBuilder()
                            .setSeries(specSeries)
                            .setGame(specInitial);
                    deliverBo3EndpointMessage(entry.getValue(),
                            ServerGameMessage.newBuilder().setSeriesNextGame(specNext),
                            entry.getKey());
                }
                nextGame.broadcastSpectatorStatus(roomCode, false, specSeries);
            }
        }));
    }

    /** Forfeits an entire active Bo3 series cleanly (during live play OR during sideboarding). */
    public synchronized boolean forfeitBo3Series(UUID seriesId,
                                                 UUID forfeitingSeatId,
                                                 ServerGameMessages.GameEndReason reason) {
        Bo3Series series = bo3Series.get(seriesId);
        if (series == null || forfeitingSeatId == null || !series.hasSeat(forfeitingSeatId)) {
            return false;
        }
        if (!series.forfeitSeries(forfeitingSeatId)) {
            return false;
        }
        bo3Series.remove(seriesId, series);
        privateLobbyManager.unregisterActiveMatch(seriesId);
        emoteRateLimiter.clearMatch(seriesId);
        recordCompletedBo3Series(seriesId, series);

        Game activeGame = games.remove(seriesId);
        GameMetadata meta = gameMetadata.remove(seriesId);
        if (activeGame != null && activeGame.connections != null) {
            series.captureConnections(activeGame.connections);
        }
        if (activeGame != null) {
            series.captureSpectatorConnections(activeGame.snapshotSpectatorConnections());
        }

        UUID winnerSeatId = series.getSeriesWinnerSeatId();
        UUID seat1Id = series.seat1.seatId;
        UUID seat2Id = series.seat2.seatId;
        ServerGameMessages.GameEndReason effectiveReason =
                reason == null ? ServerGameMessages.GameEndReason.GAME_END_CONCEDE : reason;

        Types.GameStateP snap1 = resolveForfeitSnapshot(activeGame, series, seat1Id);
        Types.GameStateP snap2 = resolveForfeitSnapshot(activeGame, series, seat2Id);

        ServerGameMessage.Builder end1 = ServerGameMessage.newBuilder()
                .setGameEnd(ServerGameMessages.GameEnd.newBuilder()
                        .setGame(snap1)
                        .setWin(seat1Id.equals(winnerSeatId))
                        .setReason(effectiveReason)
                        .setSeries(series.toSeriesStateProto(seat1Id))
                        .setSeriesComplete(true)
                        .setWinnerPlayerId(winnerSeatId != null ? winnerSeatId.toString() : ""));
        ServerGameMessage.Builder end2 = ServerGameMessage.newBuilder()
                .setGameEnd(ServerGameMessages.GameEnd.newBuilder()
                        .setGame(snap2)
                        .setWin(seat2Id.equals(winnerSeatId))
                        .setReason(effectiveReason)
                        .setSeries(series.toSeriesStateProto(seat2Id))
                        .setSeriesComplete(true)
                        .setWinnerPlayerId(winnerSeatId != null ? winnerSeatId.toString() : ""));

        attachFinalBo3Settlements(seriesId, meta, winnerSeatId, seat1Id, end1, seat2Id, end2);

        Map<UUID, GameEndpointInterface> eps = series.snapshotConnections();
        deliverBo3EndpointMessage(eps.get(seat1Id), end1, seat1Id);
        deliverBo3EndpointMessage(eps.get(seat2Id), end2, seat2Id);

        Map<UUID, GameEndpointInterface> specEps = series.snapshotSpectatorConnections();
        if (!specEps.isEmpty()) {
            Types.GameStateP specSnap = (activeGame != null && !activeGame.isEnded())
                    ? activeGame.toSpectatorGameState().build()
                    : series.toSpectatorPlaceholderGameState();
            ServerGameMessage.Builder specEnd = ServerGameMessage.newBuilder()
                    .setGameEnd(ServerGameMessages.GameEnd.newBuilder()
                            .setGame(specSnap)
                            .setWin(seat1Id.equals(winnerSeatId))
                            .setReason(effectiveReason)
                            .setSeries(series.toSpectatorSeriesStateProto())
                            .setSeriesComplete(true)
                            .setIsSpectator(true)
                            .setWinnerPlayerId(winnerSeatId != null ? winnerSeatId.toString() : ""));
            for (Map.Entry<UUID, GameEndpointInterface> entry : specEps.entrySet()) {
                deliverBo3EndpointMessage(entry.getValue(), specEnd.clone(), entry.getKey());
            }
        }

        Set<GameEndpointInterface> uniqueEps = Collections.newSetFromMap(new IdentityHashMap<>());
        uniqueEps.addAll(eps.values());
        uniqueEps.addAll(specEps.values());
        series.clearConnections();
        series.clearSpectatorConnections();
        for (GameEndpointInterface ep : uniqueEps) {
            if (ep != null) {
                ep.close();
            }
        }

        int turnCount = 0;
        long matchSeed = 0L;
        Path replayFile = null;
        if (activeGame != null) {
            if (activeGame.connections != null) {
                activeGame.connections.clear();
            }
            activeGame.clearSpectatorConnections();
            turnCount = activeGame.currentGlobalTurn();
            matchSeed = activeGame.getMatchSeed();
            replayFile = activeGame.getMatchLogPath();
            activeGame.close();
        }
        Map<String, String> participantNames = collectParticipantNames(meta, activeGame);
        Map<String, List<String>> participantFactions = collectParticipantFactions(meta, activeGame);
        Map<UUID, List<String>> humanFactions = collectHumanFactions(meta, activeGame);
        UUID forfeitMatchId = activeGame != null && series.getCurrentGameMatchId() != null
                ? series.getCurrentGameMatchId()
                : UUID.randomUUID();
        enqueueCompletedMatchLog(
                forfeitMatchId,
                seriesId,
                series.getCurrentGameNumber(),
                series.getCurrentGameStartedAtEpochMs(),
                meta,
                matchSeed,
                turnCount,
                winnerSeatId,
                effectiveReason.name(),
                participantNames,
                participantFactions,
                humanFactions,
                replayFile,
                true);
        return true;
    }

    private Types.GameStateP resolveForfeitSnapshot(Game activeGame, Bo3Series series, UUID seatId) {
        if (activeGame != null && !activeGame.isEnded()) {
            try {
                return activeGame.toGameState(seatId, true).build();
            } catch (RuntimeException ignored) {
            }
        }
        Types.GameStateP cached = series.getLastSnapshot(seatId);
        if (cached != null) {
            return cached;
        }
        Bo3Series.SeatState self = series.getSeat(seatId);
        Bo3Series.SeatState opp = series.getOpponent(seatId);
        return Types.GameStateP.newBuilder()
                .setId(series.seriesId.toString())
                .setPlayer(Types.Player.newBuilder().setId(self.seatId.toString()).setUsername(self.username))
                .setOpponent(Types.Player.newBuilder().setId(opp.seatId.toString()).setUsername(opp.username))
                .build();
    }

    private void abortSoloBo3Series(UUID seriesId) {
        Bo3Series series = bo3Series.remove(seriesId);
        privateLobbyManager.unregisterActiveMatch(seriesId);
        emoteRateLimiter.clearMatch(seriesId);
        if (series != null) {
            series.cancelSideboardTimer();
            series.revertDecksToRegistered();
            Set<GameEndpointInterface> uniqueEps = Collections.newSetFromMap(new IdentityHashMap<>());
            uniqueEps.addAll(series.snapshotConnections().values());
            uniqueEps.addAll(series.snapshotSpectatorConnections().values());
            series.clearConnections();
            series.clearSpectatorConnections();
            for (GameEndpointInterface ep : uniqueEps) {
                if (ep != null) {
                    ep.closeImmediately();
                }
            }
        }
        removeGame(seriesId, null);
    }

    void enrichGameEndWithRankUpdate(UUID gameID, UUID targetSeatId, ServerGameMessage.Builder builder) {
        if (gameID == null || targetSeatId == null || builder == null || !builder.hasGameEnd()) {
            return;
        }
        if (builder.getGameEnd().hasSeries()) {
            // Bo3 settlements are attached atomically once upon seriesComplete in handleBo3GameEnded/forfeitBo3Series.
            return;
        }
        GameMetadata meta = gameMetadata.get(gameID);
        if (meta == null) {
            return;
        }
        boolean targetWon = builder.getGameEnd().getWin();
        UUID winnerSeatId = resolveWinnerSeatId(meta, targetSeatId, targetWon);
        if (winnerSeatId == null) {
            return;
        }
        if (isRankedMatch(meta)) {
            MatchRankSettlement settlement = settlePvpMatchRank(gameID, meta, winnerSeatId);
            if (settlement != null) {
                Types.RankUpdateP update = settlement.updatesBySeatId.get(targetSeatId);
                if (update != null) {
                    builder.getGameEndBuilder().setRankUpdate(update);
                }
            }
        }
        if (meta.isRunMatch()) {
            MatchRunSettlement runSettlement = settleRunMatch(gameID, meta, winnerSeatId);
            if (runSettlement != null) {
                Types.RunStateP runUpdate = runSettlement.updatesBySeatId.get(targetSeatId);
                if (runUpdate != null) {
                    builder.getGameEndBuilder().setRunUpdate(runUpdate);
                }
            }
        }
    }

    private static boolean isRankedPvpGameType(Types.GameType gameType) {
        return gameType == Types.GameType.BO1_CONSTRUCTED
                || gameType == Types.GameType.P2_DRAFT_GAME
                || gameType == Types.GameType.BO3_CONSTRUCTED
                || gameType == Types.GameType.P2_BO3_DRAFT_GAME;
    }

    /** Private lobby matches never modify Ranked Constructed or Draft MMR/tier. */
    private static boolean isRankedMatch(GameMetadata meta) {
        return meta != null && !meta.privateMatch && isRankedPvpGameType(meta.gameType);
    }

    private static UUID resolveWinnerSeatId(GameMetadata meta, UUID targetSeatId, boolean targetWon) {
        if (targetWon) {
            return targetSeatId;
        }
        for (UUID seatId : meta.seatOwners.keySet()) {
            if (!seatId.equals(targetSeatId)) {
                return seatId;
            }
        }
        return null;
    }

    private MatchRankSettlement settlePvpMatchRank(UUID gameID, GameMetadata meta, UUID winnerSeatId) {
        if (gameID == null || meta == null || winnerSeatId == null || !isRankedMatch(meta)) {
            return null;
        }
        return matchRankSettlements.computeIfAbsent(gameID, id -> computeAndPersistPvpRank(meta, winnerSeatId));
    }

    private MatchRankSettlement computeAndPersistPvpRank(GameMetadata meta, UUID winnerSeatId) {
        if (meta.seatOwners.size() != 2) {
            return null;
        }
        UUID winnerSessionId = meta.seatOwners.get(winnerSeatId);
        UUID loserSeatId = null;
        UUID loserSessionId = null;
        for (Map.Entry<UUID, UUID> entry : meta.seatOwners.entrySet()) {
            if (!entry.getKey().equals(winnerSeatId)) {
                loserSeatId = entry.getKey();
                loserSessionId = entry.getValue();
                break;
            }
        }
        if (winnerSessionId == null || loserSeatId == null || loserSessionId == null
                || winnerSessionId.equals(loserSessionId)) {
            return null;
        }
        boolean isDraft = meta.gameType == Types.GameType.P2_DRAFT_GAME
                || meta.gameType == Types.GameType.P2_BO3_DRAFT_GAME;
        Types.RankLadder ladder = isDraft
                ? Types.RankLadder.RANK_LADDER_DRAFT
                : Types.RankLadder.RANK_LADDER_CONSTRUCTED;
        String ladderName = isDraft
                ? MatchRankDeltaRecord.LADDER_DRAFT
                : MatchRankDeltaRecord.LADDER_CONSTRUCTED;

        PlayerProfileRecord winnerProfile = persistenceProvider.profiles().findById(winnerSessionId).orElse(null);
        PlayerProfileRecord loserProfile = persistenceProvider.profiles().findById(loserSessionId).orElse(null);
        PlayerRankRecord winnerBefore = winnerProfile != null
                ? (isDraft ? winnerProfile.draftRank : winnerProfile.constructedRank)
                : PlayerRankRecord.initial();
        PlayerRankRecord loserBefore = loserProfile != null
                ? (isDraft ? loserProfile.draftRank : loserProfile.constructedRank)
                : PlayerRankRecord.initial();

        RatingCalculator.MatchOutcome outcome = RatingCalculator.computeMatch(ladder, winnerBefore, loserBefore);
        long now = clockMillis.getAsLong();
        try {
            persistenceProvider.profiles().updateRank(winnerSessionId, ladderName, outcome.winner.newRank, now);
            persistenceProvider.profiles().updateRank(loserSessionId, ladderName, outcome.loser.newRank, now);
            if (outcome.winner.protoUpdate.getPromoted()) {
                cosmeticStoreService.awardRankPromotionShards(winnerSessionId, outcome.winner.protoUpdate);
            }
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "Failed to persist PvP rank updates ladder=" + ladderName, ex);
        }

        Map<UUID, Types.RankUpdateP> bySeat = new LinkedHashMap<>();
        bySeat.put(winnerSeatId, outcome.winner.protoUpdate);
        bySeat.put(loserSeatId, outcome.loser.protoUpdate);

        Map<String, MatchRankDeltaRecord> byPlayer = new LinkedHashMap<>();
        byPlayer.put(winnerSessionId.toString(), outcome.winner.deltaRecord);
        byPlayer.put(loserSessionId.toString(), outcome.loser.deltaRecord);

        return new MatchRankSettlement(
                Collections.unmodifiableMap(bySeat),
                Collections.unmodifiableMap(byPlayer));
    }

    public void removeGame(UUID gameID, Arraylist<String> history) {
        privateLobbyManager.unregisterActiveMatch(gameID);
        Game game = games.get(gameID);
        GameMetadata meta = gameMetadata.remove(gameID);
        Bo3Series completedSeries = completedBo3Series.get(gameID);
        if (game != null) {
            observe(game.executeControl(() -> {
                Path replayFile = game.getMatchLogPath();
                boolean ended = game.isEnded();
                UUID winnerSeatId = game.getWinnerId();
                int turnCount = game.currentGlobalTurn();
                long matchSeed = game.getMatchSeed();
                Map<String, String> participantNames = collectParticipantNames(meta, game);
                Map<String, List<String>> participantFactions = collectParticipantFactions(meta, game);
                Map<UUID, List<String>> humanFactions = collectHumanFactions(meta, game);
                games.remove(gameID, game);
                if (!bo3Series.containsKey(gameID)) {
                    emoteRateLimiter.clearMatch(gameID);
                }
                game.close();
                if (ended && (meta == null || meta.gameType != TUTORIAL)) {
                    UUID persistMatchId = (completedSeries != null && completedSeries.getCurrentGameMatchId() != null)
                            ? completedSeries.getCurrentGameMatchId()
                            : gameID;
                    UUID seriesId = completedSeries != null ? gameID : null;
                    int gameNumber = completedSeries != null ? completedSeries.getCurrentGameNumber() : 0;
                    long startedAtOverride = completedSeries != null
                            ? completedSeries.getCurrentGameStartedAtEpochMs()
                            : (meta != null ? meta.startedAtEpochMs : 0L);
                    enqueueCompletedMatchLog(
                            persistMatchId,
                            seriesId,
                            gameNumber,
                            startedAtOverride,
                            meta,
                            matchSeed,
                            turnCount,
                            winnerSeatId,
                            "",
                            participantNames,
                            participantFactions,
                            humanFactions,
                            replayFile,
                            true);
                } else {
                    matchRankSettlements.remove(gameID);
                    matchRunSettlements.remove(gameID);
                }
            }));
        } else {
            if (!bo3Series.containsKey(gameID)) {
                emoteRateLimiter.clearMatch(gameID);
            }
            matchRankSettlements.remove(gameID);
            matchRunSettlements.remove(gameID);
        }
    }

    // ── Private Match Lobbies & Read-Only Spectator Mode (OMEN-SOCIAL-001) ───

    public synchronized Types.PrivateLobbyStateP createPrivateLobby(
            UUID sessionId,
            String username,
            com.visitor.protocol.ClientMessages.CreatePrivateLobby req) {
        if (isShuttingDown() || req == null) {
            return sendPrivateLobbyRejection(sessionId, username, "",
                    Types.PrivateLobbyFormat.PRIVATE_LOBBY_FORMAT_UNSPECIFIED,
                    false, false, "Server is shutting down.");
        }
        Types.PrivateLobbyFormat format = req.getFormat();
        boolean bestOfThree = req.getBestOfThree();
        boolean allowSpectators = req.getAllowSpectators();
        if (format != Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED
                && format != Types.PrivateLobbyFormat.PRIVATE_LOBBY_DRAFT) {
            return sendPrivateLobbyRejection(sessionId, username, "", format, bestOfThree, allowSpectators,
                    "Unsupported private lobby format.");
        }

        String[] validatedDeck = new String[0];
        String[] validatedSideboard = new String[0];
        if (format == Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED) {
            String[] rawDeck = req.getDecklistList().toArray(new String[0]);
            String[] rawSideboard = req.getSideboardList().toArray(new String[0]);
            try {
                if (bestOfThree) {
                    Bo3SideboardValidator.ValidatedDeckConfig cfg =
                            Bo3SideboardValidator.validateConstructedRegistration(rawDeck, rawSideboard);
                    validatedDeck = cfg.mainDeckArray();
                    validatedSideboard = cfg.sideboardArray();
                } else {
                    Deck.validateConstructedDecklist(rawDeck);
                    validatedDeck = rawDeck;
                }
            } catch (IllegalArgumentException ex) {
                return sendPrivateLobbyRejection(sessionId, username, "", format, bestOfThree, allowSpectators,
                        ex.getMessage() == null ? "Invalid decklist." : ex.getMessage());
            }
        }

        PrivateLobbyManager.LobbyEntry entry = privateLobbyManager.createLobby(
                sessionId, username, format, bestOfThree, allowSpectators, validatedDeck, validatedSideboard);
        Types.PrivateLobbyStateP state = entry.toProto(
                Types.PrivateLobbyStatus.PRIVATE_LOBBY_WAITING, true, "", "", "", "");
        sendPrivateLobbyUpdate(sessionId, username, state);
        LOG.info(() -> "Created private lobby roomCode=" + entry.roomCode + " format=" + format
                + " bo3=" + bestOfThree + " allowSpectators=" + allowSpectators
                + " host=" + EndpointSecuritySupport.sanitizeForLog(username));
        return state;
    }

    public synchronized Types.PrivateLobbyStateP joinPrivateLobby(
            UUID sessionId,
            String username,
            com.visitor.protocol.ClientMessages.JoinPrivateLobby req) {
        if (isShuttingDown() || req == null) {
            return sendPrivateLobbyRejection(sessionId, username, "",
                    Types.PrivateLobbyFormat.PRIVATE_LOBBY_FORMAT_UNSPECIFIED,
                    false, false, "Server is shutting down.");
        }
        PrivateLobbyManager.JoinOutcome inspection =
                privateLobbyManager.inspectForJoin(req.getRoomCode(), sessionId, username);
        if (!inspection.isOk()) {
            Types.PrivateLobbyStatus status = inspection.expired
                    ? Types.PrivateLobbyStatus.PRIVATE_LOBBY_EXPIRED
                    : Types.PrivateLobbyStatus.PRIVATE_LOBBY_REJECTED;
            Types.PrivateLobbyStateP rejected = Types.PrivateLobbyStateP.newBuilder()
                    .setRoomCode(PrivateLobbyManager.normalizeRoomCode(req.getRoomCode()))
                    .setStatus(status)
                    .setErrorMessage(inspection.errorMessage)
                    .setIsHost(false)
                    .build();
            sendPrivateLobbyUpdate(sessionId, username, rejected);
            return rejected;
        }

        PrivateLobbyManager.LobbyEntry lobby = inspection.lobby;
        String[] guestDeck = new String[0];
        String[] guestSideboard = new String[0];
        Bo3SideboardValidator.ValidatedDeckConfig hostBo3Config = null;
        Bo3SideboardValidator.ValidatedDeckConfig guestBo3Config = null;
        if (lobby.format == Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED) {
            String[] rawDeck = req.getDecklistList().toArray(new String[0]);
            String[] rawSideboard = req.getSideboardList().toArray(new String[0]);
            try {
                if (lobby.bestOfThree) {
                    hostBo3Config = Bo3SideboardValidator.validateConstructedRegistration(
                            lobby.hostDecklist, lobby.hostSideboard);
                    guestBo3Config = Bo3SideboardValidator.validateConstructedRegistration(
                            rawDeck, rawSideboard);
                    guestDeck = guestBo3Config.mainDeckArray();
                    guestSideboard = guestBo3Config.sideboardArray();
                } else {
                    Deck.validateConstructedDecklist(rawDeck);
                    guestDeck = rawDeck;
                }
            } catch (IllegalArgumentException ex) {
                return sendPrivateLobbyRejection(sessionId, username, lobby.roomCode, lobby.format,
                        lobby.bestOfThree, lobby.allowSpectators,
                        ex.getMessage() == null ? "Invalid decklist." : ex.getMessage());
            }
        }

        // Consume waiting lobby atomically now that both decks validated cleanly.
        PrivateLobbyManager.LobbyEntry consumed = privateLobbyManager.consumeWaitingLobby(lobby.roomCode);
        if (consumed == null) {
            return sendPrivateLobbyRejection(sessionId, username, lobby.roomCode, lobby.format,
                    lobby.bestOfThree, lobby.allowSpectators, "This private lobby has already started.");
        }

        String matchIdStr = "";
        String draftIdStr = "";
        if (consumed.format == Types.PrivateLobbyFormat.PRIVATE_LOBBY_DRAFT) {
            Draft draft = startPrivateP2Draft(consumed, sessionId, username);
            draftIdStr = draft.getId().toString();
        } else if (consumed.bestOfThree) {
            Bo3Series series = startBo3Series(
                    Types.GameType.BO3_CONSTRUCTED,
                    false,
                    consumed.hostSessionId, consumed.hostUsername, false, null, hostBo3Config,
                    sessionId, username, false, null, guestBo3Config,
                    null,
                    true,
                    consumed.allowSpectators,
                    consumed.roomCode);
            matchIdStr = series.seriesId.toString();
        } else {
            Game game = startPrivateBo1ConstructedMatch(consumed, sessionId, username, guestDeck);
            matchIdStr = game.getId().toString();
        }

        Types.PrivateLobbyStateP hostStarted = consumed.toProto(
                Types.PrivateLobbyStatus.PRIVATE_LOBBY_STARTED, true, username, matchIdStr, draftIdStr, "");
        Types.PrivateLobbyStateP guestStarted = consumed.toProto(
                Types.PrivateLobbyStatus.PRIVATE_LOBBY_STARTED, false, username, matchIdStr, draftIdStr, "");
        sendPrivateLobbyUpdate(consumed.hostSessionId, consumed.hostUsername, hostStarted);
        sendPrivateLobbyUpdate(sessionId, username, guestStarted);
        return guestStarted;
    }

    public synchronized Types.PrivateLobbyStateP cancelPrivateLobby(
            UUID sessionId,
            String username,
            String rawRoomCode) {
        PrivateLobbyManager.CancelOutcome outcome =
                privateLobbyManager.cancelLobby(rawRoomCode, sessionId, username);
        if (!outcome.isOk()) {
            return sendPrivateLobbyRejection(sessionId, username,
                    PrivateLobbyManager.normalizeRoomCode(rawRoomCode),
                    Types.PrivateLobbyFormat.PRIVATE_LOBBY_FORMAT_UNSPECIFIED,
                    false, false, outcome.errorMessage);
        }
        PrivateLobbyManager.LobbyEntry cancelled = outcome.cancelled;
        Types.PrivateLobbyStateP state = cancelled.toProto(
                Types.PrivateLobbyStatus.PRIVATE_LOBBY_CANCELLED, true, "", "", "", "");
        sendPrivateLobbyUpdate(sessionId, username, state);
        LOG.info(() -> "Cancelled private lobby roomCode=" + cancelled.roomCode
                + " host=" + EndpointSecuritySupport.sanitizeForLog(username));
        return state;
    }

    public synchronized int evictExpiredPrivateLobbies() {
        List<PrivateLobbyManager.LobbyEntry> expired = privateLobbyManager.evictExpiredLobbies();
        for (PrivateLobbyManager.LobbyEntry entry : expired) {
            Types.PrivateLobbyStateP state = entry.toProto(
                    Types.PrivateLobbyStatus.PRIVATE_LOBBY_EXPIRED, true, "", "", "",
                    "This private lobby expired due to inactivity.");
            sendPrivateLobbyUpdate(entry.hostSessionId, entry.hostUsername, state);
        }
        return expired.size();
    }

    private Game startPrivateBo1ConstructedMatch(PrivateLobbyManager.LobbyEntry lobby,
                                                 UUID guestSessionId,
                                                 String guestUsername,
                                                 String[] guestDeck) {
        Game game = newRecordedGame();
        LOG.info(() -> "Starting private Bo1 match matchId=" + game.getId()
                + " roomCode=" + lobby.roomCode
                + " allowSpectators=" + lobby.allowSpectators
                + " players=" + EndpointSecuritySupport.sanitizeForLog(lobby.hostUsername)
                + "," + EndpointSecuritySupport.sanitizeForLog(guestUsername));
        game.addToHistory("Game Type: Private Best-of-1 (" + lobby.roomCode + ")");
        game.addToHistory(lobby.hostUsername + ":\n" + Arrays.toString(lobby.hostDecklist));
        game.addToHistory(guestUsername + ":\n" + Arrays.toString(guestDeck));
        Player p1 = new Player(game, lobby.hostUsername, lobby.hostDecklist);
        Player p2 = new Player(game, guestUsername, guestDeck);
        applyPlayerCosmetics(p1, lobby.hostSessionId);
        applyPlayerCosmetics(p2, guestSessionId);
        game.addPlayers(p1, p2);
        Map<UUID, UUID> owners = new LinkedHashMap<>();
        if (lobby.hostSessionId != null) owners.put(p1.getId(), lobby.hostSessionId);
        if (guestSessionId != null) owners.put(p2.getId(), guestSessionId);
        GameMetadata meta = new GameMetadata(
                Types.GameType.BO1_CONSTRUCTED, owners, null, Collections.emptyMap(),
                true, lobby.allowSpectators, lobby.roomCode);
        privateLobbyManager.registerActiveMatch(lobby.roomCode, game.getId());
        registerGame(game, meta, () -> {
            sendProfileMessageSafely(lobby.hostSessionId, lobby.hostUsername,
                    ServerMessage.newBuilder().setNewGame(NewGame.newBuilder()
                            .setGameType(Types.GameType.BO1_CONSTRUCTED)
                            .setGame(game.toGameState(p1.getId(), false))
                            .setRoomCode(lobby.roomCode)
                            .setAllowSpectators(lobby.allowSpectators)
                            .setIsPrivate(true)
                            .setIsSpectator(false)),
                    "private constructed match " + game.getId());
            sendProfileMessageSafely(guestSessionId, guestUsername,
                    ServerMessage.newBuilder().setNewGame(NewGame.newBuilder()
                            .setGameType(Types.GameType.BO1_CONSTRUCTED)
                            .setGame(game.toGameState(p2.getId(), false))
                            .setRoomCode(lobby.roomCode)
                            .setAllowSpectators(lobby.allowSpectators)
                            .setIsPrivate(true)
                            .setIsSpectator(false)),
                    "private constructed match " + game.getId());
        });
        return game;
    }

    private Draft startPrivateP2Draft(PrivateLobbyManager.LobbyEntry lobby,
                                      UUID guestSessionId,
                                      String guestUsername) {
        Draft draft = new Draft(lobby.hostUsername, guestUsername);
        drafts.put(draft.getId(), draft);
        privateLobbyManager.registerPrivateDraft(
                draft.getId(), lobby.roomCode, lobby.bestOfThree, lobby.allowSpectators);
        Map<UUID, UUID> seatOwners = new LinkedHashMap<>();
        UUID p1Id = draft.getHumanPlayerId(lobby.hostUsername);
        UUID p2Id = draft.getHumanPlayerId(guestUsername);
        if (p1Id != null && lobby.hostSessionId != null) seatOwners.put(p1Id, lobby.hostSessionId);
        if (p2Id != null && guestSessionId != null) seatOwners.put(p2Id, guestSessionId);
        if (!seatOwners.isEmpty()) {
            draftSeatOwners.put(draft.getId(), seatOwners);
        }
        LOG.info(() -> "Starting private draft draftId=" + draft.getId()
                + " roomCode=" + lobby.roomCode
                + " players=" + EndpointSecuritySupport.sanitizeForLog(lobby.hostUsername)
                + "," + EndpointSecuritySupport.sanitizeForLog(guestUsername));
        sendProfileMessageSafely(lobby.hostSessionId, lobby.hostUsername,
                ServerMessage.newBuilder().setNewDraft(ServerMessages.NewDraft.newBuilder()
                        .setDraft(draft.toDraftState(lobby.hostUsername, false))
                        .setRoomCode(lobby.roomCode)
                        .setIsPrivate(true)
                        .setBestOfThree(lobby.bestOfThree)
                        .setAllowSpectators(lobby.allowSpectators)),
                "private draft " + draft.getId());
        sendProfileMessageSafely(guestSessionId, guestUsername,
                ServerMessage.newBuilder().setNewDraft(ServerMessages.NewDraft.newBuilder()
                        .setDraft(draft.toDraftState(guestUsername, false))
                        .setRoomCode(lobby.roomCode)
                        .setIsPrivate(true)
                        .setBestOfThree(lobby.bestOfThree)
                        .setAllowSpectators(lobby.allowSpectators)),
                "private draft " + draft.getId());
        return draft;
    }

    public synchronized ServerMessages.JoinSpectateResponse joinSpectate(
            UUID sessionId,
            String username,
            String rawMatchOrRoomCode) {
        if (isShuttingDown()) {
            return sendSpectateRejection(sessionId, username, "Server is shutting down.");
        }
        UUID matchId = resolveSpectatableMatchId(rawMatchOrRoomCode);
        if (matchId == null) {
            return sendSpectateRejection(sessionId, username, "Live match not found or has already ended.");
        }
        GameMetadata meta = gameMetadata.get(matchId);
        Game game = games.get(matchId);
        Bo3Series series = bo3Series.get(matchId);
        boolean active = (game != null && !game.isEnded()) || (series != null && !series.isCompleted());
        if (meta == null || !active) {
            return sendSpectateRejection(sessionId, username, "Live match not found or has already ended.");
        }
        if (!meta.allowSpectators) {
            return sendSpectateRejection(sessionId, username, "Spectating is disabled for this match.");
        }
        if (sessionId != null && meta.seatOwners.containsValue(sessionId)) {
            return sendSpectateRejection(sessionId, username, "You are already a participant in this match.");
        }
        int currentSpectators = currentSpectatorCount(game, series);
        if (currentSpectators >= MAX_SPECTATORS_PER_MATCH) {
            return sendSpectateRejection(sessionId, username, "This match has reached the spectator limit.");
        }

        Types.GameStateP snapshot;
        if (game != null && !game.isEnded()) {
            try {
                CompletableFuture<Types.GameStateP> future = new CompletableFuture<>();
                observe(game.executeControl(() -> {
                    if (game.isEnded()) {
                        future.complete(null);
                    } else {
                        future.complete(game.toSpectatorGameState().setRevision(1L).build());
                    }
                }));
                snapshot = future.get(3, TimeUnit.SECONDS);
            } catch (Exception ex) {
                LOG.log(Level.WARNING, "Failed to capture spectator snapshot matchId=" + matchId, ex);
                return sendSpectateRejection(sessionId, username, "Unable to attach to match right now.");
            }
            if (snapshot == null) {
                return sendSpectateRejection(sessionId, username, "Live match not found or has already ended.");
            }
        } else if (series != null && !series.isCompleted()) {
            snapshot = series.toSpectatorPlaceholderGameState();
        } else {
            return sendSpectateRejection(sessionId, username, "Live match not found or has already ended.");
        }

        ServerMessages.JoinSpectateResponse.Builder resp = ServerMessages.JoinSpectateResponse.newBuilder()
                .setSuccess(true)
                .setMatchId(matchId.toString())
                .setRoomCode(meta.roomCode)
                .setGameType(meta.gameType)
                .setGame(snapshot)
                .setSpectatorCount(currentSpectators)
                .setIsSpectator(true);
        if (series != null) {
            resp.setSeries(series.toSpectatorSeriesStateProto());
        }
        ServerMessages.JoinSpectateResponse built = resp.build();
        sendProfileMessageSafely(sessionId, username,
                ServerMessage.newBuilder().setJoinSpectateResponse(built),
                "join spectate " + matchId);
        return built;
    }

    private UUID resolveSpectatableMatchId(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(trimmed);
        } catch (IllegalArgumentException ignored) {
        }
        return privateLobbyManager.resolveActiveMatchByRoomCode(trimmed);
    }

    private int currentSpectatorCount(Game game, Bo3Series series) {
        if (series != null && series.isSideboarding()) {
            return series.getSpectatorCount();
        }
        if (game != null) {
            return game.getSpectatorCount();
        }
        return series != null ? series.getSpectatorCount() : 0;
    }

    CompletableFuture<Void> addAuthenticatedSpectatorConnection(UUID gameID,
                                                                UUID spectatorSessionId,
                                                                GameEndpointInterface connection) {
        Game game = games.get(gameID);
        Bo3Series series = bo3Series.get(gameID);
        GameMetadata meta = gameMetadata.get(gameID);
        boolean active = (game != null && !game.isEnded()) || (series != null && !series.isCompleted());
        if (isShuttingDown() || spectatorSessionId == null || !active || meta == null
                || !meta.allowSpectators
                || meta.seatOwners.containsValue(spectatorSessionId)) {
            connection.closeUnauthorized();
            return CompletableFuture.completedFuture(null);
        }
        if (series != null && series.isSideboarding()) {
            if (series.getSpectatorCount() >= MAX_SPECTATORS_PER_MATCH
                    && !series.snapshotSpectatorConnections().containsKey(spectatorSessionId)) {
                connection.closeUnauthorized();
                return CompletableFuture.completedFuture(null);
            }
            series.addSpectatorConnection(spectatorSessionId, connection);
            broadcastBo3SideboardSpectatorStatus(series, meta.roomCode);
            return CompletableFuture.completedFuture(null);
        }
        if (game == null) {
            connection.closeUnauthorized();
            return CompletableFuture.completedFuture(null);
        }
        return observe(game.executeControl(() -> {
            if (game.isEnded()) {
                connection.closeUnauthorized();
                return;
            }
            if (game.getSpectatorCount() >= MAX_SPECTATORS_PER_MATCH
                    && !game.snapshotSpectatorConnections().containsKey(spectatorSessionId)) {
                connection.closeUnauthorized();
                return;
            }
            game.addSpectatorConnection(spectatorSessionId, connection);
            if (series != null) {
                series.addSpectatorConnection(spectatorSessionId, connection);
            }
            game.broadcastSpectatorStatus(meta.roomCode, false,
                    series != null ? series.toSpectatorSeriesStateProto() : null);
        }));
    }

    CompletableFuture<Void> removeSpectatorConnection(UUID gameID,
                                                      UUID spectatorSessionId,
                                                      GameEndpointInterface expected) {
        Bo3Series series = bo3Series.get(gameID);
        GameMetadata meta = gameMetadata.get(gameID);
        String roomCode = meta != null ? meta.roomCode : "";
        if (series != null) {
            series.removeSpectatorConnection(spectatorSessionId, expected);
            if (series.isSideboarding()) {
                broadcastBo3SideboardSpectatorStatus(series, roomCode);
            }
        }
        Game game = games.get(gameID);
        if (game == null) {
            return CompletableFuture.completedFuture(null);
        }
        return observe(game.executeControl(() -> {
            game.removeSpectatorConnection(spectatorSessionId, expected);
            if (!game.isEnded()) {
                game.broadcastSpectatorStatus(roomCode, false,
                        series != null ? series.toSpectatorSeriesStateProto() : null);
            }
        }));
    }

    CompletableFuture<Void> resyncSpectator(UUID gameID, UUID spectatorSessionId) {
        Bo3Series series = bo3Series.get(gameID);
        GameMetadata meta = gameMetadata.get(gameID);
        String roomCode = meta != null ? meta.roomCode : "";
        if (series != null && series.isSideboarding()) {
            GameEndpointInterface ep = series.snapshotSpectatorConnections().get(spectatorSessionId);
            if (ep != null) {
                ServerGameMessage statusMsg = ServerGameMessage.newBuilder()
                        .setSpectatorStatusUpdate(ServerGameMessages.SpectatorStatusUpdate.newBuilder()
                                .setMatchId(series.seriesId.toString())
                                .setRoomCode(roomCode)
                                .setSpectatorCount(series.getSpectatorCount())
                                .setIsSpectator(true)
                                .setSideboarding(true)
                                .setSeries(series.toSpectatorSeriesStateProto()))
                        .build();
                deliverBo3EndpointMessage(ep, statusMsg.toBuilder(), spectatorSessionId);
            }
            return CompletableFuture.completedFuture(null);
        }
        Game game = games.get(gameID);
        if (game == null) {
            return CompletableFuture.completedFuture(null);
        }
        return observe(game.executeControl(() -> {
            if (!game.isEnded()) {
                game.resyncSpectator(spectatorSessionId);
            }
        }));
    }

    private void broadcastBo3SideboardSpectatorStatus(Bo3Series series, String roomCode) {
        if (series == null) return;
        String safeCode = roomCode == null ? "" : roomCode;
        int count = series.getSpectatorCount();
        Types.SeriesStateP seriesProto = series.toSpectatorSeriesStateProto();
        ServerGameMessage specMsg = ServerGameMessage.newBuilder()
                .setSpectatorStatusUpdate(ServerGameMessages.SpectatorStatusUpdate.newBuilder()
                        .setMatchId(series.seriesId.toString())
                        .setRoomCode(safeCode)
                        .setSpectatorCount(count)
                        .setIsSpectator(true)
                        .setSideboarding(true)
                        .setSeries(seriesProto))
                .build();
        for (Map.Entry<UUID, GameEndpointInterface> entry : series.snapshotSpectatorConnections().entrySet()) {
            deliverBo3EndpointMessage(entry.getValue(), specMsg.toBuilder(), entry.getKey());
        }
    }

    private Types.PrivateLobbyStateP sendPrivateLobbyRejection(UUID sessionId,
                                                               String username,
                                                               String roomCode,
                                                               Types.PrivateLobbyFormat format,
                                                               boolean bestOfThree,
                                                               boolean allowSpectators,
                                                               String errorMessage) {
        Types.PrivateLobbyStateP state = Types.PrivateLobbyStateP.newBuilder()
                .setRoomCode(roomCode == null ? "" : roomCode)
                .setFormat(format == null ? Types.PrivateLobbyFormat.PRIVATE_LOBBY_FORMAT_UNSPECIFIED : format)
                .setBestOfThree(bestOfThree)
                .setAllowSpectators(allowSpectators)
                .setStatus(Types.PrivateLobbyStatus.PRIVATE_LOBBY_REJECTED)
                .setErrorMessage(errorMessage == null ? "Request rejected." : errorMessage)
                .build();
        sendPrivateLobbyUpdate(sessionId, username, state);
        return state;
    }

    private void sendPrivateLobbyUpdate(UUID sessionId, String username, Types.PrivateLobbyStateP state) {
        sendProfileMessageSafely(sessionId, username,
                ServerMessage.newBuilder().setPrivateLobbyUpdate(
                        ServerMessages.PrivateLobbyUpdate.newBuilder().setLobby(state)),
                "private lobby " + state.getRoomCode());
    }

    private ServerMessages.JoinSpectateResponse sendSpectateRejection(UUID sessionId,
                                                                      String username,
                                                                      String errorMessage) {
        ServerMessages.JoinSpectateResponse resp = ServerMessages.JoinSpectateResponse.newBuilder()
                .setSuccess(false)
                .setErrorMessage(errorMessage == null ? "Unable to spectate match." : errorMessage)
                .setIsSpectator(false)
                .build();
        sendProfileMessageSafely(sessionId, username,
                ServerMessage.newBuilder().setJoinSpectateResponse(resp),
                "spectate rejection");
        return resp;
    }

    private Map<String, String> collectParticipantNames(GameMetadata meta, Game game) {
        Map<String, String> names = new LinkedHashMap<>();
        if (meta != null) {
            for (Map.Entry<UUID, UUID> seatOwner : meta.seatOwners.entrySet()) {
                UUID sessionOwnerId = seatOwner.getValue();
                if (sessionOwnerId != null) {
                    SessionRegistry.SessionRecord rec = sessionRegistry.getBySessionId(sessionOwnerId);
                    if (rec != null && rec.displayName != null && !rec.displayName.isBlank()) {
                        names.put(sessionOwnerId.toString(), rec.displayName);
                    }
                }
            }
        }
        if (game != null) {
            for (Player p : game.getPlayersSnapshot()) {
                if (p == null || p.getId() == null) continue;
                UUID ownerId = (meta != null && meta.seatOwners != null) ? meta.seatOwners.get(p.getId()) : null;
                String key = ownerId != null ? ownerId.toString() : p.getId().toString();
                if (!names.containsKey(key) && p.username != null && !p.username.isBlank()) {
                    names.put(key, p.username);
                }
            }
        }
        return names;
    }

    private static List<String> extractPlayerFactions(Player p) {
        if (p == null) {
            return Collections.emptyList();
        }
        Set<Types.Knowledge> seen = new java.util.LinkedHashSet<>();
        if (p.knowledgePool != null) {
            for (Map.Entry<Types.Knowledge, Integer> e : p.knowledgePool.entrySet()) {
                if (e.getValue() != null && e.getValue() > 0) {
                    seen.add(e.getKey());
                }
            }
        }
        List<Iterable<com.visitor.card.Card>> zones = Arrays.asList(
                p.deck, p.hand, p.playArea, p.discardPile);
        for (Iterable<com.visitor.card.Card> zone : zones) {
            if (zone == null) continue;
            for (com.visitor.card.Card card : zone) {
                if (card == null || card.knowledge == null) continue;
                for (Map.Entry<Types.Knowledge, Integer> e : card.knowledge.entrySet()) {
                    if (e.getValue() != null && e.getValue() > 0) {
                        seen.add(e.getKey());
                    }
                }
            }
        }
        List<String> out = new ArrayList<>();
        if (seen.contains(Types.Knowledge.BLUE)) out.add("B");
        if (seen.contains(Types.Knowledge.GREEN)) out.add("G");
        if (seen.contains(Types.Knowledge.PURPLE)) out.add("P");
        if (seen.contains(Types.Knowledge.RED)) out.add("R");
        if (seen.contains(Types.Knowledge.YELLOW)) out.add("Y");
        return out;
    }

    private Map<String, List<String>> collectParticipantFactions(GameMetadata meta, Game game) {
        Map<String, List<String>> factions = new LinkedHashMap<>();
        if (game == null) {
            return factions;
        }
        for (Player p : game.getPlayersSnapshot()) {
            if (p == null || p.getId() == null) continue;
            List<String> cols = extractPlayerFactions(p);
            if (cols.isEmpty()) continue;
            UUID ownerId = (meta != null && meta.seatOwners != null) ? meta.seatOwners.get(p.getId()) : null;
            String key = ownerId != null ? ownerId.toString() : p.getId().toString();
            factions.put(key, cols);
        }
        return factions;
    }

    private Map<UUID, List<String>> collectHumanFactions(GameMetadata meta, Game game) {
        Map<UUID, List<String>> factions = new LinkedHashMap<>();
        if (meta == null || meta.seatOwners == null || game == null) {
            return factions;
        }
        for (Player p : game.getPlayersSnapshot()) {
            if (p == null || p.getId() == null) continue;
            UUID ownerId = meta.seatOwners.get(p.getId());
            if (ownerId == null) continue;
            List<String> cols = extractPlayerFactions(p);
            if (!cols.isEmpty()) {
                factions.put(ownerId, cols);
            }
        }
        return factions;
    }

    private void enqueueCompletedMatchLog(UUID matchId,
                                          UUID seriesId,
                                          int gameNumber,
                                          long startedAtOverride,
                                          GameMetadata meta,
                                          long matchSeed,
                                          int turnCount,
                                          UUID winnerSeatId,
                                          String endReason,
                                          Map<String, String> participantNames,
                                          Map<String, List<String>> participantFactions,
                                          Map<UUID, List<String>> humanFactions,
                                          Path replayFile,
                                          boolean settleSeries) {
        long endedAt = clockMillis.getAsLong();
        long startedAt = startedAtOverride > 0L
                ? startedAtOverride
                : (meta != null ? meta.startedAtEpochMs : endedAt);
        String gameTypeName = meta != null && meta.gameType != null ? meta.gameType.name() : "UNKNOWN";
        List<UUID> participantPlayerIds = new ArrayList<>();
        Map<UUID, Boolean> humanOutcomes = new LinkedHashMap<>();
        UUID winnerOwnerOrSeat = winnerSeatId;
        if (meta != null && !meta.seatOwners.isEmpty()) {
            for (Map.Entry<UUID, UUID> seatOwner : meta.seatOwners.entrySet()) {
                UUID seatId = seatOwner.getKey();
                UUID sessionOwnerId = seatOwner.getValue();
                if (sessionOwnerId != null) {
                    if (!participantPlayerIds.contains(sessionOwnerId)) {
                        participantPlayerIds.add(sessionOwnerId);
                    }
                    if (winnerSeatId != null) {
                        humanOutcomes.put(sessionOwnerId, winnerSeatId.equals(seatId));
                        if (winnerSeatId.equals(seatId)) {
                            winnerOwnerOrSeat = sessionOwnerId;
                        }
                    }
                }
            }
        }
        UUID settlementKey = seriesId != null ? seriesId : matchId;
        MatchRankSettlement settlement = null;
        if (settleSeries) {
            settlement = settlePvpMatchRank(settlementKey, meta, winnerSeatId);
            matchRankSettlements.remove(settlementKey);
            if (meta != null && meta.isRunMatch()) {
                settleRunMatch(settlementKey, meta, winnerSeatId);
            }
            matchRunSettlements.remove(settlementKey);
            if (meta != null && !humanOutcomes.isEmpty()) {
                for (Map.Entry<UUID, Boolean> outcomeEntry : humanOutcomes.entrySet()) {
                    try {
                        cosmeticStoreService.awardMatchShards(
                                outcomeEntry.getKey(), meta.gameType, Boolean.TRUE.equals(outcomeEntry.getValue()));
                    } catch (RuntimeException ex) {
                        LOG.log(Level.WARNING, "Failed to award match cosmetic shards matchId=" + matchId, ex);
                    }
                }
            }
        }
        Map<String, MatchRankDeltaRecord> rankDeltas = settlement != null
                ? settlement.deltasByPlayerId
                : Collections.emptyMap();
        MatchSummaryRecord summary = new MatchSummaryRecord(
                matchId,
                gameTypeName,
                matchSeed,
                startedAt,
                endedAt,
                turnCount,
                winnerOwnerOrSeat,
                endReason == null ? "" : endReason,
                participantPlayerIds,
                participantNames,
                null,
                persistenceConfig.computeSummaryExpiryEpochSec(endedAt),
                rankDeltas,
                seriesId,
                gameNumber,
                participantFactions);
        long replayExpiresAt = persistenceConfig.computeReplayExpiryEpochSec(endedAt);
        asyncMatchLogWriter.enqueue(new AsyncMatchLogWriter.PendingMatchWrite(
                summary, replayFile, null, replayExpiresAt, humanOutcomes, humanFactions, true));
    }

    // ── 7-Win / 3-Loss Tournament Runs Lifecycle (OMEN-RUNS-001 / RUN-1B) ────

    private boolean isRunQueued(UUID runId) {
        return runId != null
                && (constructedRunMatchmaker.containsRun(runId)
                || draftRunMatchmaker.containsRun(runId)
                || constructedBo3RunMatchmaker.containsRun(runId)
                || draftBo3RunMatchmaker.containsRun(runId));
    }

    private boolean isRunInActiveMatch(UUID runId) {
        if (runId == null) return false;
        for (Map.Entry<UUID, GameMetadata> entry : gameMetadata.entrySet()) {
            GameMetadata meta = entry.getValue();
            if (meta == null || !meta.seatRunIds.containsValue(runId)) {
                continue;
            }
            Game game = games.get(entry.getKey());
            Bo3Series series = bo3Series.get(entry.getKey());
            if ((game != null && !game.isEnded()) || (series != null && !series.isCompleted())) {
                return true;
            }
        }
        return false;
    }

    private boolean hasActivePvpMatch(UUID sessionId) {
        if (sessionId == null) return false;
        for (Map.Entry<UUID, GameMetadata> entry : gameMetadata.entrySet()) {
            GameMetadata meta = entry.getValue();
            if (meta == null || !meta.seatOwners.containsValue(sessionId)) {
                continue;
            }
            Game game = games.get(entry.getKey());
            Bo3Series series = bo3Series.get(entry.getKey());
            boolean active = (game != null && !game.isEnded()) || (series != null && !series.isCompleted());
            if (!active) {
                continue;
            }
            if (meta.gameType == Types.GameType.BO1_CONSTRUCTED
                    || meta.gameType == Types.GameType.P2_DRAFT_GAME
                    || meta.gameType == Types.GameType.BO3_CONSTRUCTED
                    || meta.gameType == Types.GameType.P2_BO3_DRAFT_GAME) {
                return true;
            }
        }
        return false;
    }

    private Types.RunStateP toProtoRun(TournamentRunRecord run) {
        if (run == null) {
            return Types.RunStateP.getDefaultInstance();
        }
        RunModeMeta meta = runModeMetadata.get(run.runId);
        if (meta != null) {
            return TournamentRunValidator.toProto(run, isRunQueued(run.runId), isRunInActiveMatch(run.runId),
                    meta.protoFormatOverride, meta.cardFormat, meta.aiDifficulty, meta.vsAi);
        }
        return TournamentRunValidator.toProto(run, isRunQueued(run.runId), isRunInActiveMatch(run.runId));
    }

    private void sendRunUpdate(UUID sessionId, String username, TournamentRunRecord run) {
        ServerMessages.RunStateUpdate.Builder upd = ServerMessages.RunStateUpdate.newBuilder()
                .setRejected(false);
        if (run != null) {
            upd.setRun(toProtoRun(run));
        }
        sendProfileMessageSafely(sessionId, username,
                ServerMessage.newBuilder().setRunStateUpdate(upd),
                "run state update");
    }

    void sendRunError(UUID sessionId, String username, TournamentRunRecord currentRun, String errorMessage) {
        ServerMessages.RunStateUpdate.Builder upd = ServerMessages.RunStateUpdate.newBuilder()
                .setRejected(true)
                .setErrorMessage(errorMessage == null ? "Tournament run request rejected." : errorMessage);
        if (currentRun != null) {
            upd.setRun(toProtoRun(currentRun));
        }
        sendProfileMessageSafely(sessionId, username,
                ServerMessage.newBuilder().setRunStateUpdate(upd),
                "run rejection");
    }

    public synchronized TournamentRunRecord startConstructedRun(UUID sessionId, String username, String[] decklist) {
        return startConstructedRun(sessionId, username, decklist, new String[0], false,
                Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, Types.AiDifficulty.AI_DIFFICULTY_STANDARD, false);
    }

    public synchronized TournamentRunRecord startConstructedRun(UUID sessionId, String username,
                                                                String[] decklist, String[] sideboard,
                                                                boolean bestOfThree) {
        return startConstructedRun(sessionId, username, decklist, sideboard, bestOfThree,
                Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, Types.AiDifficulty.AI_DIFFICULTY_STANDARD, false);
    }

    public synchronized TournamentRunRecord startConstructedRun(UUID sessionId, String username,
                                                                String[] decklist, String[] sideboard,
                                                                boolean bestOfThree,
                                                                Types.CardFormat cardFormat,
                                                                Types.AiDifficulty aiDifficulty,
                                                                boolean vsAi) {
        if (isShuttingDown() || sessionId == null) {
            return null;
        }
        TournamentRunRecord existing = persistenceProvider.runs()
                .findActiveByPlayerAndFormat(sessionId, TournamentRunRecord.Format.CONSTRUCTED)
                .orElse(null);
        if (existing != null) {
            sendRunError(sessionId, username, existing, "You already have an active Constructed run.");
            return null;
        }
        Types.CardFormat format = com.visitor.game.CardFormatRules.normalize(cardFormat);
        Types.AiDifficulty difficulty = com.visitor.game.CardFormatRules.normalizeDifficulty(aiDifficulty);
        Bo3SideboardValidator.ValidatedDeckConfig validated;
        try {
            validated = Bo3SideboardValidator.validateConstructedRegistration(decklist, sideboard, format);
        } catch (IllegalArgumentException ex) {
            sendRunError(sessionId, username, null, ex.getMessage());
            return null;
        }
        long now = clockMillis.getAsLong();
        TournamentRunRecord created = TournamentRunRecord.newConstructedRun(
                UUID.randomUUID(), sessionId, validated.mainDeck, validated.sideboard, bestOfThree, now);
        Types.RunFormat protoOverride = vsAi
                ? Types.RunFormat.RUN_FORMAT_AI_GAUNTLET
                : Types.RunFormat.RUN_FORMAT_CONSTRUCTED;
        runModeMetadata.put(created.runId, new RunModeMeta(protoOverride, format, difficulty, vsAi));
        persistenceProvider.runs().save(created);
        LOG.info(() -> "Started Constructed tournament run runId=" + created.runId
                + " bestOfThree=" + bestOfThree + " format=" + format + " vsAi=" + vsAi + " sessionId=" + sessionId);
        sendRunUpdate(sessionId, username, created);
        return created;
    }

    public synchronized TournamentRunRecord startDraftRun(UUID sessionId, String username, UUID draftId, String[] decklist) {
        return startDraftRun(sessionId, username, draftId, decklist, false,
                Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, Types.AiDifficulty.AI_DIFFICULTY_STANDARD, false);
    }

    public synchronized TournamentRunRecord startDraftRun(UUID sessionId, String username, UUID draftId,
                                                          String[] decklist, boolean bestOfThree) {
        return startDraftRun(sessionId, username, draftId, decklist, bestOfThree,
                Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, Types.AiDifficulty.AI_DIFFICULTY_STANDARD, false);
    }

    public synchronized TournamentRunRecord startDraftRun(UUID sessionId, String username, UUID draftId,
                                                          String[] decklist, boolean bestOfThree,
                                                          Types.CardFormat cardFormat,
                                                          Types.AiDifficulty aiDifficulty,
                                                          boolean vsAi) {
        if (isShuttingDown() || sessionId == null) {
            return null;
        }
        TournamentRunRecord existing = persistenceProvider.runs()
                .findActiveByPlayerAndFormat(sessionId, TournamentRunRecord.Format.DRAFT)
                .orElse(null);
        if (existing != null) {
            sendRunError(sessionId, username, existing, "You already have an active Draft run.");
            return null;
        }
        if (draftId == null) {
            sendRunError(sessionId, username, null, "A completed draft is required to start a Draft run.");
            return null;
        }
        Draft draft = drafts.get(draftId);
        if (draft == null || !draft.isCompleted() || !sessionOwnsDraft(sessionId, draftId)) {
            sendRunError(sessionId, username, null, "Completed draft not found or not owned by this session.");
            return null;
        }
        String claimKey = draftId.toString() + ":" + sessionId.toString();
        if (claimedDraftSeats.contains(claimKey)) {
            sendRunError(sessionId, username, null, "This completed draft has already been entered into a run.");
            return null;
        }
        List<String> rawPool = resolveDraftPoolForSession(draft, draftId, sessionId, username);
        List<String> normalizedPool;
        List<String> normalizedDeck;
        try {
            normalizedPool = TournamentRunValidator.validateAndNormalizeDraftPool(rawPool);
            normalizedDeck = TournamentRunValidator.validateAndNormalizeDraftDeck(
                    normalizedPool, decklist == null ? Collections.emptyList() : Arrays.asList(decklist));
        } catch (IllegalArgumentException ex) {
            sendRunError(sessionId, username, null, ex.getMessage());
            return null;
        }

        long now = clockMillis.getAsLong();
        TournamentRunRecord created = TournamentRunRecord.newDraftRun(
                UUID.randomUUID(), sessionId, draftId, normalizedPool, normalizedDeck, bestOfThree, now);
        Types.CardFormat format = draft.getCardFormat();
        Types.AiDifficulty difficulty = com.visitor.game.CardFormatRules.normalizeDifficulty(aiDifficulty);
        runModeMetadata.put(created.runId, new RunModeMeta(Types.RunFormat.RUN_FORMAT_DRAFT, format, difficulty, vsAi));
        persistenceProvider.runs().save(created);
        claimedDraftSeats.add(claimKey);

        if (draft.isAiDraft() || allHumanDraftSeatsClaimed(draftId)) {
            evictDraft(draftId);
        }
        LOG.info(() -> "Started Draft tournament run runId=" + created.runId
                + " bestOfThree=" + bestOfThree + " vsAi=" + vsAi
                + " draftId=" + draftId + " sessionId=" + sessionId);
        sendRunUpdate(sessionId, username, created);
        return created;
    }

    /**
     * Starts a 7-Win / 3-Loss 6-Pack Sealed Tournament Run ({@code OMEN-MODES-001}).
     * If {@code sealedPoolId} is null, opens a fresh seeded 60-card Sealed pool automatically.
     * If {@code decklist} is empty, auto-builds an initial 30-card deck via {@link com.visitor.game.DraftAi}
     * which the player may edit between matches from their immutable 60-card pool.
     */
    public synchronized TournamentRunRecord startSealedRun(UUID sessionId, String username, UUID sealedPoolId,
                                                           String[] decklist, boolean bestOfThree,
                                                           Types.CardFormat cardFormat,
                                                           Types.AiDifficulty aiDifficulty,
                                                           boolean vsAi) {
        if (isShuttingDown() || sessionId == null) {
            return null;
        }
        TournamentRunRecord existing = persistenceProvider.runs()
                .findActiveByPlayerAndFormat(sessionId, TournamentRunRecord.Format.DRAFT)
                .orElse(null);
        if (existing != null) {
            sendRunError(sessionId, username, existing, "You already have an active Limited (Draft/Sealed) run.");
            return null;
        }
        SealedPoolRecord pool;
        try {
            pool = sealedPoolId == null
                    ? openSealedPool(sessionId, username, cardFormat)
                    : requireOwnedSealedPool(sessionId, sealedPoolId);
        } catch (IllegalArgumentException ex) {
            sendRunError(sessionId, username, null, ex.getMessage());
            return null;
        }
        if (pool == null) {
            return null;
        }
        String[] effectiveDeck = (decklist == null || decklist.length == 0)
                ? com.visitor.game.DraftAi.buildSealedDeck(pool.poolCards)
                : decklist;
        List<String> normalizedPool;
        List<String> normalizedDeck;
        try {
            normalizedPool = TournamentRunValidator.validateAndNormalizeSealedPool(pool.poolCards);
            normalizedDeck = TournamentRunValidator.validateAndNormalizeDraftDeck(
                    normalizedPool, Arrays.asList(effectiveDeck));
        } catch (IllegalArgumentException ex) {
            sendRunError(sessionId, username, null, ex.getMessage());
            return null;
        }
        long now = clockMillis.getAsLong();
        TournamentRunRecord created = TournamentRunRecord.newDraftRun(
                UUID.randomUUID(), sessionId, pool.poolId, normalizedPool, normalizedDeck, bestOfThree, now);
        runModeMetadata.put(created.runId, new RunModeMeta(
                Types.RunFormat.RUN_FORMAT_SEALED, pool.cardFormat, aiDifficulty, vsAi));
        persistenceProvider.runs().save(created);
        LOG.info(() -> "Started Sealed tournament run runId=" + created.runId
                + " bestOfThree=" + bestOfThree + " format=" + pool.cardFormat + " vsAi=" + vsAi
                + " poolId=" + pool.poolId + " sessionId=" + sessionId);
        sendRunUpdate(sessionId, username, created);
        return created;
    }

    private List<String> resolveDraftPoolForSession(Draft draft, UUID draftId, UUID sessionId, String username) {
        Map<UUID, UUID> owners = draftSeatOwners.get(draftId);
        if (owners != null) {
            for (Map.Entry<UUID, UUID> entry : owners.entrySet()) {
                if (sessionId.equals(entry.getValue())) {
                    return draft.toDraftState(entry.getKey(), true).getDecklistList();
                }
            }
        }
        if (username != null && draft.hasHumanPlayer(username)) {
            return Arrays.asList(draft.getDecklist(username));
        }
        return Collections.emptyList();
    }

    private boolean allHumanDraftSeatsClaimed(UUID draftId) {
        Map<UUID, UUID> owners = draftSeatOwners.get(draftId);
        if (owners == null || owners.isEmpty()) {
            return true;
        }
        for (UUID ownerSession : owners.values()) {
            if (ownerSession != null && !claimedDraftSeats.contains(draftId.toString() + ":" + ownerSession.toString())) {
                return false;
            }
        }
        return true;
    }

    public synchronized TournamentRunRecord updateDraftRunDeck(UUID sessionId, String username, UUID runId, String[] decklist) {
        if (isShuttingDown() || sessionId == null || runId == null) {
            return null;
        }
        TournamentRunRecord run = persistenceProvider.runs().findById(sessionId, runId).orElse(null);
        if (run == null) {
            sendRunError(sessionId, username, null, "Tournament run not found.");
            return null;
        }
        if (run.format != TournamentRunRecord.Format.DRAFT) {
            sendRunError(sessionId, username, run, "Constructed run decks are locked and cannot be edited.");
            return null;
        }
        if (!run.isActive()) {
            sendRunError(sessionId, username, run, "Cannot edit deck of a completed or resigned run.");
            return null;
        }
        if (isRunQueued(runId) || isRunInActiveMatch(runId)) {
            sendRunError(sessionId, username, run, "Cannot edit deck while queued or in an active match.");
            return null;
        }
        List<String> normalizedDeck;
        try {
            normalizedDeck = TournamentRunValidator.validateAndNormalizeDraftDeck(
                    run.draftPool, decklist == null ? Collections.emptyList() : Arrays.asList(decklist));
        } catch (IllegalArgumentException ex) {
            sendRunError(sessionId, username, run, ex.getMessage());
            return null;
        }
        TournamentRunRecord updated = persistenceProvider.runs()
                .updateActiveDraftDeck(sessionId, runId, normalizedDeck, clockMillis.getAsLong())
                .orElse(run);
        LOG.info(() -> "Updated Limited run active deck runId=" + runId + " sessionId=" + sessionId);
        sendRunUpdate(sessionId, username, updated);
        return updated;
    }

    public synchronized boolean queueRunMatch(UUID sessionId, String username, UUID runId) {
        if (isShuttingDown() || sessionId == null || runId == null) {
            return false;
        }
        TournamentRunRecord run = persistenceProvider.runs().findById(sessionId, runId).orElse(null);
        if (run == null) {
            sendRunError(sessionId, username, null, "Tournament run not found.");
            return false;
        }
        if (!run.isActive()) {
            sendRunError(sessionId, username, run, "Cannot queue a completed or resigned run.");
            return false;
        }
        if (hasActivePvpMatch(sessionId) || isRunInActiveMatch(runId)) {
            sendRunError(sessionId, username, run, "Session already has an active PvP match.");
            return false;
        }
        RunModeMeta modeMeta = runModeMetadata.get(runId);
        if (modeMeta != null && modeMeta.vsAi) {
            return startAiGauntletRunMatch(sessionId, username, run, modeMeta);
        }
        if (isRunQueued(runId)) {
            sendRunUpdate(sessionId, username, run);
            return true;
        }
        if (constructedRunMatchmaker.containsSession(sessionId)
                || draftRunMatchmaker.containsSession(sessionId)
                || constructedBo3RunMatchmaker.containsSession(sessionId)
                || draftBo3RunMatchmaker.containsSession(sessionId)) {
            sendRunError(sessionId, username, run, "Session is already queued for another tournament run match.");
            return false;
        }
        RunMatchmakingQueue queue;
        if (run.bestOfThree) {
            queue = run.format == TournamentRunRecord.Format.DRAFT
                    ? draftBo3RunMatchmaker
                    : constructedBo3RunMatchmaker;
        } else {
            queue = run.format == TournamentRunRecord.Format.DRAFT
                    ? draftRunMatchmaker
                    : constructedRunMatchmaker;
        }
        RunMatchmakingQueue.RunQueueEntry entry = new RunMatchmakingQueue.RunQueueEntry(
                sessionId,
                username,
                run.runId,
                run.format,
                run.wins,
                run.losses,
                run.activeDeck.toArray(new String[0]),
                clockMillis.getAsLong());
        RunMatchmakingQueue.MatchedRunPair matched = queue.enqueueAndTryMatch(entry);
        if (matched == null) {
            LOG.info(() -> "Queued tournament run match runId=" + runId + " format=" + run.format
                    + " bestOfThree=" + run.bestOfThree
                    + " record=" + run.wins + "W-" + run.losses + "L sessionId=" + sessionId);
            sendRunUpdate(sessionId, username, run);
            return true;
        }
        return startRunMatch(matched.first, matched.second);
    }

    /** Launches an immediate Run vs. AI Practice / Gauntlet match whose outcome settles the run record atomically. */
    private boolean startAiGauntletRunMatch(UUID sessionId, String username, TournamentRunRecord run, RunModeMeta meta) {
        Types.CardFormat format = meta.cardFormat;
        Types.AiDifficulty difficulty = meta.aiDifficulty;
        // Scale AI opponent archetype cleanly across gauntlet rounds (wins + losses)
        int roundIndex = run.wins + run.losses;
        boolean isLimited = run.format == TournamentRunRecord.Format.DRAFT;

        String aiName;
        String[] aiMain;
        List<String> aiSideboard;
        List<String> aiPool = null;
        if (isLimited) {
            com.visitor.game.SealedPoolGenerator.GeneratedPool aiGen =
                    com.visitor.game.SealedPoolGenerator.generate(format, com.visitor.game.MatchRng.randomSeed());
            aiPool = aiGen.canonicalEntries;
            aiMain = com.visitor.game.DraftAi.buildSealedDeck(aiPool);
            aiSideboard = Bo3SideboardValidator.deriveDraftSideboard(aiPool, Arrays.asList(aiMain));
            aiName = "Gauntlet Limited AI #" + (roundIndex + 1);
        } else {
            com.visitor.game.AiDeckCatalog.ArchetypeDeck archetype =
                    com.visitor.game.AiDeckCatalog.pickForFormat(format, roundIndex);
            aiMain = archetype.mainDeckArray();
            aiSideboard = archetype.sideboard;
            aiName = "Gauntlet AI — " + archetype.displayName;
        }

        if (run.bestOfThree) {
            Bo3SideboardValidator.ValidatedDeckConfig humanConfig = isLimited
                    ? (run.draftPool.size() == Bo3SideboardValidator.DRAFT_POOL_SIZE
                            ? Bo3SideboardValidator.validateDraftRegistration(run.draftPool, run.activeDeck, Collections.emptyList())
                            : Bo3SideboardValidator.validateSealedRegistration(run.draftPool, run.activeDeck, Collections.emptyList()))
                    : Bo3SideboardValidator.validateConstructedRegistration(
                            run.activeDeck.toArray(new String[0]), run.sideboard.toArray(new String[0]), format);
            Bo3SideboardValidator.ValidatedDeckConfig aiConfig = isLimited
                    ? Bo3SideboardValidator.validateSealedRegistration(aiPool, Arrays.asList(aiMain), aiSideboard)
                    : Bo3SideboardValidator.validateConstructedRegistration(aiMain, aiSideboard.toArray(new String[0]), format);
            Types.GameType seriesType = isLimited
                    ? Types.GameType.AI_SEALED_BO3
                    : Types.GameType.AI_BO3_CONSTRUCTED;
            Bo3Series series = startBo3Series(
                    seriesType, isLimited,
                    null, aiName, true, null, aiConfig,
                    sessionId, username, false, run.runId, humanConfig,
                    meta.protoFormatOverride);
            if (series != null) {
                matchAiProfiles.put(series.seriesId, com.visitor.game.CardFormatRules.toStrategyProfile(difficulty));
                sendRunUpdate(sessionId, username, run);
                return true;
            }
            return false;
        }

        Game game = newRecordedGame();
        matchAiProfiles.put(game.getId(), com.visitor.game.CardFormatRules.toStrategyProfile(difficulty));
        AiPlayer aiPlayer = new AiPlayer(game, aiName, aiMain);
        Player human = new Player(game, username, run.activeDeck.toArray(new String[0]));
        applyPlayerCosmetics(human, sessionId);
        game.addToHistory("Game Type: AI Gauntlet Run (" + meta.protoFormatOverride + ")");
        game.addPlayers(aiPlayer, human);
        Map<UUID, UUID> owners = new java.util.HashMap<>();
        owners.put(human.getId(), sessionId);
        Map<UUID, UUID> seatRuns = new java.util.HashMap<>();
        seatRuns.put(human.getId(), run.runId);
        Types.GameType gType = isLimited ? Types.GameType.AI_SEALED_BO1 : Types.GameType.AI_BO1_CONSTRUCTED;
        registerGame(game, new GameMetadata(gType, owners, null, seatRuns), () -> {
            sendProfileMessageSafely(sessionId, username,
                    ServerMessage.newBuilder().setNewGame(NewGame.newBuilder()
                            .setGameType(gType)
                            .setAiId(aiPlayer.getId().toString())
                            .setRunId(run.runId.toString())
                            .setRunFormat(meta.protoFormatOverride)
                            .setCardFormat(format)
                            .setAiDifficulty(difficulty)
                            .setGame(game.toGameState(human.getId(), false))),
                    "AI gauntlet run match " + game.getId());
        });
        sendRunUpdate(sessionId, username, run);
        return true;
    }

    public synchronized boolean cancelRunQueue(UUID sessionId, String username, UUID runId) {
        if (sessionId == null || runId == null) {
            return false;
        }
        TournamentRunRecord run = persistenceProvider.runs().findById(sessionId, runId).orElse(null);
        if (run == null) {
            return false;
        }
        boolean removed = constructedRunMatchmaker.removeByRun(runId)
                || draftRunMatchmaker.removeByRun(runId)
                || constructedBo3RunMatchmaker.removeByRun(runId)
                || draftBo3RunMatchmaker.removeByRun(runId);
        sendRunUpdate(sessionId, username, run);
        return removed;
    }

    public synchronized TournamentRunRecord resignRun(UUID sessionId, String username, UUID runId) {
        if (isShuttingDown() || sessionId == null || runId == null) {
            return null;
        }
        TournamentRunRecord run = persistenceProvider.runs().findById(sessionId, runId).orElse(null);
        if (run == null) {
            sendRunError(sessionId, username, null, "Tournament run not found.");
            return null;
        }
        if (!run.isActive()) {
            sendRunError(sessionId, username, run, "Tournament run is already completed.");
            return null;
        }
        if (isRunInActiveMatch(runId)) {
            sendRunError(sessionId, username, run, "Finish or concede your active match before resigning the run.");
            return null;
        }
        constructedRunMatchmaker.removeByRun(runId);
        draftRunMatchmaker.removeByRun(runId);
        constructedBo3RunMatchmaker.removeByRun(runId);
        draftBo3RunMatchmaker.removeByRun(runId);
        TournamentRunRecord resigned = persistenceProvider.runs()
                .resignRun(sessionId, runId, clockMillis.getAsLong())
                .orElse(run);
        if (!resigned.isActive()) {
            try {
                cosmeticStoreService.awardTournamentRunCompletionShards(sessionId, resigned);
            } catch (RuntimeException ex) {
                LOG.log(Level.WARNING, "Failed to award run resign cosmetic shards runId=" + runId, ex);
            }
        }
        LOG.info(() -> "Resigned tournament run runId=" + runId + " record=" + resigned.wins + "W-" + resigned.losses + "L");
        sendRunUpdate(sessionId, username, resigned);
        return resigned;
    }

    public synchronized void sendActiveRuns(UUID sessionId, String username) {
        if (sessionId == null) {
            return;
        }
        List<TournamentRunRecord> all = persistenceProvider.runs().listByPlayer(sessionId);
        ServerMessages.ActiveRunsResponse.Builder resp = ServerMessages.ActiveRunsResponse.newBuilder();
        int completedAdded = 0;
        for (TournamentRunRecord run : all) {
            if (run.isActive()) {
                resp.addActiveRuns(toProtoRun(run));
            } else if (completedAdded < 10) {
                resp.addRecentCompletedRuns(toProtoRun(run));
                completedAdded++;
            }
        }
        sendProfileMessageSafely(sessionId, username,
                ServerMessage.newBuilder().setActiveRunsResponse(resp),
                "active runs query");
    }

    private boolean startRunMatch(RunMatchmakingQueue.RunQueueEntry first, RunMatchmakingQueue.RunQueueEntry second) {
        if (first == null || second == null || first.format != second.format || first.isSamePlayerOrRun(second)) {
            return false;
        }
        TournamentRunRecord run1 = persistenceProvider.runs().findById(first.sessionId, first.runId).orElse(null);
        TournamentRunRecord run2 = persistenceProvider.runs().findById(second.sessionId, second.runId).orElse(null);
        if (run1 == null || !run1.isActive() || run2 == null || !run2.isActive()
                || run1.bestOfThree != run2.bestOfThree) {
            return false;
        }
        Types.RunFormat protoFormat = TournamentRunValidator.toProtoFormat(first.format);
        if (run1.bestOfThree) {
            boolean isDraft = first.format == TournamentRunRecord.Format.DRAFT;
            Types.GameType bo3Type = isDraft ? Types.GameType.P2_BO3_DRAFT_GAME : Types.GameType.BO3_CONSTRUCTED;
            Bo3SideboardValidator.ValidatedDeckConfig cfg1 = isDraft
                    ? Bo3SideboardValidator.validateDraftRegistration(
                            run1.draftPool,
                            run1.activeDeck,
                            Bo3SideboardValidator.deriveDraftSideboard(run1.draftPool, run1.activeDeck))
                    : Bo3SideboardValidator.validateConstructedRegistration(
                            run1.activeDeck.toArray(new String[0]), run1.sideboard.toArray(new String[0]));
            Bo3SideboardValidator.ValidatedDeckConfig cfg2 = isDraft
                    ? Bo3SideboardValidator.validateDraftRegistration(
                            run2.draftPool,
                            run2.activeDeck,
                            Bo3SideboardValidator.deriveDraftSideboard(run2.draftPool, run2.activeDeck))
                    : Bo3SideboardValidator.validateConstructedRegistration(
                            run2.activeDeck.toArray(new String[0]), run2.sideboard.toArray(new String[0]));
            startBo3Series(
                    bo3Type, isDraft,
                    first.sessionId, first.username, false, first.runId, cfg1,
                    second.sessionId, second.username, false, second.runId, cfg2,
                    protoFormat);
            return true;
        }

        String[] deck1 = run1.activeDeck.toArray(new String[0]);
        String[] deck2 = run2.activeDeck.toArray(new String[0]);
        Types.GameType gameType = first.format == TournamentRunRecord.Format.DRAFT
                ? Types.GameType.P2_DRAFT_GAME
                : Types.GameType.BO1_CONSTRUCTED;

        Game game = newRecordedGame();
        LOG.info(() -> "Starting Tournament Run match matchId=" + game.getId()
                + " format=" + first.format
                + " run1=" + first.runId + "(" + run1.wins + "-" + run1.losses + ")"
                + " run2=" + second.runId + "(" + run2.wins + "-" + run2.losses + ")");
        game.addToHistory("Game Type: Tournament Run (" + first.format + ")");
        game.addToHistory(first.username + ":\n" + Arrays.toString(deck1));
        game.addToHistory(second.username + ":\n" + Arrays.toString(deck2));
        Player p1 = new Player(game, first.username, deck1);
        Player p2 = new Player(game, second.username, deck2);
        applyPlayerCosmetics(p1, first.sessionId);
        applyPlayerCosmetics(p2, second.sessionId);
        game.addPlayers(p1, p2);

        Map<UUID, UUID> owners = new LinkedHashMap<>();
        owners.put(p1.getId(), first.sessionId);
        owners.put(p2.getId(), second.sessionId);

        Map<UUID, UUID> runIds = new LinkedHashMap<>();
        runIds.put(p1.getId(), first.runId);
        runIds.put(p2.getId(), second.runId);

        registerGame(game, new GameMetadata(gameType, owners, null, runIds), () -> {
            sendProfileMessageSafely(first.sessionId, first.username,
                    ServerMessage.newBuilder().setNewGame(NewGame.newBuilder()
                            .setGameType(gameType)
                            .setRunId(first.runId.toString())
                            .setRunFormat(protoFormat)
                            .setGame(game.toGameState(p1.getId(), false))),
                    "tournament run match " + game.getId());
            sendProfileMessageSafely(second.sessionId, second.username,
                    ServerMessage.newBuilder().setNewGame(NewGame.newBuilder()
                            .setGameType(gameType)
                            .setRunId(second.runId.toString())
                            .setRunFormat(protoFormat)
                            .setGame(game.toGameState(p2.getId(), false))),
                    "tournament run match " + game.getId());
        });
        return true;
    }

    private MatchRunSettlement settleRunMatch(UUID gameID, GameMetadata meta, UUID winnerSeatId) {
        if (gameID == null || meta == null || winnerSeatId == null || !meta.isRunMatch()) {
            return null;
        }
        return matchRunSettlements.computeIfAbsent(gameID, id -> computeAndPersistRunSettlement(gameID, meta, winnerSeatId));
    }

    private MatchRunSettlement computeAndPersistRunSettlement(UUID matchId, GameMetadata meta, UUID winnerSeatId) {
        if (meta.seatOwners.size() != 2 || meta.seatRunIds.size() != 2) {
            return null;
        }
        long now = clockMillis.getAsLong();
        Map<UUID, Types.RunStateP> updatesBySeat = new LinkedHashMap<>();
        for (Map.Entry<UUID, UUID> seatRun : meta.seatRunIds.entrySet()) {
            UUID seatId = seatRun.getKey();
            UUID runId = seatRun.getValue();
            UUID ownerSessionId = meta.seatOwners.get(seatId);
            if (ownerSessionId == null || runId == null) {
                continue;
            }
            boolean won = seatId.equals(winnerSeatId);
            try {
                TournamentRunRecord updated = persistenceProvider.runs()
                        .recordMatchOutcome(ownerSessionId, runId, matchId, won, now)
                        .orElse(null);
                if (updated != null) {
                    if (!updated.isActive()) {
                        if (updated.status == TournamentRunRecord.Status.COMPLETED_TROPHY
                                && updated.completedAtEpochMs == now) {
                            try {
                                persistenceProvider.profiles().recordRunTrophy(ownerSessionId, now);
                            } catch (RuntimeException ex) {
                                LOG.log(Level.WARNING, "Failed to record run trophy runId=" + runId, ex);
                            }
                        }
                        try {
                            cosmeticStoreService.awardTournamentRunCompletionShards(ownerSessionId, updated);
                        } catch (RuntimeException ex) {
                            LOG.log(Level.WARNING, "Failed to award run completion cosmetic shards runId=" + runId, ex);
                        }
                    }
                    Types.RunStateP proto = TournamentRunValidator.toProto(updated, false, false);
                    updatesBySeat.put(seatId, proto);
                    sendProfileMessageSafely(ownerSessionId, null,
                            ServerMessage.newBuilder().setRunStateUpdate(
                                    ServerMessages.RunStateUpdate.newBuilder()
                                            .setRun(proto)
                                            .setRejected(false)),
                            "run match settlement " + matchId);
                }
            } catch (RuntimeException ex) {
                LOG.log(Level.WARNING, "Failed to persist Tournament Run outcome matchId=" + matchId + " runId=" + runId, ex);
            }
        }
        return new MatchRunSettlement(Collections.unmodifiableMap(updatesBySeat));
    }

    // ── Server-Backed Interactive Tutorial Lifecycle ─────────────────────────

    void setTutorialTtlMillis(long ttlMillis) {
        if (ttlMillis <= 0) {
            throw new IllegalArgumentException("Tutorial TTL must be positive");
        }
        this.tutorialTtlMillis = ttlMillis;
    }

    public boolean hasTutorialSession(UUID gameID) {
        return gameID != null && tutorialSessions.containsKey(gameID);
    }

    public TutorialSession getTutorialSession(UUID gameID) {
        return gameID == null ? null : tutorialSessions.get(gameID);
    }

    public TutorialStateUpdate getLastTutorialUpdate(UUID gameID) {
        TutorialSession session = getTutorialSession(gameID);
        return session == null ? null : session.getLastUpdate();
    }

    public synchronized int evictAbandonedTutorials(long nowMillis) {
        int evicted = 0;
        for (TutorialSession session : new ArrayList<>(tutorialSessions.values())) {
            if (nowMillis - session.getLastActivityMillis() >= tutorialTtlMillis) {
                endTutorialSession(session.getGameId());
                evicted++;
            }
        }
        return evicted;
    }

    /** Start a new server-backed tutorial session for {@code username} at {@code scenarioId}. */
    public synchronized TutorialSession startTutorialGame(String username, String scenarioId) {
        return startTutorialGame(null, username, scenarioId);
    }

    public synchronized TutorialSession startTutorialGame(UUID sessionId, String username, String scenarioId) {
        evictAbandonedTutorials(System.currentTimeMillis());
        for (TutorialSession existing : new ArrayList<>(tutorialSessions.values())) {
            UUID existingOwner = tutorialOwners.get(existing.getGameId());
            boolean sameOwner = (sessionId != null && sessionId.equals(existingOwner))
                    || (sessionId == null && username.equals(existing.getUsername()));
            if (sameOwner) {
                endTutorialSession(existing.getGameId());
            }
        }
        TutorialScenarioCatalog.ScenarioDefinition scenario = TutorialScenarioCatalog.getById(scenarioId);
        UUID gameId = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        UUID opponentId = UUID.randomUUID();
        TutorialSession session = new TutorialSession(gameId, username, playerId, opponentId, scenario);
        tutorialSessions.put(gameId, session);
        if (sessionId != null) {
            tutorialOwners.put(gameId, sessionId);
        }

        Game game = buildTutorialGame(gameId, username, playerId, opponentId, scenario);
        session.buildUpdate(game);
        LOG.info(() -> "Starting tutorial matchId=" + gameId + " scenario=" + scenario.scenarioId
                + " player=" + EndpointSecuritySupport.sanitizeForLog(username));
        java.util.Map<UUID, UUID> owners = new java.util.HashMap<>();
        if (sessionId != null) owners.put(playerId, sessionId);
        registerGame(game, new GameMetadata(TUTORIAL, owners, null), () -> {
            sendProfileMessageSafely(sessionId, username,
                    ServerMessage.newBuilder().setNewGame(NewGame.newBuilder()
                            .setGameType(TUTORIAL)
                            .setAiId(opponentId.toString())
                            .setGame(game.toGameState(playerId, false))),
                    "tutorial match " + gameId);
        });
        return session;
    }

    private Game buildTutorialGame(UUID gameId, String username, UUID playerId, UUID opponentId,
                                   TutorialScenarioCatalog.ScenarioDefinition scenario) {
        Game game = new Game(gameId);
        game.disableClocks();
        game.addToHistory("Game Type: Tutorial (" + scenario.scenarioId + ")");
        Player human = new Player(game, playerId, username, scenario.playerDeck);
        Player opponent = new Player(game, opponentId, scenario.opponentName, scenario.opponentDeck);
        game.setupTutorialMatch(human, opponent, playerId,
                scenario.playerOpeningDraw, scenario.opponentOpeningDraw,
                scenario.checkpointSetup != null ? g -> scenario.checkpointSetup.accept(g, playerId) : null);
        return game;
    }

    public CompletableFuture<Void> addAuthenticatedTutorialConnection(UUID gameID, GameEndpointInterface connection,
                                                                      UUID playerId, UUID opponentId, UUID sessionId) {
        UUID ownerSessionId = tutorialOwners.get(gameID);
        if (sessionId == null || ownerSessionId == null || !ownerSessionId.equals(sessionId)) {
            connection.closeUnauthorized();
            return CompletableFuture.completedFuture(null);
        }
        return addTutorialConnection(gameID, connection, playerId, opponentId);
    }

    public CompletableFuture<Void> addTutorialConnection(UUID gameID, GameEndpointInterface connection,
                                                         UUID playerId, UUID opponentId) {
        TutorialSession session = tutorialSessions.get(gameID);
        if (session == null || isShuttingDown()
                || !session.getPlayerId().equals(playerId)
                || !session.getOpponentId().equals(opponentId)) {
            connection.closeImmediately();
            return CompletableFuture.completedFuture(null);
        }
        session.touch();
        GameEndpointInterface previous = tutorialEndpoints.put(gameID, connection);
        if (previous != null && previous != connection) {
            previous.closeReplaced();
        }
        Game game = games.get(gameID);
        if (game == null || game.isEnded()) {
            // Reconnect after chapter completion: resend cached state + TutorialStateUpdate.
            try {
                connection.resendLastMessage(playerId);
                sendTutorialUpdateToEndpoint(connection, session.buildUpdate(game));
            } catch (IOException | EncodeException e) {
                LOG.log(SEVERE, "Could not resume completed tutorial matchId=" + gameID, e);
            }
            return CompletableFuture.completedFuture(null);
        }
        return observe(game.executeControl(() -> {
            if (game.isEnded()) {
                try {
                    sendTutorialUpdateToEndpoint(connection, session.buildUpdate(game));
                } catch (IOException e) {
                    LOG.log(SEVERE, "Could not send tutorial update matchId=" + gameID, e);
                }
                return;
            }
            game.addConnection(playerId, connection);
            game.addConnection(opponentId, connection);
            try {
                connection.resendLastMessage(playerId);
                sendTutorialUpdateToEndpoint(connection, session.buildUpdate(game));
            } catch (IOException | EncodeException e) {
                LOG.log(SEVERE, "Could not resume tutorial connection matchId=" + gameID, e);
            }
        }));
    }

    public void removeTutorialConnection(UUID gameID, UUID playerId, UUID opponentId, GameEndpointInterface expected) {
        tutorialEndpoints.remove(gameID, expected);
        removeGameConnection(gameID, playerId, expected);
        removeGameConnection(gameID, opponentId, expected);
    }

    public CompletableFuture<Void> handleTutorialMessage(UUID gameID, UUID sender, ClientGameMessage message) {
        TutorialSession session = tutorialSessions.get(gameID);
        if (session == null || sender == null || !session.getPlayerId().equals(sender)) {
            return CompletableFuture.completedFuture(null);
        }
        session.touch();
        if (message.hasTutorialControl()) {
            return handleTutorialControl(gameID, session, message.getTutorialControl());
        }
        if (message.hasRequestResync() || message.hasSendEmote()) {
            return handleGameMessage(gameID, sender, message);
        }
        if (message.hasConcede()) {
            endTutorialSession(gameID);
            return CompletableFuture.completedFuture(null);
        }
        Game game = games.get(gameID);
        if (game == null || game.isEnded()) {
            sendTutorialStateOnly(gameID, session, game);
            return CompletableFuture.completedFuture(null);
        }
        TutorialStepGuard.ValidationResult result = TutorialStepGuard.validate(session, game, sender, message);
        if (!result.allowed) {
            session.recordNudge(result.nudgeText);
            return observe(game.executeControl(() -> {
                if (!game.isEnded()) {
                    game.updatePlayer(sender);
                }
                sendTutorialStateOnly(gameID, session, game);
            }));
        }
        session.clearNudge();
        return handleGameMessage(gameID, sender, message).thenRun(() -> {
            Game current = games.get(gameID);
            session.evaluateProgress(current != null ? current : game);
            sendTutorialStateOnly(gameID, session, current != null ? current : game);
        });
    }

    public CompletableFuture<Void> handleTutorialOpponentMessage(UUID gameID, UUID opponentId, ClientGameMessage message) {
        TutorialSession session = tutorialSessions.get(gameID);
        if (session == null) return CompletableFuture.completedFuture(null);
        Game game = games.get(gameID);
        if (game == null || game.isEnded()) return CompletableFuture.completedFuture(null);
        return handleGameMessage(gameID, opponentId, message).thenRun(() -> {
            Game current = games.get(gameID);
            session.evaluateProgress(current != null ? current : game);
            sendTutorialStateOnly(gameID, session, current != null ? current : game);
        });
    }

    public TutorialStateUpdate evaluateTutorialAfterState(UUID gameID, ServerGameMessage outbound) {
        TutorialSession session = tutorialSessions.get(gameID);
        if (session == null) return null;
        Game game = games.get(gameID);
        session.evaluateProgress(game);
        return session.buildUpdate(game);
    }

    private CompletableFuture<Void> handleTutorialControl(UUID gameID, TutorialSession session, TutorialControl control) {
        switch (control.getAction()) {
            case TUTORIAL_ACK_STEP:
                session.acknowledgeStep();
                sendTutorialStateOnly(gameID, session, games.get(gameID));
                return CompletableFuture.completedFuture(null);
            case TUTORIAL_RESTART_CHAPTER:
                loadTutorialScenario(gameID, session, session.getScenario());
                return CompletableFuture.completedFuture(null);
            case TUTORIAL_NEXT_CHAPTER: {
                String nextId = TutorialScenarioCatalog.nextScenarioId(session.getScenario().scenarioId);
                if (nextId != null) {
                    loadTutorialScenario(gameID, session, TutorialScenarioCatalog.getById(nextId));
                } else {
                    sendTutorialStateOnly(gameID, session, games.get(gameID));
                }
                return CompletableFuture.completedFuture(null);
            }
            case TUTORIAL_JUMP_CHAPTER: {
                String targetId = control.getTargetScenarioId();
                TutorialScenarioCatalog.ScenarioDefinition target = TutorialScenarioCatalog.getById(targetId);
                loadTutorialScenario(gameID, session, target);
                return CompletableFuture.completedFuture(null);
            }
            case TUTORIAL_SKIP:
                endTutorialSession(gameID);
                return CompletableFuture.completedFuture(null);
            default:
                return CompletableFuture.completedFuture(null);
        }
    }

    /** Rebuild the tutorial {@link Game} in-place on the same {@code gameID} and WebSocket. */
    public synchronized void loadTutorialScenario(UUID gameID, TutorialSession session,
                                                  TutorialScenarioCatalog.ScenarioDefinition nextScenario) {
        Game oldGame = games.remove(gameID);
        if (oldGame != null) {
            if (oldGame.connections != null) {
                oldGame.connections.clear();
            }
            oldGame.close();
        }
        session.resetToScenario(nextScenario);
        Game freshGame = buildTutorialGame(gameID, session.getUsername(),
                session.getPlayerId(), session.getOpponentId(), nextScenario);
        games.put(gameID, freshGame);
        GameEndpointInterface endpoint = tutorialEndpoints.get(gameID);
        if (endpoint != null) {
            observe(freshGame.executeControl(() -> {
                freshGame.addConnection(session.getPlayerId(), endpoint);
                freshGame.addConnection(session.getOpponentId(), endpoint);
                freshGame.updatePlayer(session.getPlayerId());
                sendTutorialStateOnly(gameID, session, freshGame);
            }));
        } else {
            session.buildUpdate(freshGame);
        }
    }

    public synchronized void endTutorialSession(UUID gameID) {
        if (gameID == null) return;
        tutorialSessions.remove(gameID);
        tutorialOwners.remove(gameID);
        gameMetadata.remove(gameID);
        GameEndpointInterface endpoint = tutorialEndpoints.remove(gameID);
        Game game = games.remove(gameID);
        if (game != null) {
            if (game.connections != null) {
                game.connections.clear();
            }
            game.close();
        }
        if (endpoint != null) {
            endpoint.closeImmediately();
        }
    }

    private void sendTutorialStateOnly(UUID gameID, TutorialSession session, Game game) {
        TutorialStateUpdate update = session.buildUpdate(game);
        if (update.getChapterComplete()) {
            UUID ownerSessionId = tutorialOwners.get(gameID);
            if (ownerSessionId != null) {
                try {
                    persistenceProvider.profiles().markTutorialChapterCompleted(
                            ownerSessionId,
                            update.getScenarioId(),
                            update.getTutorialComplete(),
                            System.currentTimeMillis());
                } catch (RuntimeException e) {
                    LOG.log(Level.WARNING, "Failed to persist tutorial progress sessionId=" + ownerSessionId, e);
                }
            }
        }
        GameEndpointInterface endpoint = tutorialEndpoints.get(gameID);
        if (endpoint != null) {
            try {
                sendTutorialUpdateToEndpoint(endpoint, update);
            } catch (IOException e) {
                LOG.log(SEVERE, "Could not push tutorial state update matchId=" + gameID, e);
            }
        }
    }

    private void sendTutorialUpdateToEndpoint(GameEndpointInterface endpoint, TutorialStateUpdate update) throws IOException {
        if (endpoint instanceof TutorialEndpoint) {
            ((TutorialEndpoint) endpoint).sendTutorialUpdate(update);
        } else {
            try {
                endpoint.send(ServerGameMessage.newBuilder().setTutorialStateUpdate(update), null);
            } catch (EncodeException e) {
                throw new IOException(e);
            }
        }
    }

    synchronized public void addAuthenticatedDraftConnection(UUID draftID, UUID playerId, UUID sessionId, DraftEndpoint connection) {
        Draft draft = drafts.get(draftID);
        java.util.Map<UUID, UUID> owners = draftSeatOwners.get(draftID);
        if (sessionId == null || draft == null || isShuttingDown()
                || !draft.isPlayer(playerId)
                || owners == null || !sessionId.equals(owners.get(playerId))) {
            connection.close();
            return;
        }
        cancelDraftReconnectGrace(draftID);
        draft.addConnection(playerId, connection);
        try {
            connection.resendLastMessage();
        } catch (IOException | EncodeException e) {
            LOG.log(SEVERE, "Could not resend draft offer draftId=" + draftID + " playerId=" + playerId, e);
        }
    }

    synchronized public void removeDraftConnection(UUID draftID, UUID playerId, DraftEndpoint connection) {
        Draft draft = drafts.get(draftID);
        if (draft != null) {
            draft.removeConnection(playerId, connection);
            java.util.Map<UUID, UUID> owners = draftSeatOwners.get(draftID);
            if (!draft.isClosed() && !draft.isCompleted() && !hasAnyConnectedDraftOwner(draft, owners)) {
                scheduleDraftReconnectGraceEviction(draftID);
            }
        }
    }

    public void dispatchDraftPick(UUID draftID, UUID playerId, UUID cardId, UUID decisionId) {
        Draft draft = drafts.get(draftID);
        if (draft != null) {
            draft.executePick(() -> draftPick(draftID, playerId, cardId, decisionId));
        }
    }

    public void draftPick(UUID draftID, UUID playerId, UUID cardId, UUID decisionId) {
        LOG.fine(() -> "Draft pick start draftId=" + draftID + " playerId=" + playerId + " cardId=" + cardId);
        Draft draft = drafts.get(draftID);
        if (draft != null) draft.draftPick(playerId, cardId, decisionId);
        LOG.fine(() -> "Draft pick end draftId=" + draftID + " playerId=" + playerId + " cardId=" + cardId);
    }

    public ServerGameMessage getDraftLastMessage(UUID draftID, UUID playerId) {
        Draft draft = drafts.get(draftID);
        return draft == null ? null : draft.getLastMessage(playerId);
    }

    public CompletableFuture<Void> appendToHistory(UUID gameID, Object message) {
        Game game = games.get(gameID);
        if (game == null) return CompletableFuture.completedFuture(null);
        return observe(game.executeControl(() -> game.addToHistory(message)));
    }

    // ── Cloud Decks, Player Profile Stats, Match History & Replays (OMEN-HISTORY-001) ──

    private static final int MAX_CLOUD_DECKS_PER_PLAYER = 50;
    private static final int MAX_DECK_NAME_LENGTH = 64;
    private static final int DEFAULT_MATCH_HISTORY_LIMIT = 20;
    private static final int MAX_MATCH_HISTORY_LIMIT = 50;
    private static final List<String> CANONICAL_FACTION_ORDER = Arrays.asList("B", "G", "P", "R", "Y");

    public ServerMessages.ListDecksResponse listCloudDecks(UUID playerId) {
        ServerMessages.ListDecksResponse.Builder resp = ServerMessages.ListDecksResponse.newBuilder();
        if (playerId == null) {
            return resp.setErrorMessage("Authentication required.").build();
        }
        try {
            List<SavedDeckRecord> decks = persistenceProvider.decks().listByPlayer(playerId);
            for (SavedDeckRecord rec : decks) {
                resp.addDecks(toSavedDeckProto(rec));
            }
            return resp.build();
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "Failed to list cloud decks playerId=" + playerId, ex);
            return resp.setErrorMessage("Could not load cloud decks.").build();
        }
    }

    public ServerMessages.SaveDeckResponse saveCloudDeck(UUID playerId,
                                                         com.visitor.protocol.ClientMessages.SaveDeck req) {
        if (playerId == null || req == null) {
            return ServerMessages.SaveDeckResponse.newBuilder()
                    .setSuccess(false)
                    .setErrorMessage("Authentication required.")
                    .build();
        }
        String rawName = req.getName() == null ? "" : req.getName().trim().replace('\n', ' ').replace('\r', ' ');
        if (rawName.isEmpty()) {
            return ServerMessages.SaveDeckResponse.newBuilder()
                    .setSuccess(false)
                    .setErrorMessage("Deck name is required.")
                    .build();
        }
        if (rawName.length() > MAX_DECK_NAME_LENGTH) {
            rawName = rawName.substring(0, MAX_DECK_NAME_LENGTH).trim();
        }
        if (req.getMainDeckCount() > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES
                || req.getSideboardCount() > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES) {
            return ServerMessages.SaveDeckResponse.newBuilder()
                    .setSuccess(false)
                    .setErrorMessage("Decklist exceeds maximum entry limit.")
                    .build();
        }
        int sideboardTotal = countDeckEntries(req.getSideboardList());
        if (sideboardTotal > Bo3SideboardValidator.CONSTRUCTED_MAX_SIDEBOARD) {
            return ServerMessages.SaveDeckResponse.newBuilder()
                    .setSuccess(false)
                    .setErrorMessage("Sideboard cannot exceed " + Bo3SideboardValidator.CONSTRUCTED_MAX_SIDEBOARD + " cards.")
                    .build();
        }
        UUID deckId;
        String rawId = req.getDeckId() == null ? "" : req.getDeckId().trim();
        if (rawId.isEmpty()) {
            deckId = UUID.randomUUID();
        } else {
            try {
                deckId = UUID.fromString(rawId);
            } catch (IllegalArgumentException ex) {
                return ServerMessages.SaveDeckResponse.newBuilder()
                        .setSuccess(false)
                        .setErrorMessage("Invalid deck ID.")
                        .build();
            }
        }
        try {
            java.util.Optional<SavedDeckRecord> existing = persistenceProvider.decks().findById(playerId, deckId);
            if (!existing.isPresent()) {
                List<SavedDeckRecord> current = persistenceProvider.decks().listByPlayer(playerId);
                if (current.size() >= MAX_CLOUD_DECKS_PER_PLAYER) {
                    return ServerMessages.SaveDeckResponse.newBuilder()
                            .setSuccess(false)
                            .setErrorMessage("Cloud deck limit (" + MAX_CLOUD_DECKS_PER_PLAYER + ") reached.")
                            .build();
                }
            }
            long now = clockMillis.getAsLong();
            long createdAt = existing.map(d -> d.createdAtEpochMs).orElse(now);
            Map<String, String> variantSpecs = new LinkedHashMap<>();
            if (req.getVariantPreferencesCount() > 0) {
                PlayerProfileRecord profile = persistenceProvider.profiles().findById(playerId).orElse(null);
                Set<String> owned = profile != null ? profile.allEntitlementKeys() : Collections.emptySet();
                int limit = Math.min(req.getVariantPreferencesCount(), 128);
                for (int i = 0; i < limit; i++) {
                    Types.CardVariantPreferenceP pref = req.getVariantPreferences(i);
                    if (pref == null || pref.getCardId() == null || pref.getCardId().isBlank()) continue;
                    String canonical = com.visitor.card.CardVariantRegistry.resolveCanonicalId(pref.getCardId());
                    com.visitor.card.CardVariantRegistry.CardVariantSpec normalized =
                            com.visitor.card.CardVariantRegistry.normalizeForCard(
                                    canonical, pref.getArtVariantId(), pref.getFoilStyle(),
                                    pref.getTextless(), pref.getParallaxEnabled(), playerId, owned);
                    variantSpecs.put(canonical, normalized.encodeStorageValue());
                }
            }
            SavedDeckRecord toSave = new SavedDeckRecord(
                    playerId,
                    deckId,
                    rawName,
                    req.getMainDeckList(),
                    req.getSideboardList(),
                    variantSpecs,
                    createdAt,
                    now);
            SavedDeckRecord saved = persistenceProvider.decks().save(toSave);
            return ServerMessages.SaveDeckResponse.newBuilder()
                    .setSuccess(true)
                    .setDeck(toSavedDeckProto(saved))
                    .build();
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "Failed to save cloud deck playerId=" + playerId, ex);
            return ServerMessages.SaveDeckResponse.newBuilder()
                    .setSuccess(false)
                    .setErrorMessage("Could not save cloud deck.")
                    .build();
        }
    }

    public ServerMessages.DeleteDeckResponse deleteCloudDeck(UUID playerId,
                                                             com.visitor.protocol.ClientMessages.DeleteDeck req) {
        String rawId = req == null || req.getDeckId() == null ? "" : req.getDeckId().trim();
        if (playerId == null || rawId.isEmpty()) {
            return ServerMessages.DeleteDeckResponse.newBuilder()
                    .setSuccess(false)
                    .setDeckId(rawId)
                    .setErrorMessage("Deck ID is required.")
                    .build();
        }
        UUID deckId;
        try {
            deckId = UUID.fromString(rawId);
        } catch (IllegalArgumentException ex) {
            return ServerMessages.DeleteDeckResponse.newBuilder()
                    .setSuccess(false)
                    .setDeckId(rawId)
                    .setErrorMessage("Invalid deck ID.")
                    .build();
        }
        try {
            boolean deleted = persistenceProvider.decks().delete(playerId, deckId);
            return ServerMessages.DeleteDeckResponse.newBuilder()
                    .setSuccess(deleted)
                    .setDeckId(deckId.toString())
                    .setErrorMessage(deleted ? "" : "Deck not found.")
                    .build();
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "Failed to delete cloud deck playerId=" + playerId + " deckId=" + deckId, ex);
            return ServerMessages.DeleteDeckResponse.newBuilder()
                    .setSuccess(false)
                    .setDeckId(deckId.toString())
                    .setErrorMessage("Could not delete cloud deck.")
                    .build();
        }
    }

    public ServerMessages.PlayerProfileResponse getPlayerProfile(UUID playerId, String fallbackDisplayName) {
        if (playerId == null) {
            return ServerMessages.PlayerProfileResponse.newBuilder().build();
        }
        PlayerProfileRecord profile = ensureGuestProfile(playerId, fallbackDisplayName);
        if (profile == null) {
            profile = PlayerProfileRecord.newProfile(playerId, fallbackDisplayName == null ? "" : fallbackDisplayName,
                    clockMillis.getAsLong());
        }
        List<TournamentRunRecord> runs = Collections.emptyList();
        try {
            runs = persistenceProvider.runs().listByPlayer(playerId);
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "Failed to list runs for profile playerId=" + playerId, ex);
        }
        int trophyRuns = 0;
        int completedRuns = 0;
        for (TournamentRunRecord r : runs) {
            if (r == null || r.isActive()) continue;
            completedRuns++;
            if (r.status == TournamentRunRecord.Status.COMPLETED_TROPHY) {
                trophyRuns++;
            }
        }
        int totalTrophies = Math.max(profile.runTrophies, trophyRuns);
        ServerMessages.PlayerProfileResponse.Builder resp = ServerMessages.PlayerProfileResponse.newBuilder()
                .setPlayerId(playerId.toString())
                .setDisplayName(profile.displayName.isEmpty() && fallbackDisplayName != null
                        ? fallbackDisplayName : profile.displayName)
                .setMatchesPlayed(profile.matchesPlayed)
                .setMatchesWon(profile.matchesWon)
                .setMatchesLost(profile.matchesLost)
                .setConstructedRank(RatingCalculator.toProto(profile.constructedRank))
                .setDraftRank(RatingCalculator.toProto(profile.draftRank))
                .setRunTrophies(totalTrophies)
                .setTotalRunsCompleted(completedRuns)
                .setCosmeticCurrencyBalance(profile.cosmeticCurrencyBalance)
                .setTutorialComplete(profile.tutorialComplete)
                .setIsRegistered(profile.isRegistered())
                .setCreatedAtEpochMs(profile.createdAtEpochMs);

        for (String code : CANONICAL_FACTION_ORDER) {
            int w = profile.factionWins.getOrDefault(code, 0);
            int l = profile.factionLosses.getOrDefault(code, 0);
            resp.addFactionStats(Types.FactionStatP.newBuilder()
                    .setFactionCode(code)
                    .setWins(w)
                    .setLosses(l)
                    .build());
        }
        List<MatchSummaryRecord> recent = persistenceProvider.matchLogs()
                .listRecentMatchesForPlayer(playerId, DEFAULT_MATCH_HISTORY_LIMIT);
        for (MatchSummaryRecord rec : recent) {
            resp.addRecentMatches(toMatchSummaryProto(rec, playerId));
        }
        return resp.build();
    }

    public ServerMessages.MatchHistoryResponse getMatchHistory(UUID playerId, int requestedLimit) {
        ServerMessages.MatchHistoryResponse.Builder resp = ServerMessages.MatchHistoryResponse.newBuilder();
        if (playerId == null) {
            return resp.setErrorMessage("Authentication required.").build();
        }
        int limit = requestedLimit <= 0
                ? DEFAULT_MATCH_HISTORY_LIMIT
                : Math.min(requestedLimit, MAX_MATCH_HISTORY_LIMIT);
        try {
            List<MatchSummaryRecord> matches = persistenceProvider.matchLogs()
                    .listRecentMatchesForPlayer(playerId, limit);
            for (MatchSummaryRecord rec : matches) {
                resp.addMatches(toMatchSummaryProto(rec, playerId));
            }
            return resp.build();
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "Failed to load match history playerId=" + playerId, ex);
            return resp.setErrorMessage("Could not load match history.").build();
        }
    }

    public ServerMessages.MatchReplayResponse getMatchReplay(UUID playerId,
                                                             com.visitor.protocol.ClientMessages.GetMatchReplay req) {
        String rawMatchId = req == null || req.getMatchId() == null ? "" : req.getMatchId().trim();
        if (rawMatchId.isEmpty()) {
            return ServerMessages.MatchReplayResponse.newBuilder()
                    .setSuccess(false)
                    .setErrorMessage("Match ID is required.")
                    .build();
        }
        UUID matchId;
        try {
            matchId = UUID.fromString(rawMatchId);
        } catch (IllegalArgumentException ex) {
            return ServerMessages.MatchReplayResponse.newBuilder()
                    .setSuccess(false)
                    .setMatchId(rawMatchId)
                    .setErrorMessage("Invalid match ID.")
                    .build();
        }
        try {
            java.util.Optional<MatchSummaryRecord> summaryOpt = persistenceProvider.matchLogs().findMatchSummary(matchId);
            java.util.Optional<byte[]> replayOpt = persistenceProvider.matchLogs().loadReplay(matchId);
            if (!replayOpt.isPresent() || replayOpt.get().length == 0) {
                return ServerMessages.MatchReplayResponse.newBuilder()
                        .setSuccess(false)
                        .setMatchId(matchId.toString())
                        .setErrorMessage("Replay not found or expired.")
                        .build();
            }
            Types.MatchSummaryP summaryProto = summaryOpt
                    .map(s -> toMatchSummaryProto(s, playerId))
                    .orElse(null);
            return MatchReplayParser.parseGzippedReplay(
                    matchId.toString(),
                    summaryProto,
                    replayOpt.get(),
                    req.getFrameOffset(),
                    req.getFrameLimit());
        } catch (IOException | RuntimeException ex) {
            LOG.log(Level.WARNING, "Failed to load match replay matchId=" + matchId, ex);
            return ServerMessages.MatchReplayResponse.newBuilder()
                    .setSuccess(false)
                    .setMatchId(matchId.toString())
                    .setErrorMessage("Could not decode replay.")
                    .build();
        }
    }

    private static int countDeckEntries(List<String> entries) {
        if (entries == null || entries.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (String line : entries) {
            if (line == null || line.isBlank()) continue;
            String trimmed = line.trim();
            int semi = trimmed.indexOf(';');
            if (semi > 0) {
                try {
                    int qty = Integer.parseInt(trimmed.substring(0, semi).trim());
                    total += Math.max(0, qty);
                    continue;
                } catch (NumberFormatException ignored) {
                }
            }
            total += 1;
        }
        return total;
    }

    private static Types.SavedDeckP toSavedDeckProto(SavedDeckRecord rec) {
        Types.SavedDeckP.Builder b = Types.SavedDeckP.newBuilder()
                .setDeckId(rec.deckId.toString())
                .setName(rec.name)
                .addAllMainDeck(rec.cardEntries)
                .addAllSideboard(rec.sideboardEntries)
                .setCreatedAtEpochMs(rec.createdAtEpochMs)
                .setUpdatedAtEpochMs(rec.updatedAtEpochMs);
        if (!rec.cardVariantSpecs.isEmpty()) {
            for (Map.Entry<String, String> entry : rec.cardVariantSpecs.entrySet()) {
                com.visitor.card.CardVariantRegistry.CardVariantSpec spec =
                        com.visitor.card.CardVariantRegistry.CardVariantSpec.decodeStorageValue(entry.getValue());
                if (spec != null) {
                    b.addVariantPreferences(Types.CardVariantPreferenceP.newBuilder()
                            .setCardId(entry.getKey())
                            .setArtVariantId(spec.artVariantId)
                            .setFoilStyle(spec.foilStyle)
                            .setTextless(spec.textless)
                            .setParallaxEnabled(spec.parallaxEnabled)
                            .build());
                }
            }
        }
        return b.build();
    }

    private static Types.MatchSummaryP toMatchSummaryProto(MatchSummaryRecord rec, UUID viewerPlayerId) {
        String viewerKey = viewerPlayerId != null ? viewerPlayerId.toString() : "";
        boolean playerWon = viewerPlayerId != null && viewerPlayerId.equals(rec.winnerPlayerId);
        String opponentName = "Opponent";
        String opponentKey = "";
        for (Map.Entry<String, String> entry : rec.participantNames.entrySet()) {
            if (!entry.getKey().equals(viewerKey)) {
                opponentKey = entry.getKey();
                if (entry.getValue() != null && !entry.getValue().isBlank()) {
                    opponentName = entry.getValue();
                }
                break;
            }
        }
        if ("Opponent".equals(opponentName) && rec.gameType != null && rec.gameType.startsWith("AI_")) {
            opponentName = "OMEN AI";
        }
        Types.MatchSummaryP.Builder b = Types.MatchSummaryP.newBuilder()
                .setMatchId(rec.matchId.toString())
                .setGameType(rec.gameType)
                .setStartedAtEpochMs(rec.startedAtEpochMs)
                .setEndedAtEpochMs(rec.endedAtEpochMs)
                .setTurnCount(rec.turnCount)
                .setWinnerPlayerId(rec.winnerPlayerId != null ? rec.winnerPlayerId.toString() : "")
                .setPlayerWon(playerWon)
                .setOpponentName(opponentName)
                .setEndReason(rec.endReason)
                .setHasReplay(rec.replayPointer != null && !rec.replayPointer.isBlank())
                .setSeriesId(rec.seriesId != null ? rec.seriesId.toString() : "")
                .setGameNumber(rec.gameNumber);
        List<String> myFactions = rec.participantFactions.get(viewerKey);
        if (myFactions != null) {
            b.addAllPlayerFactions(myFactions);
        }
        if (!opponentKey.isEmpty()) {
            List<String> oppFactions = rec.participantFactions.get(opponentKey);
            if (oppFactions != null) {
                b.addAllOpponentFactions(oppFactions);
            }
        } else {
            for (Map.Entry<String, List<String>> entry : rec.participantFactions.entrySet()) {
                if (!entry.getKey().equals(viewerKey) && entry.getValue() != null) {
                    b.addAllOpponentFactions(entry.getValue());
                    break;
                }
            }
        }
        MatchRankDeltaRecord rankDelta = rec.rankDeltas.get(viewerKey);
        if (rankDelta != null) {
            b.setRankDelta(rankDelta.delta);
            b.setNewRankTier(rankDelta.newTier == null ? "" : rankDelta.newTier);
        }
        return b.build();
    }
}
