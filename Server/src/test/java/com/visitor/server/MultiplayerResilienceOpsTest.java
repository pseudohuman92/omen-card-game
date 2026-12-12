package com.visitor.server;

import com.visitor.game.Draft;
import com.visitor.game.parts.Game;
import com.visitor.persistence.InMemoryPersistenceProvider;
import com.visitor.persistence.PersistenceConfig;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.ServerMessages;
import com.visitor.protocol.ServerMessages.ServerMessage;
import com.visitor.protocol.Types;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.websocket.EncodeException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.*;

/**
 * Consolidated regressions for OMEN-OPS-001:
 * 1. Mid-Draft & Mid-Bo3 typed reconnect + 60s Draft reconnect grace.
 * 2. 90s PvP match/sideboard disconnect-forfeit grace & deterministic Draft pick timers (45s->15s, MatchRng).
 * 3. Per-IP connection rate limits, queue-dodge cooldowns, explicit Logout revocation,
 *    optional registered accounts (PBKDF2), display-name edit, and multi-device login.
 * 4. Scheduled hygiene sweep (sessions, drafts, tutorials, completedBo3Series TTL) & rich /health metrics.
 */
public class MultiplayerResilienceOpsTest {

    private GameServer server;
    private AtomicLong fakeClock;

    private static final class CaptureProfileEndpoint extends GeneralEndpoint {
        final List<ServerMessage> sent = new CopyOnWriteArrayList<>();

        @Override
        public void send(ServerMessage message) throws IOException, EncodeException {
            sent.add(message);
        }

        @Override
        public void closeForShutdown() {
        }

        @Override
        public void closeReplaced() {
        }

        ServerMessages.LoginResponse lastLogin() {
            for (int i = sent.size() - 1; i >= 0; i--) {
                if (sent.get(i).hasLoginResponse()) {
                    return sent.get(i).getLoginResponse();
                }
            }
            return null;
        }
    }

    private static final class CaptureGameEndpoint implements GameEndpointInterface {
        final List<ServerGameMessage> sent = new CopyOnWriteArrayList<>();
        volatile CountDownLatch gameEndLatch;
        volatile CountDownLatch connectionStatusLatch;

        @Override
        public void send(ServerGameMessage.Builder message, UUID targetId) {
            ServerGameMessage built = message.build();
            sent.add(built);
            if (built.hasGameEnd() && gameEndLatch != null) {
                gameEndLatch.countDown();
            }
            if (built.hasConnectionStatusUpdate() && connectionStatusLatch != null) {
                connectionStatusLatch.countDown();
            }
        }

        @Override
        public void resendLastMessage(UUID targetId) {
        }

        @Override
        public void close() {
        }

        @Override
        public void closeImmediately() {
        }

        @Override
        public void closeUnauthorized() {
        }

        @Override
        public void closeReplaced() {
        }
    }

    private static final class CaptureDraftEndpoint extends DraftEndpoint {
        final List<ServerGameMessage> sent = new CopyOnWriteArrayList<>();
        volatile CountDownLatch pickLatch;

        @Override
        public void send(ServerGameMessage.Builder builder) {
            ServerGameMessage built = builder.build();
            sent.add(built);
            if (built.hasPickCard() && pickLatch != null) {
                pickLatch.countDown();
            }
        }

        @Override
        public void close() {
        }

        @Override
        public void closeForShutdown() {
        }

        @Override
        public void closeReplaced() {
        }

        @Override
        public void resendLastMessage() {
        }
    }

    private static String[] legalDeck() {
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
        server = new GameServer(fakeClock.get(), null,
                new InMemoryPersistenceProvider(fakeClock::get));
        server.setClockMillis(fakeClock::get);
    }

    @After
    public void tearDown() {
        if (server != null) {
            server.shutdown(2_000L);
        }
    }

