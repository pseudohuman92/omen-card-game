package com.visitor.server;

import com.visitor.game.Draft;
import com.visitor.game.parts.Game;
import com.visitor.persistence.DynamoDbPersistenceProvider;
import com.visitor.persistence.DynamoDbTournamentRunRepository;
import com.visitor.persistence.InMemoryPersistenceProvider;
import com.visitor.persistence.PersistenceConfig;
import com.visitor.persistence.TournamentRunRecord;
import com.visitor.persistence.TournamentRunRepository;
import com.visitor.protocol.ClientMessages;
import com.visitor.protocol.ClientMessages.ClientMessage;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.ServerGameMessages.GameEndReason;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.ServerMessages;
import com.visitor.protocol.ServerMessages.ServerMessage;
import com.visitor.protocol.Types;
import com.visitor.protocol.Types.GameType;
import com.visitor.protocol.Types.RunFormat;
import com.visitor.protocol.Types.RunStatus;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemResponse;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

import javax.websocket.CloseReason;
import javax.websocket.RemoteEndpoint;
import javax.websocket.Session;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

/**
 * Comprehensive offline regression suite for {@code OMEN-RUNS-001} ({@code RUN-1B}):
 * Constructed locked runs, Draft 40-card pool & between-match editable decks, 7W trophy / 3L
 * elimination / resign lifecycles, record-based expanding-window matchmaking, atomic idempotent
 * match settlement, logout/reconnect/restart resume, GeneralEndpoint wire bounds, and DynamoDB
 * optimistic-concurrency persistence.
 */
public class TournamentRunsTest {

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

