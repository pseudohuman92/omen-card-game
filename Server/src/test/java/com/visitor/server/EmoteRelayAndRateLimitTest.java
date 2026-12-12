package com.visitor.server;

import com.visitor.card.Card;
import com.visitor.game.AiPlayer;
import com.visitor.game.AiStrategy;
import com.visitor.game.Bo3SideboardValidator;
import com.visitor.game.EmoteRegistry;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.game.tutorial.TutorialScenarioCatalog;
import com.visitor.game.tutorial.TutorialSession;
import com.visitor.helpers.Arraylist;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.ServerGameMessages.EmoteEvent;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

/**
 * Consolidated server regressions for OMEN-EMOTES-001:
 * EmoteRegistry catalog & store-entitlement hook, deterministic EmoteRateLimiter cooldown & rolling
 * burst cap, PvP/AI/Bo3/Tutorial relay, safe rejection without disconnect, pending-decision
 * non-blocking delivery, reconnect lastMessage preservation, and replay/history isolation.
 */
public class EmoteRelayAndRateLimitTest {

    private GameTestFixture fixture;
    private GameServer server;
    private GameServer previousServer;
    private TestEndpoints.RecordingGameEndpoint endpointA;
    private TestEndpoints.RecordingGameEndpoint endpointB;
    private AtomicLong fakeClock;
    private final List<GameServer> extraServers = new ArrayList<>();

    @Before
    public void setUp() {
        fakeClock = new AtomicLong(1_700_000_000_000L);
        fixture = new GameTestFixture();
        server = new GameServer();
        server.setClockMillis(fakeClock::get);
        previousServer = GeneralEndpoint.gameServer;
        GeneralEndpoint.gameServer = server;
        server.games.put(fixture.game.getId(), fixture.game);
        endpointA = new TestEndpoints.RecordingGameEndpoint();
        endpointB = new TestEndpoints.RecordingGameEndpoint();
        fixture.game.addConnection(fixture.player.getId(), endpointA);
        fixture.game.addConnection(fixture.opponent.getId(), endpointB);
    }

    @After
    public void tearDown() throws Exception {
        for (GameServer extra : extraServers) {
            extra.shutdown(2_000L);
        }
        extraServers.clear();
        server.shutdown(2_000L);
        fixture.close();
        GeneralEndpoint.gameServer = previousServer;
    }

    private static ClientGameMessage emoteMsg(String emoteId) {
        return ClientGameMessage.newBuilder()
                .setSendEmote(ClientGameMessages.SendEmote.newBuilder().setEmoteId(emoteId))
                .build();
    }

    private static List<EmoteEvent> emotesOf(TestEndpoints.RecordingGameEndpoint ep) {
        return ep.messages.stream()
                .filter(ServerGameMessage::hasEmoteEvent)
                .map(ServerGameMessage::getEmoteEvent)
                .collect(Collectors.toList());
    }

    // ── 1. Registry & Entitlement Hook ─────────────────────────────────────────

    @Test
    public void registryContainsAllSixCanonicalStarterEmotes() {
        assertEquals(6, EmoteRegistry.allEmotes().size());
        assertEquals(6, EmoteRegistry.starterEmoteIds().size());
        List<String> expected = Arrays.asList(
                "emote_salute",
                "emote_well_played",
                "emote_thinking",
                "emote_shock",
                "emote_adapt",
                "emote_gg"
        );
        for (String id : expected) {
            assertTrue("Missing starter emote: " + id, EmoteRegistry.isKnown(id));
            assertTrue("Starter emote must be usable without entitlements: " + id, EmoteRegistry.canUse(id, null));
            assertTrue(EmoteRegistry.get(id).isPresent());
            assertTrue(EmoteRegistry.get(id).get().starterFree);
        }
        assertEquals("Salute", EmoteRegistry.get("emote_salute").get().label);
        assertEquals("Well Played", EmoteRegistry.get("emote_well_played").get().label);
        assertEquals("Thinking", EmoteRegistry.get("emote_thinking").get().label);
        assertEquals("Shock", EmoteRegistry.get("emote_shock").get().label);
        assertEquals("Adapt", EmoteRegistry.get("emote_adapt").get().label);
        assertEquals("Good Game", EmoteRegistry.get("emote_gg").get().label);
    }