    @Test
    public void midDraftReconnectRestoresTypedLoginResponseWithinGraceAndEvictsAfterGrace() throws Exception {
        server.setDraftReconnectGraceMillis(300L);
        CaptureProfileEndpoint alice = new CaptureProfileEndpoint();
        SessionRegistry.IssuedSession aliceSess = server.getSessionRegistry().createGuestSession("Alice");
        server.addAuthenticatedConnection(aliceSess.record, aliceSess.rawToken, alice);

        server.joinQueue(aliceSess.record.sessionId, "Alice", Types.GameType.AI_DRAFT,
                new String[0], new String[0], null, "");
        assertEquals(1, server.drafts.size());
        Draft draft = server.drafts.values().iterator().next();
        UUID seatId = draft.getHumanPlayerId("Alice");
        assertNotNull(seatId);

        // Transient profile drop must NOT evict immediately during 60s (300ms test) grace window.
        server.removeAuthenticatedConnection(aliceSess.record.sessionId, alice);
        assertTrue("Draft must survive transient drop within grace window", server.drafts.containsKey(draft.getId()));
        assertFalse(draft.isClosed());

        // Reconnecting profile within grace receives typed LoginResponse with draft ID & AI_DRAFT game_type.
        CaptureProfileEndpoint aliceReconnect = new CaptureProfileEndpoint();
        server.addAuthenticatedConnection(aliceSess.record, aliceSess.rawToken, aliceReconnect);
        ServerMessages.LoginResponse lr = aliceReconnect.lastLogin();
        assertNotNull(lr);
        assertEquals(draft.getId().toString(), lr.getGameId());
        assertEquals(seatId.toString(), lr.getPlayerId());
        assertEquals(Types.GameType.AI_DRAFT, lr.getGameType());

        // Dropping again and waiting past grace evicts the abandoned draft cleanly.
        server.removeAuthenticatedConnection(aliceSess.record.sessionId, aliceReconnect);
        long deadline = System.currentTimeMillis() + 2_000L;
        while (server.drafts.containsKey(draft.getId()) && System.currentTimeMillis() < deadline) {
            Thread.sleep(25L);
        }
        assertFalse("Draft should evict once reconnect grace expires", server.drafts.containsKey(draft.getId()));
        assertTrue(draft.isClosed());
    }

    @Test
    public void midBo3ReconnectReturnsTypedSeriesAndAiMetadataInLoginResponse() {
        CaptureProfileEndpoint alice = new CaptureProfileEndpoint();
        SessionRegistry.IssuedSession aliceSess = server.getSessionRegistry().createGuestSession("Alice");
        server.addAuthenticatedConnection(aliceSess.record, aliceSess.rawToken, alice);

        server.joinQueue(aliceSess.record.sessionId, "Alice", Types.GameType.AI_BO3_CONSTRUCTED,
                legalDeck(), new String[0], legalDeck(), new String[0], null, "");
        assertEquals(1, server.bo3Series.size());
        UUID seriesId = server.bo3Series.keySet().iterator().next();
        Bo3Series series = server.bo3Series.get(seriesId);

        CaptureProfileEndpoint reconnected = new CaptureProfileEndpoint();
        server.addAuthenticatedConnection(aliceSess.record, aliceSess.rawToken, reconnected);
        ServerMessages.LoginResponse lr = reconnected.lastLogin();
        assertNotNull(lr);
        assertEquals(seriesId.toString(), lr.getGameId());
        assertEquals(seriesId.toString(), lr.getSeriesId());
        assertEquals(Types.GameType.AI_BO3_CONSTRUCTED, lr.getGameType());
        assertEquals(series.getAiSeatId().toString(), lr.getAiId());
    }

