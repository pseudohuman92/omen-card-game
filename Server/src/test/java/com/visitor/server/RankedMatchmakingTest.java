package com.visitor.server;

import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.persistence.DynamoDbMatchLogRepository;
import com.visitor.persistence.DynamoDbProfileRepository;
import com.visitor.persistence.InMemoryPersistenceProvider;
import com.visitor.persistence.MatchRankDeltaRecord;
import com.visitor.persistence.MatchSummaryRecord;
import com.visitor.persistence.PersistenceConfig;
import com.visitor.persistence.PlayerProfileRecord;
import com.visitor.persistence.PlayerRankRecord;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.ServerGameMessages.GameEndReason;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.ServerMessages.LoginResponse;
import com.visitor.protocol.ServerMessages.ServerMessage;
import com.visitor.protocol.Types;
import com.visitor.protocol.Types.GameType;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemResponse;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.*;

/**
 * Comprehensive offline regression suite for {@code OMEN-RANK-001}:
 * approved {@code RANK-1A} tier ladder, deterministic Elo/RD rating math,
 * expanding-window skill-based matchmaking, Constructed vs Draft isolation,
 * AI/Solitaire/Tutorial exclusion, protobuf enrichment, and InMemory + DynamoDB persistence.
 */
public class RankedMatchmakingTest {

    private InMemoryPersistenceProvider persistence;
    private GameServer server;
    private AtomicLong fakeClock;

    private static class RecordingGeneralEndpoint extends GeneralEndpoint {
        final List<ServerMessage> sent = new ArrayList<>();

        @Override
        public void send(ServerMessage.Builder builder) {
            sent.add(builder.build());
        }

        @Override
        public void send(ServerMessage message) {
            sent.add(message);
        }
    }

    private static String[] legal45CardDeck() {
        return new String[]{
                "3;base.TacticalBriefing", "3;base.ShockRaiders", "3;base.ExplosiveShot",
                "3;base.PuncturingRounds", "3;base.CinderMilitant", "3;base.BarricadeVolley",
                "3;base.IncendiaryStrike", "3;base.BreachCell", "3;base.RecklessMercenary",
                "3;base.FieldTactician", "3;base.StrikeCellSafehouse", "3;base.TroopCarrier",
                "3;base.ScorchedEarth", "3;base.InsurgentCommander", "3;base.IncendiaryDoctrine"
        };
    }

    @Before
    public void setUp() {
        fakeClock = new AtomicLong(1_700_000_000_000L);
        persistence = new InMemoryPersistenceProvider(fakeClock::get);
        server = new GameServer(fakeClock.get(),
                PersistenceConfig.fromSources(Collections.emptyMap(), new java.util.Properties()),
                persistence);
        server.setClockMillis(fakeClock::get);
        GeneralEndpoint.gameServer = server;
    }

    @After
    public void tearDown() {
        if (server != null) {
            server.shutdown(2000L);
        }
    }

    // ── 1. Approved RANK-1A Tier Ladder & Divisions ──────────────────────────

