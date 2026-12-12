package com.visitor.server;

import com.visitor.game.Draft;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import org.junit.Test;

import javax.websocket.Session;
import java.lang.reflect.Proxy;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertNotNull;

public class GameServerDraftQueueTest {
    private static class RecordingDraftEndpoint extends DraftEndpoint {
        private boolean closed;
        private ServerGameMessage latest;

        @Override public void close() { closed = true; }
        @Override public void send(ServerGameMessage.Builder builder) { latest = builder.build(); }
    }

    @Test public void draftConnectionsRequireARealParticipantBeforeStartingTheDraft() {
        GameServer server = new GameServer();
        Draft draft = new Draft("first", "second");
        server.drafts.put(draft.getId(), draft);
        UUID first = UUID.fromString(draft.toDraftState("first", false).getPlayerId());
        UUID second = UUID.fromString(draft.toDraftState("second", false).getPlayerId());
        UUID firstOwner = UUID.randomUUID();
        UUID secondOwner = UUID.randomUUID();
        java.util.Map<UUID, UUID> owners = new java.util.HashMap<>();
        owners.put(first, firstOwner);
        owners.put(second, secondOwner);
        server.draftSeatOwners.put(draft.getId(), owners);
        RecordingDraftEndpoint firstSocket = new RecordingDraftEndpoint();
        RecordingDraftEndpoint rejectedSocket = new RecordingDraftEndpoint();
        RecordingDraftEndpoint secondSocket = new RecordingDraftEndpoint();

        server.addAuthenticatedDraftConnection(draft.getId(), first, firstOwner, firstSocket);
        assertNull("One participant must not start the draft", firstSocket.latest);

        server.addAuthenticatedDraftConnection(draft.getId(), UUID.randomUUID(), UUID.randomUUID(), rejectedSocket);
        assertTrue("An unknown participant socket must be rejected", rejectedSocket.closed);
        assertNull("An unknown participant must not occupy the second seat", firstSocket.latest);

        server.addAuthenticatedDraftConnection(draft.getId(), second, secondOwner, secondSocket);
        assertNotNull("The real second participant should start the draft", firstSocket.latest);
        assertNotNull("The real second participant should receive their offer", secondSocket.latest);
        assertTrue(draft.isPlayer(first));
        assertTrue(draft.isPlayer(second));
        assertFalse(draft.isPlayer(UUID.randomUUID()));
    }

    @Test public void closingRejectedDraftEndpointClosesTheWebSocketSession() {
        AtomicBoolean transportClosed = new AtomicBoolean(false);
        Session session = (Session) Proxy.newProxyInstance(
                Session.class.getClassLoader(),
                new Class<?>[] {Session.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("isOpen")) return !transportClosed.get();
                    if (method.getName().equals("close")) {
                        transportClosed.set(true);
                        return null;
                    }
                    if (method.getReturnType() == boolean.class) return false;
                    if (method.getReturnType() == int.class) return 0;
                    if (method.getReturnType() == long.class) return 0L;
                    return null;
                });
        DraftEndpoint endpoint = new DraftEndpoint();
        endpoint.session = session;

        endpoint.close();

