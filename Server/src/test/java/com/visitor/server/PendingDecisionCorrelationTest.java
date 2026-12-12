package com.visitor.server;

import com.visitor.card.Card;
import com.visitor.card.properties.Targetable;
import com.visitor.game.AiStrategy;
import com.visitor.game.Draft;
import com.visitor.game.PendingDecision;
import com.visitor.game.Player;
import com.visitor.game.parts.Game;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static com.visitor.protocol.Types.Knowledge.BLUE;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import static com.visitor.protocol.Types.Knowledge.RED;
import static org.junit.Assert.*;

/**
 * Verifies stable decisionId correlation, stale/mismatched response rejection,
 * reconnect prompt replay, AI compliance, and Draft PickCard correlation across
 * all PendingDecision prompt types (OMEN-PROTO-002).
 */
public class PendingDecisionCorrelationTest {
    private GameServer previous;
    private GameServer server;
    private GameTestFixture f;
    private Game game;
    private CaptureEndpoint a;
    private CaptureEndpoint b;

    private static final class CaptureEndpoint implements GameEndpointInterface {
        final List<ServerGameMessage> messages = new CopyOnWriteArrayList<>();
        final BlockingQueue<ServerGameMessage> prompts = new LinkedBlockingQueue<>();

        @Override
        public void send(ServerGameMessage.Builder builder, UUID targetId) {
            ServerGameMessage built = builder.build();
            messages.add(built);
            if (isPrompt(built)) {
                prompts.add(built);
            }
        }

        @Override
        public void close() {}

        @Override
        public void resendLastMessage(UUID targetId) {
            ServerGameMessage last = GeneralEndpoint.gameServer.getLastMessage(
                    GeneralEndpoint.gameServer.games.keySet().iterator().next(), targetId);
            if (last != null) {
                send(last.toBuilder(), targetId);
            }
        }

        private static boolean isPrompt(ServerGameMessage msg) {
            return msg.hasSelectFrom() || msg.hasOrderCards() || msg.hasSelectXValue()
                    || msg.hasAssignDamage() || msg.hasSelectKnowledge() || msg.hasPickCard();
        }
    }

    private static final class CaptureDraftEndpoint extends DraftEndpoint {
        ServerGameMessage latest;
        int sendCount;

        @Override
        public void send(ServerGameMessage.Builder builder) {
            latest = builder.build();
            sendCount++;
        }

        @Override
        public void close() {}
    }

    @Before
    public void setUp() throws Exception {
        previous = GeneralEndpoint.gameServer;
        server = new GameServer();
        GeneralEndpoint.gameServer = server;
        f = new GameTestFixture();
        game = f.game;
        server.games.put(game.getId(), game);
        a = new CaptureEndpoint();
        b = new CaptureEndpoint();
        done(server.addGameConnections(game.getId(), a, f.player.getId()));
        done(server.addGameConnections(game.getId(), b, f.opponent.getId()));
        done(game.executeControl(game::updatePlayers));
        a.messages.clear();
        a.prompts.clear();
        b.messages.clear();
        b.prompts.clear();
    }

    @After
    public void tearDown() throws Exception {
        f.close();
        GeneralEndpoint.gameServer = previous;
    }

    private static void done(CompletableFuture<?> future) throws Exception {
        future.get(3, TimeUnit.SECONDS);
    }

    @Test
    public void pendingDecisionRequiresValidUuidDecisionId() {
        UUID player = f.player.getId();
        assertThrows(IllegalArgumentException.class, () -> new PendingDecision(player,
                ServerGameMessage.newBuilder().setSelectXValue(
                        ServerGameMessages.SelectXValue.newBuilder().setMaxXValue(2)).build()));
        assertThrows(IllegalArgumentException.class, () -> new PendingDecision(player,
                ServerGameMessage.newBuilder().setSelectXValue(
                        ServerGameMessages.SelectXValue.newBuilder()
                                .setDecisionId("not-a-uuid").setMaxXValue(2)).build()));
        assertThrows(IllegalArgumentException.class, () -> new PendingDecision(player,
                ServerGameMessage.newBuilder().setSelectFrom(
                        ServerGameMessages.SelectFrom.newBuilder()
                                .setMessageType(Types.SelectFromType.LIST)).build()));
    }

