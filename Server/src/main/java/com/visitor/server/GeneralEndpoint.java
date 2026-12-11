package com.visitor.server;

/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */

import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.ClientMessages.ClientMessage;
import com.visitor.protocol.ClientMessages.JoinQueue;
import com.visitor.protocol.ServerMessages;
import com.visitor.protocol.ServerMessages.ServerMessage;

import javax.websocket.*;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Profile socket: queue entry and collection requests precede the per-match game socket. */
@ServerEndpoint(value = "/profiles/{playerId}")
public class GeneralEndpoint {
    private static final Logger LOG = Logger.getLogger(GeneralEndpoint.class.getName());

    public static volatile GameServer gameServer = null;

    public static synchronized GameServer getGameServer() {
        if (gameServer == null) gameServer = new GameServer();
        return gameServer;
    }
    private Session session;
    private String playerName;

    @OnOpen
    public void onOpen(Session session, @PathParam("playerId") String playerName) throws IOException {
        this.session = session;
        this.playerName = playerName;

        session.getBasicRemote().setBatchingAllowed(false);
        session.getAsyncRemote().setBatchingAllowed(false);
        session.setMaxIdleTimeout(0);
        session.setMaxBinaryMessageBufferSize(65536 * 16);
        getGameServer();
        LOG.info(() -> "Profile connected player=" + playerName);
        gameServer.addConnection(playerName, this);
    }

    @OnMessage
    public void onMessage(Session session, byte[] message) throws IOException {
        ClientMessage cm = ClientMessage.parseFrom(message);
        LOG.fine(() -> "Profile request player=" + playerName + " bytes=" + message.length + " payload=" + cm.getPayloadCase());
        handleMessage(cm);
    }

    @OnClose
    public void onClose(Session session) {
        LOG.info(() -> "Profile disconnected player=" + playerName);
        if (gameServer != null)
            gameServer.removeConnection(playerName, this);
        this.session = null;
    }

    @OnError
    public void onError(Session session, Throwable throwable) {
        LOG.log(Level.SEVERE, "Profile socket error player=" + playerName, throwable);
    }

    public void closeForShutdown() {
        Session current = this.session;
        this.session = null;
        if (current == null) return;
        try {
            if (current.isOpen()) {
                current.close(new CloseReason(CloseReason.CloseCodes.GOING_AWAY, "Server shutting down"));
            }
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Could not close profile socket during shutdown player=" + playerName, e);
        }
    }

    public void send(ServerMessage message) throws IOException, EncodeException {
        LOG.fine(() -> "Profile response player=" + playerName + " bytes=" + message.getSerializedSize() + " payload=" + message.getPayloadCase());
        session.getBasicRemote().sendBinary(ByteBuffer.wrap(message.toByteArray()));
    }

    public void send(ServerMessage.Builder builder) throws IOException, EncodeException {
        ServerMessage message = builder.build();
        LOG.fine(() -> "Profile response player=" + playerName + " bytes=" + message.getSerializedSize() + " payload=" + message.getPayloadCase());
        session.getBasicRemote().sendBinary(ByteBuffer.wrap(message.toByteArray()));
    }

    private void handleMessage(ClientMessage cm) {
        // Matchmaking creates a separate game/draft endpoint; this socket stays profile-scoped.
        switch (cm.getPayloadCase()) {
            case JOINQUEUE:
                JoinQueue jqm = cm.getJoinQueue();
                String draftId = jqm.getDraftId();
                try {
                    gameServer.joinQueue(playerName, jqm.getGameType(), jqm.getDecklistList().toArray(new String[jqm.getDecklistCount()]),
                            jqm.getAiDecklistList().toArray(new String[jqm.getAiDecklistCount()]),
                            draftId.equals("") ? null : UUID.fromString(draftId),
                            jqm.getTutorialScenarioId());
                } catch (IllegalArgumentException e) {
                    LOG.warning(() -> "Rejected JOINQUEUE player=" + playerName + " reason=" + e.getMessage());
                    Session current = this.session;
                    if (current != null && current.isOpen()) {
                        String reason = e.getMessage() == null ? "Invalid queue request" : e.getMessage();
                        if (reason.length() > 120) {
                            reason = reason.substring(0, 120);
                        }
                        try {
                            current.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, reason));
                        } catch (IOException ignored) {
                            // Connection already closing.
                        }
                    }
                }
                break;
            case GETCOLLECTION:
                LOG.fine(() -> "Collection requested player=" + playerName);
                ServerMessages.GetCollectionResponse.Builder c = ServerMessages.GetCollectionResponse.newBuilder();
                c.addAllCards(HelperFunctions.getCollection().transform(x -> x.toCardMessage().build()));
                ServerMessage.Builder b = ServerMessage.newBuilder();
                b.setGetCollectionResponse(c);
                try {
                    send(b);
                } catch (IOException | EncodeException e) {
                    throw new RuntimeException(e);
                }
                break;
            default:
                LOG.warning(() -> "Unexpected profile message player=" + playerName + " payload=" + cm.getPayloadCase());
        }
    }
}