    @Test
    public void rankTierThresholdsAndDivisionsMatchApprovedLadder() {
        assertEquals(RankTier.INITIATE, RankTier.fromRating(50));
        assertEquals("III", RankTier.divisionForRating(100));
        assertEquals("II", RankTier.divisionForRating(1150));
        assertEquals("I", RankTier.divisionForRating(1200));
        assertEquals("Initiate I", RankTier.formatTier(1200));

        assertEquals("Operative III", RankTier.formatTier(1300));
        assertEquals("Operative II", RankTier.formatTier(1450));
        assertEquals("Operative I", RankTier.formatTier(1599));

        assertEquals("Analyst III", RankTier.formatTier(1600));
        assertEquals("Analyst II", RankTier.formatTier(1700));
        assertEquals("Analyst I", RankTier.formatTier(1899));

        assertEquals("Warden III", RankTier.formatTier(1900));
        assertEquals("Warden I", RankTier.formatTier(2150));

        assertEquals("Arbiter III", RankTier.formatTier(2200));
        assertEquals("Arbiter I", RankTier.formatTier(2499));

        assertEquals("Sovereign III", RankTier.formatTier(2500));
        assertEquals("Sovereign I", RankTier.formatTier(2799));

        assertEquals(RankTier.APEX, RankTier.fromRating(2800));
        assertEquals("", RankTier.divisionForRating(2800));
        assertEquals("Apex", RankTier.formatTier(3150));

        // Monotonic rank steps across boundaries
        int prev = -1;
        int[] samples = {100, 1100, 1200, 1300, 1400, 1500, 1600, 1700, 1800,
                1900, 2000, 2100, 2200, 2300, 2400, 2500, 2600, 2700, 2800};
        for (int rating : samples) {
            int step = RankTier.rankStep(rating);
            assertTrue("rankStep must increase monotonically at rating=" + rating, step > prev);
            prev = step;
        }
        assertEquals(18, RankTier.rankStep(2800));
        assertEquals(18, RankTier.rankStep(3400));
    }

    // ── 2. Deterministic Rating Math, Provisional K-Factor & RD Decay ────────

    @Test
    public void ratingCalculatorProvisionalKFactorRdDecayAndUpsetScaling() {
        PlayerRankRecord p1 = PlayerRankRecord.initial();
        PlayerRankRecord p2 = PlayerRankRecord.initial();
        assertTrue(p1.isProvisional());
        assertEquals(RatingCalculator.PROVISIONAL_K, RatingCalculator.effectiveKFactor(p1));

        // Equal provisional players: expected = 0.5, K = 48 => +24 / -24, RD decays by 25
        RatingCalculator.MatchOutcome even = RatingCalculator.computeMatch(
                Types.RankLadder.RANK_LADDER_CONSTRUCTED, p1, p2);
        assertEquals(1224, even.winner.newRank.rating);
        assertEquals(24, even.winner.delta);
        assertEquals(325, even.winner.newRank.rd);
        assertEquals(1, even.winner.newRank.wins);
        assertEquals(0, even.winner.newRank.losses);

        assertEquals(1176, even.loser.newRank.rating);
        assertEquals(-24, even.loser.delta);
        assertEquals(325, even.loser.newRank.rd);
        assertEquals(0, even.loser.newRank.wins);
        assertEquals(1, even.loser.newRank.losses);
        assertTrue("1200 -> 1176 crosses Initiate I -> II", even.loser.demoted);
        assertFalse(even.winner.promoted);

        // Established players (15 games, RD=50) => K=24; High-rank (2300) => K=16
        PlayerRankRecord established = new PlayerRankRecord(1600, 50, "Analyst", "III", 8, 7);
        assertFalse(established.isProvisional());
        assertEquals(24, RatingCalculator.effectiveKFactor(established));

        PlayerRankRecord arbiter = new PlayerRankRecord(2300, 50, "Arbiter", "II", 20, 10);
        assertEquals(16, RatingCalculator.effectiveKFactor(arbiter));

        // Upset win yields a larger gain than favored win
        RatingCalculator.MatchOutcome upset = RatingCalculator.computeMatch(
                Types.RankLadder.RANK_LADDER_CONSTRUCTED, established, arbiter);
        RatingCalculator.MatchOutcome favored = RatingCalculator.computeMatch(
                Types.RankLadder.RANK_LADDER_CONSTRUCTED, arbiter, established);
        assertTrue("Upset gain must exceed favored gain", upset.winner.delta > favored.winner.delta);
        assertTrue("Favored win still yields at least +1", favored.winner.delta >= 1);
    }