    @Test
    public void pvpDisconnectGraceNotifiesOpponentCancelsOnReconnectAndForfeitsOnExpiry() throws Exception {
        server.setPvpDisconnectGraceMillis(250L);
        CaptureProfileEndpoint p1Profile = new CaptureProfileEndpoint();
        CaptureProfileEndpoint p2Profile = new CaptureProfileEndpoint();
        SessionRegistry.IssuedSession s1 = server.getSessionRegistry().createGuestSession("P1");
        SessionRegistry.IssuedSession s2 = server.getSessionRegistry().createGuestSession("P2");
        server.addAuthenticatedConnection(s1.record, s1.rawToken, p1Profile);
        server.addAuthenticatedConnection(s2.record, s2.rawToken, p2Profile);

        server.joinQueue(s1.record.sessionId, "P1", Types.GameType.BO1_CONSTRUCTED,
                legalDeck(), new String[0], null, "");
        server.joinQueue(s2.record.sessionId, "P2", Types.GameType.BO1_CONSTRUCTED,
                legalDeck(), new String[0], null, "");
        assertEquals(1, server.games.size());
        Game game = server.games.values().iterator().next();
        UUID matchId = game.getId();
        GameServer.GameMetadata meta = server.gameMetadata.get(matchId);
        UUID p1Seat = null;
        UUID p2Seat = null;
        for (java.util.Map.Entry<UUID, UUID> e : meta.seatOwners.entrySet()) {
            if (s1.record.sessionId.equals(e.getValue())) p1Seat = e.getKey();
            if (s2.record.sessionId.equals(e.getValue())) p2Seat = e.getKey();
        }
        assertNotNull(p1Seat);
        assertNotNull(p2Seat);

        CaptureGameEndpoint ep1 = new CaptureGameEndpoint();
        CaptureGameEndpoint ep2 = new CaptureGameEndpoint();
        server.addAuthenticatedGameConnection(matchId, p1Seat, s1.record.sessionId, ep1).get(2, TimeUnit.SECONDS);
        server.addAuthenticatedGameConnection(matchId, p2Seat, s2.record.sessionId, ep2).get(2, TimeUnit.SECONDS);

        // 1. P1 drops -> P2 receives ConnectionStatusUpdate(disconnected=true).
        ep2.connectionStatusLatch = new CountDownLatch(1);
        server.removeGameConnection(matchId, p1Seat, ep1).get(2, TimeUnit.SECONDS);
        assertTrue("Opponent must be notified of disconnect", ep2.connectionStatusLatch.await(2, TimeUnit.SECONDS));
        ServerGameMessages.ConnectionStatusUpdate disc = ep2.sent.stream()
                .filter(ServerGameMessage::hasConnectionStatusUpdate)
                .map(ServerGameMessage::getConnectionStatusUpdate)
                .reduce((a, b) -> b).orElse(null);
        assertNotNull(disc);
        assertTrue(disc.getDisconnected());
        assertEquals(p1Seat.toString(), disc.getPlayerId());

        // 2. P1 reconnects before expiry -> timer cancels, P2 receives disconnected=false, match stays alive.
        ep2.connectionStatusLatch = new CountDownLatch(1);
        CaptureGameEndpoint ep1Re = new CaptureGameEndpoint();
        server.addAuthenticatedGameConnection(matchId, p1Seat, s1.record.sessionId, ep1Re).get(2, TimeUnit.SECONDS);
        assertTrue("Opponent must be notified of reconnect", ep2.connectionStatusLatch.await(2, TimeUnit.SECONDS));
        assertFalse(game.isEnded());

        // 3. P1 drops again and stays disconnected past grace -> auto-forfeits with GAME_END_DISCONNECT + cooldown.
        ep2.gameEndLatch = new CountDownLatch(1);
        server.removeGameConnection(matchId, p1Seat, ep1Re).get(2, TimeUnit.SECONDS);
        assertTrue("Match must auto-forfeit after disconnect grace expires", ep2.gameEndLatch.await(3, TimeUnit.SECONDS));
        ServerGameMessages.GameEnd endMsg = ep2.sent.stream()
                .filter(ServerGameMessage::hasGameEnd)
                .map(ServerGameMessage::getGameEnd)
                .findFirst().orElse(null);
        assertNotNull(endMsg);
        assertTrue(endMsg.getWin());
        assertEquals(ServerGameMessages.GameEndReason.GAME_END_DISCONNECT, endMsg.getReason());
        assertTrue("Disconnect forfeit must impose queue cooldown",
                server.getQueueDodgeTracker().remainingCooldownMillis(s1.record.sessionId) > 0L);
    }