        assertTrue("Rejecting a draft participant must close the transport", transportClosed.get());
        assertNull(endpoint.session);
    }

    @Test public void disconnectRemovesPlayerFromDraftMatchQueue() {
        GameServer server = new GameServer();
        UUID abandoned = UUID.randomUUID();
        UUID waiting = UUID.randomUUID();
        UUID leftSession = UUID.randomUUID();
        UUID staySession = UUID.randomUUID();
        GeneralEndpoint leftConn = new RecordingGeneralEndpoint();
        server.sessionConnections.put(leftSession, leftConn);
        server.P2DraftGameQueue.put(abandoned, new QueuePlayer("left", new String[] {"1;base.Bloodrunner"}, leftSession));
        server.P2DraftGameQueue.put(waiting, new QueuePlayer("still-here", new String[] {"1;base.Bloodrunner"}, staySession));

        server.removeAuthenticatedConnection(leftSession, leftConn);

        assertFalse(server.P2DraftGameQueue.containsKey(abandoned));
        assertTrue(server.P2DraftGameQueue.containsKey(waiting));
    }

    @Test public void staleProfileSocketCannotRemoveDraftMatchQueueEntry() {
        GameServer server = new GameServer();
        UUID draft = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        GeneralEndpoint old = new RecordingGeneralEndpoint(), replacement = new RecordingGeneralEndpoint();
        server.sessionConnections.put(sessionId, replacement);
        server.P2DraftGameQueue.put(draft, new QueuePlayer("player", new String[] {"1;base.Bloodrunner"}, sessionId));

        server.removeAuthenticatedConnection(sessionId, old);
        assertTrue(server.P2DraftGameQueue.containsKey(draft));
        assertTrue(server.sessionConnections.get(sessionId) == replacement);

        server.removeAuthenticatedConnection(sessionId, replacement);
        assertFalse(server.P2DraftGameQueue.containsKey(draft));
    }

    private static class RecordingGeneralEndpoint extends GeneralEndpoint {
        final java.util.List<com.visitor.protocol.ServerMessages.ServerMessage> sent = new java.util.ArrayList<>();
        @Override public void send(com.visitor.protocol.ServerMessages.ServerMessage.Builder builder) {
            sent.add(builder.build());
        }
        @Override public void send(com.visitor.protocol.ServerMessages.ServerMessage message) {
            sent.add(message);
        }
    }

    private static void completeAiDraft(GameServer server, Draft draft, UUID humanId, RecordingDraftEndpoint humanSocket) {
        UUID owner = server.draftSeatOwners.getOrDefault(draft.getId(), java.util.Collections.emptyMap())
                .getOrDefault(humanId, UUID.randomUUID());
        server.draftSeatOwners.computeIfAbsent(draft.getId(), k -> new java.util.HashMap<>()).put(humanId, owner);
        server.addAuthenticatedDraftConnection(draft.getId(), humanId, owner, humanSocket);
        for (int pick = 0; pick < Draft.TOTAL_ROUNDS * 2; pick++) {
            assertNotNull("Expected offer for pick " + pick, humanSocket.latest);
            assertTrue("Expected PickCard offer", humanSocket.latest.hasPickCard());
            UUID candidateId = UUID.fromString(humanSocket.latest.getPickCard().getCandidates(0).getId());
            UUID decisionId = UUID.fromString(humanSocket.latest.getPickCard().getDecisionId());
            server.draftPick(draft.getId(), humanId, candidateId, decisionId);
        }
        assertTrue("AI draft must be completed after 40 picks", draft.isCompleted());
    }

    private static void completeP2Draft(GameServer server, Draft draft, UUID firstId, RecordingDraftEndpoint firstSocket,
                                        UUID secondId, RecordingDraftEndpoint secondSocket) {
        java.util.Map<UUID, UUID> owners = server.draftSeatOwners.computeIfAbsent(draft.getId(), k -> new java.util.HashMap<>());
        UUID o1 = owners.computeIfAbsent(firstId, k -> UUID.randomUUID());
        UUID o2 = owners.computeIfAbsent(secondId, k -> UUID.randomUUID());
        server.addAuthenticatedDraftConnection(draft.getId(), firstId, o1, firstSocket);
        server.addAuthenticatedDraftConnection(draft.getId(), secondId, o2, secondSocket);
        for (int pick = 0; pick < Draft.TOTAL_ROUNDS * 2; pick++) {
            UUID c1 = UUID.fromString(firstSocket.latest.getPickCard().getCandidates(0).getId());
            UUID d1 = UUID.fromString(firstSocket.latest.getPickCard().getDecisionId());
            UUID c2 = UUID.fromString(secondSocket.latest.getPickCard().getCandidates(0).getId());
            UUID d2 = UUID.fromString(secondSocket.latest.getPickCard().getDecisionId());
            server.draftPick(draft.getId(), firstId, c1, d1);
            server.draftPick(draft.getId(), secondId, c2, d2);
        }
        assertTrue("P2 draft must be completed after 40 picks", draft.isCompleted());
    }

    @Test public void completedAiDraftIsDeterministicallyEvictedWhenMatchStarts() {
        GameServer server = new GameServer();
        RecordingGeneralEndpoint profile = new RecordingGeneralEndpoint();
        server.playerConnections.put("alice", profile);

        server.joinQueue("alice", com.visitor.protocol.Types.GameType.AI_DRAFT, new String[0], new String[0], null);
        assertTrue(server.drafts.size() == 1);
        Draft draft = server.drafts.values().iterator().next();
        UUID humanId = UUID.fromString(draft.toDraftState("alice", false).getPlayerId());
        RecordingDraftEndpoint draftSocket = new RecordingDraftEndpoint();
        completeAiDraft(server, draft, humanId, draftSocket);

        // Invalid deck submission must NOT evict the completed draft so the player can retry.
        server.joinQueue("alice", com.visitor.protocol.Types.GameType.AI_DRAFT_GAME, new String[0], new String[0], draft.getId());
        assertTrue("Invalid draft deck submission must keep draft alive for retry", server.drafts.containsKey(draft.getId()));
        assertFalse(draft.isClosed());

        // Valid deck submission launches the AI match and immediately evicts & closes the draft.
        String[] legalPool = draft.getDecklist("alice");
        server.joinQueue("alice", com.visitor.protocol.Types.GameType.AI_DRAFT_GAME, legalPool, new String[0], draft.getId());
        assertFalse("Completed AI draft must be evicted once match starts", server.drafts.containsKey(draft.getId()));
        assertTrue("Evicted draft must be closed", draft.isClosed());
        assertTrue("AI draft match must be registered", server.games.size() == 1);
        server.games.values().forEach(com.visitor.game.parts.Game::close);
    }

    @Test public void completedP2DraftIsDeterministicallyEvictedWhenBothPlayersSubmitDecks() {
        GameServer server = new GameServer();
        RecordingGeneralEndpoint p1 = new RecordingGeneralEndpoint();
        RecordingGeneralEndpoint p2 = new RecordingGeneralEndpoint();
        server.playerConnections.put("alice", p1);
        server.playerConnections.put("bob", p2);

        server.joinQueue("alice", com.visitor.protocol.Types.GameType.P2_DRAFT, new String[0], new String[0], null);
        server.joinQueue("bob", com.visitor.protocol.Types.GameType.P2_DRAFT, new String[0], new String[0], null);
        assertTrue(server.drafts.size() == 1);
        Draft draft = server.drafts.values().iterator().next();
        UUID aliceId = UUID.fromString(draft.toDraftState("alice", false).getPlayerId());
        UUID bobId = UUID.fromString(draft.toDraftState("bob", false).getPlayerId());
        completeP2Draft(server, draft, aliceId, new RecordingDraftEndpoint(), bobId, new RecordingDraftEndpoint());

        String[] aliceDeck = draft.getDecklist("alice");
        String[] bobDeck = draft.getDecklist("bob");
        server.joinQueue("alice", com.visitor.protocol.Types.GameType.P2_DRAFT_GAME, aliceDeck, new String[0], draft.getId());
        assertTrue("Draft must remain while waiting for second player's deck", server.drafts.containsKey(draft.getId()));

        server.joinQueue("bob", com.visitor.protocol.Types.GameType.P2_DRAFT_GAME, bobDeck, new String[0], draft.getId());
        assertFalse("Completed P2 draft must be evicted once both players launch match", server.drafts.containsKey(draft.getId()));
        assertFalse(server.P2DraftGameQueue.containsKey(draft.getId()));
        assertTrue(draft.isClosed());
        assertTrue(server.games.size() == 1);
        server.games.values().forEach(com.visitor.game.parts.Game::close);
    }

    @Test public void abandonedDraftsAreEvictedOnDisconnectSupersededStartAndTtl() {
        GameServer server = new GameServer();
        server.setDraftReconnectGraceMillis(0L);
        RecordingGeneralEndpoint alice = new RecordingGeneralEndpoint();
        RecordingGeneralEndpoint bob = new RecordingGeneralEndpoint();
        SessionRegistry.IssuedSession aliceSess = server.getSessionRegistry().createGuestSession("alice");
        SessionRegistry.IssuedSession bobSess = server.getSessionRegistry().createGuestSession("bob");
        server.addAuthenticatedConnection(aliceSess.record, aliceSess.rawToken, alice);
        server.addAuthenticatedConnection(bobSess.record, bobSess.rawToken, bob);

        // 1. Starting a second AI draft evicts the player's prior AI draft.
        server.joinQueue(aliceSess.record.sessionId, "alice", com.visitor.protocol.Types.GameType.AI_DRAFT, new String[0], new String[0], null, "");
        Draft firstAiDraft = server.drafts.values().iterator().next();
        server.joinQueue(aliceSess.record.sessionId, "alice", com.visitor.protocol.Types.GameType.AI_DRAFT, new String[0], new String[0], null, "");
        assertFalse("Prior AI draft must be evicted when starting a new AI draft", server.drafts.containsKey(firstAiDraft.getId()));
        assertTrue(firstAiDraft.isClosed());
        assertTrue(server.drafts.size() == 1);

        // 2. Disconnecting the sole human player evicts their AI draft (when grace=0).
        Draft secondAiDraft = server.drafts.values().iterator().next();
        server.removeAuthenticatedConnection(aliceSess.record.sessionId, alice);
        assertFalse("Abandoned AI draft must be evicted on profile disconnect", server.drafts.containsKey(secondAiDraft.getId()));
        assertTrue(secondAiDraft.isClosed());

        // 3. P2 draft stays alive while one human remains connected, then evicts once both disconnect.
        server.addAuthenticatedConnection(aliceSess.record, aliceSess.rawToken, alice);
        server.joinQueue(aliceSess.record.sessionId, "alice", com.visitor.protocol.Types.GameType.P2_DRAFT, new String[0], new String[0], null, "");
        server.joinQueue(bobSess.record.sessionId, "bob", com.visitor.protocol.Types.GameType.P2_DRAFT, new String[0], new String[0], null, "");
        Draft p2Draft = server.drafts.values().iterator().next();
        server.removeAuthenticatedConnection(aliceSess.record.sessionId, alice);
        assertTrue("P2 draft remains alive while second human is still connected", server.drafts.containsKey(p2Draft.getId()));
        server.removeAuthenticatedConnection(bobSess.record.sessionId, bob);
        assertFalse("P2 draft must be evicted once all humans disconnect", server.drafts.containsKey(p2Draft.getId()));
        assertTrue(p2Draft.isClosed());

        // 4. Deterministic TTL eviction sweeps stale drafts without sleeping.
        server.setDraftTtlMillis(1000L);
        Draft stale = new Draft("charlie", "dana");
        stale.touch(10_000L);
        server.drafts.put(stale.getId(), stale);
        assertTrue(server.evictAbandonedDrafts(10_500L) == 0);
        assertTrue(server.drafts.containsKey(stale.getId()));
        assertTrue(server.evictAbandonedDrafts(11_000L) == 1);
        assertFalse(server.drafts.containsKey(stale.getId()));
        assertTrue(stale.isClosed());
    }
}