    @Test
    public void ratingCalculatorRespectsRatingFloorAndPromotionFlags() {
        PlayerRankRecord nearFloor = new PlayerRankRecord(105, 50, "Initiate", "III", 2, 18);
        PlayerRankRecord opponent = new PlayerRankRecord(1200, 50, "Initiate", "I", 10, 10);
        RatingCalculator.MatchOutcome floorOutcome = RatingCalculator.computeMatch(
                Types.RankLadder.RANK_LADDER_CONSTRUCTED, opponent, nearFloor);
        assertTrue("Rating must never drop below floor 100",
                floorOutcome.loser.newRank.rating >= PlayerRankRecord.RATING_FLOOR);

        // Promotion from Initiate I (1290) to Operative III (>= 1300)
        PlayerRankRecord promoCandidate = new PlayerRankRecord(1290, 350, "Initiate", "I", 2, 0);
        RatingCalculator.MatchOutcome promo = RatingCalculator.computeMatch(
                Types.RankLadder.RANK_LADDER_DRAFT, promoCandidate, PlayerRankRecord.initial());
        assertTrue(promo.winner.newRank.rating >= 1300);
        assertTrue(promo.winner.promoted);
        assertFalse(promo.winner.demoted);
        assertEquals("Operative", promo.winner.protoUpdate.getNewTier());
        assertEquals("III", promo.winner.protoUpdate.getNewDivision());
        assertEquals(Types.RankLadder.RANK_LADDER_DRAFT, promo.winner.protoUpdate.getLadder());
    }

    // ── 3. Expanding-Window Skill-Based Matchmaking ──────────────────────────

    @Test
    public void expandingWindowQueuePairsClosestMmrFirst() {
        Arraylist<QueuePlayer> backing = new Arraylist<>();
        RankedMatchmakingQueue matcher = new RankedMatchmakingQueue(backing, fakeClock::get);

        UUID s1 = UUID.randomUUID();
        UUID s2 = UUID.randomUUID();
        UUID s3 = UUID.randomUUID();
        UUID s4 = UUID.randomUUID();

        // Spread players >100 apart initially so none pair with each other yet
        assertNull(matcher.enqueueAndTryMatch(new QueuePlayer("p1000", null, s1, 1000, fakeClock.get())));
        assertNull(matcher.enqueueAndTryMatch(new QueuePlayer("p1180", null, s2, 1180, fakeClock.get())));
        assertNull(matcher.enqueueAndTryMatch(new QueuePlayer("p1360", null, s3, 1360, fakeClock.get())));
        assertEquals(3, backing.size());

        // Incoming 1210 is within ±100 of 1180 (diff 30) and NOT within ±100 of 1000 or 1360
        RankedMatchmakingQueue.MatchedPair pair = matcher.enqueueAndTryMatch(
                new QueuePlayer("p1210", null, s4, 1210, fakeClock.get()));
        assertNotNull(pair);
        assertEquals("p1180", pair.first.username);
        assertEquals("p1210", pair.second.username);
        assertEquals(2, backing.size());
    }

    @Test
    public void expandingWindowQueueWidensDeterministicallyWithWaitTime() {
        Arraylist<QueuePlayer> backing = new Arraylist<>();
        RankedMatchmakingQueue matcher = new RankedMatchmakingQueue(backing, fakeClock::get);

        UUID s1 = UUID.randomUUID();
        UUID s2 = UUID.randomUUID();
        // Diff = 250 MMR. Initial window is ±100; +50 every 10s => 250 reached at 30s.
        assertNull(matcher.enqueueAndTryMatch(new QueuePlayer("low", null, s1, 1200, fakeClock.get())));
        assertNull(matcher.enqueueAndTryMatch(new QueuePlayer("high", null, s2, 1450, fakeClock.get())));
        assertEquals(2, backing.size());

        // At t + 20s => window is ±200 => still incompatible
        fakeClock.addAndGet(20_000L);
        assertTrue(matcher.matchWaitingPlayers().isEmpty());
        assertEquals(2, backing.size());

        // At t + 30s => window is ±250 => compatible and paired!
        fakeClock.addAndGet(10_000L);
        List<RankedMatchmakingQueue.MatchedPair> pairs = matcher.matchWaitingPlayers();
        assertEquals(1, pairs.size());
        assertTrue(backing.isEmpty());

        // Extreme gap (1100 vs 2900 = 1800 MMR) pairs once wait reaches 180s unbounded threshold
        UUID s3 = UUID.randomUUID();
        UUID s4 = UUID.randomUUID();
        assertNull(matcher.enqueueAndTryMatch(new QueuePlayer("novice", null, s3, 1100, fakeClock.get())));
        assertNull(matcher.enqueueAndTryMatch(new QueuePlayer("apex", null, s4, 2900, fakeClock.get())));
        fakeClock.addAndGet(179_000L);
        assertTrue(matcher.matchWaitingPlayers().isEmpty());
        fakeClock.addAndGet(1_000L);
        assertEquals(1, matcher.matchWaitingPlayers().size());
    }

