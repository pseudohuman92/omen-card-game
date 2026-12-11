package com.visitor;

import com.visitor.ai.AiMatchSimulator;
import com.visitor.ai.MatchSimulationResult;
import com.visitor.ai.SimulationConfig;
import com.visitor.ai.SimulationDeck;
import com.visitor.game.Draft;
import com.visitor.game.MatchExecutor;
import com.visitor.game.Player;
import com.visitor.game.parts.Game;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.server.GameEndpoint;
import com.visitor.server.GameServer;
import com.visitor.server.GeneralEndpoint;
import com.visitor.server.OutboundFrameSender;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.websocket.CloseReason;
import javax.websocket.RemoteEndpoint;
import javax.websocket.Session;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

/**
 * Consolidated resilience, bounded-queue backpressure, slow-client isolation, thread reclamation,
 * and controlled concurrent-match load suite for {@code OMEN-NET-001}.
 */
public class NetworkResilienceTest {

    private GameServer previousServer;
    private GameServer server;

    @Before
    public void setUp() {
        previousServer = GeneralEndpoint.gameServer;
        server = new GameServer();
        GeneralEndpoint.gameServer = server;
    }

    @After
    public void tearDown() {
        if (server != null) {
            server.shutdown(3_000L);
        }
        GeneralEndpoint.gameServer = previousServer;
    }

    private static final class TestWsSession {
        final AtomicBoolean open = new AtomicBoolean(true);
        final AtomicReference<CloseReason> closeReason = new AtomicReference<>();
        final List<byte[]> sentFrames = new CopyOnWriteArrayList<>();
        final CountDownLatch stallGate;
        final CountDownLatch stallEntered;
        final Session proxy;

        TestWsSession() {
            this(null, null);
        }

        TestWsSession(CountDownLatch stallGate, CountDownLatch stallEntered) {
            this.stallGate = stallGate;
            this.stallEntered = stallEntered;
            RemoteEndpoint.Basic basic = (RemoteEndpoint.Basic) Proxy.newProxyInstance(
                    RemoteEndpoint.Basic.class.getClassLoader(),
                    new Class<?>[]{RemoteEndpoint.Basic.class},
                    (p, method, args) -> {
                        if ("sendBinary".equals(method.getName()) && args[0] instanceof ByteBuffer) {
                            if (!open.get()) {
                                throw new IOException("Session closed");
                            }
                            if (this.stallGate != null) {
                                if (this.stallEntered != null) {
                                    this.stallEntered.countDown();
                                }
                                try {
                                    this.stallGate.await(5, TimeUnit.SECONDS);
                                } catch (InterruptedException e) {
                                    Thread.currentThread().interrupt();
                                    throw new IOException("Interrupted during stalled send", e);
                                }
                                if (!open.get()) {
                                    throw new IOException("Session closed while stalled");
                                }
                            }
                            ByteBuffer buf = ((ByteBuffer) args[0]).duplicate();
                            byte[] bytes = new byte[buf.remaining()];
                            buf.get(bytes);
                            sentFrames.add(bytes);
                        }
                        return null;
                    });
            RemoteEndpoint.Async async = (RemoteEndpoint.Async) Proxy.newProxyInstance(
                    RemoteEndpoint.Async.class.getClassLoader(),
                    new Class<?>[]{RemoteEndpoint.Async.class},
                    (p, method, args) -> null);
            this.proxy = (Session) Proxy.newProxyInstance(
                    Session.class.getClassLoader(),
                    new Class<?>[]{Session.class},
                    (p, method, args) -> {
                        switch (method.getName()) {
                            case "isOpen":
                                return open.get();
                            case "close":
                                open.set(false);
                                if (args != null && args.length == 1 && args[0] instanceof CloseReason) {
                                    closeReason.set((CloseReason) args[0]);
                                } else {
                                    closeReason.set(new CloseReason(CloseReason.CloseCodes.NORMAL_CLOSURE, ""));
                                }
                                return null;
                            case "getBasicRemote":
                                return basic;
                            case "getAsyncRemote":
                                return async;
                            default:
                                return null;
                        }
                    });
        }

        int closeCode() {
            CloseReason r = closeReason.get();
            return r == null ? -1 : r.getCloseCode().getCode();
        }
    }

    private static int countThreadsWithPrefix(String prefix) {
        int count = 0;
        for (Thread t : Thread.getAllStackTraces().keySet()) {
            if (t != null && t.isAlive() && t.getName() != null && t.getName().startsWith(prefix)) {
                count++;
            }
        }
        return count;
    }