    @Test
    public void registryRejectsNullBlankOversizedAndMalformedIds() {
        assertFalse(EmoteRegistry.isValidFormat(null));
        assertFalse(EmoteRegistry.isValidFormat(""));
        assertFalse(EmoteRegistry.isValidFormat("   "));
        assertFalse(EmoteRegistry.isValidFormat("emote_salute "));
        assertFalse(EmoteRegistry.isValidFormat(" emote_salute"));
        assertFalse(EmoteRegistry.isValidFormat("EMOTE_SALUTE"));
        assertFalse(EmoteRegistry.isValidFormat("emote-salute"));
        assertFalse(EmoteRegistry.isValidFormat("emote_salute\n"));
        assertFalse(EmoteRegistry.isValidFormat("a".repeat(EmoteRegistry.MAX_EMOTE_ID_LENGTH + 1)));
        assertFalse(EmoteRegistry.isKnown("emote_unknown"));
        assertFalse(EmoteRegistry.canUse("emote_unknown", Set.of("emote:emote_unknown")));
        assertFalse(EmoteRegistry.get("emote_unknown").isPresent());
    }

    @Test
    public void registryStoreEntitlementHookGatesPremiumDefinitions() {
        EmoteRegistry.EmoteDefinition premium = new EmoteRegistry.EmoteDefinition(
                "emote_crown_laugh", "Crown Laugh", "AEGIS", false, "emote:emote_crown_laugh");
        assertFalse(EmoteRegistry.canUse(premium, null));
        assertFalse(EmoteRegistry.canUse(premium, Collections.emptySet()));
        assertFalse(EmoteRegistry.canUse(premium, Set.of("emote:other")));
        assertTrue(EmoteRegistry.canUse(premium, Set.of("emote:emote_crown_laugh")));
    }

    // ── 2. Deterministic Rate Limiter ──────────────────────────────────────────

    @Test
    public void rateLimiterEnforcesMinimumCooldownBoundaryDeterministically() {
        AtomicLong clock = new AtomicLong(1_000L);
        EmoteRateLimiter limiter = new EmoteRateLimiter(1_500L, 10_000L, 4, clock::get);
        UUID match = UUID.randomUUID();
        UUID player = UUID.randomUUID();

        EmoteRateLimiter.Decision first = limiter.tryAcquire(match, player);
        assertTrue(first.allowed);
        assertEquals(1_000L, first.sentAtMs);

        clock.set(2_499L);
        EmoteRateLimiter.Decision tooSoon = limiter.tryAcquire(match, player);
        assertFalse(tooSoon.allowed);
        assertEquals(EmoteRateLimiter.RejectReason.COOLDOWN, tooSoon.reason);
        assertEquals(1L, tooSoon.retryAfterMs);

        clock.set(2_500L);
        EmoteRateLimiter.Decision allowed = limiter.tryAcquire(match, player);
        assertTrue(allowed.allowed);
        assertEquals(2_500L, allowed.sentAtMs);
    }

    @Test
    public void rateLimiterEnforcesRollingBurstCapAndRecoversAfterWindowEviction() {
        AtomicLong clock = new AtomicLong(0L);
        EmoteRateLimiter limiter = new EmoteRateLimiter(1_500L, 10_000L, 4, clock::get);
        UUID match = UUID.randomUUID();
        UUID player = UUID.randomUUID();

        for (int i = 0; i < 4; i++) {
            clock.set(i * 1_500L);
            assertTrue("Emote #" + (i + 1) + " should be allowed", limiter.tryAcquire(match, player).allowed);
        }

        // At t=6000 cooldown (1500ms since 4500) is satisfied, but 4 emotes exist in [0..4500].
        clock.set(6_000L);
        EmoteRateLimiter.Decision capped = limiter.tryAcquire(match, player);
        assertFalse(capped.allowed);
        assertEquals(EmoteRateLimiter.RejectReason.BURST_CAP, capped.reason);
        assertEquals(4_000L, capped.retryAfterMs);

        clock.set(9_999L);
        EmoteRateLimiter.Decision stillCapped = limiter.tryAcquire(match, player);
        assertFalse(stillCapped.allowed);
        assertEquals(EmoteRateLimiter.RejectReason.BURST_CAP, stillCapped.reason);
        assertEquals(1L, stillCapped.retryAfterMs);

        // At t=10000 the oldest timestamp (t=0) expires from the rolling 10s window.
        clock.set(10_000L);
        EmoteRateLimiter.Decision recovered = limiter.tryAcquire(match, player);
        assertTrue(recovered.allowed);
        assertEquals(10_000L, recovered.sentAtMs);
    }