    @Test
    public void expandingWindowQueuePreventsSelfMatchAndDuplicateEnqueue() {
        Arraylist<QueuePlayer> backing = new Arraylist<>();
        RankedMatchmakingQueue matcher = new RankedMatchmakingQueue(backing, fakeClock::get);

        UUID sameSession = UUID.randomUUID();
        assertNull(matcher.enqueueAndTryMatch(new QueuePlayer("alice", null, sameSession, 1200, fakeClock.get())));
        assertNull(matcher.enqueueAndTryMatch(new QueuePlayer("alice", null, sameSession, 1200, fakeClock.get())));
        assertEquals("Duplicate session enqueue must be ignored", 1, backing.size());

        // Legacy username-only duplicate also blocked
        assertNull(matcher.enqueueAndTryMatch(new QueuePlayer("legacy", null, null, 1500, fakeClock.get())));
        assertNull(matcher.enqueueAndTryMatch(new QueuePlayer("legacy", null, null, 1500, fakeClock.get())));
        assertEquals(2, backing.size());
    }

    // ── 4. GameServer Integration: LoginResponse, Constructed/Draft Isolation, AI Exclusion ──

    @Test
    public void loginResponseIncludesPersistedConstructedAndDraftRanks() {
        SessionRegistry.IssuedSession issued = server.getSessionRegistry().createGuestSession("Vesper");
        UUID playerId = issued.record.sessionId;
        PlayerProfileRecord seeded = new PlayerProfileRecord(
                playerId, "Vesper", fakeClock.get(), fakeClock.get(),
                12, 8, 4, Collections.emptySet(), false,
                new PlayerRankRecord(1940, 125, "Warden", "III", 8, 4),
                new PlayerRankRecord(1420, 275, "Operative", "II", 3, 1));
        persistence.profiles().upsert(seeded);

        RecordingGeneralEndpoint ep = new RecordingGeneralEndpoint();
        server.addAuthenticatedConnection(issued.record, issued.rawToken, ep);
        assertEquals(1, ep.sent.size());
        LoginResponse lr = ep.sent.get(0).getLoginResponse();
        assertTrue(lr.hasConstructedRank());
        assertTrue(lr.hasDraftRank());
        assertEquals(1940, lr.getConstructedRank().getRating());
        assertEquals("Warden", lr.getConstructedRank().getTier());
        assertEquals("III", lr.getConstructedRank().getDivision());
        assertEquals(8, lr.getConstructedRank().getWins());
        assertEquals(4, lr.getConstructedRank().getLosses());
        assertFalse(lr.getConstructedRank().getProvisional());

        assertEquals(1420, lr.getDraftRank().getRating());
        assertEquals("Operative", lr.getDraftRank().getTier());
        assertEquals("II", lr.getDraftRank().getDivision());
        assertTrue(lr.getDraftRank().getProvisional());
    }