    private static void awaitThreadCountAtMost(String prefix, int expectedMax, long timeoutMillis) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMillis;
        while (System.currentTimeMillis() < deadline && countThreadsWithPrefix(prefix) > expectedMax) {
            Thread.sleep(15);
        }
    }

    // ── 1. Bounded MatchExecutor Action & Control Queues ─────────────────────

    @Test
    public void matchExecutorEnforcesBoundedActionQueueWithoutStarvingControlLane() throws Exception {
        try (MatchExecutor executor = new MatchExecutor("net-action-bound", 4, 4)) {
            assertEquals(4, executor.getActionQueueCapacity());
            assertEquals(4, executor.getControlQueueCapacity());

            CountDownLatch entered = new CountDownLatch(1);
            CountDownLatch release = new CountDownLatch(1);
            List<Integer> order = Collections.synchronizedList(new ArrayList<>());

            CompletableFuture<Void> a1 = executor.action(() -> {
                entered.countDown();
                try {
                    release.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                order.add(1);
            });
            assertTrue("First action should start on owner thread", entered.await(2, TimeUnit.SECONDS));

            // Fill remaining 3 slots of the 4-action budget.
            CompletableFuture<Void> a2 = executor.action(() -> order.add(2));
            CompletableFuture<Void> a3 = executor.action(() -> order.add(3));
            CompletableFuture<Void> a4 = executor.action(() -> order.add(4));

            // 5th action must fail deterministically with RejectedExecutionException.
            CompletableFuture<Void> rejected = executor.action(() -> order.add(99));
            assertTrue("Overflow action must complete exceptionally immediately", rejected.isCompletedExceptionally());
            try {
                rejected.get(1, TimeUnit.SECONDS);
                fail("Expected RejectedExecutionException");
            } catch (ExecutionException e) {
                assertTrue(e.getCause() instanceof RejectedExecutionException);
                assertTrue(e.getCause().getMessage().contains("action queue full"));
            }
            assertEquals(1L, executor.getRejectedActionCount());

            // Control lane must NOT be starved by a saturated action queue.
            AtomicBoolean controlRan = new AtomicBoolean(false);
            CompletableFuture<Void> control = executor.control(() -> controlRan.set(true));
            assertFalse("Control task must be accepted even when action queue is full", control.isCompletedExceptionally());

            release.countDown();
            CompletableFuture.allOf(a1, a2, a3, a4, control).get(3, TimeUnit.SECONDS);
            assertEquals(java.util.Arrays.asList(1, 2, 3, 4), order);
            assertTrue("Control task must execute cleanly", controlRan.get());
            assertEquals(0, executor.getPendingActionCount());
        }
    }

    @Test
    public void matchExecutorEnforcesBoundedControlQueueAndWakesFastOnClose() throws Exception {
        MatchExecutor executor = new MatchExecutor("net-control-bound", 4, 3);
        try {
            CountDownLatch entered = new CountDownLatch(1);
            CountDownLatch release = new CountDownLatch(1);
            List<Integer> controlOrder = Collections.synchronizedList(new ArrayList<>());

            CompletableFuture<Void> blocker = executor.action(() -> {
                entered.countDown();
                try {
                    release.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            assertTrue(entered.await(2, TimeUnit.SECONDS));

            CompletableFuture<Void> c1 = executor.control(() -> controlOrder.add(1));
            CompletableFuture<Void> c2 = executor.control(() -> controlOrder.add(2));
            CompletableFuture<Void> c3 = executor.control(() -> controlOrder.add(3));

            CompletableFuture<Void> rejected = executor.control(() -> controlOrder.add(99));
            assertTrue("Overflow control must complete exceptionally immediately", rejected.isCompletedExceptionally());
            try {
                rejected.get(1, TimeUnit.SECONDS);
                fail("Expected RejectedExecutionException");
            } catch (ExecutionException e) {
                assertTrue(e.getCause() instanceof RejectedExecutionException);
                assertTrue(e.getCause().getMessage().contains("control queue full"));
            }
            assertEquals(1L, executor.getRejectedControlCount());

            release.countDown();
            CompletableFuture.allOf(blocker, c1, c2, c3).get(3, TimeUnit.SECONDS);
            assertEquals(java.util.Arrays.asList(1, 2, 3), controlOrder);

            // Verify close() wakes await() and terminates rapidly.
            CountDownLatch awaiting = new CountDownLatch(1);
            CompletableFuture<String> pending = new CompletableFuture<>();
            executor.action(() -> {
                awaiting.countDown();
                executor.await(pending);
            });
            assertTrue(awaiting.await(2, TimeUnit.SECONDS));

            long closeStart = System.nanoTime();
            executor.close();
            assertTrue("MatchExecutor should terminate cleanly on close",
                    executor.awaitTermination(2, TimeUnit.SECONDS));
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - closeStart);
            assertTrue("close() should wake await() promptly (elapsedMs=" + elapsedMs + ")", elapsedMs < 500L);
        } finally {
            executor.close();
        }
    }

    // ── 2. Strict FIFO Outbound Frame Ordering Under Burst Load ──────────────

    @Test
    public void outboundFrameSenderPreservesStrictFifoOrderUnderBurstLoad() throws Exception {
        TestWsSession ws = new TestWsSession();
        OutboundFrameSender sender = new OutboundFrameSender(
                ws.proxy, server.getOutboundExecutor(), 256, 4L * 1024L * 1024L, "fifo-test");

        int totalFrames = 200;
        CountDownLatch allSent = new CountDownLatch(totalFrames);
        for (int i = 0; i < totalFrames; i++) {
            byte[] payload = ByteBuffer.allocate(4).putInt(i).array();
            assertTrue("Enqueue must succeed within capacity", sender.enqueue(payload, allSent::countDown));
        }

        assertTrue("All 200 burst frames should drain within 3s", allSent.await(3, TimeUnit.SECONDS));
        assertEquals(totalFrames, ws.sentFrames.size());
        assertEquals(totalFrames, sender.getEnqueuedFrameCount());
        assertEquals(totalFrames, sender.getSentFrameCount());
        assertEquals(0, sender.getQueuedFrameCount());
        assertEquals(0L, sender.getOverflowDisconnectCount());

        for (int i = 0; i < totalFrames; i++) {
            int seq = ByteBuffer.wrap(ws.sentFrames.get(i)).getInt();
            assertEquals("Outbound frames must preserve strict FIFO order at index " + i, i, seq);
        }
    }

    // ── 3. Slow-Client Isolation & Overflow Disconnect ───────────────────────

    @Test
    public void slowClientCannotBlockMatchExecutorOrHealthyOpponentAndDisconnectsOnOverflow() throws Exception {
        CountDownLatch slowStallGate = new CountDownLatch(1);
        CountDownLatch slowStallEntered = new CountDownLatch(1);
        TestWsSession slowWs = new TestWsSession(slowStallGate, slowStallEntered);
        TestWsSession fastWs = new TestWsSession();

        OutboundFrameSender slowSender = new OutboundFrameSender(
                slowWs.proxy, server.getOutboundExecutor(), 6, 1024L * 1024L, "slow-client");
        OutboundFrameSender fastSender = new OutboundFrameSender(
                fastWs.proxy, server.getOutboundExecutor(), 64, 1024L * 1024L, "healthy-opponent");

        int burstCount = 20;
        CountDownLatch fastDone = new CountDownLatch(burstCount);

        try (MatchExecutor matchExecutor = new MatchExecutor("slow-isolation")) {
            // Prime frame 0 so the slow client's drain worker blocks inside sendBinary().
            assertTrue(slowSender.enqueue(ByteBuffer.allocate(4).putInt(0).array()));
            assertTrue("Slow client drain worker should enter stalled sendBinary",
                    slowStallEntered.await(2, TimeUnit.SECONDS));

            // Burst 20 frames from MatchExecutor to BOTH slow and healthy clients.
            long actionStartNanos = System.nanoTime();
            CompletableFuture<Void> matchAction = matchExecutor.action(() -> {
                for (int i = 0; i < burstCount; i++) {
                    byte[] frame = ByteBuffer.allocate(4).putInt(i).array();
                    slowSender.enqueue(frame);
                    assertTrue("Healthy opponent enqueue must succeed", fastSender.enqueue(frame, fastDone::countDown));
                }
            });
            matchAction.get(2, TimeUnit.SECONDS);
            long matchActionMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - actionStartNanos);

            assertTrue("MatchExecutor must remain non-blocking while slow client is stalled (took " + matchActionMs + "ms)",
                    matchActionMs < 500L);
            assertTrue("Healthy opponent must receive all 20 frames without stalling",
                    fastDone.await(2, TimeUnit.SECONDS));
            assertEquals(burstCount, fastWs.sentFrames.size());
            for (int i = 0; i < burstCount; i++) {
                assertEquals(i, ByteBuffer.wrap(fastWs.sentFrames.get(i)).getInt());
            }

            // Slow client must have overflowed and closed with TRY_AGAIN_LATER (1013).
            assertTrue("Slow sender must be closed after overflow", slowSender.isClosed());
            assertEquals(1L, slowSender.getOverflowDisconnectCount());
            assertFalse("Slow session must be closed", slowWs.open.get());
            assertEquals(CloseReason.CloseCodes.TRY_AGAIN_LATER.getCode(), slowWs.closeCode());
        } finally {
            slowStallGate.countDown();
        }
    }

    @Test
    public void outboundFrameSenderByteCapDisconnectsOversizedBacklog() throws Exception {
        CountDownLatch stallGate = new CountDownLatch(1);
        CountDownLatch stallEntered = new CountDownLatch(1);
        TestWsSession ws = new TestWsSession(stallGate, stallEntered);
        OutboundFrameSender sender = new OutboundFrameSender(
                ws.proxy, server.getOutboundExecutor(), 100, 1024L, "byte-cap-test");
        try {
            assertTrue(sender.enqueue(new byte[64]));
            assertTrue(stallEntered.await(2, TimeUnit.SECONDS));

            // First queued frame (600B) fits within 1024B cap; second (600B -> 1200B > 1024B) overflows.
            assertTrue(sender.enqueue(new byte[600]));
            assertFalse("Second 600B frame must trigger byte-cap overflow disconnect", sender.enqueue(new byte[600]));
            assertEquals(1L, sender.getOverflowDisconnectCount());
            assertEquals(CloseReason.CloseCodes.TRY_AGAIN_LATER.getCode(), ws.closeCode());
        } finally {
            stallGate.countDown();
        }
    }

    // ── 4. Resource Reclamation on Disconnect, Match Completion & Shutdown ───

    @Test
    public void resourceReclamationLeavesZeroLeakedMatchDraftOrOutboundThreads() throws Exception {
        int baselineMatchThreads = countThreadsWithPrefix("visitor-match-");
        GameServer isolatedServer = new GameServer();
        try {
            // Create active match, draft, and bound GameEndpoint with outbound sender.
            Game game = new Game();
            Player p1 = new Player(game, "Alice", new String[0]);
            Player p2 = new Player(game, "Bob", new String[0]);
            game.addPlayers(p1, p2);
            isolatedServer.games.put(game.getId(), game);

            Draft draft = new Draft("Carol", "Dave");
            isolatedServer.drafts.put(draft.getId(), draft);

            GameEndpoint ep = new GameEndpoint();
            TestWsSession ws = new TestWsSession();
            GeneralEndpoint.gameServer = isolatedServer;
            ep.onOpen(ws.proxy, game.getId().toString(), p1.getId().toString());
            // Send one frame to warm up the outbound dispatcher pool.
            CountDownLatch sent = new CountDownLatch(1);
            OutboundFrameSender sender = isolatedServer.newOutboundSender(ws.proxy, "reclaim-check");
            sender.enqueue(ServerGameMessage.newBuilder()
                    .setUpdateGameStateP(ServerGameMessages.UpdateGameStateP.newBuilder())
                    .build().toByteArray(), sent::countDown);
            assertTrue(sent.await(2, TimeUnit.SECONDS));

            // Simulate disconnect + draft eviction + graceful shutdown.
            ep.onClose(ws.proxy);
            assertTrue(isolatedServer.evictDraft(draft.getId()));
            GameServer.ShutdownReport report = isolatedServer.shutdown(3_000L);

            assertTrue("All match/draft/outbound executors must terminate cleanly", report.allExecutorsTerminated);
            assertTrue("Outbound executor must be terminated",
                    ((ThreadPoolExecutor) isolatedServer.getOutboundExecutor()).isTerminated());
            assertTrue(isolatedServer.games.isEmpty());
            assertTrue(isolatedServer.drafts.isEmpty());

            awaitThreadCountAtMost("visitor-match-", baselineMatchThreads, 2_000L);
            assertTrue("Zero leaked visitor-match threads expected",
                    countThreadsWithPrefix("visitor-match-") <= baselineMatchThreads);
        } finally {
            isolatedServer.shutdown(2_000L);
            GeneralEndpoint.gameServer = server;
        }
    }

    // ── 5. Controlled Concurrent-Match Load & Thread-Reclamation Benchmark ───

    @Test
    public void controlledConcurrentAiMatchLoadRunsCleanlyAndReclaimsAllMatchThreads() throws Exception {
        List<SimulationDeck> decks = SimulationDeck.loadDefaultFactionDecks();
        assertEquals(5, decks.size());

        int baselineMatchThreads = countThreadsWithPrefix("visitor-match-");
        int matchCount = 3;
        int concurrency = 3;
        SimulationConfig config = SimulationConfig.builder()
                .maxTurns(60)
                .maxCommands(1200)
                .validateInvariantsEachStep(false)
                .pauseClocks(true)
                .build();

        ExecutorService driver = Executors.newFixedThreadPool(concurrency, r -> {
            Thread t = new Thread(r, "net-load-driver");
            t.setDaemon(true);
            return t;
        });
        AtomicInteger peakMatchThreads = new AtomicInteger(0);
        long startNanos = System.nanoTime();
        try {
            // 3 simultaneous seeded matchups covering all 5 factions (Blue, Green, Purple, Red, Yellow).
            int[][] pairs = {{0, 1}, {2, 3}, {4, 0}};
            List<Future<MatchSimulationResult>> futures = new ArrayList<>(matchCount);
            for (int i = 0; i < matchCount; i++) {
                final SimulationDeck d1 = decks.get(pairs[i][0]);
                final SimulationDeck d2 = decks.get(pairs[i][1]);
                final long seed = 20261211L + i;
                futures.add(driver.submit(() -> {
                    MatchSimulationResult res = AiMatchSimulator.runMatch(
                            d1, d2, seed, config,
                            com.visitor.game.AiStrategy.StrategyProfile.BASELINE,
                            com.visitor.game.AiStrategy.StrategyProfile.BASELINE);
                    return res;
                }));
            }
            // Sample live match thread count while concurrent matches are executing.
            Thread.sleep(50);
            peakMatchThreads.accumulateAndGet(countThreadsWithPrefix("visitor-match-"), Math::max);

            int totalTurns = 0;
            int totalCommands = 0;
            for (int i = 0; i < futures.size(); i++) {
                MatchSimulationResult result = futures.get(i).get(15, TimeUnit.SECONDS);
                assertNotNull("Match " + i + " result must not be null", result);
                assertFalse("Match " + i + " must not fail (outcome=" + result.outcome
                        + ", reason=" + result.failureReason + ")", result.isFailure());
                assertFalse("Match " + i + " must not stall (outcome=" + result.outcome + ")", result.isStall());
                totalTurns += result.turns;
                totalCommands += result.commands;
            }
            long elapsedMs = Math.max(1L, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos));
            double matchesPerSec = (matchCount * 1000.0) / elapsedMs;
            double commandsPerSec = (totalCommands * 1000.0) / elapsedMs;
            java.util.logging.Logger.getLogger(NetworkResilienceTest.class.getName()).info(
                    String.format("OMEN_NET_AI_BENCHMARK matches=%d concurrency=%d elapsedMs=%d turns=%d commands=%d matchesPerSec=%.2f commandsPerSec=%.1f peakMatchThreads=%d baselineMatchThreads=%d",
                            matchCount, concurrency, elapsedMs, totalTurns, totalCommands,
                            matchesPerSec, commandsPerSec, peakMatchThreads.get(), baselineMatchThreads));
            assertTrue("Total turns across 3 simultaneous AI matches should be positive", totalTurns > 0);
            assertTrue("Total commands across 3 simultaneous AI matches should be positive", totalCommands > 0);
        } finally {
            driver.shutdownNow();
            driver.awaitTermination(2, TimeUnit.SECONDS);
        }

        awaitThreadCountAtMost("visitor-match-", baselineMatchThreads, 2_000L);
        assertTrue("All MatchExecutor threads must be reclaimed after concurrent AI load (baseline="
                        + baselineMatchThreads + ", after=" + countThreadsWithPrefix("visitor-match-") + ")",
                countThreadsWithPrefix("visitor-match-") <= baselineMatchThreads);
    }

    @Test
    public void twentyConcurrentLiveMatchesWithOutboundSendersCompleteAndReclaimAllThreads() throws Exception {
        int baselineMatchThreads = countThreadsWithPrefix("visitor-match-");
        int matchCount = 20;
        List<SimulationDeck> decks = SimulationDeck.loadDefaultFactionDecks();
        String[] deckA = decks.get(0).decklist();
        String[] deckB = decks.get(1).decklist();

        List<Game> liveGames = new ArrayList<>(matchCount);
        List<TestWsSession> sessions = new ArrayList<>(matchCount * 2);
        List<OutboundFrameSender> senders = new ArrayList<>(matchCount * 2);
        long startNanos = System.nanoTime();
        int peakMatchThreads = 0;

        try {
            for (int i = 0; i < matchCount; i++) {
                Game game = new Game(20261220L + i);
                game.disableClocks();
                Player p1 = new Player(game, "P1-" + i, deckA);
                Player p2 = new Player(game, "P2-" + i, deckB);
                game.addPlayers(p1, p2);
                server.games.put(game.getId(), game);
                liveGames.add(game);

                TestWsSession ws1 = new TestWsSession();
                TestWsSession ws2 = new TestWsSession();
                sessions.add(ws1);
                sessions.add(ws2);

                OutboundFrameSender s1 = server.newOutboundSender(ws1.proxy, "load-p1-" + i);
                OutboundFrameSender s2 = server.newOutboundSender(ws2.proxy, "load-p2-" + i);
                senders.add(s1);
                senders.add(s2);

                // Push 5 serialized state frames per seat from the match's own MatchExecutor concurrently.
                final int matchIdx = i;
                game.executeAction(() -> {
                    for (int f = 0; f < 5; f++) {
                        byte[] payload = ByteBuffer.allocate(8).putInt(matchIdx).putInt(f).array();
                        assertTrue(s1.enqueue(payload));
                        assertTrue(s2.enqueue(payload));
                    }
                });
            }

            // Wait for all 20 MatchExecutors to complete their action bursts and sample peak thread count.
            List<CompletableFuture<Void>> barriers = new ArrayList<>(matchCount);
            for (Game g : liveGames) {
                barriers.add(g.executeAction(() -> {}));
            }
            peakMatchThreads = countThreadsWithPrefix("visitor-match-");
            CompletableFuture.allOf(barriers.toArray(new CompletableFuture[0])).get(5, TimeUnit.SECONDS);

            // Wait for all 40 sessions to drain all 5 frames in strict FIFO order.
            long drainDeadline = System.currentTimeMillis() + 3_000L;
            while (System.currentTimeMillis() < drainDeadline) {
                boolean allDrained = true;
                for (TestWsSession ws : sessions) {
                    if (ws.sentFrames.size() < 5) {
                        allDrained = false;
                        break;
                    }
                }
                if (allDrained) break;
                Thread.sleep(10);
            }
            for (int idx = 0; idx < sessions.size(); idx++) {
                TestWsSession ws = sessions.get(idx);
                assertEquals("Seat " + idx + " must receive all 5 frames", 5, ws.sentFrames.size());
                for (int f = 0; f < 5; f++) {
                    ByteBuffer buf = ByteBuffer.wrap(ws.sentFrames.get(f));
                    assertEquals(idx / 2, buf.getInt());
                    assertEquals("Strict FIFO frame index for seat " + idx, f, buf.getInt());
                }
            }

            // Close all 20 matches and dispose all 40 outbound senders.
            for (Game g : liveGames) {
                server.removeGame(g.getId(), null);
            }
            for (OutboundFrameSender sender : senders) {
                sender.dispose();
            }
            for (Game g : liveGames) {
                assertTrue("MatchExecutor must terminate cleanly", g.awaitExecutorTermination(3, TimeUnit.SECONDS));
            }

            long elapsedMs = Math.max(1L, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos));
            java.util.logging.Logger.getLogger(NetworkResilienceTest.class.getName()).info(
                    String.format("OMEN_NET_LIVE20_BENCHMARK matches=%d sessions=%d totalFrames=%d elapsedMs=%d peakMatchThreads=%d baselineMatchThreads=%d",
                            matchCount, sessions.size(), matchCount * 10, elapsedMs, peakMatchThreads, baselineMatchThreads));
        } finally {
            for (Game g : liveGames) {
                g.close();
            }
        }

        awaitThreadCountAtMost("visitor-match-", baselineMatchThreads, 2_000L);
        assertTrue("All 20 MatchExecutor threads must be reclaimed (baseline="
                        + baselineMatchThreads + ", after=" + countThreadsWithPrefix("visitor-match-") + ")",
                countThreadsWithPrefix("visitor-match-") <= baselineMatchThreads);
    }
}
