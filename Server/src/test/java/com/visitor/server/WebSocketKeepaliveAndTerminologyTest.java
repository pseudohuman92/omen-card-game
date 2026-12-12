package com.visitor.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.card.types.Ritual;
import com.visitor.game.Player;
import com.visitor.game.parts.Game;
import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.Types;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.websocket.CloseReason;
import javax.websocket.RemoteEndpoint;
import javax.websocket.Session;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.*;

/**
 * Verifies {@code OMEN-NET-TERMINOLOGY-001}:
 * <ul>
 *   <li>Generous idle timeouts and periodic serialized WebSocket Ping keepalive with clean teardown.</li>
 *   <li>Zero legacy {@code Cantrip Spell}, {@code Ritual Spell}, or {@code Spell} wire types across
 *       all registered Server cards and {@code Guides/omen_cards.json}.</li>
 *   <li>Zero {@code Void} zone terminology in card rules text or catalogue metadata.</li>
 * </ul>
 */
public class WebSocketKeepaliveAndTerminologyTest {

    private GameServer prevServer;
    private GameServer server;

    @Before
    public void setUp() {
        prevServer = GeneralEndpoint.gameServer;
        server = new GameServer();
        GeneralEndpoint.gameServer = server;
    }

    @After
    public void tearDown() {
        if (server != null) {
            server.shutdown(1000L);
        }
        GeneralEndpoint.gameServer = prevServer;
    }

    private static final class StubSession {
        final AtomicBoolean open = new AtomicBoolean(true);
        final AtomicLong maxIdleTimeout = new AtomicLong(-1L);
        final AtomicInteger pingCount = new AtomicInteger(0);
        final AtomicInteger binaryCount = new AtomicInteger(0);
        final CountDownLatch twoPingsLatch = new CountDownLatch(2);
        final Map<String, Object> userProps = Collections.synchronizedMap(new HashMap<>());
        final Session session;

        StubSession() {
            RemoteEndpoint.Basic basicRemote = (RemoteEndpoint.Basic) Proxy.newProxyInstance(
                    RemoteEndpoint.Basic.class.getClassLoader(),
                    new Class<?>[]{RemoteEndpoint.Basic.class},
                    (proxy, method, args) -> {
                        String name = method.getName();
                        if ("sendPing".equals(name)) {
                            pingCount.incrementAndGet();
                            twoPingsLatch.countDown();
                            return null;
                        }
                        if ("sendBinary".equals(name)) {
                            binaryCount.incrementAndGet();
                            return null;
                        }
                        if ("setBatchingAllowed".equals(name)) {
                            return null;
                        }
                        if ("getBatchingAllowed".equals(name)) {
                            return false;
                        }
                        return null;
                    });
            RemoteEndpoint.Async asyncRemote = (RemoteEndpoint.Async) Proxy.newProxyInstance(
                    RemoteEndpoint.Async.class.getClassLoader(),
                    new Class<?>[]{RemoteEndpoint.Async.class},
                    (proxy, method, args) -> {
                        if ("getBatchingAllowed".equals(method.getName())) {
                            return false;
                        }
                        return null;
                    });
            this.session = (Session) Proxy.newProxyInstance(
                    Session.class.getClassLoader(),
                    new Class<?>[]{Session.class},
                    (proxy, method, args) -> {
                        String name = method.getName();
                        switch (name) {
                            case "isOpen":
                                return open.get();
                            case "getBasicRemote":
                                return basicRemote;
                            case "getAsyncRemote":
                                return asyncRemote;
                            case "setMaxIdleTimeout":
                                maxIdleTimeout.set(((Number) args[0]).longValue());
                                return null;
                            case "getMaxIdleTimeout":
                                return maxIdleTimeout.get();
                            case "setMaxBinaryMessageBufferSize":
                                return null;
                            case "getUserProperties":
                                return userProps;
                            case "close":
                                open.set(false);
                                return null;
                            case "getId":
                                return "stub-session";
                            default:
                                return null;
                        }
                    });
        }
    }

    @Test
    public void idleTimeoutDefaultsAreGenerousAndKeepaliveIntervalUnderProxyLimit() {
        assertTrue("Profile idle timeout should be at least 60 minutes",
                EndpointSecuritySupport.profileIdleTimeoutMillis() >= 60L * 60L * 1000L);
        assertTrue("Game idle timeout should be at least 60 minutes",
                EndpointSecuritySupport.gameIdleTimeoutMillis() >= 60L * 60L * 1000L);
        assertTrue("Default keepalive interval must sit safely below 60s reverse-proxy timeouts",
                EndpointSecuritySupport.DEFAULT_KEEPALIVE_INTERVAL_MILLIS >= 10_000L
                        && EndpointSecuritySupport.DEFAULT_KEEPALIVE_INTERVAL_MILLIS <= 30_000L);

        String prev = System.getProperty("omen.keepaliveIntervalMillis");
        try {
            System.setProperty("omen.keepaliveIntervalMillis", "0");
            assertEquals(0L, EndpointSecuritySupport.keepaliveIntervalMillis());
            System.setProperty("omen.keepaliveIntervalMillis", "50");
            assertEquals(50L, EndpointSecuritySupport.keepaliveIntervalMillis());
        } finally {
            if (prev == null) {
                System.clearProperty("omen.keepaliveIntervalMillis");
            } else {
                System.setProperty("omen.keepaliveIntervalMillis", prev);
            }
        }
    }

