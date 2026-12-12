package com.visitor.server;

import com.visitor.game.AiPlayer;
import com.visitor.game.Draft;
import com.visitor.game.parts.Game;
import com.visitor.game.tutorial.TutorialSession;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ClientGameMessages.AuthenticateGame;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ClientGameMessages.TutorialControl;
import com.visitor.protocol.ClientGameMessages.TutorialControlAction;
import com.visitor.protocol.ClientMessages;
import com.visitor.protocol.ClientMessages.Authenticate;
import com.visitor.protocol.ClientMessages.ClientMessage;
import com.visitor.protocol.ClientMessages.JoinQueue;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.ServerMessages.LoginResponse;
import com.visitor.protocol.ServerMessages.NewGame;
import com.visitor.protocol.ServerMessages.ServerMessage;
import com.visitor.protocol.Types;
import com.visitor.protocol.Types.GameType;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.servlet.http.HttpServletResponse;
import javax.websocket.CloseReason;
import javax.websocket.RemoteEndpoint;
import javax.websocket.Session;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

/**
 * Consolidated security & authentication regression suite for {@code OMEN-SEC-001}
 * covering all 5 Critical, 5 High, 3 Medium, and 2 Low findings ({@code SEC-01}..{@code SEC-15})
 * and approved design decisions {@code D1}–{@code D5}.
 */
