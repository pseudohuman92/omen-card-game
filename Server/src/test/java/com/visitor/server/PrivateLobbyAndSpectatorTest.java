package com.visitor.server;

import com.visitor.card.Card;
import com.visitor.game.GameStateDeltaBuilder;
import com.visitor.game.Player;
import com.visitor.game.parts.Game;
import com.visitor.game.parts.MatchStateInvariants;
import com.visitor.helpers.Arraylist;
import com.visitor.persistence.PlayerProfileRecord;
import com.visitor.persistence.PlayerRankRecord;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ClientGameMessages.AuthenticateGame;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ClientMessages;
import com.visitor.protocol.ClientMessages.Authenticate;
import com.visitor.protocol.ClientMessages.ClientMessage;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.ServerMessages;
import com.visitor.protocol.ServerMessages.ServerMessage;
import com.visitor.protocol.Types;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.websocket.CloseReason;
import javax.websocket.RemoteEndpoint;
import javax.websocket.Session;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

/**
 * Consolidated server regressions for {@code OMEN-SOCIAL-001}:
 * Private Match Lobbies (Constructed Bo1, Constructed Bo3, Draft 2P pod), Challenge Room Codes,
 * TTL expiry, non-ranked MMR invariant, public queue isolation, read-only Spectator Mode,
 * zero hidden-information leak projection, delta sync, Bo3 spectator transitions, and security.
 */
public class PrivateLobbyAndSpectatorTest {

    private GameServer previousServer;
    private GameServer server;
    private AtomicLong fakeClock;

