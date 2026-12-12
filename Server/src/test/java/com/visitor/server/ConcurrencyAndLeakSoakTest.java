package com.visitor.server;

import com.visitor.game.Draft;
import com.visitor.game.MatchExecutor;
import com.visitor.persistence.InMemoryPersistenceProvider;
import com.visitor.persistence.TournamentRunRecord;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.ServerMessages;
import com.visitor.protocol.Types;
import org.junit.Test;

import javax.websocket.EncodeException;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.*;

/**
 * Multi-hundred-cycle concurrency and leak soak suite ({@code OMEN-QA-005}) covering:
 * <ul>
 *   <li>{@link MatchExecutor}</li>
 *   <li>{@link RunMatchmakingQueue}</li>
 *   <li>{@link Bo3Series} (via {@link GameServer} lifecycle + hygiene sweep)</li>
 *   <li>{@link Draft} (PvP &amp; AI draft executors + timers)</li>
 *   <li>{@link PrivateLobbyManager}</li>
 *   <li>{@link SessionRegistry}</li>
 * </ul>
 * Asserts bounded internal maps and zero leaked threads across every soak cycle.
 */
public class ConcurrencyAndLeakSoakTest {

    private static final class NoOpProfileEndpoint extends GeneralEndpoint {
        @Override
        public void send(ServerMessages.ServerMessage message) throws IOException, EncodeException {}

        @Override
        public void closeForShutdown() {}

        @Override
        public void closeReplaced() {}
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

    private static int countLiveThreadsWithPrefix(String prefix) {
        int count = 0;
        for (Thread t : Thread.getAllStackTraces().keySet()) {
            if (t != null && t.isAlive() && t.getName().startsWith(prefix)) {
                count++;
            }
        }
        return count;
    }

    private static void awaitZeroThreadsWithPrefix(String prefix, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (countLiveThreadsWithPrefix(prefix) > 0 && System.currentTimeMillis() < deadline) {
            Thread.sleep(15L);
        }
        assertEquals("Leaked live threads with prefix '" + prefix + "'", 0, countLiveThreadsWithPrefix(prefix));
    }

    @Test(timeout = 60_000)
    public void matchExecutor300CycleConcurrentSoakHasZeroLeakedThreadsAndBoundedQueues() throws Exception {
        final String prefix = "visitor-match-soak-exec-";
        ExecutorService callers = Executors.newFixedThreadPool(4);
        try {
            for (int cycle = 0; cycle < 300; cycle++) {
                MatchExecutor exec = new MatchExecutor("soak-exec-" + cycle, 16, 16);
                AtomicInteger executedActions = new AtomicInteger();
                AtomicInteger executedControls = new AtomicInteger();
                List<CompletableFuture<Void>> futures = new ArrayList<>();

                CountDownLatch startGate = new CountDownLatch(1);
                List<Future<?>> submitters = new ArrayList<>();
                for (int w = 0; w < 4; w++) {
                    final int workerIdx = w;
                    submitters.add(callers.submit(() -> {
                        try {
                            startGate.await(2, TimeUnit.SECONDS);
                        } catch (InterruptedException ignored) {
                            Thread.currentThread().interrupt();
                        }
                        for (int j = 0; j < 4; j++) {
                            if ((workerIdx + j) % 2 == 0) {
                                CompletableFuture<Void> f = exec.action(executedActions::incrementAndGet);
                                synchronized (futures) {
                                    futures.add(f);
                                }
                            } else {
                                CompletableFuture<Void> f = exec.control(executedControls::incrementAndGet);
                                synchronized (futures) {
                                    futures.add(f);
                                }
                            }
                        }
                    }));
                }
                startGate.countDown();
                for (Future<?> s : submitters) {
                    s.get(5, TimeUnit.SECONDS);
                }
                for (CompletableFuture<Void> f : futures) {
                    try {
                        f.get(5, TimeUnit.SECONDS);
                    } catch (Exception ignored) {
                        // Backpressure rejection is expected if burst exceeds bounded capacity.
                    }
                }
                assertTrue(executedActions.get() + exec.getRejectedActionCount() >= 8);
                assertTrue(executedControls.get() + exec.getRejectedControlCount() >= 8);

                exec.close();
                assertTrue("MatchExecutor must be shutdown after close", exec.isShutdown());
                long termDeadline = System.currentTimeMillis() + 1_000L;
                while (!exec.isTerminated() && System.currentTimeMillis() < termDeadline) {
                    Thread.sleep(5L);
                }
                assertTrue("MatchExecutor must terminate cleanly after close", exec.isTerminated());
                assertEquals(0, exec.getPendingActionCount());
                assertTrue("At most 1 close() wakeup sentinel may remain in controls",
                        exec.getPendingControlCount() <= 1);
            }
        } finally {
            callers.shutdownNow();
            callers.awaitTermination(3, TimeUnit.SECONDS);
        }
        awaitZeroThreadsWithPrefix(prefix, 2_000L);
    }