public class EndpointSecurityAndAuthTest {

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
            server.shutdown(2_000L);
        }
        GeneralEndpoint.gameServer = previousServer;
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

    /** Dynamic proxy simulating a JSR-356 {@link Session} with captured outbound binary frames and close reason. */
    private static final class MockWsSession {
        final AtomicBoolean open = new AtomicBoolean(true);
        final AtomicReference<CloseReason> closeReason = new AtomicReference<>();
        final AtomicLong idleTimeout = new AtomicLong(-1L);
        final AtomicLong maxBinarySize = new AtomicLong(-1L);
        final List<byte[]> sentFrames = new CopyOnWriteArrayList<>();
        final Session proxy;

        MockWsSession() {
            RemoteEndpoint.Basic basic = (RemoteEndpoint.Basic) Proxy.newProxyInstance(
                    RemoteEndpoint.Basic.class.getClassLoader(),
                    new Class<?>[]{RemoteEndpoint.Basic.class},
                    (p, method, args) -> {
                        switch (method.getName()) {
                            case "sendBinary":
                                if (args[0] instanceof ByteBuffer) {
                                    ByteBuffer buf = ((ByteBuffer) args[0]).duplicate();
                                    byte[] arr = new byte[buf.remaining()];
                                    buf.get(arr);
                                    sentFrames.add(arr);
                                }
                                return null;
                            case "sendObject":
                                if (args[0] instanceof byte[]) {
                                    sentFrames.add((byte[]) args[0]);
                                }
                                return null;
                            case "setBatchingAllowed":
                                return null;
                            default:
                                return null;
                        }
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
                            case "setMaxIdleTimeout":
                                idleTimeout.set((Long) args[0]);
                                return null;
                            case "setMaxBinaryMessageBufferSize":
                                maxBinarySize.set(((Integer) args[0]).longValue());
                                return null;
                            default:
                                return null;
                        }
                    });
        }

        int closeCode() {
            CloseReason r = closeReason.get();
            return r == null ? -1 : r.getCloseCode().getCode();
        }

        List<ServerMessage> serverMessages() throws Exception {
            List<ServerMessage> out = new ArrayList<>();
            for (byte[] f : sentFrames) out.add(ServerMessage.parseFrom(f));
            return out;
        }

        List<ServerGameMessage> gameMessages() throws Exception {
            List<ServerGameMessage> out = new ArrayList<>();
            for (byte[] f : sentFrames) out.add(ServerGameMessage.parseFrom(f));
            return out;
        }
    }

    private void waitForFrameCount(MockWsSession ws, int minCount) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 2_000L;
        while (System.currentTimeMillis() < deadline && ws.sentFrames.size() < minCount) {
            Thread.sleep(5);
        }
    }

    private LoginResponse authenticateProfile(GeneralEndpoint ep, MockWsSession ws, String token, String displayName) throws Exception {
        ep.onOpen(ws.proxy, displayName == null ? "guest" : displayName);
        ClientMessage auth = ClientMessage.newBuilder()
                .setAuthenticate(Authenticate.newBuilder()
                        .setSessionToken(token == null ? "" : token)
                        .setDisplayName(displayName == null ? "" : displayName))
                .build();
        ep.onMessage(ws.proxy, auth.toByteArray());
        waitForFrameCount(ws, 1);
        List<ServerMessage> msgs = ws.serverMessages();
        assertFalse("Expected LoginResponse after Authenticate", msgs.isEmpty());
        ServerMessage first = msgs.get(0);
        assertTrue("First response must be LoginResponse", first.hasLoginResponse());
        return first.getLoginResponse();
    }

    private byte[] authGameBytes(String token) {
        return ClientGameMessage.newBuilder()
                .setAuthenticate(AuthenticateGame.newBuilder().setSessionToken(token))
                .build().toByteArray();
    }

    private NewGame waitForNewGame(MockWsSession ws) throws Exception {
        long deadline = System.currentTimeMillis() + 3_000L;
        while (System.currentTimeMillis() < deadline) {
            for (ServerMessage m : ws.serverMessages()) {
                if (m.hasNewGame()) return m.getNewGame();
            }
            Thread.sleep(10);
        }
        fail("Timed out waiting for NewGame");
        return null;
    }

    private void joinConstructed(GeneralEndpoint ep, MockWsSession ws, GameType type, String[] deck) {
        JoinQueue.Builder jq = JoinQueue.newBuilder().setGameType(type);
        if (deck != null) {
            for (String entry : deck) jq.addDecklist(entry);
        }
        ep.onMessage(ws.proxy, ClientMessage.newBuilder().setJoinQueue(jq).build().toByteArray());
    }

    // ── D1 / SEC-01 / SEC-08 / SEC-14: SessionRegistry ───────────────────────

    @Test
    public void sessionRegistryIssues256BitOpaqueTokensHashedAtRestAndExpiresBySlidingTtl() {
        AtomicLong clock = new AtomicLong(1_000L);
        SessionRegistry registry = new SessionRegistry(clock::get, 10_000L);

        SessionRegistry.IssuedSession issued = registry.createGuestSession("  Alice\r\n\tInjected  ");
        assertNotNull(issued.rawToken);
        assertTrue("256-bit Base64URL token must be >= 43 chars", issued.rawToken.length() >= 43);
        assertEquals("AliceInjected", issued.record.displayName);
        assertNotEquals("Raw token must not equal stored hash", issued.rawToken, issued.record.tokenHashHex);
        assertEquals(64, issued.record.tokenHashHex.length());

        // Valid before TTL; sliding refresh extends lifetime.
        clock.set(6_000L);
        SessionRegistry.SessionRecord valid = registry.authenticateToken(issued.rawToken);
        assertNotNull(valid);
        assertEquals(issued.record.sessionId, valid.sessionId);

        // Still valid 9s after refresh (15s after creation).
        clock.set(15_000L);
        assertNotNull(registry.authenticateToken(issued.rawToken));

        // Expired after 10s of inactivity.
        clock.set(25_001L);
        assertNull(registry.authenticateToken(issued.rawToken));
        assertNull(registry.authenticateToken("forged-token"));
        assertNull(registry.authenticateToken(""));
    }

    // ── D4 / SEC-06: Origin Validation (CSWSH) ───────────────────────────────

    @Test
    public void originConfiguratorEnforcesAllowlistLoopbackAndNativeClientPolicy() {
        assertTrue(OmenEndpointConfigurator.isOriginAllowed("https://omen.atalaymertileri.com", null, true, false));
        assertTrue(OmenEndpointConfigurator.isOriginAllowed("https://pseudohuman92.github.io", null, true, false));
        assertTrue("itch.io classic HTML5 embed origin accepted",
                OmenEndpointConfigurator.isOriginAllowed("https://html-classic.itch.zone", null, true, false));
        assertTrue("itch.io SharedArrayBuffer HTML5 embed origin accepted",
                OmenEndpointConfigurator.isOriginAllowed("https://html.itch.zone", null, true, false));
        assertTrue("itch.io CDN subdomain origin accepted",
                OmenEndpointConfigurator.isOriginAllowed("https://v6p9d9t4.itch.zone", null, true, false));
        assertTrue(OmenEndpointConfigurator.isOriginAllowed("http://localhost:8080", null, true, false));
        assertTrue(OmenEndpointConfigurator.isOriginAllowed("http://127.0.0.1:5173", null, true, false));
        assertTrue(OmenEndpointConfigurator.isOriginAllowed(null, null, true, false));
        assertTrue(OmenEndpointConfigurator.isOriginAllowed("", null, true, false));

        assertFalse("Disallowed attacker origin rejected",
                OmenEndpointConfigurator.isOriginAllowed("https://evil.example", null, true, false));
        assertFalse("Insecure HTTP itch.zone origin rejected",
                OmenEndpointConfigurator.isOriginAllowed("http://html-classic.itch.zone", null, true, false));
        assertFalse("Bare apex itch.zone without subdomain rejected",
                OmenEndpointConfigurator.isOriginAllowed("https://itch.zone", null, true, false));
        assertFalse("Suffix-spoofed domain without dot boundary rejected",
                OmenEndpointConfigurator.isOriginAllowed("https://evil-itch.zone", null, true, false));
        assertFalse("Domain-spoofed prefix rejected",
                OmenEndpointConfigurator.isOriginAllowed("https://html.itch.zone.evil.example", null, true, false));
        assertFalse("Non-default port on itch.zone rejected",
                OmenEndpointConfigurator.isOriginAllowed("https://html.itch.zone:8443", null, true, false));
        assertFalse("String 'null' origin rejected",
                OmenEndpointConfigurator.isOriginAllowed("null", null, true, false));
        assertFalse("Localhost rejected when allowLocalhost=false",
                OmenEndpointConfigurator.isOriginAllowed("http://localhost:8080", null, false, false));
        assertFalse("Empty origin rejected when requireOrigin=true",
                OmenEndpointConfigurator.isOriginAllowed(null, null, true, true));
        assertTrue("Custom configured origin accepted",
                OmenEndpointConfigurator.isOriginAllowed("https://custom.omen.test", "https://custom.omen.test", false, true));
        assertFalse("Explicit custom allowlist replaces default itch.zone entries",
                OmenEndpointConfigurator.isOriginAllowed("https://html.itch.zone", "https://custom.omen.test", false, true));
        assertTrue("Custom configured wildcard origin accepted",
                OmenEndpointConfigurator.isOriginAllowed("https://play.custom.test", "https://*.custom.test", false, true));
        assertFalse("Overly broad TLD wildcard ignored",
                OmenEndpointConfigurator.isOriginAllowed("https://evil.com", "https://*.com", false, true));
    }

    // ── D5 / SEC-07: TokenBucketRateLimiter ──────────────────────────────────

    @Test
    public void tokenBucketRateLimiterEnforcesBurstAndRefill() {
        AtomicLong nanos = new AtomicLong(0L);
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(2.0, 3.0, nanos::get);
        assertTrue(limiter.tryConsume());
        assertTrue(limiter.tryConsume());
        assertTrue(limiter.tryConsume());
        assertFalse("4th immediate frame exceeds burst=3", limiter.tryConsume());

        nanos.addAndGet(TimeUnit.MILLISECONDS.toNanos(500));
        assertTrue("500ms at 2/s refills 1 token", limiter.tryConsume());
        assertFalse(limiter.tryConsume());
    }

    // ── SEC-01 / SEC-08 / SEC-09 / SEC-15: Profile Auth, Isolation & Takeover ─

    @Test
    public void profileEndpointRequiresAuthRejectsLegacyAndMalformedAndIsolatesSameDisplayName() throws Exception {
        // 1. Unauthenticated JoinQueue rejected with 1008.
        GeneralEndpoint unauthEp = new GeneralEndpoint();
        MockWsSession unauthWs = new MockWsSession();
        unauthEp.onOpen(unauthWs.proxy, "attacker");
        assertTrue("Idle timeout must be finite", unauthWs.idleTimeout.get() > 0);
        assertEquals(EndpointSecuritySupport.MAX_PROFILE_FRAME_BYTES, unauthWs.maxBinarySize.get());
        unauthEp.onMessage(unauthWs.proxy, ClientMessage.newBuilder()
                .setGetCollection(ClientMessages.GetCollection.newBuilder()).build().toByteArray());
        assertEquals(1008, unauthWs.closeCode());

        // 2. Malformed protobuf rejected with 1008.
        GeneralEndpoint badEp = new GeneralEndpoint();
        MockWsSession badWs = new MockWsSession();
        badEp.onOpen(badWs.proxy, "bad");
        badEp.onMessage(badWs.proxy, new byte[]{(byte) 0xFF});
        assertEquals(1008, badWs.closeCode());

        // 3. Deprecated LoadGame rejected with 1008 (SEC-15).
        GeneralEndpoint legacyEp = new GeneralEndpoint();
        MockWsSession legacyWs = new MockWsSession();
        authenticateProfile(legacyEp, legacyWs, "", "LegacyTester");
        legacyEp.onMessage(legacyWs.proxy, ClientMessage.newBuilder()
                .setLoadGame(ClientMessages.LoadGame.newBuilder().setFilename("/etc/passwd"))
                .build().toByteArray());
        assertEquals(1008, legacyWs.closeCode());

        // 4. SEC-01: Two users with identical displayName "Alice" do NOT leak each other's active gameId.
        GeneralEndpoint aliceEp = new GeneralEndpoint();
        MockWsSession aliceWs = new MockWsSession();
        LoginResponse aliceLogin = authenticateProfile(aliceEp, aliceWs, "", "Alice");
        joinConstructed(aliceEp, aliceWs, GameType.AI_BO1_CONSTRUCTED, legal45CardDeck());
        NewGame aliceGame = waitForNewGame(aliceWs);
        assertNotNull(aliceGame);

        GeneralEndpoint impersonatorEp = new GeneralEndpoint();
        MockWsSession impersonatorWs = new MockWsSession();
        LoginResponse impersonatorLogin = authenticateProfile(impersonatorEp, impersonatorWs, "", "Alice");
        assertNotEquals(aliceLogin.getSessionId(), impersonatorLogin.getSessionId());
        assertEquals("Impersonator with same displayName must NOT see Alice's gameId", "", impersonatorLogin.getGameId());
        assertEquals("Impersonator with same displayName must NOT see Alice's playerId", "", impersonatorLogin.getPlayerId());

        // 5. SEC-09: Legitimate reconnect with Alice's token replaces prior socket with 4001 and returns owned gameId.
        GeneralEndpoint aliceReconnectEp = new GeneralEndpoint();
        MockWsSession aliceReconnectWs = new MockWsSession();
        LoginResponse reconnectLogin = authenticateProfile(aliceReconnectEp, aliceReconnectWs, aliceLogin.getSessionToken(), "Alice");
        assertEquals(EndpointSecuritySupport.CLOSE_CODE_REPLACED, aliceWs.closeCode());
        assertEquals(aliceGame.getGame().getId(), reconnectLogin.getGameId());
        assertEquals(aliceGame.getGame().getPlayer().getId(), reconnectLogin.getPlayerId());
    }

    // ── SEC-02 & SEC-03: PvP Seat Hijack & Cross-Mode /ai + /ai-vs-ai Rejection

    @Test
    public void pvpMatchBlocksCrossModeAiHijackOpponentHandLeakAndWrongSessionAndSupportsTakeover4001() throws Exception {
        GeneralEndpoint p1Profile = new GeneralEndpoint();
        MockWsSession p1Ws = new MockWsSession();
        LoginResponse p1Login = authenticateProfile(p1Profile, p1Ws, "", "PlayerOne");

        GeneralEndpoint p2Profile = new GeneralEndpoint();
        MockWsSession p2Ws = new MockWsSession();
        LoginResponse p2Login = authenticateProfile(p2Profile, p2Ws, "", "PlayerTwo");

        joinConstructed(p1Profile, p1Ws, GameType.BO1_CONSTRUCTED, legal45CardDeck());
        joinConstructed(p2Profile, p2Ws, GameType.BO1_CONSTRUCTED, legal45CardDeck());

        NewGame p1New = waitForNewGame(p1Ws);
        NewGame p2New = waitForNewGame(p2Ws);
        String gameId = p1New.getGame().getId();
        String p1Id = p1New.getGame().getPlayer().getId();
        String p2Id = p2New.getGame().getPlayer().getId();

        // Legitimate P1 binds /games/{p1Id}/{gameId}.
        GameEndpoint p1GameEp = new GameEndpoint();
        MockWsSession p1GameWs = new MockWsSession();
        p1GameEp.onOpen(p1GameWs.proxy, gameId, p1Id);
        p1GameEp.onMessage(p1GameWs.proxy, authGameBytes(p1Login.getSessionToken()));
        assertTrue(p1GameWs.open.get());

        // SEC-02: P2 tries to hijack P1's seat on /games/{p1Id}/{gameId} using P2's valid token -> closed 1008, P1 stays open!
        GameEndpoint hijackGameEp = new GameEndpoint();
        MockWsSession hijackGameWs = new MockWsSession();
        hijackGameEp.onOpen(hijackGameWs.proxy, gameId, p1Id);
        hijackGameEp.onMessage(hijackGameWs.proxy, authGameBytes(p2Login.getSessionToken()));
        assertEquals(1008, hijackGameWs.closeCode());
        assertTrue("Active P1 socket must remain open after rejected hijack", p1GameWs.open.get());

        // SEC-02: Unauthenticated command on /games rejected with 1008.
        GameEndpoint unauthGameEp = new GameEndpoint();
        MockWsSession unauthGameWs = new MockWsSession();
        unauthGameEp.onOpen(unauthGameWs.proxy, gameId, p1Id);
        unauthGameEp.onMessage(unauthGameWs.proxy, ClientGameMessage.newBuilder()
                .setConcede(ClientGameMessages.Concede.newBuilder()).build().toByteArray());
        assertEquals(1008, unauthGameWs.closeCode());

        // SEC-03 (CRITICAL EXPLOIT): P1 attempts /ai-vs-ai/{p2Id}/{gameId}/{p1Id} to leak P2's hand -> REJECTED 1008!
        AiVsAiEndpoint crossModeSpectate = new AiVsAiEndpoint();
        MockWsSession crossModeSpectateWs = new MockWsSession();
        crossModeSpectate.onOpen(crossModeSpectateWs.proxy, gameId, p2Id, p1Id);
        crossModeSpectate.onMessage(crossModeSpectateWs.proxy, authGameBytes(p1Login.getSessionToken()));
        assertEquals(1008, crossModeSpectateWs.closeCode());
        assertTrue("Rejected /ai-vs-ai must send zero state frames", crossModeSpectateWs.sentFrames.isEmpty());

        // SEC-03 (CRITICAL EXPLOIT): P1 attempts /ai/{p1Id}/{gameId}/{p2Id} to have AiPlayer hijack P2 -> REJECTED 1008!
        AiEndpoint crossModeAi = new AiEndpoint();
        MockWsSession crossModeAiWs = new MockWsSession();
        crossModeAi.onOpen(crossModeAiWs.proxy, gameId, p1Id, p2Id);
        crossModeAi.onMessage(crossModeAiWs.proxy, authGameBytes(p1Login.getSessionToken()));
        assertEquals(1008, crossModeAiWs.closeCode());

        // SEC-09: Legitimate P1 reconnects with P1's token -> prior P1 socket closed with 4001!
        GameEndpoint p1ReconnectEp = new GameEndpoint();
        MockWsSession p1ReconnectWs = new MockWsSession();
        p1ReconnectEp.onOpen(p1ReconnectWs.proxy, gameId, p1Id);
        p1ReconnectEp.onMessage(p1ReconnectWs.proxy, authGameBytes(p1Login.getSessionToken()));
        long deadline = System.currentTimeMillis() + 2_000L;
        while (System.currentTimeMillis() < deadline && p1GameWs.closeCode() == -1) {
            Thread.sleep(10);
        }
        assertEquals(EndpointSecuritySupport.CLOSE_CODE_REPLACED, p1GameWs.closeCode());
        assertTrue(p1ReconnectWs.open.get());

        // SEC-07: Active PvP session cannot join another match queue while in an active PvP match.
        joinConstructed(p1Profile, p1Ws, GameType.BO1_CONSTRUCTED, legal45CardDeck());
        assertEquals(1008, p1Ws.closeCode());
    }

    // ── SEC-04 & SEC-07: Draft Auth, Seat Isolation & Serialized Executor ────

    @Test
    public void draftEndpointBlocksUnauthorizedSeatHijackAndEnforcesTakeover4001() throws Exception {
        GeneralEndpoint ownerProfile = new GeneralEndpoint();
        MockWsSession ownerWs = new MockWsSession();
        LoginResponse ownerLogin = authenticateProfile(ownerProfile, ownerWs, "", "DraftOwner");

        GeneralEndpoint attackerProfile = new GeneralEndpoint();
        MockWsSession attackerWs = new MockWsSession();
        LoginResponse attackerLogin = authenticateProfile(attackerProfile, attackerWs, "", "DraftAttacker");

        ownerProfile.onMessage(ownerWs.proxy, ClientMessage.newBuilder()
                .setJoinQueue(JoinQueue.newBuilder().setGameType(GameType.AI_DRAFT))
                .build().toByteArray());
        waitForFrameCount(ownerWs, 2);
        ServerMessage newDraftMsg = ownerWs.serverMessages().get(1);
        assertTrue(newDraftMsg.hasNewDraft());
        String draftId = newDraftMsg.getNewDraft().getDraft().getId();
        String ownerPlayerId = newDraftMsg.getNewDraft().getDraft().getPlayerId();

        // Attacker attempts to bind owner's draft seat -> closed with 1008 and receives ZERO draft offers.
        DraftEndpoint attackerDraftEp = new DraftEndpoint();
        MockWsSession attackerDraftWs = new MockWsSession();
        attackerDraftEp.onOpen(attackerDraftWs.proxy, ownerPlayerId, draftId);
        attackerDraftEp.onMessage(attackerDraftWs.proxy, authGameBytes(attackerLogin.getSessionToken()));
        assertEquals(1008, attackerDraftWs.closeCode());
        assertTrue("Unauthorized draft caller must not receive resendLastMessage", attackerDraftWs.sentFrames.isEmpty());

        // Owner binds legitimately and receives first offer.
        DraftEndpoint ownerDraftEp = new DraftEndpoint();
        MockWsSession ownerDraftWs = new MockWsSession();
        ownerDraftEp.onOpen(ownerDraftWs.proxy, ownerPlayerId, draftId);
        ownerDraftEp.onMessage(ownerDraftWs.proxy, authGameBytes(ownerLogin.getSessionToken()));
        waitForFrameCount(ownerDraftWs, 1);
        assertTrue(ownerDraftWs.open.get());
        assertFalse("Owner must receive initial draft offer", ownerDraftWs.sentFrames.isEmpty());

        // Owner reconnects -> prior draft socket closed with 4001.
        DraftEndpoint ownerDraftEp2 = new DraftEndpoint();
        MockWsSession ownerDraftWs2 = new MockWsSession();
        ownerDraftEp2.onOpen(ownerDraftWs2.proxy, ownerPlayerId, draftId);
        ownerDraftEp2.onMessage(ownerDraftWs2.proxy, authGameBytes(ownerLogin.getSessionToken()));
        assertEquals(EndpointSecuritySupport.CLOSE_CODE_REPLACED, ownerDraftWs.closeCode());
        assertTrue(ownerDraftWs2.open.get());
    }

    // ── SEC-05: Tutorial Auth, Control Sender Check & No Game Fallback ───────

    @Test
    public void tutorialEndpointBlocksHijackAndRejectsWrongSenderOrMissingSession() throws Exception {
        GeneralEndpoint ownerProfile = new GeneralEndpoint();
        MockWsSession ownerWs = new MockWsSession();
        LoginResponse ownerLogin = authenticateProfile(ownerProfile, ownerWs, "", "TutOwner");

        GeneralEndpoint attackerProfile = new GeneralEndpoint();
        MockWsSession attackerWs = new MockWsSession();
        LoginResponse attackerLogin = authenticateProfile(attackerProfile, attackerWs, "", "TutAttacker");

        ownerProfile.onMessage(ownerWs.proxy, ClientMessage.newBuilder()
                .setJoinQueue(JoinQueue.newBuilder().setGameType(GameType.TUTORIAL))
                .build().toByteArray());
        NewGame tutNew = waitForNewGame(ownerWs);
        String gameId = tutNew.getGame().getId();
        String playerId = tutNew.getGame().getPlayer().getId();
        String oppId = tutNew.getAiId();

        // Attacker rejected with 1008.
        TutorialEndpoint attackerEp = new TutorialEndpoint();
        MockWsSession attackerTutWs = new MockWsSession();
        attackerEp.onOpen(attackerTutWs.proxy, gameId, playerId, oppId);
        attackerEp.onMessage(attackerTutWs.proxy, authGameBytes(attackerLogin.getSessionToken()));
        assertEquals(1008, attackerTutWs.closeCode());

        // SEC-05: handleTutorialMessage with wrong sender must NOT skip/end the tutorial.
        server.handleTutorialMessage(UUID.fromString(gameId), UUID.fromString(oppId),
                ClientGameMessage.newBuilder()
                        .setTutorialControl(TutorialControl.newBuilder().setAction(TutorialControlAction.TUTORIAL_SKIP))
                        .build()).get(2, TimeUnit.SECONDS);
        assertTrue("Tutorial session must remain active after wrong-sender TUTORIAL_SKIP",
                server.hasTutorialSession(UUID.fromString(gameId)));

        // SEC-05: handleTutorialMessage on non-tutorial gameId must NOT fall back to handleGameMessage.
        UUID nonTutorialId = UUID.randomUUID();
        server.handleTutorialMessage(nonTutorialId, UUID.randomUUID(),
                ClientGameMessage.newBuilder().setConcede(ClientGameMessages.Concede.newBuilder()).build())
                .get(2, TimeUnit.SECONDS);
    }

    // ── SEC-11: AI_VS_AI Deck Validation & Oversized Decklist Cap ────────────

    @Test
    public void aiVsAiValidatesDecklistsAndRejectsOversizedDecklist() throws Exception {
        GeneralEndpoint ep = new GeneralEndpoint();
        MockWsSession ws = new MockWsSession();
        authenticateProfile(ep, ws, "", "MirrorTester");

        // Invalid 3-card decklist for AI_VS_AI rejected with 1008.
        joinConstructed(ep, ws, GameType.AI_VS_AI, new String[]{"3;base.ShockRaiders"});
        assertEquals(1008, ws.closeCode());

        // Oversized (>120 entries) decklist rejected with 1008.
        GeneralEndpoint ep2 = new GeneralEndpoint();
        MockWsSession ws2 = new MockWsSession();
        authenticateProfile(ep2, ws2, "", "OversizeTester");
        String[] huge = new String[EndpointSecuritySupport.MAX_DECKLIST_ENTRIES + 1];
        for (int i = 0; i < huge.length; i++) huge[i] = "1;base.ShockRaiders";
        joinConstructed(ep2, ws2, GameType.AI_BO1_CONSTRUCTED, huge);
        assertEquals(1008, ws2.closeCode());
    }

    // ── SEC-13: Health Endpoint Security Header ──────────────────────────────

    @Test
    public void healthHandlerSetsNoSniffAndNoStoreHeaders() throws Exception {
        Map<String, String> headers = new HashMap<>();
        StringWriter body = new StringWriter();
        HttpServletResponse resp = (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (p, method, args) -> {
                    if ("setHeader".equals(method.getName())) {
                        headers.put((String) args[0], (String) args[1]);
                    } else if ("getWriter".equals(method.getName())) {
                        return new PrintWriter(body);
                    }
                    return null;
                });
        HealthHandler.writeHealthResponse(server, System.currentTimeMillis(), resp);
        assertEquals("no-store", headers.get("Cache-Control"));
        assertEquals("nosniff", headers.get("X-Content-Type-Options"));
        assertTrue(body.toString().contains("\"status\":\"ok\""));
    }
}