    @Test
    public void gameServerSettlesConstructedAndDraftSeparatelyAndEnrichesGameEnd() throws Exception {
        SessionRegistry.IssuedSession alice = server.getSessionRegistry().createGuestSession("Alice");
        SessionRegistry.IssuedSession bob = server.getSessionRegistry().createGuestSession("Bob");
        RecordingGeneralEndpoint aliceEp = new RecordingGeneralEndpoint();
        RecordingGeneralEndpoint bobEp = new RecordingGeneralEndpoint();
        server.addAuthenticatedConnection(alice.record, alice.rawToken, aliceEp);
        server.addAuthenticatedConnection(bob.record, bob.rawToken, bobEp);

        // Start Constructed PvP match via queue
        server.joinQueue(alice.record.sessionId, "Alice", GameType.BO1_CONSTRUCTED, legal45CardDeck(), new String[0], null, "");
        server.joinQueue(bob.record.sessionId, "Bob", GameType.BO1_CONSTRUCTED, legal45CardDeck(), new String[0], null, "");
        assertEquals(1, server.games.size());
        Game game = server.games.values().iterator().next();
        UUID matchId = game.getId();

        // Resolve seats
        List<UUID> seats = new ArrayList<>(server.gameMetadata.get(matchId).seatOwners.keySet());
        UUID winnerSeat = seats.get(0);
        UUID winnerSession = server.gameMetadata.get(matchId).seatOwners.get(winnerSeat);
        UUID loserSeat = seats.get(1);
        UUID loserSession = server.gameMetadata.get(matchId).seatOwners.get(loserSeat);

        // Enrich GameEnd builder as GameEndpoint does
        ServerGameMessage.Builder winnerMsg = ServerGameMessage.newBuilder()
                .setGameEnd(ServerGameMessages.GameEnd.newBuilder()
                        .setWin(true).setReason(GameEndReason.GAME_END_CONCEDE));
        ServerGameMessage.Builder loserMsg = ServerGameMessage.newBuilder()
                .setGameEnd(ServerGameMessages.GameEnd.newBuilder()
                        .setWin(false).setReason(GameEndReason.GAME_END_CONCEDE));
        server.enrichGameEndWithRankUpdate(matchId, winnerSeat, winnerMsg);
        server.enrichGameEndWithRankUpdate(matchId, loserSeat, loserMsg);

        assertTrue(winnerMsg.getGameEnd().hasRankUpdate());
        assertEquals(Types.RankLadder.RANK_LADDER_CONSTRUCTED, winnerMsg.getGameEnd().getRankUpdate().getLadder());
        assertEquals(1200, winnerMsg.getGameEnd().getRankUpdate().getOldRating());
        assertEquals(1224, winnerMsg.getGameEnd().getRankUpdate().getNewRating());
        assertEquals(24, winnerMsg.getGameEnd().getRankUpdate().getDelta());

        assertTrue(loserMsg.getGameEnd().hasRankUpdate());
        assertEquals(1200, loserMsg.getGameEnd().getRankUpdate().getOldRating());
        assertEquals(1176, loserMsg.getGameEnd().getRankUpdate().getNewRating());
        assertEquals(-24, loserMsg.getGameEnd().getRankUpdate().getDelta());

        // End game on match thread and await teardown before flushing async match summary
        game.executeControl(() -> game.gameEnd(winnerSeat, true, GameEndReason.GAME_END_CONCEDE)).get(5, TimeUnit.SECONDS);
        long deadline = System.currentTimeMillis() + 5000L;
        while (server.games.containsKey(matchId) && System.currentTimeMillis() < deadline) {
            Thread.sleep(10L);
        }
        server.getAsyncMatchLogWriter().shutdownAndFlush(TimeUnit.SECONDS.toNanos(3));

        // Constructed rank updated; Draft rank completely untouched!
        PlayerProfileRecord winnerProfile = persistence.profiles().findById(winnerSession).orElseThrow();
        PlayerProfileRecord loserProfile = persistence.profiles().findById(loserSession).orElseThrow();
        assertEquals(1224, winnerProfile.constructedRank.rating);
        assertEquals(1, winnerProfile.constructedRank.wins);
        assertEquals(1200, winnerProfile.draftRank.rating);
        assertEquals(0, winnerProfile.draftRank.wins);

        assertEquals(1176, loserProfile.constructedRank.rating);
        assertEquals(1, loserProfile.constructedRank.losses);
        assertEquals(1200, loserProfile.draftRank.rating);
        assertEquals(0, loserProfile.draftRank.losses);

        // Match summary persists rankDeltas
        Optional<MatchSummaryRecord> summaryOpt = persistence.matchLogs().findMatchSummary(matchId);
        assertTrue(summaryOpt.isPresent());
        MatchSummaryRecord summary = summaryOpt.get();
        assertEquals(2, summary.rankDeltas.size());
        assertEquals(24, summary.rankDeltas.get(winnerSession.toString()).delta);
        assertEquals(-24, summary.rankDeltas.get(loserSession.toString()).delta);
        assertEquals(MatchRankDeltaRecord.LADDER_CONSTRUCTED, summary.rankDeltas.get(winnerSession.toString()).ladder);
    }