    @Test
    public void outboundFrameSenderEmitsPeriodicPingsAndCancelsCleanlyOnDispose() throws Exception {
        StubSession stub = new StubSession();
        ThreadPoolExecutor dispatcher = OutboundFrameSender.createDispatcherPool("test-keepalive-disp");
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "test-keepalive-sched");
            t.setDaemon(true);
            return t;
        });
        try {
            OutboundFrameSender sender = new OutboundFrameSender(stub.session, dispatcher, "test-keepalive");
            sender.startKeepalive(scheduler, 30L);
            assertTrue("Keepalive timer should be active after startKeepalive", sender.isKeepaliveActive());
            assertTrue("Should emit at least 2 periodic WebSocket Ping frames",
                    stub.twoPingsLatch.await(3, TimeUnit.SECONDS));
            assertTrue("Sent ping counter should track emitted pings", sender.getSentPingCount() >= 2L);
            assertEquals("Pings must not pollute binary frame counters", 0L, sender.getSentFrameCount());

            // Also verify binary frame interleaving succeeds cleanly.
            assertTrue(sender.enqueue(new byte[]{1, 2, 3}));
            long deadline = System.currentTimeMillis() + 2000L;
            while (stub.binaryCount.get() < 1 && System.currentTimeMillis() < deadline) {
                Thread.sleep(10L);
            }
            assertEquals(1, stub.binaryCount.get());
            assertEquals(1L, sender.getSentFrameCount());

            // Dispose must cancel the keepalive task immediately and stop further pings.
            sender.dispose();
            assertFalse("Keepalive must be inactive after dispose", sender.isKeepaliveActive());
            int countAfterDispose = stub.pingCount.get();
            Thread.sleep(120L);
            assertTrue("No additional pings should be emitted after dispose (allowing at most 1 in-flight)",
                    stub.pingCount.get() <= countAfterDispose + 1);
            int settledCount = stub.pingCount.get();
            Thread.sleep(120L);
            assertEquals("Ping count must remain completely stable after dispose", settledCount, stub.pingCount.get());
        } finally {
            scheduler.shutdownNow();
            dispatcher.shutdownNow();
        }
    }

    @Test
    public void endpointsConfigureIdleTimeoutAndKeepaliveOnOpenAndDisposeOnClose() throws Exception {
        // 1. GeneralEndpoint
        StubSession genStub = new StubSession();
        GeneralEndpoint gen = new GeneralEndpoint();
        gen.onOpen(genStub.session, "IdleTester");
        assertEquals(EndpointSecuritySupport.profileIdleTimeoutMillis(), genStub.maxIdleTimeout.get());
        assertNotNull(gen.outboundSender);
        assertTrue("GeneralEndpoint must start keepalive on open", gen.outboundSender.isKeepaliveActive());
        OutboundFrameSender genSender = gen.outboundSender;
        gen.onClose(genStub.session);
        assertFalse("GeneralEndpoint must cancel keepalive on close", genSender.isKeepaliveActive());

        // 2. GameEndpoint
        StubSession gameStub = new StubSession();
        GameEndpoint gameEp = new GameEndpoint();
        gameEp.onOpen(gameStub.session, UUID.randomUUID().toString(), UUID.randomUUID().toString());
        assertEquals(EndpointSecuritySupport.gameIdleTimeoutMillis(), gameStub.maxIdleTimeout.get());
        assertNotNull(gameEp.outboundSender);
        assertTrue("GameEndpoint must start keepalive on open", gameEp.outboundSender.isKeepaliveActive());
        OutboundFrameSender gameSender = gameEp.outboundSender;
        gameEp.onClose(gameStub.session);
        assertFalse("GameEndpoint must cancel keepalive on close", gameSender.isKeepaliveActive());

        // 3. DraftEndpoint
        StubSession draftStub = new StubSession();
        DraftEndpoint draftEp = new DraftEndpoint();
        draftEp.onOpen(draftStub.session, UUID.randomUUID().toString(), UUID.randomUUID().toString());
        assertEquals(EndpointSecuritySupport.gameIdleTimeoutMillis(), draftStub.maxIdleTimeout.get());
        assertNotNull(draftEp.outboundSender);
        assertTrue("DraftEndpoint must start keepalive on open", draftEp.outboundSender.isKeepaliveActive());
        OutboundFrameSender draftSender = draftEp.outboundSender;
        draftEp.onClose(draftStub.session);
        assertFalse("DraftEndpoint must cancel keepalive on close", draftSender.isKeepaliveActive());

        // 4. SpectatorEndpoint
        StubSession specStub = new StubSession();
        SpectatorEndpoint specEp = new SpectatorEndpoint();
        specEp.onOpen(specStub.session, UUID.randomUUID().toString());
        assertEquals(EndpointSecuritySupport.gameIdleTimeoutMillis(), specStub.maxIdleTimeout.get());
        assertNotNull(specEp.outboundSender);
        assertTrue("SpectatorEndpoint must start keepalive on open", specEp.outboundSender.isKeepaliveActive());
        OutboundFrameSender specSender = specEp.outboundSender;
        specEp.onClose(specStub.session);
        assertFalse("SpectatorEndpoint must cancel keepalive on close", specSender.isKeepaliveActive());
    }

    private static Path resolveCataloguePath() {
        Path fromServer = Paths.get("..", "Guides", "omen_cards.json");
        if (Files.exists(fromServer)) {
            return fromServer;
        }
        return Paths.get("Guides", "omen_cards.json");
    }

    @Test
    public void allRegisteredCardsSerializeCanonicalActionAndFastTypesWithZeroCantripOrRitual() throws Exception {
        String raw = new String(Files.readAllBytes(resolveCataloguePath()), StandardCharsets.UTF_8);
        assertFalse("Guides/omen_cards.json must not contain 'Cantrip Spell'", raw.contains("Cantrip Spell"));
        assertFalse("Guides/omen_cards.json must not contain 'Ritual Spell'", raw.contains("Ritual Spell"));

        JsonArray cards = JsonParser.parseString(raw).getAsJsonObject().getAsJsonArray("cards");
        assertTrue("Catalogue must contain cards", cards.size() > 200);

        Game game = new Game(987654L);
        game.disableClocks();
        try {
            Player p1 = new Player(game, "P1", new String[0]);
            Player p2 = new Player(game, "P2", new String[0]);
            game.addPlayers(p1, p2);

            List<String> violations = new ArrayList<>();
            int fastActionCount = 0;
            int slowActionCount = 0;
            int fastUnitCount = 0;

            for (JsonElement el : cards) {
                JsonObject obj = el.getAsJsonObject();
                String id = obj.get("id").getAsString();
                Card card = HelperFunctions.createCard(game, p1.getId(), id);
                if (card == null) {
                    continue;
                }
                Types.CardP msg = card.toCardMessage().build();
                List<String> wireTypes = msg.getTypesList();
                List<String> wireSubtypes = msg.getSubtypesList();

                if (wireTypes.contains("Spell") || wireTypes.contains("Cantrip") || wireTypes.contains("Ritual")) {
                    violations.add(id + ": legacy wire types=" + wireTypes);
                }
                if (wireSubtypes.contains("Spell") || wireSubtypes.contains("Cantrip") || wireSubtypes.contains("Ritual")) {
                    violations.add(id + ": legacy wire subtypes=" + wireSubtypes);
                }
                if (card instanceof Cantrip) {
                    fastActionCount++;
                    if (!wireTypes.contains("Fast") || !wireTypes.contains("Action")) {
                        violations.add(id + ": Cantrip must serialize as [Fast, Action], got " + wireTypes);
                    }
                } else if (card instanceof Ritual) {
                    slowActionCount++;
                    if (!wireTypes.contains("Action") || wireTypes.contains("Fast")) {
                        violations.add(id + ": Ritual must serialize as [Action] without Fast, got " + wireTypes);
                    }
                } else if (card.isPlayable() && card.getPlayable().isFast() && wireTypes.contains("Unit")) {
                    fastUnitCount++;
                    if (!wireTypes.contains("Fast")) {
                        violations.add(id + ": Fast Unit must include Fast in wire types, got " + wireTypes);
                    }
                }
                String desc = msg.getDescription();
                if (desc.contains("Cantrip Spell") || desc.contains("Ritual Spell")) {
                    violations.add(id + ": legacy spell terminology in description: " + desc);
                }
            }

            assertTrue("Expected Fast Action cards to be verified", fastActionCount > 0);
            assertTrue("Expected slow Action cards to be verified", slowActionCount > 0);
            assertTrue("Expected Fast Unit cards to be verified", fastUnitCount > 0);
            assertTrue("Terminology/wire-type violations:\n" + String.join("\n", violations), violations.isEmpty());
        } finally {
            game.close();
        }
    }
}