    @Test(timeout = 30_000)
    public void runMatchmakingQueue500CycleSoakRemainsBoundedAndLeakFree() {
        AtomicLong fakeClock = new AtomicLong(1_720_000_000_000L);
        RunMatchmakingQueue constructedQueue = new RunMatchmakingQueue(
                TournamentRunRecord.Format.CONSTRUCTED, fakeClock::get);
        RunMatchmakingQueue draftQueue = new RunMatchmakingQueue(
                TournamentRunRecord.Format.DRAFT, fakeClock::get);

        int pairedCount = 0;
        for (int cycle = 0; cycle < 500; cycle++) {
            RunMatchmakingQueue q = (cycle % 2 == 0) ? constructedQueue : draftQueue;
            TournamentRunRecord.Format fmt = q.getFormat();

            UUID s1 = UUID.randomUUID();
            UUID r1 = UUID.randomUUID();
            UUID s2 = UUID.randomUUID();
            UUID r2 = UUID.randomUUID();
            int wins = cycle % 7;
            int losses = cycle % 3;

            RunMatchmakingQueue.RunQueueEntry e1 = new RunMatchmakingQueue.RunQueueEntry(
                    s1, "RunnerA-" + cycle, r1, fmt, wins, losses, legalDeck(), fakeClock.get());
            assertNull(q.enqueueAndTryMatch(e1));
            assertEquals(1, q.size());

            // Duplicate enqueue by same session must not grow queue.
            assertNull(q.enqueueAndTryMatch(e1));
            assertEquals(1, q.size());

            if (cycle % 5 == 0) {
                // Cancel by session or run.
                if (cycle % 10 == 0) {
                    assertTrue(q.removeBySession(s1));
                } else {
                    assertTrue(q.removeByRun(r1));
                }
                assertEquals(0, q.size());
            } else {
                // Advance clock for widening window when record differentials differ.
                int oppWins = (cycle % 3 == 0) ? Math.min(6, wins + 2) : wins;
                if (oppWins != wins) {
                    fakeClock.addAndGet(RunMatchmakingQueue.EXPANSION_INTERVAL_MS * 3);
                }
                RunMatchmakingQueue.RunQueueEntry e2 = new RunMatchmakingQueue.RunQueueEntry(
                        s2, "RunnerB-" + cycle, r2, fmt, oppWins, losses, legalDeck(), fakeClock.get());
                RunMatchmakingQueue.MatchedRunPair pair = q.enqueueAndTryMatch(e2);
                assertNotNull("Expected compatible pair at cycle=" + cycle, pair);
                pairedCount++;
                assertEquals("Queue must drain to 0 after pairing", 0, q.size());
            }
            assertTrue("Queue size must stay strictly bounded", q.size() <= 1);
        }

        assertEquals(400, pairedCount);
        assertEquals(0, constructedQueue.size());
        assertEquals(0, draftQueue.size());
    }