    @Test
    public void gameServerExcludesAiAndTutorialMatchesFromRankMutation() throws Exception {
        SessionRegistry.IssuedSession solo = server.getSessionRegistry().createGuestSession("Solo");
        RecordingGeneralEndpoint ep = new RecordingGeneralEndpoint();
        server.addAuthenticatedConnection(solo.record, solo.rawToken, ep);

        // AI Constructed match
        server.joinQueue(solo.record.sessionId, "Solo", GameType.AI_BO1_CONSTRUCTED,
                legal45CardDeck(), new String[0], null, "");
        assertEquals(1, server.games.size());
        Game aiGame = server.games.values().iterator().next();
        UUID aiMatchId = aiGame.getId();
        UUID humanSeat = server.gameMetadata.get(aiMatchId).seatOwners.keySet().iterator().next();

        ServerGameMessage.Builder aiEnd = ServerGameMessage.newBuilder()
                .setGameEnd(ServerGameMessages.GameEnd.newBuilder().setWin(true));
        server.enrichGameEndWithRankUpdate(aiMatchId, humanSeat, aiEnd);
        assertFalse("AI match must never attach RankUpdateP", aiEnd.getGameEnd().hasRankUpdate());

        aiGame.executeControl(() -> aiGame.gameEnd(humanSeat, true, GameEndReason.GAME_END_HEALTH)).get(5, TimeUnit.SECONDS);
        long deadline = System.currentTimeMillis() + 5000L;
        while (server.games.containsKey(aiMatchId) && System.currentTimeMillis() < deadline) {
            Thread.sleep(10L);
        }
        server.getAsyncMatchLogWriter().shutdownAndFlush(TimeUnit.SECONDS.toNanos(3));

        PlayerProfileRecord profile = persistence.profiles().findById(solo.record.sessionId).orElseThrow();
        assertEquals(1200, profile.constructedRank.rating);
        assertEquals(0, profile.constructedRank.wins);
        assertEquals(1200, profile.draftRank.rating);
        assertEquals(0, profile.draftRank.wins);
        Optional<MatchSummaryRecord> summaryOpt = persistence.matchLogs().findMatchSummary(aiMatchId);
        assertTrue(summaryOpt.isPresent());
        assertTrue("AI match summary must have empty rankDeltas", summaryOpt.get().rankDeltas.isEmpty());
    }

    @Test
    public void gameServerExpandingWindowQueueEndToEndWithInjectableClock() {
        SessionRegistry.IssuedSession novice = server.getSessionRegistry().createGuestSession("Novice");
        SessionRegistry.IssuedSession veteran = server.getSessionRegistry().createGuestSession("Veteran");
        server.addAuthenticatedConnection(novice.record, novice.rawToken, new RecordingGeneralEndpoint());
        server.addAuthenticatedConnection(veteran.record, veteran.rawToken, new RecordingGeneralEndpoint());

        persistence.profiles().updateRank(novice.record.sessionId, MatchRankDeltaRecord.LADDER_CONSTRUCTED,
                new PlayerRankRecord(1200, 350, "Initiate", "I", 0, 0), fakeClock.get());
        persistence.profiles().updateRank(veteran.record.sessionId, MatchRankDeltaRecord.LADDER_CONSTRUCTED,
                new PlayerRankRecord(1450, 150, "Operative", "II", 12, 5), fakeClock.get());

        // Both join at t=0; diff is 250 > ±100 => both wait
        server.joinQueue(novice.record.sessionId, "Novice", GameType.BO1_CONSTRUCTED, legal45CardDeck(), new String[0], null, "");
        server.joinQueue(veteran.record.sessionId, "Veteran", GameType.BO1_CONSTRUCTED, legal45CardDeck(), new String[0], null, "");
        assertEquals(2, server.Bo1ConstructedQueue.size());
        assertEquals(0, server.games.size());

        // Advance clock by 30s => window expands to ±250 => tryPairQueuedPlayers pairs them!
        fakeClock.addAndGet(30_000L);
        assertEquals(1, server.tryPairQueuedPlayers());
        assertEquals(0, server.Bo1ConstructedQueue.size());
        assertEquals(1, server.games.size());
    }