    @Test
    public void rateLimiterIsolatesPlayersAndMatchesAndClearsMemory() {
        AtomicLong clock = new AtomicLong(5_000L);
        EmoteRateLimiter limiter = new EmoteRateLimiter(1_500L, 10_000L, 4, clock::get);
        UUID matchA = UUID.randomUUID();
        UUID matchB = UUID.randomUUID();
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();

        assertTrue(limiter.tryAcquire(matchA, player1).allowed);
        assertFalse(limiter.tryAcquire(matchA, player1).allowed);
        // Opponent in same match and same player in a different match are unaffected.
        assertTrue(limiter.tryAcquire(matchA, player2).allowed);
        assertTrue(limiter.tryAcquire(matchB, player1).allowed);
        assertEquals(2, limiter.trackedMatchCount());

        limiter.clearMatch(matchA);
        assertEquals(1, limiter.trackedMatchCount());
        // After clear, matchA has a fresh window.
        assertTrue(limiter.tryAcquire(matchA, player1).allowed);
    }

    // ── 3. Live Match Relay, Validation & Safety ───────────────────────────────

    @Test
    public void pvpEmoteBroadcastsSynchronouslyToBothSenderAndOpponent() {
        server.handleGameMessage(fixture.game.getId(), fixture.player.getId(), emoteMsg("emote_salute")).join();

        List<EmoteEvent> aEmotes = emotesOf(endpointA);
        List<EmoteEvent> bEmotes = emotesOf(endpointB);
        assertEquals(1, aEmotes.size());
        assertEquals(1, bEmotes.size());
        assertEquals(fixture.player.getId().toString(), aEmotes.get(0).getSenderId());
        assertEquals("emote_salute", aEmotes.get(0).getEmoteId());
        assertEquals(fakeClock.get(), aEmotes.get(0).getSentAtMs());
        assertEquals(aEmotes.get(0), bEmotes.get(0));
    }

    @Test
    public void opponentEmoteRelaysWithOpponentSenderId() {
        server.handleGameMessage(fixture.game.getId(), fixture.opponent.getId(), emoteMsg("emote_shock")).join();

        List<EmoteEvent> aEmotes = emotesOf(endpointA);
        List<EmoteEvent> bEmotes = emotesOf(endpointB);
        assertEquals(1, aEmotes.size());
        assertEquals(1, bEmotes.size());
        assertEquals(fixture.opponent.getId().toString(), aEmotes.get(0).getSenderId());
        assertEquals("emote_shock", aEmotes.get(0).getEmoteId());
        assertEquals(aEmotes.get(0), bEmotes.get(0));
    }

    @Test
    public void invalidBlankAndOversizedEmotesDoNotDisconnectOrConsumeQuota() {
        GameTestFixture.StateSnapshot before = fixture.snapshot();
        GameEndpoint endpoint = new GameEndpoint();
        endpoint.gameID = fixture.game.getId();
        endpoint.playerId = fixture.player.getId();
        endpoint.authenticated = true;

        // Invalid payloads via real GameEndpoint.onMessage (session=null would throw/fail if close attempted).
        endpoint.onMessage(null, emoteMsg("").toByteArray());
        endpoint.onMessage(null, emoteMsg("   ").toByteArray());
        endpoint.onMessage(null, emoteMsg("emote_not_real").toByteArray());
        endpoint.onMessage(null, emoteMsg("x".repeat(512)).toByteArray());
        fixture.game.executeControl(() -> {}).join();

        assertTrue(emotesOf(endpointA).isEmpty());
        assertTrue(emotesOf(endpointB).isEmpty());
        assertEquals(before, fixture.snapshot());

        // Rejected emotes must NOT have burned rate-limit quota: valid emote at same timestamp succeeds.
        endpoint.onMessage(null, emoteMsg("emote_gg").toByteArray());
        fixture.game.executeControl(() -> {}).join();
        assertEquals(1, emotesOf(endpointA).size());
        assertEquals("emote_gg", emotesOf(endpointA).get(0).getEmoteId());
    }