    @Test(timeout = 60_000)
    public void bo3Series200CycleSoakKeepsServerMapsBoundedWithZeroLeakedThreads() throws Exception {
        AtomicLong fakeClock = new AtomicLong(1_730_000_000_000L);
        GameServer server = new GameServer(fakeClock.get(), null, new InMemoryPersistenceProvider(fakeClock::get));
        server.setClockMillis(fakeClock::get);
        server.setCompletedBo3TtlMillis(500L);
        server.getSessionRegistry().setSessionTtlMillis(1_000L);

        int baselineMatchThreads = countLiveThreadsWithPrefix("visitor-match-");
        try {
            NoOpProfileEndpoint ep = new NoOpProfileEndpoint();
            for (int cycle = 0; cycle < 200; cycle++) {
                SessionRegistry.IssuedSession sess = server.getSessionRegistry().createGuestSession("Bo3Soak-" + cycle);
                server.addAuthenticatedConnection(sess.record, sess.rawToken, ep);
                server.joinQueue(sess.record.sessionId, "Bo3Soak-" + cycle,
                        Types.GameType.AI_BO3_CONSTRUCTED, legalDeck(), new String[0],
                        legalDeck(), new String[0], null, "");

                assertEquals("Active Bo3 map must hold exactly 1 live series", 1, server.bo3Series.size());
                UUID seriesId = server.bo3Series.keySet().iterator().next();
                Bo3Series series = server.bo3Series.get(seriesId);
                assertNotNull(series);

                if (cycle < 10) {
                    // Exercise full Bo3 state transitions (Game 1 -> Sideboard -> Game 2 -> Revert) on first 10 cycles.
                    // In AI_BO3_CONSTRUCTED, whichever seat is AI is automatically ready once sideboarding begins.
                    Bo3Series.SeatState humanSeat = series.seat1.ai ? series.seat2 : series.seat1;
                    Bo3Series.SeatState aiSeat = series.seat1.ai ? series.seat1 : series.seat2;
                    UUID winner = (cycle % 2 == 0) ? series.seat1.seatId : series.seat2.seatId;
                    UUID loser = winner.equals(series.seat1.seatId) ? series.seat2.seatId : series.seat1.seatId;
                    assertFalse(series.recordGameOutcome(winner));
                    assertEquals(loser, series.getNextStartingPlayerId());
                    assertEquals(Types.SeriesPhase.SERIES_PHASE_SIDEBOARDING, series.getPhase());
                    assertFalse("AI seat waits for real sideboarding before ready", aiSeat.isReady());
                    Bo3Series.SubmissionResult aiSub = series.submitSideboard(
                            aiSeat.seatId, aiSeat.registeredMainDeck, aiSeat.registeredSideboard, true);
                    assertTrue("AI sideboard submit must succeed: " + aiSub.errorMessage, aiSub.accepted);
                    Bo3Series.SubmissionResult sub = series.submitSideboard(
                            humanSeat.seatId, humanSeat.registeredMainDeck, humanSeat.registeredSideboard, true);
                    assertTrue("Human sideboard submit must succeed: " + sub.errorMessage, sub.accepted);
                    assertTrue("Both AI and human submitted sideboards so bothReady must be true", sub.bothReady);
                    assertEquals(2, series.beginNextGame());
                    assertEquals(Types.SeriesPhase.SERIES_PHASE_PLAYING, series.getPhase());
                }

                assertTrue(server.forfeitBo3Series(seriesId, series.seat1.seatId,
                        ServerGameMessages.GameEndReason.GAME_END_CONCEDE));
                server.removeAuthenticatedConnection(sess.record.sessionId, ep);
                server.getSessionRegistry().invalidate(sess.record.sessionId);

                // Every 20 cycles, advance fake clock past completedBo3 TTL and sweep.
                if ((cycle + 1) % 20 == 0) {
                    fakeClock.addAndGet(2_000L);
                    int evicted = server.runHygieneSweep(fakeClock.get());
                    assertTrue("Hygiene sweep must evict completed Bo3 series", evicted >= 20);
                    assertEquals(0, server.getCompletedBo3SeriesCount());
                    assertEquals(0, server.bo3Series.size());
                    assertEquals(0, server.games.size());
                    assertEquals(0, server.gameMetadata.size());
                }
            }
            fakeClock.addAndGet(5_000L);
            server.runHygieneSweep(fakeClock.get());
            assertEquals(0, server.bo3Series.size());
            assertEquals(0, server.getCompletedBo3SeriesCount());
            assertEquals(0, server.games.size());
            assertEquals(0, server.gameMetadata.size());
            assertEquals(0, server.getSessionRegistry().size());
        } finally {
            server.shutdown(2_000L);
        }

        long deadline = System.currentTimeMillis() + 2_000L;
        while (countLiveThreadsWithPrefix("visitor-match-") > baselineMatchThreads
                && System.currentTimeMillis() < deadline) {
            Thread.sleep(15L);
        }
        assertTrue("Leaked visitor-match threads after 200 Bo3 cycles: live="
                        + countLiveThreadsWithPrefix("visitor-match-") + " baseline=" + baselineMatchThreads,
                countLiveThreadsWithPrefix("visitor-match-") <= baselineMatchThreads);
    }