    @Test
    public void draftPickTimerScales45To15AndUsesDeterministicMatchRngAutoPick() throws Exception {
        assertEquals(45, Draft.computePickTimeoutSeconds(0, 0));
        assertEquals(15, Draft.computePickTimeoutSeconds(Draft.TOTAL_ROUNDS - 1, 1));
        int prev = 46;
        for (int r = 0; r < Draft.TOTAL_ROUNDS; r++) {
            for (int p = 0; p < 2; p++) {
                int sec = Draft.computePickTimeoutSeconds(r, p);
                assertTrue("Pick timeout must be monotonically non-increasing", sec <= prev);
                assertTrue(sec >= 15 && sec <= 45);
                prev = sec;
            }
        }

        // Two drafts with identical seed produce identical packs and identical deterministic MatchRng auto-picks.
        long seed = 0x5EED_C0DE_1234L;
        Draft d1 = new Draft("Human", "AI", true, com.visitor.helpers.HelperFunctions.getDefaultLegalSets(), seed);
        Draft d2 = new Draft("Human", "AI", true, com.visitor.helpers.HelperFunctions.getDefaultLegalSets(), seed);
        try {
            d1.setFixedPickTimeoutMillisForTest(80L);
            d2.setFixedPickTimeoutMillisForTest(80L);
            CaptureDraftEndpoint e1 = new CaptureDraftEndpoint();
            CaptureDraftEndpoint e2 = new CaptureDraftEndpoint();
            e1.pickLatch = new CountDownLatch(2); // initial offer + post-autopick second offer
            e2.pickLatch = new CountDownLatch(2);
            d1.addConnection(d1.getHumanPlayerId("Human"), e1);
            d2.addConnection(d2.getHumanPlayerId("Human"), e2);

            assertTrue("Draft 1 should auto-pick on timer expiry", e1.pickLatch.await(3, TimeUnit.SECONDS));
            assertTrue("Draft 2 should auto-pick on timer expiry", e2.pickLatch.await(3, TimeUnit.SECONDS));

            ServerGameMessages.PickCard firstOffer1 = e1.sent.get(0).getPickCard();
            ServerGameMessages.PickCard firstOffer2 = e2.sent.get(0).getPickCard();
            assertEquals(45, firstOffer1.getDraft().getPickTimeoutSeconds());
            assertTrue(firstOffer1.getDraft().getPickDeadlineEpochMs() > 0L);
            assertEquals(firstOffer1.getCandidatesCount(), firstOffer2.getCandidatesCount());
            for (int i = 0; i < firstOffer1.getCandidatesCount(); i++) {
                assertEquals("Same seed must deal identical pack",
                        firstOffer1.getCandidates(i).getName(), firstOffer2.getCandidates(i).getName());
            }

            ServerGameMessages.PickCard secondOffer1 = e1.sent.get(1).getPickCard();
            ServerGameMessages.PickCard secondOffer2 = e2.sent.get(1).getPickCard();
            assertTrue("Auto-picked flag must be set after timer expiry", secondOffer1.getDraft().getAutoPicked());
            assertEquals("Deterministic MatchRng auto-pick must pick identical card",
                    secondOffer1.getDraft().getDecklistList(), secondOffer2.getDraft().getDecklistList());
        } finally {
            d1.close();
            d2.close();
        }
    }