    @Test
    public void nonParticipantCannotInjectEmotesIntoActiveMatch() {
        UUID intruder = UUID.randomUUID();
        server.handleGameMessage(fixture.game.getId(), intruder, emoteMsg("emote_salute")).join();

        assertTrue(emotesOf(endpointA).isEmpty());
        assertTrue(emotesOf(endpointB).isEmpty());
    }

    @Test
    public void endedMatchRejectsEmotesCleanly() {
        server.concede(fixture.game.getId(), fixture.player.getId()).join();
        assertTrue(fixture.game.isEnded());
        int priorA = emotesOf(endpointA).size();
        int priorB = emotesOf(endpointB).size();

        server.handleGameMessage(fixture.game.getId(), fixture.opponent.getId(), emoteMsg("emote_gg")).join();
        assertEquals(priorA, emotesOf(endpointA).size());
        assertEquals(priorB, emotesOf(endpointB).size());
    }

    @Test
    public void serverRateLimitsSpamWithoutDisconnectingOrBreakingGameplay() {
        GameEndpoint endpoint = new GameEndpoint();
        endpoint.gameID = fixture.game.getId();
        endpoint.playerId = fixture.player.getId();
        endpoint.authenticated = true;

        // 1st emote at t+0 -> allowed
        endpoint.onMessage(null, emoteMsg("emote_salute").toByteArray());
        fixture.game.executeControl(() -> {}).join();
        // 2nd emote at t+500ms -> dropped by 1.5s cooldown
        fakeClock.addAndGet(500L);
        endpoint.onMessage(null, emoteMsg("emote_shock").toByteArray());
        fixture.game.executeControl(() -> {}).join();
        // 3rd, 4th, 5th spaced by 1.5s -> allowed (total 4 in 10s window)
        fakeClock.addAndGet(1_500L);
        endpoint.onMessage(null, emoteMsg("emote_thinking").toByteArray());
        fixture.game.executeControl(() -> {}).join();
        fakeClock.addAndGet(1_500L);
        endpoint.onMessage(null, emoteMsg("emote_adapt").toByteArray());
        fixture.game.executeControl(() -> {}).join();
        fakeClock.addAndGet(1_500L);
        endpoint.onMessage(null, emoteMsg("emote_well_played").toByteArray());
        fixture.game.executeControl(() -> {}).join();
        // 6th at +1.5s (total elapsed 6.5s) -> dropped by 4-per-10s rolling burst cap
        fakeClock.addAndGet(1_500L);
        endpoint.onMessage(null, emoteMsg("emote_gg").toByteArray());
        fixture.game.executeControl(() -> {}).join();

        List<EmoteEvent> received = emotesOf(endpointB);
        assertEquals(4, received.size());
        assertEquals(Arrays.asList("emote_salute", "emote_thinking", "emote_adapt", "emote_well_played"),
                received.stream().map(EmoteEvent::getEmoteId).collect(Collectors.toList()));

        // Gameplay remains fully functional after rate-limited emotes.
        server.pass(fixture.game.getId(), fixture.player.getId()).join();
        assertFalse(fixture.game.isEnded());
    }

    @Test
    public void emoteRelaysDuringPendingDecisionWithoutBlockingOrCorruptingPrompt() throws Exception {
        AtomicInteger selected = new AtomicInteger(-1);
        Card spell = fixture.hand(new TestEndpoints.PromptSpell(fixture.game, fixture.player.getId(), selected), fixture.player);
        server.playCard(fixture.game.getId(), fixture.player.getId(), spell.getId(), new Arraylist<>()).join();
        server.pass(fixture.game.getId(), fixture.opponent.getId()).join();
        java.util.concurrent.CompletableFuture<Void> resolve = server.pass(fixture.game.getId(), fixture.player.getId());
        assertTrue(endpointA.promptLatch.await(3, TimeUnit.SECONDS));

        // While action lane is suspended awaiting SelectXValue, control lane still relays emotes.
        server.handleGameMessage(fixture.game.getId(), fixture.opponent.getId(), emoteMsg("emote_thinking"))
                .get(3, TimeUnit.SECONDS);
        assertEquals(1, emotesOf(endpointA).size());
        assertEquals("emote_thinking", emotesOf(endpointA).get(0).getEmoteId());

        // Reconnect lastMessage must STILL be the suspended SelectXValue prompt!
        ServerGameMessage reconnectMsg = fixture.game.getLastMessage(fixture.player.getId());
        assertNotNull(reconnectMsg);
        assertTrue(reconnectMsg.hasSelectXValue());

        String decisionId = reconnectMsg.getSelectXValue().getDecisionId();
        server.handleGameMessage(fixture.game.getId(), fixture.player.getId(),
                ClientGameMessage.newBuilder()
                        .setSelectXValueResponse(ClientGameMessages.SelectXValueResponse.newBuilder()
                                .setDecisionId(decisionId)
                                .setSelectedXValue(2))
                        .build()).get(3, TimeUnit.SECONDS);
        resolve.get(3, TimeUnit.SECONDS);
        assertEquals(2, selected.get());
    }

