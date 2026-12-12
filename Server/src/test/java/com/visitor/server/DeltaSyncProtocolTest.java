package com.visitor.server;

import com.visitor.card.Card;
import com.visitor.game.AiPlayer;
import com.visitor.game.GameStateDeltaBuilder;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types;
import com.visitor.sets.base.BreachCell;
import com.visitor.sets.base.Sentry;
import com.visitor.sets.base.CinderMilitant;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static com.visitor.protocol.Types.Knowledge.RED;
import static org.junit.Assert.*;

/**
 * Consolidated regressions for OMEN-PROTO-003 delta/change-based game state sync:
 * structural equivalence, wire-byte savings, OMEN-REVEAL-001 privacy, reconnect safety,
 * control-lane RequestResync, >=85% fallback, kill switch, and OMEN-EVENT-001 rollback safety.
 */
public class DeltaSyncProtocolTest {

    private GameTestFixture f;
    private GameServer server;
    private GameServer previousServer;
    private RecordingEndpoint p1Endpoint;
    private RecordingEndpoint p2Endpoint;

    private static final class RecordingEndpoint implements GameEndpointInterface {
        final List<ServerGameMessage> messages = Collections.synchronizedList(new ArrayList<>());
        volatile CountDownLatch latch;

        @Override
        public void send(ServerGameMessage.Builder builder, UUID target) {
            messages.add(builder.build());
            CountDownLatch current = latch;
            if (current != null) current.countDown();
        }

        @Override
        public void close() {}

        @Override
        public void resendLastMessage(UUID target) {
            ServerGameMessage msg = GeneralEndpoint.gameServer.getLastMessage(
                    GeneralEndpoint.gameServer.games.keySet().iterator().next(), target);
            if (msg != null) {
                send(msg.toBuilder(), target);
            }
        }
    }

    @Before
    public void setUp() {
        f = new GameTestFixture();
        server = new GameServer();
        previousServer = GeneralEndpoint.gameServer;
        GeneralEndpoint.gameServer = server;
        server.games.put(f.game.getId(), f.game);
        p1Endpoint = new RecordingEndpoint();
        p2Endpoint = new RecordingEndpoint();
        f.game.addConnection(f.player.getId(), p1Endpoint);
        f.game.addConnection(f.opponent.getId(), p2Endpoint);
    }

    @After
    public void tearDown() throws Exception {
        f.close();
        GeneralEndpoint.gameServer = previousServer;
    }

    @Test
    public void routineUpdateEmitsDeltaEquivalentToFullSnapshotAndSavesBytes() throws Exception {
        // Seed initial full baseline on the endpoint via reconnect/resync.
        f.game.executeControl(() -> f.game.resyncPlayer(f.player.getId(), 0L, "init")).get(5, TimeUnit.SECONDS);
        assertEquals(1, p1Endpoint.messages.size());
        assertTrue(p1Endpoint.messages.get(0).hasUpdateGameStateP());
        Types.GameStateP clientState = p1Endpoint.messages.get(0).getUpdateGameStateP().getGame();
        assertTrue(clientState.getRevision() >= 1L);

        // Perform a routine sequence: study, play, pass, incur debt, damage.
        Card studied = f.player.hand.get(0);
        server.studyCard(f.game.getId(), f.player.getId(), studied.getId(), new CounterMap<>(RED, 1)).get(5, TimeUnit.SECONDS);
        Card played = f.player.hand.get(1);
        server.playCard(f.game.getId(), f.player.getId(), played.getId(), new Arraylist<>()).get(5, TimeUnit.SECONDS);
        server.pass(f.game.getId(), f.player.getId()).get(5, TimeUnit.SECONDS);
        f.game.executeControl(() -> {
            f.game.incurDebt(f.player.getId(), 3);
            f.game.updatePlayers();
        }).get(5, TimeUnit.SECONDS);

        long totalDeltaBytes = 0L;
        long totalFullBytes = 0L;
        int deltaCount = 0;

        for (int i = 1; i < p1Endpoint.messages.size(); i++) {
            ServerGameMessage msg = p1Endpoint.messages.get(i);
            assertTrue("Expected ApplyGameStateDeltaP at step " + i + " but got " + msg.getPayloadCase(),
                    msg.hasApplyGameStateDeltaP());
            deltaCount++;
            Types.GameStateDeltaP delta = msg.getApplyGameStateDeltaP().getDelta();
            assertEquals(clientState.getRevision(), delta.getBaseRevision());
            assertEquals(clientState.getRevision() + 1L, delta.getNewRevision());
            Types.GameStateP next = GameStateDeltaBuilder.applyDelta(clientState, delta);
            assertNotNull("Delta application failed at step " + i, next);
            clientState = next;
            totalDeltaBytes += msg.getSerializedSize();
            totalFullBytes += ServerGameMessage.newBuilder()
                    .setUpdateGameStateP(com.visitor.protocol.ServerGameMessages.UpdateGameStateP.newBuilder()
                            .setGame(next))
                    .build()
                    .getSerializedSize();
        }

        assertTrue("Expected at least 4 deltas", deltaCount >= 4);
        // Final client materialized state must equal authoritative server snapshot byte-for-byte.
        Types.GameStateP serverFinal = f.game.getLastMessage(f.player.getId()).getUpdateGameStateP().getGame();
        assertEquals(serverFinal, clientState);
        assertEquals(3, clientState.getPlayer().getDebt());

        // Wire savings check: deltas should be significantly smaller than equivalent full snapshots.
        assertTrue("Expected delta bytes (" + totalDeltaBytes + ") < 60% of full bytes (" + totalFullBytes + ")",
                totalDeltaBytes < (totalFullBytes * 60L) / 100L);
    }