    @Before
    public void setUp() {
        previousServer = GeneralEndpoint.gameServer;
        fakeClock = new AtomicLong(1_734_000_000_000L);
        server = new GameServer();
        server.setClockMillis(fakeClock::get);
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

    private static String[] legalSideboard6() {
        return new String[]{
                "3;base.SalvageOrdnanceShop",
                "3;base.AlchemicalCataclysm"
        };
    }

    private static final class MockWsSession {
        final AtomicBoolean open = new AtomicBoolean(true);
        final AtomicReference<CloseReason> closeReason = new AtomicReference<>();
        final List<byte[]> sentFrames = new CopyOnWriteArrayList<>();
        final Session proxy;

        MockWsSession() {
            RemoteEndpoint.Basic basic = (RemoteEndpoint.Basic) Proxy.newProxyInstance(
                    RemoteEndpoint.Basic.class.getClassLoader(),
                    new Class<?>[]{RemoteEndpoint.Basic.class},
                    (p, method, args) -> {
                        if ("sendBinary".equals(method.getName()) && args[0] instanceof ByteBuffer) {
                            ByteBuffer buf = ((ByteBuffer) args[0]).duplicate();
                            byte[] arr = new byte[buf.remaining()];
                            buf.get(arr);
                            sentFrames.add(arr);
                        } else if ("sendObject".equals(method.getName()) && args[0] instanceof byte[]) {
                            sentFrames.add((byte[]) args[0]);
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
                            case "getBasicRemote":
                                return basic;
                            case "getAsyncRemote":
                                return async;
                            case "close":
                                open.set(false);
                                if (args != null && args.length == 1 && args[0] instanceof CloseReason) {
                                    closeReason.set((CloseReason) args[0]);
                                } else {
                                    closeReason.set(new CloseReason(CloseReason.CloseCodes.NORMAL_CLOSURE, ""));
                                }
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
    }

    private static final class ProfileClient {
        final GeneralEndpoint endpoint = new GeneralEndpoint();
        final MockWsSession ws = new MockWsSession();
        ServerMessages.LoginResponse login;
        UUID sessionId;
        String token;
        String displayName;

        void connectAndAuth(String name) throws Exception {
            this.displayName = name;
            endpoint.onOpen(ws.proxy, name);
            ClientMessage auth = ClientMessage.newBuilder()
                    .setAuthenticate(Authenticate.newBuilder().setDisplayName(name))
                    .build();
            endpoint.onMessage(ws.proxy, auth.toByteArray());
            List<ServerMessage> msgs = waitForProfileFrames(1);
            assertFalse("Expected LoginResponse", msgs.isEmpty());
            assertTrue(msgs.get(0).hasLoginResponse());
            this.login = msgs.get(0).getLoginResponse();
            this.sessionId = UUID.fromString(login.getSessionId());
            this.token = login.getSessionToken();
        }

        void send(ClientMessage msg) {
            endpoint.onMessage(ws.proxy, msg.toByteArray());
        }

        List<ServerMessage> decodeAll() throws Exception {
            List<ServerMessage> out = new ArrayList<>();
            for (byte[] frame : ws.sentFrames) {
                out.add(ServerMessage.parseFrom(frame));
            }
            return out;
        }

        List<ServerMessage> waitForProfileFrames(int minCount) throws Exception {
            long deadline = System.currentTimeMillis() + 3_000L;
            while (ws.sentFrames.size() < minCount && System.currentTimeMillis() < deadline) {
                Thread.sleep(10L);
            }
            return decodeAll();
        }

        ServerMessages.NewGame waitForNewGame() throws Exception {
            long deadline = System.currentTimeMillis() + 4_000L;
            while (System.currentTimeMillis() < deadline) {
                for (ServerMessage m : decodeAll()) {
                    if (m.hasNewGame()) return m.getNewGame();
                }
                Thread.sleep(10L);
            }
            fail("Timed out waiting for NewGame for " + displayName);
            return null;
        }

        ServerMessages.NewDraft waitForNewDraft() throws Exception {
            long deadline = System.currentTimeMillis() + 4_000L;
            while (System.currentTimeMillis() < deadline) {
                for (ServerMessage m : decodeAll()) {
                    if (m.hasNewDraft()) return m.getNewDraft();
                }
                Thread.sleep(10L);
            }
            fail("Timed out waiting for NewDraft for " + displayName);
            return null;
        }

        Types.PrivateLobbyStateP lastLobbyUpdate() throws Exception {
            Types.PrivateLobbyStateP last = null;
            for (ServerMessage m : decodeAll()) {
                if (m.hasPrivateLobbyUpdate()) last = m.getPrivateLobbyUpdate().getLobby();
            }
            return last;
        }

        ServerMessages.JoinSpectateResponse lastSpectateResponse() throws Exception {
            ServerMessages.JoinSpectateResponse last = null;
            for (ServerMessage m : decodeAll()) {
                if (m.hasJoinSpectateResponse()) last = m.getJoinSpectateResponse();
            }
            return last;
        }
    }

    private static final class GameClient {
        final GameEndpoint endpoint = new GameEndpoint();
        final MockWsSession ws = new MockWsSession();
        String gameId;
        String playerId;

        void connectAndAuth(String gameId, String playerId, String token) throws Exception {
            this.gameId = gameId;
            this.playerId = playerId;
            endpoint.onOpen(ws.proxy, gameId, playerId);
            ClientGameMessage auth = ClientGameMessage.newBuilder()
                    .setAuthenticate(AuthenticateGame.newBuilder().setSessionToken(token))
                    .build();
            endpoint.onMessage(ws.proxy, auth.toByteArray());
            waitForFrames(1);
        }

        void send(ClientGameMessage msg) {
            endpoint.onMessage(ws.proxy, msg.toByteArray());
        }

        List<ServerGameMessage> decodeAll() throws Exception {
            List<ServerGameMessage> out = new ArrayList<>();
            for (byte[] frame : ws.sentFrames) {
                out.add(ServerGameMessage.parseFrom(frame));
            }
            return out;
        }

        List<ServerGameMessage> waitForFrames(int minCount) throws Exception {
            long deadline = System.currentTimeMillis() + 3_000L;
            while (ws.sentFrames.size() < minCount && System.currentTimeMillis() < deadline) {
                Thread.sleep(10L);
            }
            return decodeAll();
        }
    }

    private static final class SpectatorClient {
        final SpectatorEndpoint endpoint = new SpectatorEndpoint();
        final MockWsSession ws = new MockWsSession();

        void connectAndAuth(String gameId, String token) throws Exception {
            endpoint.onOpen(ws.proxy, gameId);
            ClientGameMessage auth = ClientGameMessage.newBuilder()
                    .setAuthenticate(AuthenticateGame.newBuilder().setSessionToken(token))
                    .build();
            endpoint.onMessage(ws.proxy, auth.toByteArray());
        }

        void send(ClientGameMessage msg) {
            endpoint.onMessage(ws.proxy, msg.toByteArray());
        }

        List<ServerGameMessage> decodeAll() throws Exception {
            List<ServerGameMessage> out = new ArrayList<>();
            for (byte[] frame : ws.sentFrames) {
                out.add(ServerGameMessage.parseFrom(frame));
            }
            return out;
        }

        List<ServerGameMessage> waitForFrames(int minCount) throws Exception {
            long deadline = System.currentTimeMillis() + 3_000L;
            while (ws.sentFrames.size() < minCount && System.currentTimeMillis() < deadline) {
                Thread.sleep(10L);
            }
            return decodeAll();
        }

        boolean waitForClosed(long timeoutMs) throws Exception {
            long deadline = System.currentTimeMillis() + timeoutMs;
            while (ws.open.get() && System.currentTimeMillis() < deadline) {
                Thread.sleep(10L);
            }
            return !ws.open.get();
        }
    }

    private static void waitForMatchIdle(Game game) {
        if (game == null) return;
        game.executeControl(() -> {}).join();
    }

    private static void waitForCondition(java.util.function.BooleanSupplier cond, long timeoutMs) throws Exception {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (!cond.getAsBoolean() && System.currentTimeMillis() < deadline) {
            Thread.sleep(10L);
        }
    }

    private static ClientMessage createLobbyMsg(Types.PrivateLobbyFormat format,
                                                boolean bo3,
                                                boolean allowSpectators,
                                                String[] deck,
                                                String[] sideboard) {
        ClientMessages.CreatePrivateLobby.Builder b = ClientMessages.CreatePrivateLobby.newBuilder()
                .setFormat(format)
                .setBestOfThree(bo3)
                .setAllowSpectators(allowSpectators);
        if (deck != null) b.addAllDecklist(Arrays.asList(deck));
        if (sideboard != null) b.addAllSideboard(Arrays.asList(sideboard));
        return ClientMessage.newBuilder().setCreatePrivateLobby(b).build();
    }

    private static ClientMessage joinLobbyMsg(String roomCode, String[] deck, String[] sideboard) {
        ClientMessages.JoinPrivateLobby.Builder b = ClientMessages.JoinPrivateLobby.newBuilder()
                .setRoomCode(roomCode);
        if (deck != null) b.addAllDecklist(Arrays.asList(deck));
        if (sideboard != null) b.addAllSideboard(Arrays.asList(sideboard));
        return ClientMessage.newBuilder().setJoinPrivateLobby(b).build();
    }

    // ── 1. Room Code Generation, Normalization, Collision Avoidance ─────────

    @Test
    public void roomCodeAlphabetExcludesAmbiguousCharactersAndNormalizesInputs() {
        assertEquals(32, PrivateLobbyManager.CODE_ALPHABET.length());
        assertEquals(-1, PrivateLobbyManager.CODE_ALPHABET.indexOf('O'));
        assertEquals(-1, PrivateLobbyManager.CODE_ALPHABET.indexOf('0'));
        assertEquals(-1, PrivateLobbyManager.CODE_ALPHABET.indexOf('I'));
        assertEquals(-1, PrivateLobbyManager.CODE_ALPHABET.indexOf('1'));

        assertEquals("K7M4PX", PrivateLobbyManager.normalizeRoomCode("  k7m-4px  "));
        assertEquals("K7M4PX", PrivateLobbyManager.normalizeRoomCode("K7M 4PX"));
        assertEquals("", PrivateLobbyManager.normalizeRoomCode("K7M4P0")); // 0 forbidden
        assertEquals("", PrivateLobbyManager.normalizeRoomCode("K7M4PO")); // O forbidden
        assertEquals("", PrivateLobbyManager.normalizeRoomCode("K7M4PI")); // I forbidden
        assertEquals("", PrivateLobbyManager.normalizeRoomCode("K7M4P1")); // 1 forbidden
        assertEquals("", PrivateLobbyManager.normalizeRoomCode("ABC"));
        assertEquals("", PrivateLobbyManager.normalizeRoomCode("ABCDEFGH"));
        assertEquals("", PrivateLobbyManager.normalizeRoomCode(null));
    }

    @Test
    public void roomCodeGenerationAvoidsWaitingAndActiveMatchCollisions() {
        // Deterministic RNG that outputs identical first 6 symbols twice, then a distinct 6-symbol sequence.
        final int[] sequence = {
                0, 1, 2, 3, 4, 5, // ABCDEF
                0, 1, 2, 3, 4, 5, // collides with waiting ABCDEF
                6, 7, 8, 9, 10, 11 // GHJKLM
        };
        final int[] cursor = {0};
        SecureRandom stubRng = new SecureRandom() {
            @Override
            public int nextInt(int bound) {
                int idx = cursor[0] < sequence.length ? sequence[cursor[0]++] : 0;
                return idx % bound;
            }
        };
        PrivateLobbyManager mgr = new PrivateLobbyManager(fakeClock::get, stubRng);
        PrivateLobbyManager.LobbyEntry first = mgr.createLobby(
                UUID.randomUUID(), "HostA",
                Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, false, true, legal45CardDeck(), null);
        PrivateLobbyManager.LobbyEntry second = mgr.createLobby(
                UUID.randomUUID(), "HostB",
                Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, false, true, legal45CardDeck(), null);
        assertNotEquals("Colliding room code must be re-rolled", first.roomCode, second.roomCode);
        assertEquals(6, first.roomCode.length());
        assertEquals(6, second.roomCode.length());

        // Move first code into active match map and verify collision avoidance against live match too.
        mgr.consumeWaitingLobby(first.roomCode);
        UUID liveMatchId = UUID.randomUUID();
        mgr.registerActiveMatch(first.roomCode, liveMatchId);
        assertEquals(liveMatchId, mgr.resolveActiveMatchByRoomCode(first.roomCode.toLowerCase()));
        mgr.unregisterActiveMatch(liveMatchId);
        assertNull(mgr.resolveActiveMatchByRoomCode(first.roomCode));
    }

    // ── 2. Private Constructed Bo1 & Public Queue Isolation ─────────────────

    @Test
    public void privateConstructedBo1LifecycleBypassesPublicQueueAndPreservesMmr() throws Exception {
        ProfileClient host = new ProfileClient();
        ProfileClient guest = new ProfileClient();
        host.connectAndAuth("HostAlpha");
        guest.connectAndAuth("GuestBeta");

        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, false, true, legal45CardDeck(), null));
        host.waitForProfileFrames(2);
        Types.PrivateLobbyStateP waiting = host.lastLobbyUpdate();
        assertNotNull(waiting);
        assertEquals(Types.PrivateLobbyStatus.PRIVATE_LOBBY_WAITING, waiting.getStatus());
        assertEquals(6, waiting.getRoomCode().length());
        assertTrue(waiting.getIsHost());
        assertTrue(waiting.getAllowSpectators());
        assertTrue("Public Bo1 queue must remain untouched", server.Bo1ConstructedQueue.isEmpty());

        // Guest joins using lowercased hyphenated code to test normalization.
        String formattedCode = waiting.getRoomCode().substring(0, 3).toLowerCase() + "-" + waiting.getRoomCode().substring(3).toLowerCase();
        guest.send(joinLobbyMsg(formattedCode, legal45CardDeck(), null));

        ServerMessages.NewGame hostNewGame = host.waitForNewGame();
        ServerMessages.NewGame guestNewGame = guest.waitForNewGame();
        assertEquals(hostNewGame.getGame().getId(), guestNewGame.getGame().getId());
        assertEquals(Types.GameType.BO1_CONSTRUCTED, hostNewGame.getGameType());
        assertTrue(hostNewGame.getIsPrivate());
        assertTrue(hostNewGame.getAllowSpectators());
        assertFalse(hostNewGame.getIsSpectator());
        assertEquals(waiting.getRoomCode(), hostNewGame.getRoomCode());
        assertEquals(waiting.getRoomCode(), guestNewGame.getRoomCode());
        assertTrue("Public Bo1 queue must remain empty after private match launch", server.Bo1ConstructedQueue.isEmpty());

        // Connect both seats, finish match via Concede, and confirm ZERO Ranked MMR/tier modification.
        GameClient hostGame = new GameClient();
        GameClient guestGame = new GameClient();
        String matchId = hostNewGame.getGame().getId();
        hostGame.connectAndAuth(matchId, hostNewGame.getGame().getPlayer().getId(), host.token);
        guestGame.connectAndAuth(matchId, guestNewGame.getGame().getPlayer().getId(), guest.token);

        hostGame.send(ClientGameMessage.newBuilder()
                .setConcede(ClientGameMessages.Concede.newBuilder()).build());
        waitForCondition(() -> !server.games.containsKey(UUID.fromString(matchId)), 4_000L);

        boolean hostSawEnd = false;
        for (ServerGameMessage m : hostGame.waitForFrames(2)) {
            if (m.hasGameEnd()) {
                hostSawEnd = true;
                assertFalse("Private Bo1 match must NOT attach RankUpdateP", m.getGameEnd().hasRankUpdate());
                assertFalse(m.getGameEnd().getWin());
            }
        }
        assertTrue("Host should receive GameEnd", hostSawEnd);

        PlayerProfileRecord hostProfile = server.getPersistenceProvider().profiles().findById(host.sessionId).orElseThrow();
        PlayerProfileRecord guestProfile = server.getPersistenceProvider().profiles().findById(guest.sessionId).orElseThrow();
        assertEquals(PlayerRankRecord.DEFAULT_RATING, hostProfile.constructedRank.rating);
        assertEquals(0, hostProfile.constructedRank.wins + hostProfile.constructedRank.losses);
        assertEquals(PlayerRankRecord.DEFAULT_RATING, guestProfile.constructedRank.rating);
        assertEquals(0, guestProfile.constructedRank.wins + guestProfile.constructedRank.losses);
    }

    // ── 3. Private Constructed Bo3 Lifecycle & Non-Ranked MMR ───────────────

    @Test
    public void privateConstructedBo3LifecyclePreservesMmrAndSideboardRules() throws Exception {
        ProfileClient host = new ProfileClient();
        ProfileClient guest = new ProfileClient();
        host.connectAndAuth("Bo3Host");
        guest.connectAndAuth("Bo3Guest");

        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, true, true,
                legal45CardDeck(), legalSideboard6()));
        host.waitForProfileFrames(2);
        String roomCode = host.lastLobbyUpdate().getRoomCode();
        assertTrue(server.Bo3ConstructedQueue.isEmpty());

        guest.send(joinLobbyMsg(roomCode, legal45CardDeck(), legalSideboard6()));
        ServerMessages.NewGame hostNg = host.waitForNewGame();
        ServerMessages.NewGame guestNg = guest.waitForNewGame();
        assertEquals(Types.GameType.BO3_CONSTRUCTED, hostNg.getGameType());
        assertTrue(hostNg.hasSeries());
        assertEquals(3, hostNg.getSeries().getBestOf());
        assertTrue(hostNg.getIsPrivate());
        assertTrue(server.Bo3ConstructedQueue.isEmpty());

        String seriesId = hostNg.getGame().getId();
        GameClient hostSock = new GameClient();
        GameClient guestSock = new GameClient();
        hostSock.connectAndAuth(seriesId, hostNg.getGame().getPlayer().getId(), host.token);
        guestSock.connectAndAuth(seriesId, guestNg.getGame().getPlayer().getId(), guest.token);

        // Forfeit entire Bo3 series -> verifies final settlement never alters Constructed MMR.
        hostSock.send(ClientGameMessage.newBuilder()
                .setForfeitSeries(ClientGameMessages.ForfeitSeries.newBuilder()).build());
        waitForCondition(() -> server.getBo3Series(UUID.fromString(seriesId)) == null, 4_000L);

        boolean sawComplete = false;
        for (ServerGameMessage m : guestSock.waitForFrames(2)) {
            if (m.hasGameEnd() && m.getGameEnd().getSeriesComplete()) {
                sawComplete = true;
                assertTrue(m.getGameEnd().getWin());
                assertFalse("Private Bo3 must NOT emit RankUpdateP", m.getGameEnd().hasRankUpdate());
            }
        }
        assertTrue("Guest must receive final Bo3 GameEnd", sawComplete);

        PlayerProfileRecord hostProfile = server.getPersistenceProvider().profiles().findById(host.sessionId).orElseThrow();
        PlayerProfileRecord guestProfile = server.getPersistenceProvider().profiles().findById(guest.sessionId).orElseThrow();
        assertEquals(PlayerRankRecord.DEFAULT_RATING, hostProfile.constructedRank.rating);
        assertEquals(PlayerRankRecord.DEFAULT_RATING, guestProfile.constructedRank.rating);
        assertEquals(0, hostProfile.constructedRank.losses);
        assertEquals(0, guestProfile.constructedRank.wins);
    }

    // ── 4. Private Draft 2P Pod & Public Draft Queue Isolation ──────────────

    @Test
    public void privateDraftPodStartsDirectlyWithoutTouchingPublicDraftQueue() throws Exception {
        ProfileClient host = new ProfileClient();
        ProfileClient guest = new ProfileClient();
        host.connectAndAuth("DraftHost");
        guest.connectAndAuth("DraftGuest");

        // No decklist required for Draft private lobby.
        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_DRAFT, false, true, null, null));
        host.waitForProfileFrames(2);
        Types.PrivateLobbyStateP waiting = host.lastLobbyUpdate();
        assertEquals(Types.PrivateLobbyStatus.PRIVATE_LOBBY_WAITING, waiting.getStatus());
        assertEquals(Types.PrivateLobbyFormat.PRIVATE_LOBBY_DRAFT, waiting.getFormat());
        assertTrue(server.P2DraftQueue.isEmpty());