    @Test
    public void emoteDoesNotOverwriteReconnectLastMessageOrPolluteRecorder() throws Exception {
        fixture.game.enableRecording();
        fixture.game.updatePlayers();
        ServerGameMessage beforeLastA = fixture.game.getLastMessage(fixture.player.getId());
        long beforeRevA = fixture.game.getViewerRevision(fixture.player.getId());
        assertNotNull(beforeLastA);
        assertTrue(beforeLastA.hasUpdateGameStateP());

        server.handleGameMessage(fixture.game.getId(), fixture.player.getId(), emoteMsg("emote_well_played")).join();

        assertEquals(1, emotesOf(endpointA).size());
        assertEquals(beforeLastA, fixture.game.getLastMessage(fixture.player.getId()));
        assertEquals(beforeRevA, fixture.game.getViewerRevision(fixture.player.getId()));
        Path logPath = fixture.game.getMatchLogPath();
        if (logPath != null && Files.isRegularFile(logPath)) {
            String logText = Files.readString(logPath);
            assertFalse("Emote must not be recorded into deterministic replay log", logText.contains("emote_well_played"));
        }
    }

    @Test
    public void aiStrategiesIgnoreEmoteEventsAndReturnNull() {
        ServerGameMessage emoteEvent = ServerGameMessage.newBuilder()
                .setEmoteEvent(EmoteEvent.newBuilder()
                        .setSenderId(fixture.player.getId().toString())
                        .setEmoteId("emote_salute")
                        .setSentAtMs(12345L))
                .build();
        UUID aiId = UUID.randomUUID();
        assertNull(AiStrategy.respond(emoteEvent, aiId, AiStrategy.StrategyProfile.IMPROVED));
        assertNull(AiStrategy.respond(emoteEvent, aiId, AiStrategy.StrategyProfile.BASELINE));
        assertNull(AiPlayer.getResponse(emoteEvent, aiId));
    }

    @Test
    public void bo3SeriesRelaysEmotesDuringGameAndSideboardingAndClearsOnCompletion() {
        GameServer bo3Server = new GameServer();
        extraServers.add(bo3Server);
        AtomicLong bo3Clock = new AtomicLong(2_000_000L);
        bo3Server.setClockMillis(bo3Clock::get);

        String[] main = AiPlayer.defaultDecklist();
        String[] sb = new String[]{"3;base.GuardianDrone", "3;base.Interdiction"};
        Bo3SideboardValidator.ValidatedDeckConfig cfg = Bo3SideboardValidator.validateConstructedRegistration(main, sb);
        assertNotNull(cfg);

        UUID seriesId = UUID.randomUUID();
        UUID seat1 = UUID.randomUUID();
        UUID seat2 = UUID.randomUUID();
        Bo3Series.SeatState s1 = new Bo3Series.SeatState(seat1, UUID.randomUUID(), "Alice", false, null, cfg);
        Bo3Series.SeatState s2 = new Bo3Series.SeatState(seat2, UUID.randomUUID(), "Bob", false, null, cfg);
        Bo3Series series = new Bo3Series(seriesId, Types.GameType.BO3_CONSTRUCTED, false, s1, s2, bo3Clock.get());
        bo3Server.bo3Series.put(seriesId, series);

        TestEndpoints.RecordingGameEndpoint ep1 = new TestEndpoints.RecordingGameEndpoint();
        TestEndpoints.RecordingGameEndpoint ep2 = new TestEndpoints.RecordingGameEndpoint();
        series.setConnection(seat1, ep1);
        series.setConnection(seat2, ep2);

        // Transition into sideboarding phase and verify emote relay across Bo3 sideboarding connections.
        assertFalse(series.recordGameOutcome(seat1));
        assertTrue(series.isSideboarding());

        bo3Server.handleGameMessage(seriesId, seat1, emoteMsg("emote_adapt")).join();
        assertEquals(1, emotesOf(ep1).size());
        assertEquals(1, emotesOf(ep2).size());
        assertEquals("emote_adapt", emotesOf(ep2).get(0).getEmoteId());
        assertEquals(seat1.toString(), emotesOf(ep2).get(0).getSenderId());
        assertEquals(1, bo3Server.getEmoteRateLimiter().trackedMatchCount());

        // Forfeiting the Bo3 series cleans up emote rate-limiter tracking.
        bo3Server.handleGameMessage(seriesId, seat2,
                ClientGameMessage.newBuilder().setForfeitSeries(ClientGameMessages.ForfeitSeries.newBuilder()).build()).join();
        assertEquals(0, bo3Server.getEmoteRateLimiter().trackedMatchCount());
    }