    @Test(timeout = 60_000)
    public void draft200CycleSoakClosesAllExecutorsAndLeavesZeroLeakedDraftThreads() throws Exception {
        int baselineDraftThreads = countLiveThreadsWithPrefix("omen-draft-");
        List<String> sets = Arrays.asList("base", "set2");

        for (int cycle = 0; cycle < 200; cycle++) {
            boolean ai = (cycle % 2 == 0);
            Draft draft = new Draft("SoakA-" + cycle, ai ? "AI" : "SoakB-" + cycle, ai, sets, 1000L + cycle);
            try {
                UUID p1 = draft.getHumanPlayerId("SoakA-" + cycle);
                assertNotNull(p1);
                DraftEndpoint ep = new DraftEndpoint() {
                    @Override public void send(ServerGameMessages.ServerGameMessage.Builder b) {}
                    @Override public void close() {}
                    @Override public void closeForShutdown() {}
                    @Override public void closeReplaced() {}
                    @Override public void resendLastMessage() {}
                };
                draft.addConnection(p1, ep);
                draft.removeConnection(p1, ep);
            } finally {
                draft.close();
            }
            assertTrue("Draft must be marked closed", draft.isClosed());
        }

        long deadline = System.currentTimeMillis() + 2_000L;
        while (countLiveThreadsWithPrefix("omen-draft-") > baselineDraftThreads
                && System.currentTimeMillis() < deadline) {
            Thread.sleep(15L);
        }
        assertTrue("Leaked omen-draft-* threads after 200 cycles: live="
                        + countLiveThreadsWithPrefix("omen-draft-") + " baseline=" + baselineDraftThreads,
                countLiveThreadsWithPrefix("omen-draft-") <= baselineDraftThreads);
    }

    @Test(timeout = 30_000)
    public void privateLobbyManager500CycleSoakKeepsAllInternalMapsBoundedAndDrained() throws Exception {
        AtomicLong fakeClock = new AtomicLong(1_740_000_000_000L);
        PrivateLobbyManager manager = new PrivateLobbyManager(fakeClock::get);
        manager.setLobbyTtlMillis(5_000L);

        for (int cycle = 0; cycle < 500; cycle++) {
            UUID host = UUID.randomUUID();
            PrivateLobbyManager.LobbyEntry entry = manager.createLobby(
                    host, "Host-" + cycle, Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED,
                    cycle % 2 == 0, true, legalDeck(), new String[0]);
            assertNotNull(entry);
            assertEquals(6, entry.roomCode.length());

            int mode = cycle % 4;
            if (mode == 0) {
                // Cancel by host.
                assertTrue(manager.cancelLobby(entry.roomCode, host, "Host-" + cycle).isOk());
            } else if (mode == 1) {
                // Join -> consume -> register active match -> unregister active match.
                UUID guest = UUID.randomUUID();
                assertTrue(manager.inspectForJoin(entry.roomCode, guest, "Guest-" + cycle).isOk());
                assertNotNull(manager.consumeWaitingLobby(entry.roomCode));
                UUID matchId = UUID.randomUUID();
                manager.registerActiveMatch(entry.roomCode, matchId);
                assertEquals(matchId, manager.resolveActiveMatchByRoomCode(entry.roomCode));
                manager.unregisterActiveMatch(matchId);
                assertNull(manager.resolveActiveMatchByRoomCode(entry.roomCode));
            } else if (mode == 2) {
                // Private draft registration + consumption.
                assertNotNull(manager.consumeWaitingLobby(entry.roomCode));
                UUID draftId = UUID.randomUUID();
                manager.registerPrivateDraft(draftId, entry.roomCode, true, true);
                assertNotNull(manager.getPrivateDraftSettings(draftId));
                assertNotNull(manager.consumePrivateDraftSettings(draftId));
                assertNull(manager.getPrivateDraftSettings(draftId));
            } else {
                // Expire naturally via TTL.
                fakeClock.addAndGet(6_000L);
                List<PrivateLobbyManager.LobbyEntry> evicted = manager.evictExpiredLobbies();
                assertEquals(1, evicted.size());
            }
            assertEquals(0, manager.activeLobbyCount());
        }

        // Advance past the 1-hour recentlyExpiredCodes retention window and verify ALL 7 internal maps drain to 0.
        fakeClock.addAndGet(2L * 60L * 60L * 1000L);
        manager.evictExpiredLobbies();
        for (String fieldName : Arrays.asList(
                "waitingByCode", "waitingCodeByHostSession", "activeMatchByCode",
                "activeCodeByMatch", "privateDraftSettings", "activeDraftByCode", "recentlyExpiredCodes")) {
            Field f = PrivateLobbyManager.class.getDeclaredField(fieldName);
            f.setAccessible(true);
            Map<?, ?> map = (Map<?, ?>) f.get(manager);
            assertEquals("PrivateLobbyManager." + fieldName + " leaked entries", 0, map.size());
        }
    }