    @Test
    public void selectFromRejectsStaleDecisionIdAndReplaysActivePromptOnReconnect() throws Exception {
        Card first = f.player.deck.get(0);
        Card second = f.player.deck.get(1);
        Arraylist<Targetable> candidates = new Arraylist<>();
        candidates.add(first, second);
        AtomicReference<Arraylist<UUID>> chosen = new AtomicReference<>();

        CompletableFuture<Void> resolving = game.executeAction(() ->
                chosen.set(game.selectFromList(f.player.getId(), candidates, x -> true, 1, 1, "Choose one")));
        ServerGameMessage prompt = a.prompts.poll(3, TimeUnit.SECONDS);
        assertNotNull(prompt);
        assertTrue(prompt.hasSelectFrom());
        String decisionId = prompt.getSelectFrom().getDecisionId();
        UUID.fromString(decisionId);

        // Overwrite lastMessages to verify reconnect still replays the active PendingDecision prompt.
        done(game.executeControl(() -> game.setLastMessage(f.player.getId(),
                ServerGameMessage.newBuilder().setUpdateGameStateP(
                        ServerGameMessages.UpdateGameStateP.newBuilder()
                                .setGame(game.toGameState(f.player.getId(), false))).build())));

        CaptureEndpoint reconnected = new CaptureEndpoint();
        done(server.addGameConnections(game.getId(), reconnected, f.player.getId()));
        ServerGameMessage replayed = reconnected.prompts.poll(3, TimeUnit.SECONDS);
        assertNotNull("Reconnect must replay active SelectFrom prompt", replayed);
        assertTrue(replayed.hasSelectFrom());
        assertEquals(decisionId, replayed.getSelectFrom().getDecisionId());

        // Reject missing, malformed, and stale decisionIds.
        for (String badId : new String[]{"", "malformed", UUID.randomUUID().toString()}) {
            done(server.handleGameMessage(game.getId(), f.player.getId(), ClientGameMessage.newBuilder()
                    .setSelectFromResponse(ClientGameMessages.SelectFromResponse.newBuilder()
                            .setDecisionId(badId)
                            .setMessageType(Types.SelectFromType.LIST)
                            .addSelected(second.getId().toString())).build()));
        }
        assertFalse("Stale SelectFrom responses must not resolve prompt", resolving.isDone());

        // Accept matching replayed decisionId.
        done(server.handleGameMessage(game.getId(), f.player.getId(), ClientGameMessage.newBuilder()
                .setSelectFromResponse(ClientGameMessages.SelectFromResponse.newBuilder()
                        .setDecisionId(replayed.getSelectFrom().getDecisionId())
                        .setMessageType(Types.SelectFromType.LIST)
                        .addSelected(second.getId().toString())).build()));
        done(resolving);
        assertEquals(second.getId(), chosen.get().get(0));
    }