        guest.send(joinLobbyMsg(waiting.getRoomCode(), null, null));
        ServerMessages.NewDraft hostDraft = host.waitForNewDraft();
        ServerMessages.NewDraft guestDraft = guest.waitForNewDraft();
        assertEquals(hostDraft.getDraft().getId(), guestDraft.getDraft().getId());
        assertTrue(hostDraft.getIsPrivate());
        assertTrue(hostDraft.getAllowSpectators());
        assertEquals(waiting.getRoomCode(), hostDraft.getRoomCode());
        assertTrue("Public P2DraftQueue must remain untouched", server.P2DraftQueue.isEmpty());

        UUID draftUuid = UUID.fromString(hostDraft.getDraft().getId());
        PrivateLobbyManager.PrivateDraftSettings settings =
                server.getPrivateLobbyManager().getPrivateDraftSettings(draftUuid);
        assertNotNull("Private draft settings should persist for post-draft match", settings);
        assertEquals(waiting.getRoomCode(), settings.roomCode);
        assertTrue(settings.allowSpectators);
    }

    // ── 5. Lobby Rejection, Cancel, Self-Join, TTL Expiry, Disconnect ───────

    @Test
    public void lobbyValidationRejectionsCancelAndExpiryBehaveCleanly() throws Exception {
        ProfileClient host = new ProfileClient();
        ProfileClient guest = new ProfileClient();
        ProfileClient intruder = new ProfileClient();
        host.connectAndAuth("HostValid");
        guest.connectAndAuth("GuestValid");
        intruder.connectAndAuth("Intruder");

        // Invalid deck on create -> structured rejection, socket stays open!
        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, false, true,
                new String[]{"3;base.CinderMilitant"}, null));
        host.waitForProfileFrames(2);
        assertEquals(Types.PrivateLobbyStatus.PRIVATE_LOBBY_REJECTED, host.lastLobbyUpdate().getStatus());
        assertTrue("Profile socket must remain open after deck validation error", host.ws.open.get());

        // Create valid lobby
        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, false, true,
                legal45CardDeck(), null));
        host.waitForProfileFrames(3);
        String roomCode = host.lastLobbyUpdate().getRoomCode();
        assertEquals(Types.PrivateLobbyStatus.PRIVATE_LOBBY_WAITING, host.lastLobbyUpdate().getStatus());

        // Host cannot join own lobby
        host.send(joinLobbyMsg(roomCode, legal45CardDeck(), null));
        host.waitForProfileFrames(4);
        assertEquals(Types.PrivateLobbyStatus.PRIVATE_LOBBY_REJECTED, host.lastLobbyUpdate().getStatus());
        assertTrue(host.lastLobbyUpdate().getErrorMessage().contains("own private lobby"));

        // Non-host cannot cancel lobby
        intruder.send(ClientMessage.newBuilder()
                .setCancelPrivateLobby(ClientMessages.CancelPrivateLobby.newBuilder().setRoomCode(roomCode))
                .build());
        intruder.waitForProfileFrames(2);
        assertEquals(Types.PrivateLobbyStatus.PRIVATE_LOBBY_REJECTED, intruder.lastLobbyUpdate().getStatus());
        assertNotNull("Lobby must remain open after unauthorized cancel attempt",
                server.getPrivateLobbyManager().getWaitingLobby(roomCode));

        // Guest with illegal deck rejected without destroying waiting lobby
        guest.send(joinLobbyMsg(roomCode, new String[]{"3;base.CinderMilitant"}, null));
        guest.waitForProfileFrames(2);
        assertEquals(Types.PrivateLobbyStatus.PRIVATE_LOBBY_REJECTED, guest.lastLobbyUpdate().getStatus());
        assertNotNull("Waiting lobby must survive failed guest deck validation",
                server.getPrivateLobbyManager().getWaitingLobby(roomCode));

        // Host cancels lobby -> subsequent join rejected
        host.send(ClientMessage.newBuilder()
                .setCancelPrivateLobby(ClientMessages.CancelPrivateLobby.newBuilder().setRoomCode(roomCode))
                .build());
        host.waitForProfileFrames(5);
        assertEquals(Types.PrivateLobbyStatus.PRIVATE_LOBBY_CANCELLED, host.lastLobbyUpdate().getStatus());

        guest.send(joinLobbyMsg(roomCode, legal45CardDeck(), null));
        guest.waitForProfileFrames(3);
        assertEquals(Types.PrivateLobbyStatus.PRIVATE_LOBBY_REJECTED, guest.lastLobbyUpdate().getStatus());
    }

    @Test
    public void idlePrivateLobbyExpiresAfterBoundedTtlAndNotifiesHost() throws Exception {
        server.setPrivateLobbyTtlMillis(5_000L);
        ProfileClient host = new ProfileClient();
        ProfileClient guest = new ProfileClient();
        host.connectAndAuth("TtlHost");
        guest.connectAndAuth("TtlGuest");

        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, false, true,
                legal45CardDeck(), null));
        host.waitForProfileFrames(2);
        String code = host.lastLobbyUpdate().getRoomCode();
        assertEquals(1, server.getPrivateLobbyManager().getWaitingLobbyCount());

        fakeClock.addAndGet(6_000L);
        assertEquals(1, server.evictExpiredPrivateLobbies());
        assertEquals(0, server.getPrivateLobbyManager().getWaitingLobbyCount());

        host.waitForProfileFrames(3);
        assertEquals(Types.PrivateLobbyStatus.PRIVATE_LOBBY_EXPIRED, host.lastLobbyUpdate().getStatus());

        guest.send(joinLobbyMsg(code, legal45CardDeck(), null));
        guest.waitForProfileFrames(2);
        assertEquals(Types.PrivateLobbyStatus.PRIVATE_LOBBY_EXPIRED, guest.lastLobbyUpdate().getStatus());
    }

    @Test
    public void hostDisconnectAutoCancelsWaitingLobby() throws Exception {
        ProfileClient host = new ProfileClient();
        host.connectAndAuth("DisconnectHost");
        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_DRAFT, false, true, null, null));
        host.waitForProfileFrames(2);
        String code = host.lastLobbyUpdate().getRoomCode();
        assertNotNull(server.getPrivateLobbyManager().getWaitingLobby(code));

        host.endpoint.onClose(host.ws.proxy);
        assertNull("Disconnecting host must clean up waiting lobby",
                server.getPrivateLobbyManager().getWaitingLobby(code));
    }

    // ── 6. Spectator Zero Hidden-Information Leak Invariant ─────────────────

    @Test
    public void spectatorProjectionLeaksZeroHiddenInformationAcrossPrivateAndPublicReveals() {
        Game game = new Game(42L);
        try {
            Player p1 = new Player(game, "SeatOne", legal45CardDeck());
            Player p2 = new Player(game, "SeatTwo", legal45CardDeck());
            game.addPlayers(p1, p2);
            waitForMatchIdle(game);

            game.executeControl(() -> {
                // Initial state: 5 unrevealed cards in each hand, 40 in each deck.
                Types.GameStateP spec = game.toSpectatorGameState().build();
                assertEquals(p1.getId().toString(), spec.getPlayer().getId());
                assertEquals(p2.getId().toString(), spec.getOpponent().getId());
                assertEquals(5, spec.getPlayer().getHandSize());
                assertEquals(5, spec.getOpponent().getHandSize());
                assertEquals("Seat1 unrevealed hand must be empty in spectator view", 0, spec.getPlayer().getHandCount());
                assertEquals("Seat2 unrevealed hand must be empty in spectator view", 0, spec.getOpponent().getHandCount());
                assertEquals("Seat1 deckColors must be empty in spectator view", 0, spec.getPlayer().getDeckColorsCount());
                assertEquals("Seat2 deckColors must be empty in spectator view", 0, spec.getOpponent().getDeckColorsCount());
                assertEquals(40, spec.getPlayer().getDeckSize());
                assertEquals(40, spec.getOpponent().getDeckSize());
                game.validateSpectatorPrivacyInvariants();
                game.validatePerspectivePrivacyInvariants();

                // Private 1-player peek (e.g. Ledger Audit / Compliance Hold) MUST remain hidden from spectators!
                Card p2Secret = p2.hand.get(0);
                game.revealCardTo(p1.getId(), p2Secret);
                assertTrue("Player 1 can see privately peeked card", game.isCardRevealedTo(p1.getId(), p2Secret.getId()));
                assertFalse("Privately peeked card must NOT count as publicly revealed",
                        game.isCardPubliclyRevealed(p2Secret.getId()));
                Types.GameStateP specAfterPrivatePeek = game.toSpectatorGameState().build();
                assertEquals("Spectator must NOT see privately peeked opponent card",
                        0, specAfterPrivatePeek.getOpponent().getHandCount());
                MatchStateInvariants.validateSpectatorPrivacy(game);

                // Public reveal (revealCardToAllPlayers) IS visible to spectators with actionable flags stripped!
                Card p1Public = p1.hand.get(0);
                game.revealCardToAllPlayers(p1Public);
                assertTrue(game.isCardPubliclyRevealed(p1Public.getId()));
                Types.GameStateP specAfterPublic = game.toSpectatorGameState().build();
                assertEquals(1, specAfterPublic.getPlayer().getHandCount());
                assertEquals(p1Public.getId().toString(), specAfterPublic.getPlayer().getHand(0).getId());
                assertFalse(specAfterPublic.getPlayer().getHand(0).getPlayable().getCanPlay());
                assertFalse(specAfterPublic.getPlayer().getHand(0).getStudiable().getCanStudy());
                assertEquals(0, specAfterPublic.getPlayer().getHand(0).getPlayable().getPlayTargetsCount());
                MatchStateInvariants.validateSpectatorPrivacy(game);

                // Ambiguity / clearing visibility removes card from spectator view immediately.
                game.clearCardVisibilityForViewer(p1Public.getId(), p2.getId());
                assertFalse(game.isCardPubliclyRevealed(p1Public.getId()));
                Types.GameStateP specAfterClear = game.toSpectatorGameState().build();
                assertEquals(0, specAfterClear.getPlayer().getHandCount());
                MatchStateInvariants.validateSpectatorPrivacy(game);
            }).join();
        } finally {
            game.close();
        }
    }

    // ── 7. Spectator Join, Live Delta Sync, Resync, Leave, & Security ───────

    @Test
    public void spectatorJoinByRoomCodeAndMatchIdStreamsRedactedUpdatesAndEnforcesReadOnly() throws Exception {
        ProfileClient host = new ProfileClient();
        ProfileClient guest = new ProfileClient();
        ProfileClient specProfile = new ProfileClient();
        host.connectAndAuth("LiveHost");
        guest.connectAndAuth("LiveGuest");
        specProfile.connectAndAuth("LiveWatcher");

        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, false, true,
                legal45CardDeck(), null));
        host.waitForProfileFrames(2);
        String roomCode = host.lastLobbyUpdate().getRoomCode();

        guest.send(joinLobbyMsg(roomCode, legal45CardDeck(), null));
        ServerMessages.NewGame hostNg = host.waitForNewGame();
        ServerMessages.NewGame guestNg = guest.waitForNewGame();
        String matchId = hostNg.getGame().getId();
        UUID matchUuid = UUID.fromString(matchId);

        GameClient hostGame = new GameClient();
        GameClient guestGame = new GameClient();
        hostGame.connectAndAuth(matchId, hostNg.getGame().getPlayer().getId(), host.token);
        guestGame.connectAndAuth(matchId, guestNg.getGame().getPlayer().getId(), guest.token);

        // Participant attempting to spectate own match is rejected cleanly.
        host.send(ClientMessage.newBuilder()
                .setJoinSpectate(ClientMessages.JoinSpectate.newBuilder().setMatchOrRoomCode(roomCode))
                .build());
        waitForCondition(() -> {
            try { return host.lastSpectateResponse() != null; } catch (Exception e) { return false; }
        }, 3_000L);
        assertFalse("Participant cannot spectate own match", host.lastSpectateResponse().getSuccess());

        // Spectator joins via room code -> gets redacted snapshot!
        specProfile.send(ClientMessage.newBuilder()
                .setJoinSpectate(ClientMessages.JoinSpectate.newBuilder().setMatchOrRoomCode(roomCode))
                .build());
        waitForCondition(() -> {
            try { return specProfile.lastSpectateResponse() != null; } catch (Exception e) { return false; }
        }, 3_000L);
        ServerMessages.JoinSpectateResponse joinResp = specProfile.lastSpectateResponse();
        assertTrue(joinResp.getSuccess());
        assertTrue(joinResp.getIsSpectator());
        assertEquals(matchId, joinResp.getMatchId());
        assertEquals(roomCode, joinResp.getRoomCode());
        assertEquals(0, joinResp.getGame().getPlayer().getHandCount());
        assertEquals(0, joinResp.getGame().getOpponent().getHandCount());
        assertEquals(0, joinResp.getGame().getPlayer().getDeckColorsCount());
        assertEquals(0, joinResp.getGame().getOpponent().getDeckColorsCount());

        // Spectator connects to /spectate/{gameID}
        SpectatorClient specSock = new SpectatorClient();
        specSock.connectAndAuth(matchId, specProfile.token);
        List<ServerGameMessage> initialFrames = specSock.waitForFrames(2);
        Types.GameStateP currentSpecState = null;
        int observedCount = 0;
        for (ServerGameMessage m : initialFrames) {
            if (m.hasUpdateGameStateP()) {
                currentSpecState = m.getUpdateGameStateP().getGame();
            } else if (m.hasSpectatorStatusUpdate()) {
                observedCount = m.getSpectatorStatusUpdate().getSpectatorCount();
            }
        }
        assertNotNull("Spectator should receive initial UpdateGameStateP", currentSpecState);
        assertEquals(1, observedCount);
        assertEquals(0, currentSpecState.getPlayer().getHandCount());
        assertEquals(0, currentSpecState.getOpponent().getHandCount());

        // Both players Keep opening hands -> spectator receives live redacted update/delta!
        Game liveGame = server.games.get(matchUuid);
        assertNotNull(liveGame);
        int beforeFrames = specSock.ws.sentFrames.size();
        hostGame.send(ClientGameMessage.newBuilder().setKeep(ClientGameMessages.Keep.newBuilder()).build());
        guestGame.send(ClientGameMessage.newBuilder().setKeep(ClientGameMessages.Keep.newBuilder()).build());
        waitForCondition(() -> liveGame.getPhase() != Types.Phase.REDRAW, 3_000L);
        waitForMatchIdle(liveGame);
        List<ServerGameMessage> afterKeep = specSock.waitForFrames(beforeFrames + 2);
        for (int i = beforeFrames; i < afterKeep.size(); i++) {
            ServerGameMessage m = afterKeep.get(i);
            if (m.hasUpdateGameStateP()) {
                currentSpecState = m.getUpdateGameStateP().getGame();
            } else if (m.hasApplyGameStateDeltaP()) {
                currentSpecState = GameStateDeltaBuilder.applyDelta(
                        currentSpecState, m.getApplyGameStateDeltaP().getDelta());
            }
        }
        assertEquals(0, currentSpecState.getPlayer().getHandCount());
        assertEquals(0, currentSpecState.getOpponent().getHandCount());
        assertEquals(0, currentSpecState.getPlayer().getDeckColorsCount());
        assertEquals(0, currentSpecState.getOpponent().getDeckColorsCount());

        // RequestResync works cleanly for spectator without disconnecting.
        int beforeResync = specSock.ws.sentFrames.size();
        specSock.send(ClientGameMessage.newBuilder()
                .setRequestResync(ClientGameMessages.RequestResync.newBuilder()
                        .setLastKnownRevision(currentSpecState.getRevision())
                        .setReason("test_resync"))
                .build());
        waitForMatchIdle(liveGame);
        List<ServerGameMessage> afterResync = specSock.waitForFrames(beforeResync + 1);
        boolean sawResyncFull = false;
        for (int i = beforeResync; i < afterResync.size(); i++) {
            if (afterResync.get(i).hasUpdateGameStateP()) {
                sawResyncFull = true;
            }
        }
        assertTrue("RequestResync must return full UpdateGameStateP", sawResyncFull);
        assertTrue("Spectator socket stays open after RequestResync", specSock.ws.open.get());

        // Public revealCards reaches spectator with redacted flags; EmoteEvent reaches spectator.
        int beforeReveal = specSock.ws.sentFrames.size();
        liveGame.executeControl(() -> {
            Player p1 = liveGame.getPlayerView(liveGame.getPrimarySpectatorSeatId());
            liveGame.revealCards(new Arraylist<>(p1.hand.get(0)), "Public reveal check");
            liveGame.broadcastEmote(p1.getId(), "emote_salute", fakeClock.get());
        }).join();
        List<ServerGameMessage> afterPublic = specSock.waitForFrames(beforeReveal + 2);
        boolean sawReveal = false;
        boolean sawEmote = false;
        for (int i = beforeReveal; i < afterPublic.size(); i++) {
            ServerGameMessage m = afterPublic.get(i);
            if (m.hasRevealCards()) {
                sawReveal = true;
                assertFalse(m.getRevealCards().getCards(0).getPlayable().getCanPlay());
            } else if (m.hasEmoteEvent()) {
                sawEmote = true;
                assertEquals("emote_salute", m.getEmoteEvent().getEmoteId());
            }
        }
        assertTrue("Spectator receives public RevealCards", sawReveal);
        assertTrue("Spectator receives public EmoteEvent", sawEmote);

        // Clean LeaveSpectate closes spectator socket (1000) without affecting live match!
        specSock.send(ClientGameMessage.newBuilder()
                .setLeaveSpectate(ClientGameMessages.LeaveSpectate.newBuilder()).build());
        assertTrue(specSock.waitForClosed(2_000L));
        assertEquals(CloseReason.CloseCodes.NORMAL_CLOSURE.getCode(), specSock.ws.closeCode());
        waitForMatchIdle(liveGame);
        assertEquals(0, liveGame.getSpectatorCount());
        assertFalse("Match must remain active after spectator leaves", liveGame.isEnded());

        // Second spectator joins by matchId, then attempts forbidden write command (Pass) -> closed 1008!
        ProfileClient badSpecProfile = new ProfileClient();
        badSpecProfile.connectAndAuth("RogueSpectator");
        badSpecProfile.send(ClientMessage.newBuilder()
                .setJoinSpectate(ClientMessages.JoinSpectate.newBuilder().setMatchOrRoomCode(matchId))
                .build());
        waitForCondition(() -> {
            try { return badSpecProfile.lastSpectateResponse() != null; } catch (Exception e) { return false; }
        }, 3_000L);
        assertTrue("Spectate by raw matchId succeeds when allowSpectators=true",
                badSpecProfile.lastSpectateResponse().getSuccess());

        SpectatorClient rogueSock = new SpectatorClient();
        rogueSock.connectAndAuth(matchId, badSpecProfile.token);
        rogueSock.waitForFrames(1);
        Types.Phase phaseBefore = liveGame.getPhase();
        UUID activeBefore = liveGame.getActivePlayer();

        rogueSock.send(ClientGameMessage.newBuilder().setPass(ClientGameMessages.Pass.newBuilder()).build());
        assertTrue("Forbidden Pass from spectator must close socket", rogueSock.waitForClosed(2_000L));
        assertEquals(CloseReason.CloseCodes.VIOLATED_POLICY.getCode(), rogueSock.ws.closeCode());
        waitForMatchIdle(liveGame);
        assertEquals("Match phase must be untouched by rejected spectator command", phaseBefore, liveGame.getPhase());
        assertEquals("Match activePlayer must be untouched by rejected spectator command", activeBefore, liveGame.getActivePlayer());
    }

    @Test
    public void spectatingDisabledMatchAndUnauthorizedSocketsAreRejectedWithZeroFrames() throws Exception {
        ProfileClient host = new ProfileClient();
        ProfileClient guest = new ProfileClient();
        ProfileClient spec = new ProfileClient();
        host.connectAndAuth("ClosedSpecHost");
        guest.connectAndAuth("ClosedSpecGuest");
        spec.connectAndAuth("BlockedSpec");

        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, false, false,
                legal45CardDeck(), null));
        host.waitForProfileFrames(2);
        String roomCode = host.lastLobbyUpdate().getRoomCode();
        guest.send(joinLobbyMsg(roomCode, legal45CardDeck(), null));
        ServerMessages.NewGame hostNg = host.waitForNewGame();
        String matchId = hostNg.getGame().getId();

        // Profile JoinSpectate rejected cleanly.
        spec.send(ClientMessage.newBuilder()
                .setJoinSpectate(ClientMessages.JoinSpectate.newBuilder().setMatchOrRoomCode(roomCode))
                .build());
        waitForCondition(() -> {
            try { return spec.lastSpectateResponse() != null; } catch (Exception e) { return false; }
        }, 3_000L);
        assertFalse(spec.lastSpectateResponse().getSuccess());
        assertTrue(spec.lastSpectateResponse().getErrorMessage().contains("disabled"));

        // Direct /spectate/{gameID} socket closed with 1008 and ZERO frames!
        SpectatorClient direct = new SpectatorClient();
        direct.connectAndAuth(matchId, spec.token);
        assertTrue(direct.waitForClosed(2_000L));
        assertEquals(CloseReason.CloseCodes.VIOLATED_POLICY.getCode(), direct.ws.closeCode());
        assertTrue("Rejected spectator socket must receive ZERO state frames", direct.ws.sentFrames.isEmpty());

        // Unknown match ID rejected cleanly.
        spec.send(ClientMessage.newBuilder()
                .setJoinSpectate(ClientMessages.JoinSpectate.newBuilder().setMatchOrRoomCode("ZZZZZZ"))
                .build());
        waitForCondition(() -> spec.ws.sentFrames.size() >= 3, 3_000L);
        assertFalse(spec.lastSpectateResponse().getSuccess());

        // Invalid token on /spectate/{gameID} rejected with 1008 and zero frames.
        SpectatorClient badToken = new SpectatorClient();
        badToken.connectAndAuth(matchId, "forged-invalid-token");
        assertTrue(badToken.waitForClosed(2_000L));
        assertEquals(CloseReason.CloseCodes.VIOLATED_POLICY.getCode(), badToken.ws.closeCode());
        assertTrue(badToken.ws.sentFrames.isEmpty());
    }

    // ── 8. Multiple Concurrent Spectators & Terminal Match End Cleanup ──────

    @Test
    public void multipleSpectatorsReceiveTerminalGameEndAndCleanDisconnect() throws Exception {
        ProfileClient host = new ProfileClient();
        ProfileClient guest = new ProfileClient();
        host.connectAndAuth("MultiHost");
        guest.connectAndAuth("MultiGuest");

        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, false, true,
                legal45CardDeck(), null));
        host.waitForProfileFrames(2);
        String roomCode = host.lastLobbyUpdate().getRoomCode();
        guest.send(joinLobbyMsg(roomCode, legal45CardDeck(), null));
        ServerMessages.NewGame hostNg = host.waitForNewGame();
        ServerMessages.NewGame guestNg = guest.waitForNewGame();
        String matchId = hostNg.getGame().getId();

        GameClient hostSock = new GameClient();
        GameClient guestSock = new GameClient();
        hostSock.connectAndAuth(matchId, hostNg.getGame().getPlayer().getId(), host.token);
        guestSock.connectAndAuth(matchId, guestNg.getGame().getPlayer().getId(), guest.token);

        List<SpectatorClient> watchers = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            ProfileClient sp = new ProfileClient();
            sp.connectAndAuth("Watcher" + i);
            SpectatorClient sc = new SpectatorClient();
            sc.connectAndAuth(matchId, sp.token);
            sc.waitForFrames(2);
            watchers.add(sc);
        }

        Game live = server.games.get(UUID.fromString(matchId));
        waitForMatchIdle(live);
        assertEquals(3, live.getSpectatorCount());

        // Concede match -> all 3 spectators receive redacted GameEnd(is_spectator=true).
        hostSock.send(ClientGameMessage.newBuilder().setConcede(ClientGameMessages.Concede.newBuilder()).build());
        waitForCondition(() -> !server.games.containsKey(UUID.fromString(matchId)), 4_000L);

        for (SpectatorClient sc : watchers) {
            boolean sawEnd = false;
            for (ServerGameMessage m : sc.waitForFrames(3)) {
                if (m.hasGameEnd()) {
                    sawEnd = true;
                    assertTrue(m.getGameEnd().getIsSpectator());
                    assertFalse(m.getGameEnd().hasRankUpdate());
                    assertEquals(guestNg.getGame().getPlayer().getId(), m.getGameEnd().getWinnerPlayerId());
                    assertEquals(0, m.getGameEnd().getGame().getPlayer().getHandCount());
                    assertEquals(0, m.getGameEnd().getGame().getOpponent().getHandCount());
                }
            }
            assertTrue("Every concurrent spectator must receive terminal GameEnd", sawEnd);
        }
        assertNull("Ended match room code must be unregistered",
                server.getPrivateLobbyManager().resolveActiveMatchByRoomCode(roomCode));
    }

    // ── 9. Bo3 Spectator Transition Across Sideboarding into Game 2 ─────────

    @Test
    public void bo3SpectatorSurvivesBetweenGameSideboardingWithoutDeckLeakAndSeesGame2() throws Exception {
        ProfileClient host = new ProfileClient();
        ProfileClient guest = new ProfileClient();
        ProfileClient specProfile = new ProfileClient();
        host.connectAndAuth("Bo3SpecHost");
        guest.connectAndAuth("Bo3SpecGuest");
        specProfile.connectAndAuth("Bo3Watcher");

        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, true, true,
                legal45CardDeck(), legalSideboard6()));
        host.waitForProfileFrames(2);
        String roomCode = host.lastLobbyUpdate().getRoomCode();
        guest.send(joinLobbyMsg(roomCode, legal45CardDeck(), legalSideboard6()));

        ServerMessages.NewGame hostNg = host.waitForNewGame();
        ServerMessages.NewGame guestNg = guest.waitForNewGame();
        String seriesId = hostNg.getGame().getId();

        GameClient hostSock = new GameClient();
        GameClient guestSock = new GameClient();
        hostSock.connectAndAuth(seriesId, hostNg.getGame().getPlayer().getId(), host.token);
        guestSock.connectAndAuth(seriesId, guestNg.getGame().getPlayer().getId(), guest.token);

        SpectatorClient specSock = new SpectatorClient();
        specSock.connectAndAuth(seriesId, specProfile.token);
        specSock.waitForFrames(2);

        // End Game 1 -> series enters between-game sideboarding!
        int beforeG1End = specSock.ws.sentFrames.size();
        hostSock.send(ClientGameMessage.newBuilder().setConcede(ClientGameMessages.Concede.newBuilder()).build());
        waitForCondition(() -> {
            Bo3Series s = server.getBo3Series(UUID.fromString(seriesId));
            return s != null && s.isSideboarding();
        }, 4_000L);

        List<ServerGameMessage> sideboardPhaseMsgs = specSock.waitForFrames(beforeG1End + 2);
        boolean sawInterEnd = false;
        boolean sawSideboardStatus = false;
        for (int i = beforeG1End; i < sideboardPhaseMsgs.size(); i++) {
            ServerGameMessage m = sideboardPhaseMsgs.get(i);
            assertFalse("Spectator must NEVER receive private SideboardUpdate", m.hasSideboardUpdate());
            if (m.hasGameEnd() && !m.getGameEnd().getSeriesComplete()) {
                sawInterEnd = true;
                assertTrue(m.getGameEnd().getIsSpectator());
            } else if (m.hasSpectatorStatusUpdate() && m.getSpectatorStatusUpdate().getSideboarding()) {
                sawSideboardStatus = true;
                assertEquals(1, m.getSpectatorStatusUpdate().getSpectatorCount());
            }
        }
        assertTrue("Spectator receives intermediate Bo3 GameEnd", sawInterEnd);
        assertTrue("Spectator receives public sideboarding status update", sawSideboardStatus);
        assertTrue("Spectator socket stays open through sideboarding", specSock.ws.open.get());

        // Both players ready sideboards -> Game 2 starts and spectator receives redacted SeriesNextGame!
        int beforeG2 = specSock.ws.sentFrames.size();
        ClientGameMessage readySubmit = ClientGameMessage.newBuilder()
                .setSubmitSideboard(ClientGameMessages.SubmitSideboard.newBuilder()
                        .addAllMainDeck(Arrays.asList(legal45CardDeck()))
                        .addAllSideboard(Arrays.asList(legalSideboard6()))
                        .setReady(true))
                .build();
        hostSock.send(readySubmit);
        guestSock.send(readySubmit);

        waitForCondition(() -> {
            Bo3Series s = server.getBo3Series(UUID.fromString(seriesId));
            return s != null && s.isPlaying() && s.getCurrentGameNumber() == 2;
        }, 4_000L);

        List<ServerGameMessage> g2Msgs = specSock.waitForFrames(beforeG2 + 1);
        boolean sawNextGame = false;
        for (int i = beforeG2; i < g2Msgs.size(); i++) {
            ServerGameMessage m = g2Msgs.get(i);
            if (m.hasSeriesNextGame()) {
                sawNextGame = true;
                Types.GameStateP g2State = m.getSeriesNextGame().getGame();
                assertEquals(2, m.getSeriesNextGame().getSeries().getCurrentGameNumber());
                assertEquals(0, g2State.getPlayer().getHandCount());
                assertEquals(0, g2State.getOpponent().getHandCount());
                assertEquals(0, g2State.getPlayer().getDeckColorsCount());
                assertEquals(0, g2State.getOpponent().getDeckColorsCount());
            }
        }
        assertTrue("Spectator receives redacted SeriesNextGame for Game 2", sawNextGame);
    }

    @Test
    public void privateLobbySpectatorBlocksAllWriteCommands() throws Exception {
        ProfileClient host = new ProfileClient();
        ProfileClient guest = new ProfileClient();
        host.connectAndAuth("WriteGuardHost");
        guest.connectAndAuth("WriteGuardGuest");

        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, false, true,
                legal45CardDeck(), null));
        host.waitForProfileFrames(2);
        String roomCode = host.lastLobbyUpdate().getRoomCode();
        guest.send(joinLobbyMsg(roomCode, legal45CardDeck(), null));
        ServerMessages.NewGame hostNg = host.waitForNewGame();
        String matchId = hostNg.getGame().getId();

        ClientGameMessage[] forbiddenWrites = new ClientGameMessage[]{
                ClientGameMessage.newBuilder().setConcede(ClientGameMessages.Concede.newBuilder()).build(),
                ClientGameMessage.newBuilder().setKeep(ClientGameMessages.Keep.newBuilder()).build(),
                ClientGameMessage.newBuilder().setRedraw(ClientGameMessages.Redraw.newBuilder()).build(),
                ClientGameMessage.newBuilder().setSendEmote(ClientGameMessages.SendEmote.newBuilder().setEmoteId("emote_gg")).build(),
                ClientGameMessage.newBuilder().setForfeitSeries(ClientGameMessages.ForfeitSeries.newBuilder()).build(),
        };

        for (int i = 0; i < forbiddenWrites.length; i++) {
            ProfileClient watcher = new ProfileClient();
            watcher.connectAndAuth("WriteTester" + i);
            SpectatorClient sc = new SpectatorClient();
            sc.connectAndAuth(matchId, watcher.token);
            sc.waitForFrames(1);
            sc.send(forbiddenWrites[i]);
            assertTrue("Write payload " + forbiddenWrites[i].getPayloadCase() + " must close spectator socket",
                    sc.waitForClosed(2_000L));
            assertEquals(CloseReason.CloseCodes.VIOLATED_POLICY.getCode(), sc.ws.closeCode());
        }
        assertFalse("Match must survive all rejected spectator write attempts",
                server.games.get(UUID.fromString(matchId)).isEnded());
    }

    @Test
    public void hostCreatingSecondLobbyReplacesFirstWaitingLobby() throws Exception {
        ProfileClient host = new ProfileClient();
        host.connectAndAuth("ReplaceHost");

        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_DRAFT, false, true, null, null));
        host.waitForProfileFrames(2);
        String firstCode = host.lastLobbyUpdate().getRoomCode();
        assertNotNull(server.getPrivateLobbyManager().getWaitingLobby(firstCode));

        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, false, false, legal45CardDeck(), null));
        host.waitForProfileFrames(3);
        String secondCode = host.lastLobbyUpdate().getRoomCode();
        assertNotEquals(firstCode, secondCode);
        assertNull("Previous waiting lobby by same host must be evicted",
                server.getPrivateLobbyManager().getWaitingLobby(firstCode));
        assertNotNull(server.getPrivateLobbyManager().getWaitingLobby(secondCode));
        assertEquals(1, server.getPrivateLobbyManager().getWaitingLobbyCount());
    }

    @Test
    public void joiningAlreadyStartedPrivateLobbyReturnsCleanRejection() throws Exception {
        ProfileClient host = new ProfileClient();
        ProfileClient guest = new ProfileClient();
        ProfileClient lateGuest = new ProfileClient();
        host.connectAndAuth("FullHost");
        guest.connectAndAuth("FullGuest");
        lateGuest.connectAndAuth("LateGuest");

        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, false, true, legal45CardDeck(), null));
        host.waitForProfileFrames(2);
        String code = host.lastLobbyUpdate().getRoomCode();

        guest.send(joinLobbyMsg(code, legal45CardDeck(), null));
        host.waitForNewGame();

        lateGuest.send(joinLobbyMsg(code, legal45CardDeck(), null));
        lateGuest.waitForProfileFrames(2);
        assertEquals(Types.PrivateLobbyStatus.PRIVATE_LOBBY_REJECTED, lateGuest.lastLobbyUpdate().getStatus());
        assertTrue(lateGuest.lastLobbyUpdate().getErrorMessage().contains("already started"));
        assertTrue("Profile socket stays open after full-room rejection", lateGuest.ws.open.get());
    }

    @Test
    public void duplicateSpectatorSessionReplacesPriorSocketCleanly() throws Exception {
        ProfileClient host = new ProfileClient();
        ProfileClient guest = new ProfileClient();
        ProfileClient spec = new ProfileClient();
        host.connectAndAuth("DupSpecHost");
        guest.connectAndAuth("DupSpecGuest");
        spec.connectAndAuth("DupSpecWatcher");

        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, false, true, legal45CardDeck(), null));
        host.waitForProfileFrames(2);
        String code = host.lastLobbyUpdate().getRoomCode();
        guest.send(joinLobbyMsg(code, legal45CardDeck(), null));
        String matchId = host.waitForNewGame().getGame().getId();

        SpectatorClient first = new SpectatorClient();
        first.connectAndAuth(matchId, spec.token);
        first.waitForFrames(1);

        SpectatorClient second = new SpectatorClient();
        second.connectAndAuth(matchId, spec.token);
        second.waitForFrames(1);

        assertTrue("Replaced spectator socket must close", first.waitForClosed(2_000L));
        assertTrue("New spectator socket stays open", second.ws.open.get());
        Game live = server.games.get(UUID.fromString(matchId));
        waitForMatchIdle(live);
        assertEquals("Duplicate session counts as 1 spectator", 1, live.getSpectatorCount());
    }

    @Test
    public void spectatorNeverReceivesPrivateForecastPromptOrDeckOrder() throws Exception {
        ProfileClient host = new ProfileClient();
        ProfileClient guest = new ProfileClient();
        ProfileClient spec = new ProfileClient();
        host.connectAndAuth("ForecastHost");
        guest.connectAndAuth("ForecastGuest");
        spec.connectAndAuth("ForecastSpec");

        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, false, true, legal45CardDeck(), null));
        host.waitForProfileFrames(2);
        String code = host.lastLobbyUpdate().getRoomCode();
        guest.send(joinLobbyMsg(code, legal45CardDeck(), null));
        ServerMessages.NewGame hostNg = host.waitForNewGame();
        String matchId = hostNg.getGame().getId();

        GameClient hostGame = new GameClient();
        hostGame.connectAndAuth(matchId, hostNg.getGame().getPlayer().getId(), host.token);
        SpectatorClient specSock = new SpectatorClient();
        specSock.connectAndAuth(matchId, spec.token);
        specSock.waitForFrames(2);

        Game live = server.games.get(UUID.fromString(matchId));
        UUID hostSeat = UUID.fromString(hostNg.getGame().getPlayer().getId());
        // Trigger a private Forecast prompt on seat 1 via match action thread asynchronously
        int hostFramesBefore = hostGame.ws.sentFrames.size();
        live.executeAction(() -> live.forecast(hostSeat, 2));
        List<ServerGameMessage> hostMsgs = hostGame.waitForFrames(hostFramesBefore + 1);
        boolean hostSawForecast = hostMsgs.stream().anyMatch(m -> m.hasOrderCards() && m.getOrderCards().getForecast());
        assertTrue("Seat 1 must receive private Forecast OrderCards prompt", hostSawForecast);

        // Give spectator ample time and confirm ZERO OrderCards prompts leaked to spectator!
        Thread.sleep(100L);
        for (ServerGameMessage sm : specSock.decodeAll()) {
            assertFalse("Spectator must NEVER receive private OrderCards / Forecast prompt", sm.hasOrderCards());
            assertFalse("Spectator must NEVER receive private SelectFrom prompt", sm.hasSelectFrom());
        }
    }

    @Test
    public void spectatorJoiningDuringBo3SideboardingReceivesPlaceholderAndStatusOnly() throws Exception {
        ProfileClient host = new ProfileClient();
        ProfileClient guest = new ProfileClient();
        ProfileClient lateSpec = new ProfileClient();
        host.connectAndAuth("LateBo3Host");
        guest.connectAndAuth("LateBo3Guest");
        lateSpec.connectAndAuth("LateBo3Spec");

        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, true, true,
                legal45CardDeck(), legalSideboard6()));
        host.waitForProfileFrames(2);
        String code = host.lastLobbyUpdate().getRoomCode();
        guest.send(joinLobbyMsg(code, legal45CardDeck(), legalSideboard6()));
        ServerMessages.NewGame hostNg = host.waitForNewGame();
        ServerMessages.NewGame guestNg = guest.waitForNewGame();
        String seriesId = hostNg.getGame().getId();

        GameClient hostSock = new GameClient();
        GameClient guestSock = new GameClient();
        hostSock.connectAndAuth(seriesId, hostNg.getGame().getPlayer().getId(), host.token);
        guestSock.connectAndAuth(seriesId, guestNg.getGame().getPlayer().getId(), guest.token);

        hostSock.send(ClientGameMessage.newBuilder().setConcede(ClientGameMessages.Concede.newBuilder()).build());
        waitForCondition(() -> {
            Bo3Series s = server.getBo3Series(UUID.fromString(seriesId));
            return s != null && s.isSideboarding();
        }, 4_000L);

        // Late spectator joins during between-game sideboarding!
        lateSpec.send(ClientMessage.newBuilder()
                .setJoinSpectate(ClientMessages.JoinSpectate.newBuilder().setMatchOrRoomCode(code))
                .build());
        waitForCondition(() -> {
            try { return lateSpec.lastSpectateResponse() != null; } catch (Exception e) { return false; }
        }, 3_000L);
        ServerMessages.JoinSpectateResponse resp = lateSpec.lastSpectateResponse();
        assertTrue(resp.getSuccess());
        assertTrue(resp.hasSeries());
        assertEquals(Types.SeriesPhase.SERIES_PHASE_SIDEBOARDING, resp.getSeries().getPhase());
        assertEquals(0, resp.getGame().getPlayer().getHandCount());
        assertEquals(0, resp.getGame().getOpponent().getHandCount());

        SpectatorClient lateSock = new SpectatorClient();
        lateSock.connectAndAuth(seriesId, lateSpec.token);
        List<ServerGameMessage> frames = lateSock.waitForFrames(1);
        assertFalse(frames.isEmpty());
        for (ServerGameMessage m : frames) {
            assertFalse("Late Bo3 spectator must NEVER receive private SideboardUpdate", m.hasSideboardUpdate());
        }
        assertTrue(frames.stream().anyMatch(m -> m.hasSpectatorStatusUpdate() && m.getSpectatorStatusUpdate().getSideboarding()));
    }

    @Test
    public void bo3SeriesForfeitNotifiesConnectedSpectatorsAndCleansUpRoomCode() throws Exception {
        ProfileClient host = new ProfileClient();
        ProfileClient guest = new ProfileClient();
        ProfileClient spec = new ProfileClient();
        host.connectAndAuth("ForfeitBo3Host");
        guest.connectAndAuth("ForfeitBo3Guest");
        spec.connectAndAuth("ForfeitBo3Spec");

        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, true, true,
                legal45CardDeck(), legalSideboard6()));
        host.waitForProfileFrames(2);
        String code = host.lastLobbyUpdate().getRoomCode();
        guest.send(joinLobbyMsg(code, legal45CardDeck(), legalSideboard6()));
        ServerMessages.NewGame hostNg = host.waitForNewGame();
        String seriesId = hostNg.getGame().getId();

        GameClient hostSock = new GameClient();
        hostSock.connectAndAuth(seriesId, hostNg.getGame().getPlayer().getId(), host.token);
        SpectatorClient specSock = new SpectatorClient();
        specSock.connectAndAuth(seriesId, spec.token);
        specSock.waitForFrames(2);

        hostSock.send(ClientGameMessage.newBuilder()
                .setForfeitSeries(ClientGameMessages.ForfeitSeries.newBuilder()).build());
        waitForCondition(() -> server.getBo3Series(UUID.fromString(seriesId)) == null, 4_000L);

        boolean sawSeriesEnd = false;
        for (ServerGameMessage m : specSock.waitForFrames(3)) {
            if (m.hasGameEnd() && m.getGameEnd().getSeriesComplete()) {
                sawSeriesEnd = true;
                assertTrue(m.getGameEnd().getIsSpectator());
                assertFalse(m.getGameEnd().hasRankUpdate());
            }
        }
        assertTrue("Spectator receives terminal GameEnd on Bo3 series forfeit", sawSeriesEnd);
        assertNull("Room code cleaned up after Bo3 series forfeit",
                server.getPrivateLobbyManager().resolveActiveMatchByRoomCode(code));
    }

    @Test
    public void unsupportedPrivateLobbyFormatIsRejectedCleanly() throws Exception {
        ProfileClient host = new ProfileClient();
        host.connectAndAuth("BadFmtHost");
        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_FORMAT_UNSPECIFIED, false, true, null, null));
        host.waitForProfileFrames(2);
        assertEquals(Types.PrivateLobbyStatus.PRIVATE_LOBBY_REJECTED, host.lastLobbyUpdate().getStatus());
        assertTrue(host.ws.open.get());
    }

    @Test
    public void spectatorCannotBypassReadOnlyThroughDirectGameServerHandleGameMessage() throws Exception {
        ProfileClient host = new ProfileClient();
        ProfileClient guest = new ProfileClient();
        host.connectAndAuth("DirectGuardHost");
        guest.connectAndAuth("DirectGuardGuest");

        host.send(createLobbyMsg(Types.PrivateLobbyFormat.PRIVATE_LOBBY_CONSTRUCTED, false, true, legal45CardDeck(), null));
        host.waitForProfileFrames(2);
        String code = host.lastLobbyUpdate().getRoomCode();
        guest.send(joinLobbyMsg(code, legal45CardDeck(), null));
        UUID matchUuid = UUID.fromString(host.waitForNewGame().getGame().getId());
        Game live = server.games.get(matchUuid);
        waitForMatchIdle(live);

        UUID rogueSpectatorId = UUID.randomUUID();
        Types.Phase beforePhase = live.getPhase();
        server.handleGameMessage(matchUuid, rogueSpectatorId,
                ClientGameMessage.newBuilder().setKeep(ClientGameMessages.Keep.newBuilder()).build()).join();
        server.handleGameMessage(matchUuid, rogueSpectatorId,
                ClientGameMessage.newBuilder().setConcede(ClientGameMessages.Concede.newBuilder()).build()).join();
        assertFalse("Non-participant Concede must not end game", live.isEnded());
        assertEquals("Non-participant Keep must not mutate phase", beforePhase, live.getPhase());
    }
}