    @Test
    public void tutorialMessageHandlerRelaysEmotesWithoutStepGuardNudge() {
        GameServer tutServer = new GameServer();
        extraServers.add(tutServer);
        AtomicLong tutClock = new AtomicLong(3_000_000L);
        tutServer.setClockMillis(tutClock::get);

        TutorialSession session = tutServer.startTutorialGame("Student", TutorialScenarioCatalog.CH1_BASICS);
        assertNotNull(session);

        TestEndpoints.RecordingGameEndpoint ep = new TestEndpoints.RecordingGameEndpoint();
        tutServer.games.get(session.getGameId()).addConnection(session.getPlayerId(), ep);

        tutServer.handleTutorialMessage(session.getGameId(), session.getPlayerId(), emoteMsg("emote_salute")).join();
        assertEquals(1, emotesOf(ep).size());
        assertEquals("emote_salute", emotesOf(ep).get(0).getEmoteId());
        assertTrue("Emote must not trigger tutorial step-guard nudge",
                session.buildUpdate(tutServer.games.get(session.getGameId())).getNudgeText().isEmpty());
    }

    @Test
    public void removeGameClearsEmoteRateLimiterState() throws Exception {
        server.handleGameMessage(fixture.game.getId(), fixture.player.getId(), emoteMsg("emote_salute")).join();
        assertEquals(1, server.getEmoteRateLimiter().trackedMatchCount());

        server.removeGame(fixture.game.getId(), null);
        long deadline = System.currentTimeMillis() + 3_000L;
        while (server.getEmoteRateLimiter().trackedMatchCount() != 0 && System.currentTimeMillis() < deadline) {
            Thread.sleep(10L);
        }
        assertEquals(0, server.getEmoteRateLimiter().trackedMatchCount());
    }

    @Test
    public void protobufWireRoundTripPreservesSendEmoteAndEmoteEventFields() throws Exception {
        ClientGameMessage outbound = emoteMsg("emote_well_played");
        ClientGameMessage decodedClient = ClientGameMessage.parseFrom(outbound.toByteArray());
        assertEquals(ClientGameMessage.PayloadCase.SENDEMOTE, decodedClient.getPayloadCase());
        assertEquals("emote_well_played", decodedClient.getSendEmote().getEmoteId());

        ServerGameMessage event = ServerGameMessage.newBuilder()
                .setEmoteEvent(EmoteEvent.newBuilder()
                        .setSenderId("player-42")
                        .setEmoteId("emote_gg")
                        .setSentAtMs(1_733_940_000_123L))
                .build();
        ServerGameMessage decodedServer = ServerGameMessage.parseFrom(event.toByteArray());
        assertEquals(ServerGameMessage.PayloadCase.EMOTEEVENT, decodedServer.getPayloadCase());
        assertEquals("player-42", decodedServer.getEmoteEvent().getSenderId());
        assertEquals("emote_gg", decodedServer.getEmoteEvent().getEmoteId());
        assertEquals(1_733_940_000_123L, decodedServer.getEmoteEvent().getSentAtMs());
    }
}