    // ── 5. Persistence Round-Trip: InMemory + Mock DynamoDB ──────────────────

    @Test
    public void persistenceRoundTripInMemoryAndMockDynamoDb() {
        // InMemory updateRank isolates constructed vs draft
        UUID pid = UUID.randomUUID();
        persistence.profiles().upsert(PlayerProfileRecord.newProfile(pid, "Kael", 1000L));
        persistence.profiles().updateRank(pid, MatchRankDeltaRecord.LADDER_CONSTRUCTED,
                new PlayerRankRecord(1650, 200, "Analyst", "III", 5, 2), 2000L);
        PlayerProfileRecord loadedMem = persistence.profiles().findById(pid).orElseThrow();
        assertEquals(1650, loadedMem.constructedRank.rating);
        assertEquals("Analyst", loadedMem.constructedRank.tier);
        assertEquals(1200, loadedMem.draftRank.rating);

        // Mock DynamoDB store supporting PutItem, GetItem, and UpdateItem (rank attributes)
        Map<String, Map<String, AttributeValue>> store = new HashMap<>();
        DynamoDbClient mockClient = (DynamoDbClient) Proxy.newProxyInstance(
                DynamoDbClient.class.getClassLoader(),
                new Class<?>[]{DynamoDbClient.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "putItem": {
                            PutItemRequest req = (PutItemRequest) args[0];
                            String key = keyOf(req.tableName(), req.item());
                            store.put(key, new HashMap<>(req.item()));
                            return PutItemResponse.builder().build();
                        }
                        case "getItem": {
                            GetItemRequest req = (GetItemRequest) args[0];
                            String key = keyOf(req.tableName(), req.key());
                            Map<String, AttributeValue> item = store.get(key);
                            return item == null
                                    ? GetItemResponse.builder().build()
                                    : GetItemResponse.builder().item(item).build();
                        }
                        case "updateItem": {
                            UpdateItemRequest req = (UpdateItemRequest) args[0];
                            String key = keyOf(req.tableName(), req.key());
                            Map<String, AttributeValue> item = store.computeIfAbsent(key, k -> new HashMap<>(req.key()));
                            Map<String, AttributeValue> vals = req.expressionAttributeValues();
                            boolean isDraft = req.updateExpression().contains("draftRating");
                            String prefix = isDraft ? "draft" : "constructed";
                            item.put(prefix + "Rating", vals.get(":rating"));
                            item.put(prefix + "Rd", vals.get(":rd"));
                            item.put(prefix + "Tier", vals.get(":tier"));
                            item.put(prefix + "Division", vals.get(":division"));
                            item.put(prefix + "Wins", vals.get(":wins"));
                            item.put(prefix + "Losses", vals.get(":losses"));
                            item.put("updatedAtEpochMs", vals.get(":now"));
                            item.putIfAbsent("createdAtEpochMs", vals.get(":now"));
                            return UpdateItemResponse.builder().build();
                        }
                        case "close":
                            return null;
                        default:
                            throw new UnsupportedOperationException(method.getName());
                    }
                });

        DynamoDbProfileRepository dynamoProfiles = new DynamoDbProfileRepository(mockClient, "test_profiles");