    @Test
    public void lateGamePassDeltaAchievesHighWireReduction() throws Exception {
        // Populate realistic mid/late-game board: 5 hand, 5 play, 15 discard per player.
        f.game.executeControl(() -> {
            for (int i = 0; i < 5; i++) {
                Card pUnit = new Sentry(f.game, f.player.getId());
                pUnit.zone = Base.Zone.Play;
                f.player.playArea.add(pUnit);
                Card oUnit = new CinderMilitant(f.game, f.opponent.getId());
                oUnit.zone = Base.Zone.Play;
                f.opponent.playArea.add(oUnit);
            }
            for (int i = 0; i < 15; i++) {
                Card pDisc = new BreachCell(f.game, f.player.getId());
                pDisc.zone = Base.Zone.Discard_Pile;
                f.player.discardPile.add(pDisc);
                Card oDisc = new BreachCell(f.game, f.opponent.getId());
                oDisc.zone = Base.Zone.Discard_Pile;
                f.opponent.discardPile.add(oDisc);
            }
            f.game.resyncPlayer(f.player.getId(), 0L, "baseline");
        }).get(5, TimeUnit.SECONDS);

        p1Endpoint.messages.clear();
        server.pass(f.game.getId(), f.player.getId()).get(5, TimeUnit.SECONDS);
        assertEquals(1, p1Endpoint.messages.size());
        ServerGameMessage deltaMsg = p1Endpoint.messages.get(0);
        assertTrue(deltaMsg.hasApplyGameStateDeltaP());

        ServerGameMessage fullMsg = f.game.getLastMessage(f.player.getId());
        assertTrue(fullMsg.hasUpdateGameStateP());

        int deltaBytes = deltaMsg.getSerializedSize();
        int fullBytes = fullMsg.getSerializedSize();
        double savingsPct = (1.0 - ((double) deltaBytes / (double) fullBytes)) * 100.0;
        assertTrue("Expected >= 80% wire reduction on late-game pass, got " + savingsPct
                + "% (delta=" + deltaBytes + "B, full=" + fullBytes + "B)", savingsPct >= 80.0);
    }

