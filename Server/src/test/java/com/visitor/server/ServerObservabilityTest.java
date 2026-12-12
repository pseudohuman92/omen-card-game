package com.visitor.server;

import com.visitor.game.Draft;
import com.visitor.game.Player;
import com.visitor.game.parts.Game;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.ServerMessages;
import com.visitor.protocol.Types;
import org.junit.Test;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.websocket.CloseReason;
import javax.websocket.EncodeException;
import javax.websocket.Session;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.*;

/**
 * Consolidated tests for OMEN-SERVER-OBS-001: structured java.util.logging hygiene,
 * read-only /health JSON endpoint, and SIGTERM / container graceful shutdown draining.
 */
public class ServerObservabilityTest {

    private static final Pattern RAW_LOGGING = Pattern.compile("System\\.(out|err)|printStackTrace|\\b(out|err)\\.(print|println|printf)");

    @Test
    public void mainJavaSourcesContainZeroRawStdoutStderrOrPrintStackTraceCalls() throws IOException {
        Path mainJava = Paths.get("src/main/java");
        assertTrue("Expected Server/src/main/java to exist", Files.isDirectory(mainJava));
        List<String> violations = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(mainJava)) {
            for (Path path : (Iterable<Path>) walk.filter(p -> p.toString().endsWith(".java"))::iterator) {
                List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
                for (int i = 0; i < lines.size(); i++) {
                    if (RAW_LOGGING.matcher(lines.get(i)).find()) {
                        violations.add(path + ":" + (i + 1) + ": " + lines.get(i).trim());
                    }
                }
            }
        }
        assertTrue("Found raw stdout/stderr/printStackTrace calls:\n" + String.join("\n", violations),
                violations.isEmpty());
    }

    @Test
    public void structuredFormatterFormatsTimestampLevelShortLoggerThreadAndThrowable() {
        ServerLogging.StructuredFormatter formatter = new ServerLogging.StructuredFormatter();
        LogRecord record = new LogRecord(Level.WARNING, "Match stalled matchId=abc");
        record.setLoggerName("com.visitor.server.GameServer");
        record.setInstant(java.time.Instant.ofEpochMilli(1_700_000_000_123L));
        record.setThrown(new IllegalStateException("boom"));

        String formatted = formatter.format(record);
        assertTrue(formatted.startsWith("2023-11-14T22:13:20.123Z WARNING [GameServer] ["));
        assertTrue(formatted.contains("Match stalled matchId=abc"));
        assertTrue(formatted.contains("IllegalStateException: boom"));
    }

    @Test
    public void resolveLevelParsesValidLevelsAndFallsBackSafely() {
        assertEquals(Level.FINE, ServerLogging.resolveLevel("fine", Level.INFO));
        assertEquals(Level.SEVERE, ServerLogging.resolveLevel(" SEVERE ", Level.INFO));
        assertEquals(Level.INFO, ServerLogging.resolveLevel(null, Level.INFO));
        assertEquals(Level.INFO, ServerLogging.resolveLevel("", Level.INFO));
        assertEquals(Level.INFO, ServerLogging.resolveLevel("NOT_A_LEVEL", Level.INFO));
        ServerLogging.configure();
        ServerLogging.configure(); // idempotent
    }

    @Test
    public void healthServletReturnsHttp200JsonWithLiveMetricsAnd503WhenShuttingDown() throws Exception {
        long startedAt = 1_700_000_000_000L;
        long now = startedAt + 42_500L;
        GameServer server = new GameServer(startedAt);
        Game game = new Game();
        Draft draft = new Draft("Alice", "Bob");
        RecordingGeneralEndpoint profile = new RecordingGeneralEndpoint();
        try {
            server.games.put(game.getId(), game);
            server.drafts.put(draft.getId(), draft);
            server.playerConnections.put("Alice", profile);

            javax.servlet.annotation.WebServlet mapping =
                    HealthServlet.class.getAnnotation(javax.servlet.annotation.WebServlet.class);
            assertNotNull("HealthServlet must declare @WebServlet", mapping);
            assertArrayEquals(new String[]{"/health"}, mapping.urlPatterns());

            ResponseCapture okResp = invokeHealth(server, now);
            assertEquals(HttpServletResponse.SC_OK, okResp.status);
            assertEquals("application/json", okResp.contentType);
            assertEquals("UTF-8", okResp.characterEncoding);
            assertEquals("no-store", okResp.headers.get("Cache-Control"));
            assertTrue(okResp.body.contains("\"status\":\"ok\""));
            assertTrue(okResp.body.contains("\"ready\":true"));
            assertTrue(okResp.body.contains("\"activeMatches\":1"));
            assertTrue(okResp.body.contains("\"activeDrafts\":1"));
            assertTrue(okResp.body.contains("\"activeConnections\":1"));
            assertTrue(okResp.body.contains("\"uptimeSeconds\":42"));
            assertTrue(okResp.body.contains("\"startedAtEpochMs\":" + startedAt));

            GameServer.ShutdownReport report = server.shutdown(2_000L);
            assertTrue(report.allExecutorsTerminated);

            ResponseCapture downResp = invokeHealth(server, now);
            assertEquals(HttpServletResponse.SC_SERVICE_UNAVAILABLE, downResp.status);
            assertTrue(downResp.body.contains("\"status\":\"shutting_down\""));
            assertTrue(downResp.body.contains("\"ready\":false"));
            assertTrue(downResp.body.contains("\"activeMatches\":0"));
            assertTrue(downResp.body.contains("\"activeDrafts\":0"));
            assertTrue(downResp.body.contains("\"activeConnections\":0"));
        } finally {
            server.shutdown(2_000L);
        }
    }

    @Test
    public void gracefulShutdownDrainsBlockedMatchExecutorAndClosesAllActiveSocketsWithoutHanging() throws Exception {
        GameServer server = new GameServer();
        Game game = new Game();
        Player p1 = new Player(game, "Alice", new String[0]);
        Player p2 = new Player(game, "Bob", new String[0]);
        game.addPlayers(p1, p2);

        RecordingGameEndpoint matchSocket = new RecordingGameEndpoint();
        game.connections.put(p1.getId(), matchSocket);
        server.games.put(game.getId(), game);

        Draft draft = new Draft("Carol", "Dave");
        RecordingDraftEndpoint draftSocket = new RecordingDraftEndpoint();
        UUID carolId = UUID.fromString(draft.toDraftState("Carol", false).getPlayerId());
        draft.connections.put(carolId, draftSocket);
        server.drafts.put(draft.getId(), draft);

        RecordingGeneralEndpoint profileSocket = new RecordingGeneralEndpoint();
        server.playerConnections.put("Alice", profileSocket);
        server.Bo1ConstructedQueue.add(new QueuePlayer("Queued", new String[0]));

        // Block the match worker on a pending decision to verify shutdown cancels and unblocks it cleanly.
        CountDownLatch awaitingDecision = new CountDownLatch(1);
        CompletableFuture<Void> blockedAction = game.executeAction(() -> {
            awaitingDecision.countDown();
            game.selectFromList(p1.getId(), new com.visitor.helpers.Arraylist<>(),
                    t -> true, 0, 1, "Blocked prompt");
        });
        assertTrue("Match worker should enter pending decision wait", awaitingDecision.await(2, TimeUnit.SECONDS));

        GameServer.ShutdownReport report = server.shutdown(3_000L);
        assertFalse(report.alreadyShutDown);
        assertEquals(1, report.closedMatches);
        assertEquals(1, report.terminatedExecutors);
        assertEquals(1, report.closedDrafts);
        assertEquals(2, report.closedSockets);
        assertTrue("All MatchExecutors should terminate cleanly", report.allExecutorsTerminated);
        assertTrue(matchSocket.closedImmediately.get());
        assertTrue(draftSocket.closedForShutdown.get());
        assertTrue(profileSocket.closedForShutdown.get());
        assertTrue(server.games.isEmpty());
        assertTrue(server.drafts.isEmpty());
        assertTrue(server.playerConnections.isEmpty());
        assertTrue(server.Bo1ConstructedQueue.isEmpty());
        assertTrue(blockedAction.isDone());

        // Idempotent second call.
        GameServer.ShutdownReport second = server.shutdown(1_000L);
        assertTrue(second.alreadyShutDown);
        assertTrue(second.allExecutorsTerminated);

        // Post-shutdown admission guards.
        RecordingGeneralEndpoint lateProfile = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession lateSession = server.getSessionRegistry().createGuestSession("LateUser");
        server.addAuthenticatedConnection(lateSession.record, lateSession.rawToken, lateProfile);
        assertTrue(lateProfile.closedForShutdown.get());
        assertFalse(server.sessionConnections.containsKey(lateSession.record.sessionId));
        server.joinQueue("LateUser", Types.GameType.P2_DRAFT, new String[0], new String[0], null);
        assertTrue(server.P2DraftQueue.isEmpty());
    }

    @Test
    public void shutdownHookThreadAndLifecycleListenerDrainCleanly() throws Exception {
        GameServer server = new GameServer();
        Game game = new Game();
        server.games.put(game.getId(), game);

        Thread installed = server.installShutdownHook(2_000L);
        assertNotNull(installed);
        assertSame(installed, server.installShutdownHook(2_000L));
        assertTrue("Shutdown hook should unregister cleanly", server.uninstallShutdownHook());
        assertFalse("Second uninstall should be a no-op", server.uninstallShutdownHook());

        // Execute the shutdown hook runnable deterministically without killing the test JVM.
        Thread hookRunnable = server.createShutdownHookThread(2_000L);
        hookRunnable.run();
        assertTrue(server.isShuttingDown());
        assertTrue(server.games.isEmpty());
        assertTrue(game.awaitExecutorTermination(2, TimeUnit.SECONDS));

        // Verify ServerLifecycleListener initializes and destroys cleanly.
        GameServer previous = GeneralEndpoint.gameServer;
        try {
            GeneralEndpoint.gameServer = null;
            ServerLifecycleListener listener = new ServerLifecycleListener();
            listener.contextInitialized(null);
            GameServer active = GeneralEndpoint.gameServer;
            assertNotNull(active);
            assertTrue(active.isReady());
            listener.contextDestroyed(null);
            assertTrue(active.isShuttingDown());
        } finally {
            GeneralEndpoint.gameServer = previous;
        }
    }

    @Test
    public void endpointsCloseImmediatelyWithGoingAwayReason() {
        AtomicReference<CloseReason> gameReason = new AtomicReference<>();
        GameEndpoint gameEndpoint = new GameEndpoint();
        gameEndpoint.session = mockOpenSession(gameReason);
        gameEndpoint.closeImmediately();
        assertNotNull(gameReason.get());
        assertEquals(CloseReason.CloseCodes.GOING_AWAY, gameReason.get().getCloseCode());

        AtomicReference<CloseReason> aiReason = new AtomicReference<>();
        AiEndpoint aiEndpoint = new AiEndpoint();
        aiEndpoint.session = mockOpenSession(aiReason);
        aiEndpoint.closeImmediately();
        assertNotNull(aiReason.get());
        assertEquals(CloseReason.CloseCodes.GOING_AWAY, aiReason.get().getCloseCode());

        AtomicReference<CloseReason> mirrorReason = new AtomicReference<>();
        AiVsAiEndpoint mirrorEndpoint = new AiVsAiEndpoint();
        mirrorEndpoint.session = mockOpenSession(mirrorReason);
        mirrorEndpoint.closeImmediately();
        assertNotNull(mirrorReason.get());
        assertEquals(CloseReason.CloseCodes.GOING_AWAY, mirrorReason.get().getCloseCode());

        AtomicReference<CloseReason> draftReason = new AtomicReference<>();
        DraftEndpoint draftEndpoint = new DraftEndpoint();
        draftEndpoint.session = mockOpenSession(draftReason);
        draftEndpoint.closeForShutdown();
        assertNotNull(draftReason.get());
        assertEquals(CloseReason.CloseCodes.GOING_AWAY, draftReason.get().getCloseCode());
    }

    private static Session mockOpenSession(AtomicReference<CloseReason> capturedReason) {
        AtomicBoolean open = new AtomicBoolean(true);
        return (Session) Proxy.newProxyInstance(
                Session.class.getClassLoader(),
                new Class<?>[]{Session.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "isOpen":
                            return open.get();
                        case "close":
                            open.set(false);
                            if (args != null && args.length == 1 && args[0] instanceof CloseReason) {
                                capturedReason.set((CloseReason) args[0]);
                            }
                            return null;
                        default:
                            return null;
                    }
                });
    }

    private static ResponseCapture invokeHealth(GameServer server, long nowEpochMs) throws Exception {
        ResponseCapture capture = new ResponseCapture();
        HttpServletResponse resp = (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "setStatus":
                            capture.status = (Integer) args[0];
                            return null;
                        case "setContentType":
                            capture.contentType = (String) args[0];
                            return null;
                        case "setCharacterEncoding":
                            capture.characterEncoding = (String) args[0];
                            return null;
                        case "setHeader":
                            capture.headers.put((String) args[0], (String) args[1]);
                            return null;
                        case "getWriter":
                            return capture.writer;
                        default:
                            return null;
                    }
                });
        HealthHandler.writeHealthResponse(server, nowEpochMs, resp);
        capture.body = capture.buffer.toString();
        return capture;
    }

    private static final class ResponseCapture {
        int status;
        String contentType;
        String characterEncoding;
        final Map<String, String> headers = new HashMap<>();
        final StringWriter buffer = new StringWriter();
        final PrintWriter writer = new PrintWriter(buffer);
        String body;
    }

    private static final class RecordingGameEndpoint implements GameEndpointInterface {
        final AtomicBoolean closedImmediately = new AtomicBoolean(false);
        final AtomicInteger closeCalls = new AtomicInteger(0);

        @Override
        public void send(ServerGameMessages.ServerGameMessage.Builder builder, UUID targetId) {
        }

        @Override
        public void close() {
            closeCalls.incrementAndGet();
        }

        @Override
        public void closeImmediately() {
            closedImmediately.set(true);
            closeCalls.incrementAndGet();
        }

        @Override
        public void resendLastMessage(UUID targetId) {
        }
    }

    private static final class RecordingDraftEndpoint extends DraftEndpoint {
        final AtomicBoolean closedForShutdown = new AtomicBoolean(false);

        @Override
        public void send(ServerGameMessages.ServerGameMessage.Builder builder) {
        }

        @Override
        public void closeForShutdown() {
            closedForShutdown.set(true);
        }
    }

    private static final class RecordingGeneralEndpoint extends GeneralEndpoint {
        final AtomicBoolean closedForShutdown = new AtomicBoolean(false);

        @Override
        public void send(ServerMessages.ServerMessage.Builder builder) throws IOException, EncodeException {
        }

        @Override
        public void closeForShutdown() {
            closedForShutdown.set(true);
        }
    }
}