    @Test
    public void orderCardsForecastRejectsStaleDecisionIdAndReplaysOnReconnect() throws Exception {
        Card top0 = f.player.deck.get(0);
        Card top1 = f.player.deck.get(1);
        CompletableFuture<Void> resolving = game.executeAction(() -> game.forecast(f.player.getId(), 2));
        ServerGameMessage prompt = a.prompts.poll(3, TimeUnit.SECONDS);
        assertNotNull(prompt);
        assertTrue(prompt.hasOrderCards() && prompt.getOrderCards().getForecast());
        String decisionId = prompt.getOrderCards().getDecisionId();
        UUID.fromString(decisionId);

        CaptureEndpoint reconnected = new CaptureEndpoint();
        done(server.addGameConnections(game.getId(), reconnected, f.player.getId()));
        ServerGameMessage replayed = reconnected.prompts.poll(3, TimeUnit.SECONDS);
        assertNotNull("Reconnect must replay active Forecast prompt", replayed);
        assertTrue(replayed.hasOrderCards());
        assertEquals(decisionId, replayed.getOrderCards().getDecisionId());

        // Reject missing and mismatched decisionIds.
        for (String badId : new String[]{"", UUID.randomUUID().toString()}) {
            done(server.handleGameMessage(game.getId(), f.player.getId(), ClientGameMessage.newBuilder()
                    .setOrderCardsResponse(ClientGameMessages.OrderCardsResponse.newBuilder()
                            .setDecisionId(badId)
                            .addOrderedCards(top1.getId().toString())
                            .addBottomCards(top0.getId().toString())).build()));
        }
        assertFalse(resolving.isDone());

        done(server.handleGameMessage(game.getId(), f.player.getId(), ClientGameMessage.newBuilder()
                .setOrderCardsResponse(ClientGameMessages.OrderCardsResponse.newBuilder()
                        .setDecisionId(replayed.getOrderCards().getDecisionId())
                        .addOrderedCards(top1.getId().toString())
                        .addBottomCards(top0.getId().toString())).build()));
        done(resolving);
        assertEquals(top1, f.player.deck.get(0));
        assertEquals(top0, f.player.deck.get(f.player.deck.size() - 1));
    }

    @Test
    public void orderCardsNonForecastRejectsStaleDecisionId() {
        String decisionId = UUID.randomUUID().toString();
        String c1 = UUID.randomUUID().toString();
        String c2 = UUID.randomUUID().toString();
        PendingDecision decision = new PendingDecision(f.player.getId(), ServerGameMessage.newBuilder()
                .setOrderCards(ServerGameMessages.OrderCards.newBuilder()
                        .setDecisionId(decisionId)
                        .setForecast(false)
                        .addCardsToOrder(Types.CardP.newBuilder().setId(c1))
                        .addCardsToOrder(Types.CardP.newBuilder().setId(c2))).build());
        assertFalse(decision.accept(f.player.getId(), ClientGameMessage.newBuilder()
                .setOrderCardsResponse(ClientGameMessages.OrderCardsResponse.newBuilder()
                        .setDecisionId("")
                        .addOrderedCards(c2).addOrderedCards(c1)).build()));
        assertFalse(decision.accept(f.player.getId(), ClientGameMessage.newBuilder()
                .setOrderCardsResponse(ClientGameMessages.OrderCardsResponse.newBuilder()
                        .setDecisionId(UUID.randomUUID().toString())
                        .addOrderedCards(c2).addOrderedCards(c1)).build()));
        assertTrue(decision.accept(f.player.getId(), ClientGameMessage.newBuilder()
                .setOrderCardsResponse(ClientGameMessages.OrderCardsResponse.newBuilder()
                        .setDecisionId(decisionId)
                        .addOrderedCards(c2).addOrderedCards(c1)).build()));
        assertArrayEquals(new String[]{c2, c1}, (String[]) decision.answer.join());
    }