    @Test
    public void ipConnectionLimiterAndQueueDodgeCooldownEnforceAntiAbuse() {
        AtomicLong clock = new AtomicLong(10_000L);
        IpConnectionLimiter limiter = new IpConnectionLimiter(3, 60_000L, 2, clock::get);
        assertTrue(limiter.tryAcquire("203.0.113.10"));
        assertTrue(limiter.tryAcquire("203.0.113.10"));
        assertFalse("Max concurrent=2 must block 3rd simultaneous socket", limiter.tryAcquire("203.0.113.10"));
        limiter.release("203.0.113.10");
        assertTrue("3rd connection in window allowed after release", limiter.tryAcquire("203.0.113.10"));
        limiter.release("203.0.113.10");
        assertFalse("4th connection in window must be rate-limited", limiter.tryAcquire("203.0.113.10"));
        clock.addAndGet(61_000L);
        assertTrue("Window expiry restores capacity", limiter.tryAcquire("203.0.113.10"));

        // Queue dodge cooldown blocks PvP joinQueue after repeated disconnects while queued.
        CaptureProfileEndpoint ep = new CaptureProfileEndpoint();
        SessionRegistry.IssuedSession sess = server.getSessionRegistry().createGuestSession("Dodger");
        server.addAuthenticatedConnection(sess.record, sess.rawToken, ep);
        server.joinQueue(sess.record.sessionId, "Dodger", Types.GameType.P2_DRAFT, new String[0], new String[0], null, "");
        server.removeAuthenticatedConnection(sess.record.sessionId, ep);
        assertEquals(0L, server.getQueueDodgeTracker().remainingCooldownMillis(sess.record.sessionId));

        server.addAuthenticatedConnection(sess.record, sess.rawToken, ep);
        server.joinQueue(sess.record.sessionId, "Dodger", Types.GameType.P2_DRAFT, new String[0], new String[0], null, "");
        server.removeAuthenticatedConnection(sess.record.sessionId, ep);
        assertTrue("2nd queue dodge within window triggers cooldown",
                server.getQueueDodgeTracker().remainingCooldownMillis(sess.record.sessionId) > 0L);

        server.addAuthenticatedConnection(sess.record, sess.rawToken, ep);
        try {
            server.joinQueue(sess.record.sessionId, "Dodger", Types.GameType.P2_DRAFT, new String[0], new String[0], null, "");
            fail("Expected IllegalArgumentException during active queue cooldown");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("Queue cooldown"));
        }
        // AI queue remains unaffected by PvP dodge cooldown.
        server.joinQueue(sess.record.sessionId, "Dodger", Types.GameType.AI_DRAFT, new String[0], new String[0], null, "");
        assertEquals(1, server.drafts.size());
    }

    @Test
    public void registeredAccountUpgradeMultiDeviceLoginDisplayNameAndLogoutRevocation() {
        String h1 = PasswordHasher.hash("hunter222", 10_000);
        String h2 = PasswordHasher.hash("hunter222", 10_000);
        assertNotEquals("Salted PBKDF2 hashes must differ for identical passwords", h1, h2);
        assertTrue(PasswordHasher.verify("hunter222", h1));
        assertFalse(PasswordHasher.verify("wrongpass", h1));

        // 1. Guest session works zero-friction.
        CaptureProfileEndpoint dev1 = new CaptureProfileEndpoint();
        SessionRegistry.IssuedSession guest = server.getSessionRegistry().createGuestSession("GuestOne");
        server.addAuthenticatedConnection(guest.record, guest.rawToken, dev1);
        assertFalse(dev1.lastLogin().getIsRegistered());

        // 2. Weak password rejected, valid upgrade succeeds, duplicate email rejected.
        ServerMessages.AccountResponse weak = server.upgradeGuestAccount(
                guest.record.sessionId, "GuestOne", "alice@omen.gg", "short", "AlicePrime", dev1);
        assertFalse(weak.getSuccess());

        ServerMessages.AccountResponse upgraded = server.upgradeGuestAccount(
                guest.record.sessionId, "GuestOne", "Alice@Omen.GG", "StrongPass123!", "AlicePrime", dev1);
        assertTrue(upgraded.getSuccess());
        assertTrue(upgraded.getIsRegistered());
        assertEquals("alice@omen.gg", upgraded.getEmail());
        assertEquals("AlicePrime", upgraded.getDisplayName());

        SessionRegistry.IssuedSession otherGuest = server.getSessionRegistry().createGuestSession("Other");
        ServerMessages.AccountResponse dup = server.upgradeGuestAccount(
                otherGuest.record.sessionId, "Other", "alice@omen.gg", "AnotherPass123!", "Other", null);
        assertFalse("Duplicate email must be rejected", dup.getSuccess());

        // 3. Display name edit updates profile & session.
        ServerMessages.AccountResponse renamed = server.updateDisplayName(guest.record.sessionId, "ArchonAlice", dev1);
        assertTrue(renamed.getSuccess());
        assertEquals("ArchonAlice", renamed.getDisplayName());

        // 4. Multi-device login issues a second independent token for the same playerId.
        CaptureProfileEndpoint dev2 = new CaptureProfileEndpoint();
        SessionRegistry.IssuedSession device2 = server.authenticateRegisteredAccount(
                "alice@omen.gg", "StrongPass123!", dev2);
        assertNotNull(device2);
        assertEquals(guest.record.sessionId, device2.record.sessionId);
        assertNotEquals(guest.rawToken, device2.rawToken);
        assertNotNull(server.getSessionRegistry().authenticateToken(guest.rawToken));
        assertNotNull(server.getSessionRegistry().authenticateToken(device2.rawToken));

        // 5. Single-device logout revokes ONLY device 1 token; device 2 stays valid.
        server.handleLogout(guest.record.sessionId, guest.record.tokenHashHex, false, dev1);
        assertNull(server.getSessionRegistry().authenticateToken(guest.rawToken));
        assertNotNull(server.getSessionRegistry().authenticateToken(device2.rawToken));

        // 6. All-devices logout revokes device 2 as well.
        server.handleLogout(device2.record.sessionId, device2.record.tokenHashHex, true, dev2);
        assertNull(server.getSessionRegistry().authenticateToken(device2.rawToken));
    }

    @Test
    public void scheduledHygieneSweepAndExpandedHealthMetricsWorkTogether() {
        server.setDraftTtlMillis(1_000L);
        server.setCompletedBo3TtlMillis(1_000L);

        // Seed a stale draft, an active Bo3 series that forfeits into completedBo3Series, and a queued player.
        Draft staleDraft = new Draft("A", "B");
        staleDraft.touch(fakeClock.get());
        server.drafts.put(staleDraft.getId(), staleDraft);

        CaptureProfileEndpoint p1 = new CaptureProfileEndpoint();
        SessionRegistry.IssuedSession s1 = server.getSessionRegistry().createGuestSession("MetricsP1");
        server.addAuthenticatedConnection(s1.record, s1.rawToken, p1);
        server.joinQueue(s1.record.sessionId, "MetricsP1", Types.GameType.AI_BO3_CONSTRUCTED,
                legalDeck(), new String[0], legalDeck(), new String[0], null, "");
        UUID seriesId = server.bo3Series.keySet().iterator().next();

        // Check expanded /health JSON fields while active.
        String healthJson = HealthHandler.buildHealthJson(server, fakeClock.get() + 5_000L);
        assertTrue(healthJson.contains("\"bo3Series\":1"));
        assertTrue(healthJson.contains("\"activeSessions\":1"));
        assertTrue(healthJson.contains("\"queues\":{"));
        assertTrue(healthJson.contains("\"matchLogWriter\":{"));
        assertTrue(healthJson.contains("\"pending\":"));
        assertTrue(healthJson.contains("\"dropped\":"));
        assertTrue(healthJson.contains("\"failed\":"));
        assertTrue(healthJson.contains("\"jvm\":{"));
        assertTrue(healthJson.contains("\"heapUsedBytes\":"));
        assertTrue(healthJson.contains("\"threadCount\":"));

        // Forfeit Bo3 into completedBo3Series, then advance clock past TTL and run hygiene sweep.
        Bo3Series series = server.bo3Series.get(seriesId);
        assertTrue(server.forfeitBo3Series(seriesId, series.seat1.seatId, ServerGameMessages.GameEndReason.GAME_END_CONCEDE));
        assertEquals(1, server.getCompletedBo3SeriesCount());

        int evicted = server.runHygieneSweep(fakeClock.get() + 2_000L);
        assertTrue("Hygiene sweep must evict stale draft and completed Bo3 series", evicted >= 2);
        assertFalse(server.drafts.containsKey(staleDraft.getId()));
        assertEquals(0, server.getCompletedBo3SeriesCount());
    }
}