        // Legacy item with NO rank attributes must read back backward-compatible defaults
        UUID legacyId = UUID.randomUUID();
        Map<String, AttributeValue> legacyItem = new HashMap<>();
        legacyItem.put("playerId", AttributeValue.fromS(legacyId.toString()));
        legacyItem.put("displayName", AttributeValue.fromS("LegacyUser"));
        legacyItem.put("createdAtEpochMs", AttributeValue.fromN("1000"));
        legacyItem.put("updatedAtEpochMs", AttributeValue.fromN("1000"));
        store.put("test_profiles|" + legacyId, legacyItem);

        PlayerProfileRecord legacyProfile = dynamoProfiles.findById(legacyId).orElseThrow();
        assertEquals(1200, legacyProfile.constructedRank.rating);
        assertEquals(350, legacyProfile.constructedRank.rd);
        assertEquals("Initiate", legacyProfile.constructedRank.tier);
        assertEquals("I", legacyProfile.constructedRank.division);
        assertEquals(1200, legacyProfile.draftRank.rating);

        // Full upsert + updateRank round-trip
        dynamoProfiles.upsert(loadedMem);
        dynamoProfiles.updateRank(pid, MatchRankDeltaRecord.LADDER_DRAFT,
                new PlayerRankRecord(2850, 50, "Apex", "", 30, 5), 3000L);
        PlayerProfileRecord reloaded = dynamoProfiles.findById(pid).orElseThrow();
        assertEquals(1650, reloaded.constructedRank.rating);
        assertEquals("Analyst", reloaded.constructedRank.tier);
        assertEquals(2850, reloaded.draftRank.rating);
        assertEquals("Apex", reloaded.draftRank.tier);
        assertEquals("", reloaded.draftRank.division);
        assertEquals(30, reloaded.draftRank.wins);
        assertEquals(5, reloaded.draftRank.losses);

        // DynamoDbMatchLogRepository rankDeltas round-trip
        DynamoDbMatchLogRepository dynamoLogs = new DynamoDbMatchLogRepository(
                mockClient, "test_matches", persistence.replayBlobStore(), fakeClock::get);
        UUID matchId = UUID.randomUUID();
        Map<String, MatchRankDeltaRecord> deltas = new LinkedHashMap<>();
        deltas.put(pid.toString(), new MatchRankDeltaRecord(
                MatchRankDeltaRecord.LADDER_CONSTRUCTED, 1620, 1650, 30, "Analyst III", "Analyst III"));
        MatchSummaryRecord summary = new MatchSummaryRecord(
                matchId, "BO1_CONSTRUCTED", 42L, 1000L, 2000L, 7, pid, "HEALTH",
                Arrays.asList(pid, legacyId), Collections.singletonMap(pid.toString(), "Kael"),
                null, 0L, deltas);
        dynamoLogs.saveMatchSummary(summary);
        MatchSummaryRecord reloadedSummary = dynamoLogs.findMatchSummary(matchId).orElseThrow();
        assertEquals(1, reloadedSummary.rankDeltas.size());
        MatchRankDeltaRecord reloadedDelta = reloadedSummary.rankDeltas.get(pid.toString());
        assertNotNull(reloadedDelta);
        assertEquals(MatchRankDeltaRecord.LADDER_CONSTRUCTED, reloadedDelta.ladder);
        assertEquals(1620, reloadedDelta.oldRating);
        assertEquals(1650, reloadedDelta.newRating);
        assertEquals(30, reloadedDelta.delta);
        assertEquals("Analyst III", reloadedDelta.newTier);
    }

    private static String keyOf(String table, Map<String, AttributeValue> map) {
        if (map.containsKey("playerId")) {
            return table + "|" + map.get("playerId").s();
        }
        String pk = map.containsKey("matchId") ? map.get("matchId").s() : "";
        String sk = map.containsKey("recordType") ? map.get("recordType").s() : "";
        return table + "|" + pk + "|" + sk;
    }
}