    @Test
    public void selectXValueRejectsStaleIdFromPreviousPromptAndReplaysOnReconnect() throws Exception {
        AtomicInteger firstChoice = new AtomicInteger(-1);
        AtomicInteger secondChoice = new AtomicInteger(-1);

        CompletableFuture<Void> first = game.executeAction(() -> firstChoice.set(game.selectX(f.player.getId(), 3)));
        ServerGameMessage prompt1 = a.prompts.poll(3, TimeUnit.SECONDS);
        assertNotNull(prompt1);
        String id1 = prompt1.getSelectXValue().getDecisionId();
        UUID.fromString(id1);

        CaptureEndpoint reconnected = new CaptureEndpoint();
        done(server.addGameConnections(game.getId(), reconnected, f.player.getId()));
        ServerGameMessage replayed1 = reconnected.prompts.poll(3, TimeUnit.SECONDS);
        assertNotNull(replayed1);
        assertEquals(id1, replayed1.getSelectXValue().getDecisionId());

        done(server.handleGameMessage(game.getId(), f.player.getId(), ClientGameMessage.newBuilder()
                .setSelectXValueResponse(ClientGameMessages.SelectXValueResponse.newBuilder()
                        .setDecisionId(id1).setSelectedXValue(2)).build()));
        done(first);
        assertEquals(2, firstChoice.get());

        // Second SelectXValue must have a distinct decisionId and reject the first prompt's stale ID.
        CompletableFuture<Void> second = game.executeAction(() -> secondChoice.set(game.selectX(f.player.getId(), 3)));
        ServerGameMessage prompt2 = reconnected.prompts.poll(3, TimeUnit.SECONDS);
        assertNotNull(prompt2);
        String id2 = prompt2.getSelectXValue().getDecisionId();
        UUID.fromString(id2);
        assertNotEquals("Sequential prompts must receive distinct decisionIds", id1, id2);

        done(server.handleGameMessage(game.getId(), f.player.getId(), ClientGameMessage.newBuilder()
                .setSelectXValueResponse(ClientGameMessages.SelectXValueResponse.newBuilder()
                        .setDecisionId(id1).setSelectedXValue(1)).build()));
        assertFalse("Stale decisionId from prior prompt must be rejected", second.isDone());

        done(server.handleGameMessage(game.getId(), f.player.getId(), ClientGameMessage.newBuilder()
                .setSelectXValueResponse(ClientGameMessages.SelectXValueResponse.newBuilder()
                        .setDecisionId(id2).setSelectedXValue(3)).build()));
        done(second);
        assertEquals(3, secondChoice.get());
    }

    @Test
    public void selectKnowledgeRejectsStaleDecisionIdAndReplaysOnReconnect() throws Exception {
        AtomicReference<CounterMap<Types.Knowledge>> chosen = new AtomicReference<>();
        CompletableFuture<Void> resolving = game.executeAction(() ->
                chosen.set(game.selectKnowledge(f.player.getId(), EnumSet.of(RED, BLUE, GREEN))));
        ServerGameMessage prompt = a.prompts.poll(3, TimeUnit.SECONDS);
        assertNotNull(prompt);
        assertTrue(prompt.hasSelectKnowledge());
        String decisionId = prompt.getSelectKnowledge().getDecisionId();
        UUID.fromString(decisionId);

        CaptureEndpoint reconnected = new CaptureEndpoint();
        done(server.addGameConnections(game.getId(), reconnected, f.player.getId()));
        ServerGameMessage replayed = reconnected.prompts.poll(3, TimeUnit.SECONDS);
        assertNotNull(replayed);
        assertTrue(replayed.hasSelectKnowledge());
        assertEquals(decisionId, replayed.getSelectKnowledge().getDecisionId());

        for (String badId : new String[]{"", UUID.randomUUID().toString()}) {
            done(server.handleGameMessage(game.getId(), f.player.getId(), ClientGameMessage.newBuilder()
                    .setSelectKnowledgeResponse(ClientGameMessages.SelectKnowledgeResponse.newBuilder()
                            .setDecisionId(badId).setSelectedKnowledge(BLUE)).build()));
        }
        assertFalse(resolving.isDone());

        done(server.handleGameMessage(game.getId(), f.player.getId(), ClientGameMessage.newBuilder()
                .setSelectKnowledgeResponse(ClientGameMessages.SelectKnowledgeResponse.newBuilder()
                        .setDecisionId(replayed.getSelectKnowledge().getDecisionId())
                        .setSelectedKnowledge(BLUE)).build()));
        done(resolving);
        assertEquals(1, chosen.get().getOrDefault(BLUE, 0).intValue());
    }

