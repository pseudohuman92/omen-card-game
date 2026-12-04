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
        RecordingDraftEndpoint firstSocket = new RecordingDraftEndpoint();
        RecordingDraftEndpoint rejectedSocket = new RecordingDraftEndpoint();
        RecordingDraftEndpoint secondSocket = new RecordingDraftEndpoint();

        server.addDraftConnection(draft.getId(), first, firstSocket);
        assertNull("One participant must not start the draft", firstSocket.latest);

        server.addDraftConnection(draft.getId(), UUID.randomUUID(), rejectedSocket);
        assertTrue("An unknown participant socket must be rejected", rejectedSocket.closed);
        assertNull("An unknown participant must not occupy the second seat", firstSocket.latest);

        server.addDraftConnection(draft.getId(), second, secondSocket);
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
        server.P2DraftGameQueue.put(abandoned, new QueuePlayer("left", new String[] {"1;base.Bloodrunner"}));
        server.P2DraftGameQueue.put(waiting, new QueuePlayer("still-here", new String[] {"1;base.Bloodrunner"}));

        server.removeConnection("left");

        assertFalse(server.P2DraftGameQueue.containsKey(abandoned));
        assertTrue(server.P2DraftGameQueue.containsKey(waiting));
    }

    @Test public void staleProfileSocketCannotRemoveDraftMatchQueueEntry() {
        GameServer server = new GameServer();
        UUID draft = UUID.randomUUID();
        GeneralEndpoint old = new GeneralEndpoint(), replacement = new GeneralEndpoint();
        server.playerConnections.put("player", replacement);
        server.P2DraftGameQueue.put(draft, new QueuePlayer("player", new String[] {"1;base.Bloodrunner"}));

        server.removeConnection("player", old);
        assertTrue(server.P2DraftGameQueue.containsKey(draft));
        assertTrue(server.playerConnections.get("player") == replacement);

        server.removeConnection("player", replacement);
        assertFalse(server.P2DraftGameQueue.containsKey(draft));
    }
}