    @Test
    public void deltaPreservesOpponentHandPrivacyAndRevocation() throws Exception {
        f.game.executeControl(() -> f.game.resyncPlayer(f.player.getId(), 0L, "init")).get(5, TimeUnit.SECONDS);
        Types.GameStateP clientState = p1Endpoint.messages.get(0).getUpdateGameStateP().getGame();
        assertEquals(0, clientState.getOpponent().getHandCount());
        assertEquals(f.opponent.hand.size(), clientState.getOpponent().getHandSize());

        Card oppCard = f.opponent.hand.get(0);
        String hiddenOppCardId = f.opponent.hand.get(1).getId().toString();

        // Reveal one opponent hand card -> delta must upsert ONLY that card with action flags stripped.
        p1Endpoint.messages.clear();
        f.game.executeControl(() -> {
            f.game.revealCardTo(f.player.getId(), oppCard);
            f.game.updatePlayer(f.player.getId());
        }).get(5, TimeUnit.SECONDS);

        assertEquals(1, p1Endpoint.messages.size());
        assertTrue(p1Endpoint.messages.get(0).hasApplyGameStateDeltaP());
        Types.GameStateDeltaP revealDelta = p1Endpoint.messages.get(0).getApplyGameStateDeltaP().getDelta();
        // Verify unrevealed opponent card ID never appears anywhere in serialized delta bytes.
        assertFalse(revealDelta.toString().contains(hiddenOppCardId));

        clientState = GameStateDeltaBuilder.applyDelta(clientState, revealDelta);
        assertNotNull(clientState);
        assertEquals(1, clientState.getOpponent().getHandCount());
        assertEquals(oppCard.getId().toString(), clientState.getOpponent().getHand(0).getId());
        assertFalse(clientState.getOpponent().getHand(0).getPlayable().getCanPlay());
        assertEquals(0, clientState.getOpponent().getHand(0).getPlayable().getPlayTargetsCount());

        // Hidden Hand -> Deck exit revokes visibility -> delta removes revealed card cleanly.
        p1Endpoint.messages.clear();
        f.game.executeControl(() -> {
            f.opponent.hand.remove(oppCard);
            oppCard.zone = Base.Zone.Deck;
            f.opponent.deck.putToTop(oppCard);
            f.game.onCardExitedHand(f.opponent.getId(), oppCard, true);
            f.game.updatePlayer(f.player.getId());
        }).get(5, TimeUnit.SECONDS);

        assertEquals(1, p1Endpoint.messages.size());
        assertTrue(p1Endpoint.messages.get(0).hasApplyGameStateDeltaP());
        clientState = GameStateDeltaBuilder.applyDelta(clientState, p1Endpoint.messages.get(0).getApplyGameStateDeltaP().getDelta());
        assertNotNull(clientState);
        assertEquals(0, clientState.getOpponent().getHandCount());
        assertEquals(f.opponent.hand.size(), clientState.getOpponent().getHandSize());
    }

    @Test
    public void reconnectAndRequestResyncAlwaysDeliverFullSnapshot() throws Exception {
        f.game.executeControl(() -> f.game.resyncPlayer(f.player.getId(), 0L, "init")).get(5, TimeUnit.SECONDS);
        server.pass(f.game.getId(), f.player.getId()).get(5, TimeUnit.SECONDS);

        // Even though the wire update was a delta, getLastMessage MUST be a full UpdateGameStateP.
        ServerGameMessage reconnectMsg = server.getLastMessage(f.game.getId(), f.player.getId());
        assertNotNull(reconnectMsg);
        assertTrue("Reconnect baseline must be full UpdateGameStateP", reconnectMsg.hasUpdateGameStateP());
        long revBeforeResync = reconnectMsg.getUpdateGameStateP().getGame().getRevision();

        // Client sends RequestResync on control lane -> server responds with full UpdateGameStateP at rev + 1.
        p1Endpoint.messages.clear();
        ClientGameMessage resyncReq = ClientGameMessage.newBuilder()
                .setRequestResync(ClientGameMessages.RequestResync.newBuilder()
                        .setLastKnownRevision(1L)
                        .setReason("revision_gap"))
                .build();
        server.handleGameMessage(f.game.getId(), f.player.getId(), resyncReq).get(5, TimeUnit.SECONDS);

        assertEquals(1, p1Endpoint.messages.size());
        assertTrue(p1Endpoint.messages.get(0).hasUpdateGameStateP());
        assertEquals(revBeforeResync + 1L, p1Endpoint.messages.get(0).getUpdateGameStateP().getGame().getRevision());
    }

    @Test
    public void requestResyncWhilePendingDecisionResendsPromptOnControlLane() throws Exception {
        CountDownLatch promptSent = new CountDownLatch(1);
        p1Endpoint.latch = promptSent;
        CompletableFuture<Void> action = f.game.executeAction(() -> f.game.selectX(f.player.getId(), 3));
        assertTrue(promptSent.await(5, TimeUnit.SECONDS));
        p1Endpoint.latch = null;

        p1Endpoint.messages.clear();
        ClientGameMessage resyncReq = ClientGameMessage.newBuilder()
                .setRequestResync(ClientGameMessages.RequestResync.newBuilder()
                        .setLastKnownRevision(0L)
                        .setReason("revision_gap"))
                .build();
        server.handleGameMessage(f.game.getId(), f.player.getId(), resyncReq).get(5, TimeUnit.SECONDS);

        assertEquals(1, p1Endpoint.messages.size());
        assertTrue("Pending decision resync must resend the active prompt", p1Endpoint.messages.get(0).hasSelectXValue());

        // Complete the pending prompt cleanly.
        String decisionId = p1Endpoint.messages.get(0).getSelectXValue().getDecisionId();
        server.handleGameMessage(f.game.getId(), f.player.getId(), ClientGameMessage.newBuilder()
                .setSelectXValueResponse(ClientGameMessages.SelectXValueResponse.newBuilder()
                        .setDecisionId(decisionId)
                        .setSelectedXValue(1))
                .build()).get(5, TimeUnit.SECONDS);
        action.get(5, TimeUnit.SECONDS);
    }