    @Test
    public void assignDamageRejectsStaleDecisionId() {
        String decisionId = UUID.randomUUID().toString();
        String target = UUID.randomUUID().toString();
        PendingDecision decision = new PendingDecision(f.player.getId(), ServerGameMessage.newBuilder()
                .setAssignDamage(ServerGameMessages.AssignDamage.newBuilder()
                        .setDecisionId(decisionId)
                        .setDamageSource(UUID.randomUUID().toString())
                        .addPossibleTargets(target)
                        .setTotalDamage(3)
                        .setTrample(false)).build());

        assertFalse(decision.accept(f.player.getId(), ClientGameMessage.newBuilder()
                .setAssignDamageResponse(ClientGameMessages.AssignDamageResponse.newBuilder()
                        .setDecisionId("")
                        .addDamageAssignments(Types.DamageAssignment.newBuilder()
                                .setTargetId(target).setDamage(3))).build()));
        assertFalse(decision.accept(f.player.getId(), ClientGameMessage.newBuilder()
                .setAssignDamageResponse(ClientGameMessages.AssignDamageResponse.newBuilder()
                        .setDecisionId(UUID.randomUUID().toString())
                        .addDamageAssignments(Types.DamageAssignment.newBuilder()
                                .setTargetId(target).setDamage(3))).build()));
        assertTrue(decision.accept(f.player.getId(), ClientGameMessage.newBuilder()
                .setAssignDamageResponse(ClientGameMessages.AssignDamageResponse.newBuilder()
                        .setDecisionId(decisionId)
                        .addDamageAssignments(Types.DamageAssignment.newBuilder()
                                .setTargetId(target).setDamage(3))).build()));
        Types.DamageAssignment[] assigned = (Types.DamageAssignment[]) decision.answer.join();
        assertEquals(1, assigned.length);
        assertEquals(3, assigned[0].getDamage());
    }

    @Test
    public void aiStrategyEchoesDecisionIdForEveryPromptType() {
        UUID aiId = f.opponent.getId();
        Types.GameStateP state = game.toGameState(aiId, true).build();
        String t1 = UUID.randomUUID().toString();
        String t2 = UUID.randomUUID().toString();

        // 1. SelectFrom
        String selectId = UUID.randomUUID().toString();
        ServerGameMessage selectPrompt = ServerGameMessage.newBuilder().setSelectFrom(
                ServerGameMessages.SelectFrom.newBuilder()
                        .setDecisionId(selectId)
                        .setMessageType(Types.SelectFromType.LIST)
                        .setGame(state)
                        .setTargets(Types.Targeting.newBuilder()
                                .setMinTargets(1).setMaxTargets(1).addPossibleTargets(t1))).build();
        ClientGameMessage selectReply = AiStrategy.respond(selectPrompt, aiId);
        assertEquals(selectId, selectReply.getSelectFromResponse().getDecisionId());
        assertTrue(new PendingDecision(aiId, selectPrompt).accept(aiId, selectReply));

        // 2. OrderCards
        String orderId = UUID.randomUUID().toString();
        ServerGameMessage orderPrompt = ServerGameMessage.newBuilder().setOrderCards(
                ServerGameMessages.OrderCards.newBuilder()
                        .setDecisionId(orderId)
                        .setGame(state)
                        .addCardsToOrder(Types.CardP.newBuilder().setId(t1))
                        .addCardsToOrder(Types.CardP.newBuilder().setId(t2))).build();
        ClientGameMessage orderReply = AiStrategy.respond(orderPrompt, aiId);
        assertEquals(orderId, orderReply.getOrderCardsResponse().getDecisionId());
        assertTrue(new PendingDecision(aiId, orderPrompt).accept(aiId, orderReply));

        // 3. SelectXValue
        String xId = UUID.randomUUID().toString();
        ServerGameMessage xPrompt = ServerGameMessage.newBuilder().setSelectXValue(
                ServerGameMessages.SelectXValue.newBuilder()
                        .setDecisionId(xId).setGame(state).setMaxXValue(4)).build();
        ClientGameMessage xReply = AiStrategy.respond(xPrompt, aiId);
        assertEquals(xId, xReply.getSelectXValueResponse().getDecisionId());
        assertTrue(new PendingDecision(aiId, xPrompt).accept(aiId, xReply));

        // 4. AssignDamage
        String dmgId = UUID.randomUUID().toString();
        ServerGameMessage dmgPrompt = ServerGameMessage.newBuilder().setAssignDamage(
                ServerGameMessages.AssignDamage.newBuilder()
                        .setDecisionId(dmgId).setGame(state)
                        .setDamageSource(t2).addPossibleTargets(t1).setTotalDamage(2)).build();
        ClientGameMessage dmgReply = AiStrategy.respond(dmgPrompt, aiId);
        assertEquals(dmgId, dmgReply.getAssignDamageResponse().getDecisionId());
        assertTrue(new PendingDecision(aiId, dmgPrompt).accept(aiId, dmgReply));

        // 5. SelectKnowledge
        String knowId = UUID.randomUUID().toString();
        ServerGameMessage knowPrompt = ServerGameMessage.newBuilder().setSelectKnowledge(
                ServerGameMessages.SelectKnowledge.newBuilder()
                        .setDecisionId(knowId).setGame(state).addKnowledgeList(GREEN)).build();
        ClientGameMessage knowReply = AiStrategy.respond(knowPrompt, aiId);
        assertEquals(knowId, knowReply.getSelectKnowledgeResponse().getDecisionId());
        assertTrue(new PendingDecision(aiId, knowPrompt).accept(aiId, knowReply));

        // 6. PickCard
        String pickId = UUID.randomUUID().toString();
        ServerGameMessage pickPrompt = ServerGameMessage.newBuilder().setPickCard(
                ServerGameMessages.PickCard.newBuilder()
                        .setDecisionId(pickId)
                        .addCandidates(Types.CardP.newBuilder().setId(t1).setName("Test"))).build();
        ClientGameMessage pickReply = AiStrategy.respond(pickPrompt, aiId);
        assertEquals(pickId, pickReply.getPickCardResponse().getDecisionId());
        assertEquals(t1, pickReply.getPickCardResponse().getPickedCard());
    }