    @Test(timeout = 30_000)
    public void sessionRegistry600CycleConcurrentSoakKeepsTokenAndSessionMapsBounded() throws Exception {
        AtomicLong fakeClock = new AtomicLong(1_750_000_000_000L);
        SessionRegistry registry = new SessionRegistry(fakeClock::get, 10_000L, null);
        ExecutorService pool = Executors.newFixedThreadPool(6);
        try {
            List<Future<?>> tasks = new ArrayList<>();
            for (int t = 0; t < 6; t++) {
                final int threadIdx = t;
                tasks.add(pool.submit(() -> {
                    for (int i = 0; i < 100; i++) {
                        UUID playerId = UUID.randomUUID();
                        SessionRegistry.IssuedSession dev1 = registry.createSessionForPlayer(
                                playerId, "User-" + threadIdx + "-" + i);
                        SessionRegistry.IssuedSession dev2 = registry.createSessionForPlayer(
                                playerId, "User-" + threadIdx + "-" + i);

                        assertNotNull(registry.authenticateToken(dev1.rawToken));
                        assertNotNull(registry.authenticateToken(dev2.rawToken));
                        registry.updateDisplayName(playerId, "Renamed-" + i);

                        if (i % 3 == 0) {
                            assertTrue(registry.revokeToken(dev1.rawToken));
                            assertTrue(registry.revokeToken(dev2.rawToken));
                        } else if (i % 3 == 1) {
                            registry.invalidate(playerId);
                        }
                        // Remaining 1/3 left to expire naturally via evictExpired().
                    }
                }));
            }
            for (Future<?> f : tasks) {
                f.get(10, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
            pool.awaitTermination(3, TimeUnit.SECONDS);
        }

        // 1/3 of 600 players * 2 devices = ~400 unexpired tokens remain before TTL expiry.
        assertTrue("Expected unexpired sessions before TTL expiry", registry.size() > 0 && registry.size() <= 450);

        fakeClock.addAndGet(15_000L);
        int evicted = registry.evictExpired();
        assertTrue("Expected evictExpired to reclaim remaining tokens", evicted > 0);
        assertEquals("byTokenHash must drain to 0 after TTL expiry", 0, registry.size());

        Field bySessionIdField = SessionRegistry.class.getDeclaredField("bySessionId");
        bySessionIdField.setAccessible(true);
        Map<?, ?> bySessionId = (Map<?, ?>) bySessionIdField.get(registry);
        assertEquals("bySessionId must drain to 0 after TTL expiry", 0, bySessionId.size());
    }
}