        ServerMessage last() {
            return sent.isEmpty() ? null : sent.get(sent.size() - 1);
        }
    }

    private static class RecordingDraftEndpoint extends DraftEndpoint {
        ServerGameMessage latest;

        @Override
        public void close() {
        }

        @Override
        public void send(ServerGameMessage.Builder builder) {
            latest = builder.build();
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

    private static String[] alternateLegal45CardDeck() {
        return new String[]{
                "3;base.TacticalBriefing", "3;base.ShockRaiders", "3;base.ExplosiveShot",
                "3;base.PuncturingRounds", "3;base.CinderMilitant", "3;base.BarricadeVolley",
                "3;base.IncendiaryStrike", "3;base.BreachCell", "3;base.RecklessMercenary",
                "3;base.FieldTactician", "3;base.StrikeCellSafehouse", "3;base.TroopCarrier",
                "3;base.ScorchedEarth", "3;base.InsurgentCommander", "3;base.SalvageOrdnanceShop"
        };
    }

    @Before
    public void setUp() {
        fakeClock = new AtomicLong(1_700_000_000_000L);
        persistence = new InMemoryPersistenceProvider(fakeClock::get);
        server = new GameServer(fakeClock.get(),
                PersistenceConfig.fromSources(Collections.emptyMap(), new Properties()),
                persistence);
        server.setClockMillis(fakeClock::get);
        GeneralEndpoint.gameServer = server;
    }

    @After
    public void tearDown() {
        if (server != null) {
            if (GeneralEndpoint.gameServer == server) {
                GeneralEndpoint.gameServer = null;
            }
            server.shutdown(2000L);
        }
    }

    private SessionRegistry.IssuedSession registerPlayer(String name, RecordingGeneralEndpoint ep) {
        SessionRegistry.IssuedSession issued = server.getSessionRegistry().createGuestSession(name);
        server.addAuthenticatedConnection(issued.record, issued.rawToken, ep);
        return issued;
    }

    private Draft completeAiDraftForSession(SessionRegistry.IssuedSession player) {
        server.joinQueue(player.record.sessionId, player.record.displayName, GameType.AI_DRAFT,
                new String[0], new String[0], null, "");
        Draft draft = null;
        for (Draft d : server.drafts.values()) {
            Map<UUID, UUID> owners = server.draftSeatOwners.get(d.getId());
            if (owners != null && owners.containsValue(player.record.sessionId)) {
                draft = d;
                break;
            }
        }
        assertNotNull("AI draft should be created", draft);
        UUID humanId = draft.getHumanPlayerId(player.record.displayName);
        RecordingDraftEndpoint draftSocket = new RecordingDraftEndpoint();
        server.addAuthenticatedDraftConnection(draft.getId(), humanId, player.record.sessionId, draftSocket);
        for (int pick = 0; pick < Draft.TOTAL_ROUNDS * 2; pick++) {
            assertNotNull("Expected pick offer at step " + pick, draftSocket.latest);
            UUID cand = UUID.fromString(draftSocket.latest.getPickCard().getCandidates(0).getId());
            UUID dec = UUID.fromString(draftSocket.latest.getPickCard().getDecisionId());
            server.draftPick(draft.getId(), humanId, cand, dec);
        }
        assertTrue("AI draft must complete after 40 picks", draft.isCompleted());
        return draft;
    }

    private static String[] trimPoolToSize(String[] pool, int targetSize) {
        List<String> out = new ArrayList<>();
        int remaining = targetSize;
        for (String line : pool) {
            if (remaining <= 0) break;
            String[] parts = line.split(";", 2);
            int qty = Integer.parseInt(parts[0]);
            int take = Math.min(qty, remaining);
            if (take > 0) {
                out.add(take + ";" + parts[1]);
                remaining -= take;
            }
        }
        return out.toArray(new String[0]);
    }

    private static int totalCards(List<String> lines) {
        int sum = 0;
        for (String line : lines) {
            sum += Integer.parseInt(line.split(";", 2)[0]);
        }
        return sum;
    }

    // ── 1. Constructed Run Validation, Locking & Concurrency ─────────────────

    @Test
    public void constructedRunStartsValidatesAndLocksDeck() {
        RecordingGeneralEndpoint ep = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", ep);

        TournamentRunRecord run = server.startConstructedRun(
                alice.record.sessionId, alice.record.displayName, legal45CardDeck());
        assertNotNull(run);
        assertEquals(TournamentRunRecord.Format.CONSTRUCTED, run.format);
        assertEquals(TournamentRunRecord.Status.ACTIVE, run.status);
        assertEquals(0, run.wins);
        assertEquals(0, run.losses);
        assertTrue(run.isDeckLocked());
        assertEquals(45, totalCards(run.activeDeck));
        assertTrue(run.draftPool.isEmpty());

        ServerMessage msg = ep.last();
        assertNotNull(msg);
        assertTrue(msg.hasRunStateUpdate());
        assertFalse(msg.getRunStateUpdate().getRejected());
        assertEquals(run.runId.toString(), msg.getRunStateUpdate().getRun().getRunId());
        assertTrue(msg.getRunStateUpdate().getRun().getDeckLocked());
        assertEquals(RunFormat.RUN_FORMAT_CONSTRUCTED, msg.getRunStateUpdate().getRun().getFormat());
        assertEquals(RunStatus.RUN_STATUS_ACTIVE, msg.getRunStateUpdate().getRun().getStatus());
    }

    @Test
    public void constructedRunRejectsIllegalDecks() {
        RecordingGeneralEndpoint ep = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", ep);

        // Under 45 cards
        String[] shortDeck = Arrays.copyOf(legal45CardDeck(), 10); // 30 cards
        assertNull(server.startConstructedRun(alice.record.sessionId, alice.record.displayName, shortDeck));
        assertTrue(ep.last().getRunStateUpdate().getRejected());

        // Exceeds 3 copies
        String[] fourCopies = legal45CardDeck();
        fourCopies[0] = "4;base.TacticalBriefing";
        assertNull(server.startConstructedRun(alice.record.sessionId, alice.record.displayName, fourCopies));
        assertTrue(ep.last().getRunStateUpdate().getRejected());

        // Generated-only card
        String[] withToken = legal45CardDeck();
        withToken[0] = "3;base.Zombie";
        assertNull(server.startConstructedRun(alice.record.sessionId, alice.record.displayName, withToken));
        assertTrue(ep.last().getRunStateUpdate().getRejected());

        assertTrue("No runs should have been persisted for invalid decks",
                persistence.runs().listByPlayer(alice.record.sessionId).isEmpty());
    }

    @Test
    public void constructedRunRejectsDeckEditTampering() {
        RecordingGeneralEndpoint ep = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", ep);
        TournamentRunRecord run = server.startConstructedRun(
                alice.record.sessionId, alice.record.displayName, legal45CardDeck());
        assertNotNull(run);

        TournamentRunRecord editAttempt = server.updateDraftRunDeck(
                alice.record.sessionId, alice.record.displayName, run.runId, alternateLegal45CardDeck());
        assertNull("Constructed run deck edits must be rejected", editAttempt);
        assertTrue(ep.last().getRunStateUpdate().getRejected());
        assertTrue(ep.last().getRunStateUpdate().getErrorMessage().toLowerCase().contains("locked"));

        TournamentRunRecord persisted = persistence.runs().findById(alice.record.sessionId, run.runId).orElseThrow(AssertionError::new);
        assertEquals(run.activeDeck, persisted.activeDeck);
        assertEquals(1, persisted.version);
    }

    @Test
    public void constructedAndDraftRunsEnforcePerFormatConcurrencyWhileCoexisting() {
        RecordingGeneralEndpoint ep = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", ep);

        TournamentRunRecord c1 = server.startConstructedRun(
                alice.record.sessionId, alice.record.displayName, legal45CardDeck());
        assertNotNull(c1);

        // Second active Constructed run rejected
        assertNull(server.startConstructedRun(
                alice.record.sessionId, alice.record.displayName, alternateLegal45CardDeck()));
        assertTrue(ep.last().getRunStateUpdate().getRejected());

        // Active Draft run CAN coexist alongside active Constructed run
        Draft draft = completeAiDraftForSession(alice);
        String[] pool = draft.getDecklist(alice.record.displayName);
        TournamentRunRecord d1 = server.startDraftRun(
                alice.record.sessionId, alice.record.displayName, draft.getId(), trimPoolToSize(pool, 34));
        assertNotNull(d1);
        assertEquals(2, persistence.runs().listActiveByPlayer(alice.record.sessionId).size());
    }

    // ── 2. Draft Run Provenance & RUN-1B Between-Match Edits ─────────────────

    @Test
    public void draftRunStartsFromCompletedDraftAndEnforces40CardPool() {
        RecordingGeneralEndpoint ep = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", ep);
        Draft draft = completeAiDraftForSession(alice);
        String[] pool = draft.getDecklist(alice.record.displayName);
        String[] initial34 = trimPoolToSize(pool, 34);

        TournamentRunRecord run = server.startDraftRun(
                alice.record.sessionId, alice.record.displayName, draft.getId(), initial34);
        assertNotNull(run);
        assertEquals(TournamentRunRecord.Format.DRAFT, run.format);
        assertFalse("Active Draft Run deck should not be locked", run.isDeckLocked());
        assertEquals(40, totalCards(run.draftPool));
        assertEquals(34, totalCards(run.activeDeck));
        assertEquals(draft.getId(), run.sourceDraftId);
        assertFalse("AI draft must be evicted once claimed into a run", server.drafts.containsKey(draft.getId()));
    }

    @Test
    public void draftRunRejectsUnownedIncompleteOrInvalidSubsetDecks() {
        RecordingGeneralEndpoint epA = new RecordingGeneralEndpoint();
        RecordingGeneralEndpoint epB = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", epA);
        SessionRegistry.IssuedSession bob = registerPlayer("Bob", epB);

        // Incomplete draft rejected
        server.joinQueue(alice.record.sessionId, alice.record.displayName, GameType.AI_DRAFT,
                new String[0], new String[0], null, "");
        Draft incomplete = server.drafts.values().iterator().next();
        assertNull(server.startDraftRun(alice.record.sessionId, alice.record.displayName, incomplete.getId(), new String[0]));
        assertTrue(epA.last().getRunStateUpdate().getRejected());

        // Complete draft for Alice
        Draft completed = completeAiDraftForSession(alice);
        String[] pool = completed.getDecklist(alice.record.displayName);

        // Bob cannot claim Alice's draft
        assertNull(server.startDraftRun(bob.record.sessionId, bob.record.displayName, completed.getId(), pool));
        assertTrue(epB.last().getRunStateUpdate().getRejected());

        // Under 30 cards rejected (draft stays alive for retry!)
        assertNull(server.startDraftRun(alice.record.sessionId, alice.record.displayName, completed.getId(), trimPoolToSize(pool, 29)));
        assertTrue(epA.last().getRunStateUpdate().getRejected());
        assertTrue("Failed start must keep draft alive for retry", server.drafts.containsKey(completed.getId()));

        // Excess copies of a drafted card rejected
        String firstCard = pool[0].split(";", 2)[1];
        assertNull(server.startDraftRun(alice.record.sessionId, alice.record.displayName, completed.getId(),
                new String[]{"35;" + firstCard}));
        assertTrue(epA.last().getRunStateUpdate().getRejected());
    }

    @Test
    public void run1bDraftRunAllowsBetweenMatchEditsFromSame40CardPool() {
        RecordingGeneralEndpoint ep = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", ep);
        Draft draft = completeAiDraftForSession(alice);
        String[] pool = draft.getDecklist(alice.record.displayName);

        TournamentRunRecord run = server.startDraftRun(
                alice.record.sessionId, alice.record.displayName, draft.getId(), trimPoolToSize(pool, 34));
        assertNotNull(run);
        assertEquals(34, totalCards(run.activeDeck));

        // Legal edit: trim down to 30 cards from same pool
        TournamentRunRecord edited30 = server.updateDraftRunDeck(
                alice.record.sessionId, alice.record.displayName, run.runId, trimPoolToSize(pool, 30));
        assertNotNull(edited30);
        assertEquals(30, totalCards(edited30.activeDeck));
        assertEquals(run.draftPool, edited30.draftPool);
        assertEquals(2, edited30.version);

        // Legal edit: expand back to 40 cards
        TournamentRunRecord edited40 = server.updateDraftRunDeck(
                alice.record.sessionId, alice.record.displayName, run.runId, pool);
        assertNotNull(edited40);
        assertEquals(40, totalCards(edited40.activeDeck));
        assertEquals(3, edited40.version);

        // Illegal edit: <30 cards rejected
        assertNull(server.updateDraftRunDeck(
                alice.record.sessionId, alice.record.displayName, run.runId, trimPoolToSize(pool, 29)));
        assertTrue(ep.last().getRunStateUpdate().getRejected());

        // Illegal edit: card not owned in pool (or exceeding owned count) rejected
        String[] forged = trimPoolToSize(pool, 29);
        List<String> forgedList = new ArrayList<>(Arrays.asList(forged));
        forgedList.add("5;base.FakeForgedCard");
        assertNull(server.updateDraftRunDeck(
                alice.record.sessionId, alice.record.displayName, run.runId, forgedList.toArray(new String[0])));
        assertTrue(ep.last().getRunStateUpdate().getRejected());

        // Persisted active deck remains the last valid edit (40 cards)
        TournamentRunRecord persisted = persistence.runs().findById(alice.record.sessionId, run.runId).orElseThrow(AssertionError::new);
        assertEquals(40, totalCards(persisted.activeDeck));
    }

    @Test
    public void run1bDraftRunRejectsDeckEditsWhileQueuedOrInMatch() throws Exception {
        RecordingGeneralEndpoint epA = new RecordingGeneralEndpoint();
        RecordingGeneralEndpoint epB = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", epA);
        SessionRegistry.IssuedSession bob = registerPlayer("Bob", epB);

        Draft draftA = completeAiDraftForSession(alice);
        String[] poolA = draftA.getDecklist(alice.record.displayName);
        TournamentRunRecord runA = server.startDraftRun(
                alice.record.sessionId, alice.record.displayName, draftA.getId(), trimPoolToSize(poolA, 35));
        assertNotNull(runA);

        Draft draftB = completeAiDraftForSession(bob);
        String[] poolB = draftB.getDecklist(bob.record.displayName);
        TournamentRunRecord runB = server.startDraftRun(
                bob.record.sessionId, bob.record.displayName, draftB.getId(), trimPoolToSize(poolB, 35));
        assertNotNull(runB);

        // 1. Queue Alice -> edit rejected while queued
        assertTrue(server.queueRunMatch(alice.record.sessionId, alice.record.displayName, runA.runId));
        assertTrue(epA.last().getRunStateUpdate().getRun().getInQueue());
        assertNull("Deck edit must be rejected while queued",
                server.updateDraftRunDeck(alice.record.sessionId, alice.record.displayName, runA.runId, trimPoolToSize(poolA, 32)));
        assertTrue(epA.last().getRunStateUpdate().getRejected());

        // 2. Cancel queue -> edit succeeds!
        assertTrue(server.cancelRunQueue(alice.record.sessionId, alice.record.displayName, runA.runId));
        TournamentRunRecord edited = server.updateDraftRunDeck(
                alice.record.sessionId, alice.record.displayName, runA.runId, trimPoolToSize(poolA, 32));
        assertNotNull(edited);
        assertEquals(32, totalCards(edited.activeDeck));

        // 3. Pair Alice and Bob into a live Draft Run match -> edit rejected while in-match
        assertTrue(server.queueRunMatch(alice.record.sessionId, alice.record.displayName, runA.runId));
        assertTrue(server.queueRunMatch(bob.record.sessionId, bob.record.displayName, runB.runId));
        assertEquals(1, server.games.size());
        assertNull("Deck edit must be rejected while in an active match",
                server.updateDraftRunDeck(alice.record.sessionId, alice.record.displayName, runA.runId, trimPoolToSize(poolA, 30)));
        assertTrue(epA.last().getRunStateUpdate().getRejected());

        // 4. End match (Bob concedes) -> Alice settles to 1W-0L and can edit again!
        UUID gameId = server.games.keySet().iterator().next();
        GameServer.GameMetadata meta = server.gameMetadata.get(gameId);
        UUID bobSeat = seatForSession(meta, bob.record.sessionId);
        server.concede(gameId, bobSeat).get(5, TimeUnit.SECONDS);
        waitUntil(() -> !server.games.containsKey(gameId), 3000L);

        TournamentRunRecord afterMatch = persistence.runs().findById(alice.record.sessionId, runA.runId).orElseThrow(AssertionError::new);
        assertEquals(1, afterMatch.wins);
        assertEquals(0, afterMatch.losses);

        TournamentRunRecord editedAfter = server.updateDraftRunDeck(
                alice.record.sessionId, alice.record.displayName, runA.runId, trimPoolToSize(poolA, 31));
        assertNotNull("Between-match Draft edit must succeed after match finishes", editedAfter);
        assertEquals(31, totalCards(editedAfter.activeDeck));
    }

    @Test
    public void p2DraftAllowsBothPlayersToEnterDraftRunsIndependently() {
        RecordingGeneralEndpoint epA = new RecordingGeneralEndpoint();
        RecordingGeneralEndpoint epB = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", epA);
        SessionRegistry.IssuedSession bob = registerPlayer("Bob", epB);

        server.joinQueue(alice.record.sessionId, alice.record.displayName, GameType.P2_DRAFT, new String[0], new String[0], null, "");
        server.joinQueue(bob.record.sessionId, bob.record.displayName, GameType.P2_DRAFT, new String[0], new String[0], null, "");
        assertEquals(1, server.drafts.size());
        Draft draft = server.drafts.values().iterator().next();
        UUID aliceSeat = draft.getHumanPlayerId(alice.record.displayName);
        UUID bobSeat = draft.getHumanPlayerId(bob.record.displayName);
        RecordingDraftEndpoint sA = new RecordingDraftEndpoint();
        RecordingDraftEndpoint sB = new RecordingDraftEndpoint();
        server.addAuthenticatedDraftConnection(draft.getId(), aliceSeat, alice.record.sessionId, sA);
        server.addAuthenticatedDraftConnection(draft.getId(), bobSeat, bob.record.sessionId, sB);
        for (int pick = 0; pick < Draft.TOTAL_ROUNDS * 2; pick++) {
            server.draftPick(draft.getId(), aliceSeat,
                    UUID.fromString(sA.latest.getPickCard().getCandidates(0).getId()),
                    UUID.fromString(sA.latest.getPickCard().getDecisionId()));
            server.draftPick(draft.getId(), bobSeat,
                    UUID.fromString(sB.latest.getPickCard().getCandidates(0).getId()),
                    UUID.fromString(sB.latest.getPickCard().getDecisionId()));
        }
        assertTrue(draft.isCompleted());

        TournamentRunRecord runA = server.startDraftRun(alice.record.sessionId, alice.record.displayName,
                draft.getId(), trimPoolToSize(draft.getDecklist(alice.record.displayName), 35));
        assertNotNull(runA);
        assertTrue("Draft must remain available for second P2 human until they claim", server.drafts.containsKey(draft.getId()));

        TournamentRunRecord runB = server.startDraftRun(bob.record.sessionId, bob.record.displayName,
                draft.getId(), trimPoolToSize(draft.getDecklist(bob.record.displayName), 36));
        assertNotNull(runB);
        assertFalse("Draft should be evicted once both P2 humans have claimed their runs", server.drafts.containsKey(draft.getId()));
    }

    // ── 3. Record-Based Expanding-Window Matchmaking ─────────────────────────

    @Test
    public void recordBasedMatchmakingPrioritizesExactDifferentialAndExactRecord() {
        RunMatchmakingQueue queue = new RunMatchmakingQueue(TournamentRunRecord.Format.CONSTRUCTED, fakeClock::get);

        // Waiting: 0-0 (diff 0), 1-0 (diff +1), 2-1 (diff +1), 4-0 (diff +4)
        // Spread them out by adding non-matching records first, then add 2-1 and 1-0 carefully
        assertNull(queue.enqueueAndTryMatch(entry("p00", 0, 0, fakeClock.get())));
        assertNull(queue.enqueueAndTryMatch(entry("p40", 4, 0, fakeClock.get())));
        assertEquals(2, queue.size());

        // Now add 1-0 (+1) -> doesn't match 0-0 or 4-0 at t=0
        assertNull(queue.enqueueAndTryMatch(entry("p10", 1, 0, fakeClock.get())));
        // Advance 1s, add 2-1 (+1) -> matches 1-0 (+1) immediately because same differential!
        fakeClock.addAndGet(1_000L);
        RunMatchmakingQueue.MatchedRunPair pair = queue.enqueueAndTryMatch(entry("p21", 2, 1, fakeClock.get()));
        assertNotNull(pair);
        assertEquals("p10", pair.first.username);
        assertEquals("p21", pair.second.username);

        // Test exact-record tiebreaker during sweep: 1-0 (+1) and 2-1 (+1) and 2-1_b (+1)
        RunMatchmakingQueue q2 = new RunMatchmakingQueue(TournamentRunRecord.Format.CONSTRUCTED, fakeClock::get);
        // Enqueue 0-0 (diff 0), 3-1 (diff +2), then advance 30s (window = 2) and add 2-1 (+1) vs 3-1 (+2, dist 1) vs 0-0 (0, dist 3)
        long t0 = fakeClock.get();
        assertNull(q2.enqueueAndTryMatch(entry("p00", 0, 0, t0)));
        assertNull(q2.enqueueAndTryMatch(entry("p31", 3, 1, t0)));
        // Advance 15s => window = 1. 0-0 (0) and 3-1 (+2) still diff 2 > 1
        fakeClock.addAndGet(15_000L);
        assertTrue(q2.matchWaitingRuns().isEmpty());
        // Incoming 2-1 (+1): diff to 0-0 is 1 (exactDist 3), diff to 3-1 is 1 (exactDist 1) -> prefers 3-1!
        RunMatchmakingQueue.MatchedRunPair tiebroken = q2.enqueueAndTryMatch(entry("p21", 2, 1, fakeClock.get()));
        assertNotNull(tiebroken);
        assertEquals("p31", tiebroken.first.username);
        assertEquals("p21", tiebroken.second.username);
    }

    @Test
    public void recordBasedMatchmakingWidensSmoothlyAndBecomesUnbounded() {
        RunMatchmakingQueue queue = new RunMatchmakingQueue(TournamentRunRecord.Format.DRAFT, fakeClock::get);
        long t0 = fakeClock.get();

        // 0-0 (diff 0) vs 2-0 (diff +2): gap = 2 -> requires 30s wait
        assertNull(queue.enqueueAndTryMatch(entryDraft("r00", 0, 0, t0)));
        assertNull(queue.enqueueAndTryMatch(entryDraft("r20", 2, 0, t0)));
        assertEquals(2, queue.size());

        // At +15s, window = 1 -> still incompatible
        fakeClock.addAndGet(15_000L);
        assertTrue(queue.matchWaitingRuns().isEmpty());

        // At +30s, window = 2 -> pairs cleanly!
        fakeClock.addAndGet(15_000L);
        List<RunMatchmakingQueue.MatchedRunPair> paired = queue.matchWaitingRuns();
        assertEquals(1, paired.size());
        assertEquals(0, queue.size());

        // Extreme gap: 0-2 (diff -2) vs 6-0 (diff +6), gap = 8 -> incompatible at 105s (window 7), compatible at 120s (unbounded)
        long t1 = fakeClock.get();
        assertNull(queue.enqueueAndTryMatch(entryDraft("r02", 0, 2, t1)));
        assertNull(queue.enqueueAndTryMatch(entryDraft("r60", 6, 0, t1)));
        fakeClock.addAndGet(105_000L);
        assertTrue(queue.matchWaitingRuns().isEmpty());
        fakeClock.addAndGet(15_000L);
        assertEquals(1, queue.matchWaitingRuns().size());
    }

    @Test
    public void recordBasedMatchmakingIsolatesFormatsAndPreventsSelfOrDuplicateMatch() {
        RecordingGeneralEndpoint epA = new RecordingGeneralEndpoint();
        RecordingGeneralEndpoint epB = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", epA);
        SessionRegistry.IssuedSession bob = registerPlayer("Bob", epB);

        TournamentRunRecord constructedRun = server.startConstructedRun(
                alice.record.sessionId, alice.record.displayName, legal45CardDeck());
        Draft bobDraft = completeAiDraftForSession(bob);
        TournamentRunRecord draftRun = server.startDraftRun(
                bob.record.sessionId, bob.record.displayName, bobDraft.getId(),
                trimPoolToSize(bobDraft.getDecklist(bob.record.displayName), 35));

        assertTrue(server.queueRunMatch(alice.record.sessionId, alice.record.displayName, constructedRun.runId));
        assertTrue(server.queueRunMatch(bob.record.sessionId, bob.record.displayName, draftRun.runId));

        // Even after unbounded wait, Constructed Run NEVER pairs with Draft Run
        fakeClock.addAndGet(300_000L);
        assertEquals(0, server.tryPairQueuedPlayers());
        assertEquals(0, server.games.size());
        assertEquals(1, server.getConstructedRunMatchmaker().size());
        assertEquals(1, server.getDraftRunMatchmaker().size());

        // Duplicate queue call by Alice does NOT self-match or duplicate queue entries
        assertTrue(server.queueRunMatch(alice.record.sessionId, alice.record.displayName, constructedRun.runId));
        assertEquals(1, server.getConstructedRunMatchmaker().size());
        assertEquals(0, server.games.size());
    }

    @Test
    public void runQueuesStayIsolatedFromStandardRankedLadderQueues() {
        RecordingGeneralEndpoint epA = new RecordingGeneralEndpoint();
        RecordingGeneralEndpoint epB = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", epA);
        SessionRegistry.IssuedSession bob = registerPlayer("Bob", epB);

        // Alice queues Constructed Run; Bob queues standard Ranked BO1_CONSTRUCTED
        TournamentRunRecord runA = server.startConstructedRun(
                alice.record.sessionId, alice.record.displayName, legal45CardDeck());
        assertTrue(server.queueRunMatch(alice.record.sessionId, alice.record.displayName, runA.runId));
        server.joinQueue(bob.record.sessionId, bob.record.displayName, GameType.BO1_CONSTRUCTED,
                legal45CardDeck(), new String[0], null, "");

        fakeClock.addAndGet(300_000L);
        assertEquals(0, server.tryPairQueuedPlayers());
        assertEquals("Run player and Ladder player must never cross-match", 0, server.games.size());
        assertEquals(1, server.getConstructedRunMatchmaker().size());
        assertEquals(1, server.Bo1ConstructedQueue.size());
    }

    // ── 4. Atomic Match Settlement, 7W Trophy, 3L Elimination, Resign ────────

    @Test
    public void atomicMatchSettlementUpdatesWinLossAndPreventsDuplicateRecording() throws Exception {
        RecordingGeneralEndpoint epA = new RecordingGeneralEndpoint();
        RecordingGeneralEndpoint epB = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", epA);
        SessionRegistry.IssuedSession bob = registerPlayer("Bob", epB);

        TournamentRunRecord runA = server.startConstructedRun(alice.record.sessionId, alice.record.displayName, legal45CardDeck());
        TournamentRunRecord runB = server.startConstructedRun(bob.record.sessionId, bob.record.displayName, legal45CardDeck());

        assertTrue(server.queueRunMatch(alice.record.sessionId, alice.record.displayName, runA.runId));
        assertTrue(server.queueRunMatch(bob.record.sessionId, bob.record.displayName, runB.runId));
        assertEquals(1, server.games.size());

        UUID gameId = server.games.keySet().iterator().next();
        GameServer.GameMetadata meta = server.gameMetadata.get(gameId);
        assertTrue(meta.isRunMatch());
        UUID aliceSeat = seatForSession(meta, alice.record.sessionId);
        UUID bobSeat = seatForSession(meta, bob.record.sessionId);

        // Simulate GameEndpoint enriching GameEnd for BOTH seats AND duplicate enrich calls!
        ServerGameMessage.Builder endAlice1 = ServerGameMessage.newBuilder()
                .setGameEnd(ServerGameMessages.GameEnd.newBuilder().setWin(true).setReason(GameEndReason.GAME_END_CONCEDE));
        ServerGameMessage.Builder endAlice2 = ServerGameMessage.newBuilder()
                .setGameEnd(ServerGameMessages.GameEnd.newBuilder().setWin(true).setReason(GameEndReason.GAME_END_CONCEDE));
        ServerGameMessage.Builder endBob = ServerGameMessage.newBuilder()
                .setGameEnd(ServerGameMessages.GameEnd.newBuilder().setWin(false).setReason(GameEndReason.GAME_END_CONCEDE));

        server.enrichGameEndWithRankUpdate(gameId, aliceSeat, endAlice1);
        server.enrichGameEndWithRankUpdate(gameId, aliceSeat, endAlice2); // duplicate!
        server.enrichGameEndWithRankUpdate(gameId, bobSeat, endBob);

        assertEquals(1, endAlice1.getGameEnd().getRunUpdate().getWins());
        assertEquals(0, endAlice1.getGameEnd().getRunUpdate().getLosses());
        assertFalse(endAlice1.getGameEnd().getRunUpdate().getInMatch());
        assertEquals(0, endBob.getGameEnd().getRunUpdate().getWins());
        assertEquals(1, endBob.getGameEnd().getRunUpdate().getLosses());

        // Now concede + removeGame fires again -> MUST NOT double-count W/L!
        server.concede(gameId, bobSeat).get(5, TimeUnit.SECONDS);
        waitUntil(() -> !server.games.containsKey(gameId), 3000L);

        // Even an explicit stale repository callback for the same matchId is idempotent!
        persistence.runs().recordMatchOutcome(alice.record.sessionId, runA.runId, gameId, true, fakeClock.get());

        TournamentRunRecord finalA = persistence.runs().findById(alice.record.sessionId, runA.runId).orElseThrow(AssertionError::new);
        TournamentRunRecord finalB = persistence.runs().findById(bob.record.sessionId, runB.runId).orElseThrow(AssertionError::new);
        assertEquals(1, finalA.wins);
        assertEquals(0, finalA.losses);
        assertEquals(Collections.singletonList(gameId.toString()), finalA.matchIds);
        assertEquals(0, finalB.wins);
        assertEquals(1, finalB.losses);
        assertEquals(Collections.singletonList(gameId.toString()), finalB.matchIds);
    }

    @Test
    public void runAutoTerminatesAtSevenWinsTrophyAndAllowsStartingNewRun() throws Exception {
        RecordingGeneralEndpoint epA = new RecordingGeneralEndpoint();
        RecordingGeneralEndpoint epB = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", epA);
        SessionRegistry.IssuedSession bob = registerPlayer("Bob", epB);

        TournamentRunRecord runA = server.startConstructedRun(alice.record.sessionId, alice.record.displayName, legal45CardDeck());
        // Seed Alice at 6W-1L through persisted match outcomes
        for (int i = 0; i < 6; i++) {
            persistence.runs().recordMatchOutcome(alice.record.sessionId, runA.runId, UUID.randomUUID(), true, fakeClock.addAndGet(1000L));
        }
        persistence.runs().recordMatchOutcome(alice.record.sessionId, runA.runId, UUID.randomUUID(), false, fakeClock.addAndGet(1000L));
        TournamentRunRecord at61 = persistence.runs().findById(alice.record.sessionId, runA.runId).orElseThrow(AssertionError::new);
        assertEquals(6, at61.wins);
        assertEquals(1, at61.losses);
        assertEquals(TournamentRunRecord.Status.ACTIVE, at61.status);

        // Bob enters at 5W-0L (same +5 differential!)
        TournamentRunRecord runB = server.startConstructedRun(bob.record.sessionId, bob.record.displayName, legal45CardDeck());
        for (int i = 0; i < 5; i++) {
            persistence.runs().recordMatchOutcome(bob.record.sessionId, runB.runId, UUID.randomUUID(), true, fakeClock.addAndGet(1000L));
        }

        assertTrue(server.queueRunMatch(alice.record.sessionId, alice.record.displayName, runA.runId));
        assertTrue(server.queueRunMatch(bob.record.sessionId, bob.record.displayName, runB.runId));
        assertEquals(1, server.games.size());
        UUID gameId = server.games.keySet().iterator().next();
        UUID bobSeat = seatForSession(server.gameMetadata.get(gameId), bob.record.sessionId);

        server.concede(gameId, bobSeat).get(5, TimeUnit.SECONDS);
        waitUntil(() -> !server.games.containsKey(gameId), 3000L);

        TournamentRunRecord trophy = persistence.runs().findById(alice.record.sessionId, runA.runId).orElseThrow(AssertionError::new);
        assertEquals(7, trophy.wins);
        assertEquals(1, trophy.losses);
        assertEquals(TournamentRunRecord.Status.COMPLETED_TROPHY, trophy.status);
        assertTrue(trophy.completedAtEpochMs > 0L);

        // Cannot re-queue or resign a completed trophy run
        assertFalse(server.queueRunMatch(alice.record.sessionId, alice.record.displayName, runA.runId));
        assertNull(server.resignRun(alice.record.sessionId, alice.record.displayName, runA.runId));

        // Player can now start a brand-new Constructed run!
        TournamentRunRecord fresh = server.startConstructedRun(alice.record.sessionId, alice.record.displayName, alternateLegal45CardDeck());
        assertNotNull(fresh);
        assertNotEquals(runA.runId, fresh.runId);
    }

    @Test
    public void runAutoTerminatesAtThreeLossesEliminatedAndIgnoresStaleCallbacks() throws Exception {
        RecordingGeneralEndpoint epA = new RecordingGeneralEndpoint();
        RecordingGeneralEndpoint epB = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", epA);
        SessionRegistry.IssuedSession bob = registerPlayer("Bob", epB);

        TournamentRunRecord runA = server.startConstructedRun(alice.record.sessionId, alice.record.displayName, legal45CardDeck());
        TournamentRunRecord runB = server.startConstructedRun(bob.record.sessionId, bob.record.displayName, legal45CardDeck());
        // Seed both at 0W-2L (same -2 differential)
        persistence.runs().recordMatchOutcome(alice.record.sessionId, runA.runId, UUID.randomUUID(), false, fakeClock.addAndGet(1000L));
        persistence.runs().recordMatchOutcome(alice.record.sessionId, runA.runId, UUID.randomUUID(), false, fakeClock.addAndGet(1000L));
        persistence.runs().recordMatchOutcome(bob.record.sessionId, runB.runId, UUID.randomUUID(), false, fakeClock.addAndGet(1000L));
        persistence.runs().recordMatchOutcome(bob.record.sessionId, runB.runId, UUID.randomUUID(), false, fakeClock.addAndGet(1000L));

        assertTrue(server.queueRunMatch(alice.record.sessionId, alice.record.displayName, runA.runId));
        assertTrue(server.queueRunMatch(bob.record.sessionId, bob.record.displayName, runB.runId));
        UUID gameId = server.games.keySet().iterator().next();
        UUID aliceSeat = seatForSession(server.gameMetadata.get(gameId), alice.record.sessionId);

        server.concede(gameId, aliceSeat).get(5, TimeUnit.SECONDS);
        waitUntil(() -> !server.games.containsKey(gameId), 3000L);

        TournamentRunRecord eliminated = persistence.runs().findById(alice.record.sessionId, runA.runId).orElseThrow(AssertionError::new);
        assertEquals(0, eliminated.wins);
        assertEquals(3, eliminated.losses);
        assertEquals(TournamentRunRecord.Status.ELIMINATED, eliminated.status);

        // Stale callback with a brand new matchId MUST be ignored on terminal run
        persistence.runs().recordMatchOutcome(alice.record.sessionId, runA.runId, UUID.randomUUID(), true, fakeClock.addAndGet(1000L));
        TournamentRunRecord unchanged = persistence.runs().findById(alice.record.sessionId, runA.runId).orElseThrow(AssertionError::new);
        assertEquals(0, unchanged.wins);
        assertEquals(3, unchanged.losses);
        assertEquals(TournamentRunRecord.Status.ELIMINATED, unchanged.status);
    }

    @Test
    public void earlyResignDequeuesAndBlocksResignDuringActiveMatch() throws Exception {
        RecordingGeneralEndpoint epA = new RecordingGeneralEndpoint();
        RecordingGeneralEndpoint epB = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", epA);
        SessionRegistry.IssuedSession bob = registerPlayer("Bob", epB);

        // 1. Queued run can be resigned -> dequeues immediately and marks RESIGNED
        TournamentRunRecord run1 = server.startConstructedRun(alice.record.sessionId, alice.record.displayName, legal45CardDeck());
        assertTrue(server.queueRunMatch(alice.record.sessionId, alice.record.displayName, run1.runId));
        assertEquals(1, server.getConstructedRunMatchmaker().size());

        TournamentRunRecord resigned = server.resignRun(alice.record.sessionId, alice.record.displayName, run1.runId);
        assertNotNull(resigned);
        assertEquals(TournamentRunRecord.Status.RESIGNED, resigned.status);
        assertEquals(0, server.getConstructedRunMatchmaker().size());

        // 2. Active in-match run CANNOT be resigned mid-match
        TournamentRunRecord run2 = server.startConstructedRun(alice.record.sessionId, alice.record.displayName, legal45CardDeck());
        TournamentRunRecord runB = server.startConstructedRun(bob.record.sessionId, bob.record.displayName, legal45CardDeck());
        assertTrue(server.queueRunMatch(alice.record.sessionId, alice.record.displayName, run2.runId));
        assertTrue(server.queueRunMatch(bob.record.sessionId, bob.record.displayName, runB.runId));
        assertEquals(1, server.games.size());

        assertNull("Resigning mid-match must be rejected",
                server.resignRun(alice.record.sessionId, alice.record.displayName, run2.runId));
        assertTrue(epA.last().getRunStateUpdate().getRejected());
    }

    // ── 5. Logout, Reconnect & Server Restart Persistence Resume ─────────────

    @Test
    public void logoutReconnectAndServerRestartResumePersistedRuns() {
        RecordingGeneralEndpoint ep1 = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", ep1);
        TournamentRunRecord cRun = server.startConstructedRun(alice.record.sessionId, alice.record.displayName, legal45CardDeck());
        Draft draft = completeAiDraftForSession(alice);
        String[] pool = draft.getDecklist(alice.record.displayName);
        TournamentRunRecord dRun = server.startDraftRun(alice.record.sessionId, alice.record.displayName, draft.getId(), trimPoolToSize(pool, 33));
        persistence.runs().recordMatchOutcome(alice.record.sessionId, cRun.runId, UUID.randomUUID(), true, fakeClock.addAndGet(1000L));
        persistence.runs().recordMatchOutcome(alice.record.sessionId, cRun.runId, UUID.randomUUID(), true, fakeClock.addAndGet(1000L));
        persistence.runs().recordMatchOutcome(alice.record.sessionId, dRun.runId, UUID.randomUUID(), false, fakeClock.addAndGet(1000L));

        // Shut down GameServer #1 completely and spin up GameServer #2 on the same PersistenceProvider!
        server.shutdown(2000L);
        server = new GameServer(fakeClock.get(),
                PersistenceConfig.fromSources(Collections.emptyMap(), new Properties()),
                persistence);
        server.setClockMillis(fakeClock::get);
        GeneralEndpoint.gameServer = server;

        // Reconnect using persisted sessionToken
        SessionRegistry.SessionRecord resumedSession = server.getSessionRegistry().authenticateToken(alice.rawToken);
        assertNotNull("Session must hydrate across restart", resumedSession);
        RecordingGeneralEndpoint ep2 = new RecordingGeneralEndpoint();
        server.addAuthenticatedConnection(resumedSession, alice.rawToken, ep2);

        ServerMessage loginMsg = ep2.last();
        assertTrue(loginMsg.hasLoginResponse());
        assertEquals(2, loginMsg.getLoginResponse().getActiveRunsCount());

        // Also query GetActiveRuns explicitly
        server.sendActiveRuns(resumedSession.sessionId, resumedSession.displayName);
        ServerMessage activeResp = ep2.last();
        assertTrue(activeResp.hasActiveRunsResponse());
        assertEquals(2, activeResp.getActiveRunsResponse().getActiveRunsCount());

        Map<String, Types.RunStateP> byId = new HashMap<>();
        for (Types.RunStateP r : activeResp.getActiveRunsResponse().getActiveRunsList()) {
            byId.put(r.getRunId(), r);
        }
        assertEquals(2, byId.get(cRun.runId.toString()).getWins());
        assertEquals(0, byId.get(cRun.runId.toString()).getLosses());
        assertTrue(byId.get(cRun.runId.toString()).getDeckLocked());
        assertEquals(0, byId.get(dRun.runId.toString()).getWins());
        assertEquals(1, byId.get(dRun.runId.toString()).getLosses());
        assertFalse(byId.get(dRun.runId.toString()).getDeckLocked());
        assertEquals(40, totalCards(byId.get(dRun.runId.toString()).getDraftPoolList()));
        assertEquals(33, totalCards(byId.get(dRun.runId.toString()).getActiveDeckList()));
    }

    @Test
    public void profileDisconnectDequeuesRunWithoutEndingActiveRun() {
        RecordingGeneralEndpoint ep = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", ep);
        TournamentRunRecord run = server.startConstructedRun(alice.record.sessionId, alice.record.displayName, legal45CardDeck());

        assertTrue(server.queueRunMatch(alice.record.sessionId, alice.record.displayName, run.runId));
        assertEquals(1, server.getConstructedRunMatchmaker().size());

        server.removeAuthenticatedConnection(alice.record.sessionId, ep);
        assertEquals("Disconnect must immediately dequeue waiting run", 0, server.getConstructedRunMatchmaker().size());

        TournamentRunRecord persisted = persistence.runs().findById(alice.record.sessionId, run.runId).orElseThrow(AssertionError::new);
        assertEquals(TournamentRunRecord.Status.ACTIVE, persisted.status);
    }

    @Test
    public void draftRunMatchUsesUpdatedActiveDeckAfterRun1BEdit() {
        RecordingGeneralEndpoint epA = new RecordingGeneralEndpoint();
        RecordingGeneralEndpoint epB = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession alice = registerPlayer("Alice", epA);
        SessionRegistry.IssuedSession bob = registerPlayer("Bob", epB);

        Draft draftA = completeAiDraftForSession(alice);
        String[] poolA = draftA.getDecklist(alice.record.displayName);
        TournamentRunRecord runA = server.startDraftRun(
                alice.record.sessionId, alice.record.displayName, draftA.getId(), trimPoolToSize(poolA, 38));
        // Edit Draft Run deck down to 31 cards before queueing!
        TournamentRunRecord edited = server.updateDraftRunDeck(
                alice.record.sessionId, alice.record.displayName, runA.runId, trimPoolToSize(poolA, 31));
        assertNotNull(edited);

        Draft draftB = completeAiDraftForSession(bob);
        String[] poolB = draftB.getDecklist(bob.record.displayName);
        TournamentRunRecord runB = server.startDraftRun(
                bob.record.sessionId, bob.record.displayName, draftB.getId(), trimPoolToSize(poolB, 36));

        assertTrue(server.queueRunMatch(alice.record.sessionId, alice.record.displayName, runA.runId));
        assertTrue(server.queueRunMatch(bob.record.sessionId, bob.record.displayName, runB.runId));
        assertEquals(1, server.games.size());

        UUID gameId = server.games.keySet().iterator().next();
        Game game = server.games.get(gameId);
        UUID aliceSeat = seatForSession(server.gameMetadata.get(gameId), alice.record.sessionId);
        // Deck + opening hand equals total deck size (31 cards)
        Types.GameStateP aliceSnapshot = game.toGameState(aliceSeat, false).build();
        int totalAliceCards = aliceSnapshot.getPlayer().getDeckSize() + aliceSnapshot.getPlayer().getHandCount();
        assertEquals("Live Draft Run match must use the updated 31-card RUN-1B deck", 31, totalAliceCards);
    }

    // ── 6. DynamoDB Persistence Provider & Optimistic Concurrency ────────────

    @Test
    public void dynamoDbTournamentRunRepositoryCrudAtomicSettlementOptimisticRetryAndResume() {
        FakeRunDynamoDbClient fake = new FakeRunDynamoDbClient();
        PersistenceConfig cfg = PersistenceConfig.dynamoDb("test_omen_", null);
        assertEquals("test_omen_runs", cfg.runsTable());

        try (DynamoDbPersistenceProvider provider = new DynamoDbPersistenceProvider(cfg, fake.proxy(), false, fakeClock::get)) {
            TournamentRunRepository repo = provider.runs();
            UUID playerId = UUID.randomUUID();
            UUID runId = UUID.randomUUID();
            UUID draftId = UUID.randomUUID();

            List<String> pool = Arrays.asList("20;base.CinderMilitant", "20;base.ShockRaiders");
            List<String> initialDeck = Arrays.asList("16;base.CinderMilitant", "16;base.ShockRaiders");
            TournamentRunRecord created = TournamentRunRecord.newDraftRun(
                    runId, playerId, draftId, pool, initialDeck, 1_000L);
            repo.save(created);

            TournamentRunRecord loaded = repo.findById(playerId, runId).orElseThrow(AssertionError::new);
            assertEquals(TournamentRunRecord.Format.DRAFT, loaded.format);
            assertEquals(TournamentRunRecord.Status.ACTIVE, loaded.status);
            assertEquals(pool, loaded.draftPool);
            assertEquals(initialDeck, loaded.activeDeck);
            assertEquals(draftId, loaded.sourceDraftId);
            assertEquals(1, repo.listActiveByPlayer(playerId).size());

            // Inject 1 simulated ConditionalCheckFailedException to verify optimistic concurrency retry!
            fake.failNextConditionalPuts.set(1);
            UUID m1 = UUID.randomUUID();
            TournamentRunRecord afterWin = repo.recordMatchOutcome(playerId, runId, m1, true, 2_000L).orElseThrow(AssertionError::new);
            assertEquals(1, afterWin.wins);
            assertEquals(0, afterWin.losses);
            assertEquals(2, afterWin.version);

            // Idempotent duplicate matchId must not increment again
            TournamentRunRecord dup = repo.recordMatchOutcome(playerId, runId, m1, true, 2_500L).orElseThrow(AssertionError::new);
            assertEquals(1, dup.wins);
            assertEquals(2, dup.version);

            // Update Draft active deck
            List<String> editedDeck = Arrays.asList("18;base.CinderMilitant", "14;base.ShockRaiders");
            TournamentRunRecord afterEdit = repo.updateActiveDraftDeck(playerId, runId, editedDeck, 3_000L).orElseThrow(AssertionError::new);
            assertEquals(editedDeck, afterEdit.activeDeck);
            assertEquals(3, afterEdit.version);

            // Reach 7 wins -> COMPLETED_TROPHY
            for (int i = 0; i < 6; i++) {
                repo.recordMatchOutcome(playerId, runId, UUID.randomUUID(), true, 4_000L + i * 100L);
            }
            TournamentRunRecord trophy = repo.findById(playerId, runId).orElseThrow(AssertionError::new);
            assertEquals(7, trophy.wins);
            assertEquals(TournamentRunRecord.Status.COMPLETED_TROPHY, trophy.status);
            assertTrue(repo.listActiveByPlayer(playerId).isEmpty());
            assertEquals(1, repo.listByPlayer(playerId).size());

            // Second run resigned
            UUID run2Id = UUID.randomUUID();
            repo.save(TournamentRunRecord.newConstructedRun(run2Id, playerId, Arrays.asList(legal45CardDeck()), 5_000L));
            TournamentRunRecord resigned = repo.resignRun(playerId, run2Id, 6_000L).orElseThrow(AssertionError::new);
            assertEquals(TournamentRunRecord.Status.RESIGNED, resigned.status);
            assertEquals(2, repo.listByPlayer(playerId).size());
        }
    }

    // ── 7. GeneralEndpoint Wire Dispatch & Security Bounds ───────────────────

    @Test
    public void generalEndpointDispatchesRunProtocolMessagesAndRejectsMalformedInput() throws Exception {
        AtomicBoolean closed = new AtomicBoolean(false);
        AtomicReference<CloseReason> closeReason = new AtomicReference<>();
        List<byte[]> outboundFrames = Collections.synchronizedList(new ArrayList<>());
        Session wsSession = createFakeWsSession(closed, closeReason, outboundFrames);

        GeneralEndpoint endpoint = new GeneralEndpoint();
        endpoint.onOpen(wsSession, "WirePlayer");

        // 1. Authenticate
        endpoint.onMessage(wsSession, ClientMessage.newBuilder()
                .setAuthenticate(ClientMessages.Authenticate.newBuilder().setDisplayName("WirePlayer"))
                .build().toByteArray());
        waitUntil(() -> !outboundFrames.isEmpty(), 3000L);
        ServerMessage login = ServerMessage.parseFrom(outboundFrames.get(0));
        assertTrue(login.hasLoginResponse());

        // 2. StartRun (CONSTRUCTED)
        ClientMessages.StartRun.Builder startReq = ClientMessages.StartRun.newBuilder()
                .setFormat(RunFormat.RUN_FORMAT_CONSTRUCTED);
        for (String line : legal45CardDeck()) startReq.addDecklist(line);
        endpoint.onMessage(wsSession, ClientMessage.newBuilder().setStartRun(startReq).build().toByteArray());
        waitUntil(() -> outboundFrames.size() >= 2, 3000L);
        ServerMessage started = ServerMessage.parseFrom(outboundFrames.get(1));
        assertTrue(started.hasRunStateUpdate());
        assertFalse(started.getRunStateUpdate().getRejected());
        String runId = started.getRunStateUpdate().getRun().getRunId();
        assertFalse(runId.isEmpty());

        // 3. GetActiveRuns
        endpoint.onMessage(wsSession, ClientMessage.newBuilder()
                .setGetActiveRuns(ClientMessages.GetActiveRuns.newBuilder()).build().toByteArray());
        waitUntil(() -> outboundFrames.size() >= 3, 3000L);
        ServerMessage active = ServerMessage.parseFrom(outboundFrames.get(2));
        assertTrue(active.hasActiveRunsResponse());
        assertEquals(1, active.getActiveRunsResponse().getActiveRunsCount());

        // 4. QueueRunMatch -> CancelRunQueue -> ResignRun
        endpoint.onMessage(wsSession, ClientMessage.newBuilder()
                .setQueueRunMatch(ClientMessages.QueueRunMatch.newBuilder().setRunId(runId)).build().toByteArray());
        waitUntil(() -> outboundFrames.size() >= 4, 3000L);
        assertTrue(ServerMessage.parseFrom(outboundFrames.get(3)).getRunStateUpdate().getRun().getInQueue());

        endpoint.onMessage(wsSession, ClientMessage.newBuilder()
                .setCancelRunQueue(ClientMessages.CancelRunQueue.newBuilder().setRunId(runId)).build().toByteArray());
        waitUntil(() -> outboundFrames.size() >= 5, 3000L);
        assertFalse(ServerMessage.parseFrom(outboundFrames.get(4)).getRunStateUpdate().getRun().getInQueue());

        endpoint.onMessage(wsSession, ClientMessage.newBuilder()
                .setResignRun(ClientMessages.ResignRun.newBuilder().setRunId(runId)).build().toByteArray());
        waitUntil(() -> outboundFrames.size() >= 6, 3000L);
        assertEquals(RunStatus.RUN_STATUS_RESIGNED, ServerMessage.parseFrom(outboundFrames.get(5)).getRunStateUpdate().getRun().getStatus());

        // 5. Malformed runId closes with VIOLATED_POLICY
        endpoint.onMessage(wsSession, ClientMessage.newBuilder()
                .setQueueRunMatch(ClientMessages.QueueRunMatch.newBuilder().setRunId("not-a-uuid")).build().toByteArray());
        assertTrue(closed.get());
        assertEquals(CloseReason.CloseCodes.VIOLATED_POLICY, closeReason.get().getCloseCode());
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private static RunMatchmakingQueue.RunQueueEntry entry(String user, int w, int l, long ts) {
        return new RunMatchmakingQueue.RunQueueEntry(
                UUID.randomUUID(), user, UUID.randomUUID(),
                TournamentRunRecord.Format.CONSTRUCTED, w, l, legal45CardDeck(), ts);
    }

    private static RunMatchmakingQueue.RunQueueEntry entryDraft(String user, int w, int l, long ts) {
        return new RunMatchmakingQueue.RunQueueEntry(
                UUID.randomUUID(), user, UUID.randomUUID(),
                TournamentRunRecord.Format.DRAFT, w, l, new String[]{"30;base.CinderMilitant"}, ts);
    }

    private static UUID seatForSession(GameServer.GameMetadata meta, UUID sessionId) {
        for (Map.Entry<UUID, UUID> e : meta.seatOwners.entrySet()) {
            if (sessionId.equals(e.getValue())) {
                return e.getKey();
            }
        }
        throw new AssertionError("No seat found for session " + sessionId);
    }

    private static void waitUntil(java.util.function.BooleanSupplier cond, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (cond.getAsBoolean()) return;
            Thread.sleep(15L);
        }
    }

    private static Session createFakeWsSession(AtomicBoolean closed,
                                               AtomicReference<CloseReason> closeReason,
                                               List<byte[]> outboundFrames) {
        RemoteEndpoint.Basic basic = (RemoteEndpoint.Basic) Proxy.newProxyInstance(
                RemoteEndpoint.Basic.class.getClassLoader(),
                new Class<?>[]{RemoteEndpoint.Basic.class},
                (p, m, a) -> {
                    if ("sendBinary".equals(m.getName()) && a != null && a.length == 1 && a[0] instanceof java.nio.ByteBuffer) {
                        java.nio.ByteBuffer buf = ((java.nio.ByteBuffer) a[0]).duplicate();
                        byte[] bytes = new byte[buf.remaining()];
                        buf.get(bytes);
                        outboundFrames.add(bytes);
                    }
                    return null;
                });
        RemoteEndpoint.Async async = (RemoteEndpoint.Async) Proxy.newProxyInstance(
                RemoteEndpoint.Async.class.getClassLoader(),
                new Class<?>[]{RemoteEndpoint.Async.class},
                (p, m, a) -> null);
        return (Session) Proxy.newProxyInstance(
                Session.class.getClassLoader(),
                new Class<?>[]{Session.class},
                (p, m, a) -> {
                    switch (m.getName()) {
                        case "isOpen":
                            return !closed.get();
                        case "close":
                            closed.set(true);
                            if (a != null && a.length == 1 && a[0] instanceof CloseReason) {
                                closeReason.set((CloseReason) a[0]);
                            }
                            return null;
                        case "getBasicRemote":
                            return basic;
                        case "getAsyncRemote":
                            return async;
                        default:
                            if (m.getReturnType() == boolean.class) return false;
                            if (m.getReturnType() == int.class) return 0;
                            if (m.getReturnType() == long.class) return 0L;
                            return null;
                    }
                });
    }

    private static final class FakeRunDynamoDbClient {
        final Map<String, Map<String, Map<String, AttributeValue>>> tables = new ConcurrentHashMap<>();
        final AtomicInteger failNextConditionalPuts = new AtomicInteger(0);

        DynamoDbClient proxy() {
            return (DynamoDbClient) Proxy.newProxyInstance(
                    DynamoDbClient.class.getClassLoader(),
                    new Class<?>[]{DynamoDbClient.class},
                    (p, method, args) -> {
                        switch (method.getName()) {
                            case "putItem":
                                return handlePutItem((PutItemRequest) args[0]);
                            case "getItem":
                                return handleGetItem((GetItemRequest) args[0]);
                            case "query":
                                return handleQuery((QueryRequest) args[0]);
                            case "close":
                                return null;
                            case "serviceName":
                                return "dynamodb";
                            default:
                                throw new UnsupportedOperationException("Unexpected call: " + method.getName());
                        }
                    });
        }

        private PutItemResponse handlePutItem(PutItemRequest req) {
            Map<String, Map<String, AttributeValue>> table = tables.computeIfAbsent(req.tableName(), k -> new ConcurrentHashMap<>());
            String ck = key(req.item());
            if (req.conditionExpression() != null && !req.conditionExpression().isEmpty()) {
                if (failNextConditionalPuts.getAndDecrement() > 0) {
                    throw ConditionalCheckFailedException.builder().message("Simulated version conflict").build();
                }
                Map<String, AttributeValue> existing = table.get(ck);
                String expectedVer = req.expressionAttributeValues().get(":expectedVersion").n();
                String actualVer = existing != null && existing.containsKey("version") ? existing.get("version").n() : "";
                if (!expectedVer.equals(actualVer)) {
                    throw ConditionalCheckFailedException.builder().message("Version mismatch").build();
                }
            }
            table.put(ck, new HashMap<>(req.item()));
            return PutItemResponse.builder().build();
        }

        private GetItemResponse handleGetItem(GetItemRequest req) {
            Map<String, Map<String, AttributeValue>> table = tables.getOrDefault(req.tableName(), Collections.emptyMap());
            Map<String, AttributeValue> found = table.get(key(req.key()));
            return found == null ? GetItemResponse.builder().build()
                    : GetItemResponse.builder().item(new HashMap<>(found)).build();
        }

        private QueryResponse handleQuery(QueryRequest req) {
            Map<String, Map<String, AttributeValue>> table = tables.getOrDefault(req.tableName(), Collections.emptyMap());
            String pid = req.expressionAttributeValues().get(":pid").s();
            List<Map<String, AttributeValue>> matched = new ArrayList<>();
            for (Map<String, AttributeValue> item : table.values()) {
                if (item.containsKey("playerId") && pid.equals(item.get("playerId").s())) {
                    matched.add(new HashMap<>(item));
                }
            }
            matched.sort(Comparator.comparing(it -> it.get("runId").s()));
            return QueryResponse.builder().items(matched).build();
        }

        private static String key(Map<String, AttributeValue> map) {
            return map.get("playerId").s() + "|" + map.get("runId").s();
        }
    }
}