    @Test
    public void draftPickRejectsStaleDecisionIdAndReplaysActiveOfferOnReconnect() {
        Draft draft = new Draft("alice", "Draft AI", true);
        server.drafts.put(draft.getId(), draft);
        try {
            UUID alice = UUID.fromString(draft.toDraftState("alice", false).getPlayerId());
            CaptureDraftEndpoint firstConn = new CaptureDraftEndpoint();
            UUID owner = UUID.randomUUID();
            server.draftSeatOwners.put(draft.getId(), java.util.Collections.singletonMap(alice, owner));
            server.addAuthenticatedDraftConnection(draft.getId(), alice, owner, firstConn);
            assertNotNull(firstConn.latest);
            assertTrue(firstConn.latest.hasPickCard());
            String decisionId1 = firstConn.latest.getPickCard().getDecisionId();
            UUID.fromString(decisionId1);
            UUID card1 = UUID.fromString(firstConn.latest.getPickCard().getCandidates(0).getId());

            // Reconnect replays the exact active PickCard offer with the same decisionId.
            ServerGameMessage replayed = server.getDraftLastMessage(draft.getId(), alice);
            assertNotNull(replayed);
            assertEquals(decisionId1, replayed.getPickCard().getDecisionId());

            // Stale / missing decisionId is rejected without advancing draft.
            server.draftPick(draft.getId(), alice, card1, null);
            server.draftPick(draft.getId(), alice, card1, UUID.randomUUID());
            assertEquals(0, draft.getDecklist("alice").length);
            assertEquals(decisionId1, server.getDraftLastMessage(draft.getId(), alice).getPickCard().getDecisionId());

            // Matching decisionId advances to the next offer with a new distinct decisionId.
            server.draftPick(draft.getId(), alice, card1, UUID.fromString(decisionId1));
            assertEquals(1, draft.getDecklist("alice").length);
            String decisionId2 = firstConn.latest.getPickCard().getDecisionId();
            UUID.fromString(decisionId2);
            assertNotEquals("Next draft offer must have a fresh decisionId", decisionId1, decisionId2);

            // Reusing decisionId1 against offer 2 is rejected.
            UUID card2 = UUID.fromString(firstConn.latest.getPickCard().getCandidates(0).getId());
            server.draftPick(draft.getId(), alice, card2, UUID.fromString(decisionId1));
            assertEquals(1, draft.getDecklist("alice").length);
        } finally {
            server.evictDraft(draft.getId());
        }
    }
}