    @Test
    public void killSwitchAndBufferedAbortFallBackToFullSnapshot() throws Exception {
        f.game.executeControl(() -> f.game.resyncPlayer(f.player.getId(), 0L, "init")).get(5, TimeUnit.SECONDS);
        p1Endpoint.messages.clear();

        // Kill switch disables deltas.
        f.game.setDeltaSyncEnabled(false);
        server.pass(f.game.getId(), f.player.getId()).get(5, TimeUnit.SECONDS);
        assertEquals(1, p1Endpoint.messages.size());
        assertTrue("Kill switch must force full UpdateGameStateP", p1Endpoint.messages.get(0).hasUpdateGameStateP());

        // Re-enable deltas, then abort an outbound buffer -> next update must fall back to full snapshot.
        f.game.setDeltaSyncEnabled(true);
        p1Endpoint.messages.clear();
        f.game.executeControl(() -> {
            f.game.beginBufferedOutboundMessages();
            f.game.abortBufferedOutboundMessages();
            f.game.updatePlayer(f.player.getId());
        }).get(5, TimeUnit.SECONDS);
        assertEquals(1, p1Endpoint.messages.size());
        assertTrue("Aborted outbound buffer must reset baseline to full snapshot",
                p1Endpoint.messages.get(0).hasUpdateGameStateP());
    }

    @Test
    public void aiPlayerAlwaysReceivesFullSnapshots() throws Exception {
        Game aiGame = new Game();
        try {
            AiPlayer ai = new AiPlayer(aiGame, "AI", AiPlayer.defaultDecklist());
            com.visitor.game.Player human = new com.visitor.game.Player(aiGame, "Human", AiPlayer.defaultDecklist());
            aiGame.addPlayers(ai, human);
            RecordingEndpoint aiCapture = new RecordingEndpoint();
            RecordingEndpoint humanCapture = new RecordingEndpoint();
            aiGame.executeControl(() -> {
                aiGame.addConnection(ai.getId(), aiCapture);
                aiGame.addConnection(human.getId(), humanCapture);
                aiGame.updatePlayers();
            }).get(5, TimeUnit.SECONDS);

            assertEquals(1, aiCapture.messages.size());
            assertTrue("AiPlayer must always receive full UpdateGameStateP",
                    aiCapture.messages.get(0).hasUpdateGameStateP());
            assertEquals(1, humanCapture.messages.size());
            assertTrue("Human player receives ApplyGameStateDeltaP after initial baseline",
                    humanCapture.messages.get(0).hasApplyGameStateDeltaP());
        } finally {
            aiGame.close();
        }
    }

    @Test
    public void deltaBuilderHandlesCardTransformUpsertAndZoneReorder() {
        Types.CardP c1 = Types.CardP.newBuilder()
                .setId("c1").setName("Form A").setDescription("Before").setZone("Play").setController("p1")
                .build();
        Types.CardP c2 = Types.CardP.newBuilder()
                .setId("c2").setName("Unit Two").setDescription("Desc").setZone("Play").setController("p1")
                .build();
        Types.GameStateP prev = Types.GameStateP.newBuilder()
                .setId("g1").setRevision(1L).setPhase(Types.Phase.MAIN_BEFORE)
                .setTurnPlayer("p1").setActivePlayer("p1")
                .setPlayer(Types.Player.newBuilder().setId("p1").addPlay(c1).addPlay(c2))
                .setOpponent(Types.Player.newBuilder().setId("p2"))
                .build();

        // Transform c1 (name + description changed) and swap order [c2, c1].
        Types.CardP c1Transformed = c1.toBuilder()
                .setName("Form B").setDescription("After")
                .setTransforming(Types.TransformingP.newBuilder()
                        .setSourceFormId("base.FormA").setDestinationFormId("base.FormB").setTransformed(true))
                .build();
        Types.GameStateP next = prev.toBuilder()
                .setRevision(2L)
                .setPlayer(prev.getPlayer().toBuilder().clearPlay().addPlay(c2).addPlay(c1Transformed))
                .build();

        Types.GameStateDeltaP delta = GameStateDeltaBuilder.buildDelta(prev, next);
        assertTrue(delta.getOpsList().stream().anyMatch(Types.StateDeltaOp::hasCardUpsert));
        assertTrue(delta.getOpsList().stream().anyMatch(Types.StateDeltaOp::hasZoneReorder));

        Types.GameStateP applied = GameStateDeltaBuilder.applyDelta(prev, delta);
        assertEquals(next, applied);
    }
}
