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

import static java.lang.System.out;

/** Profile socket: queue entry and collection requests precede the per-match game socket. */
@ServerEndpoint(value = "/profiles/{playerId}")
public class GeneralEndpoint {

    public static volatile GameServer gameServer = null;

    public static synchronized GameServer getGameServer() {
        if (gameServer == null) gameServer = new GameServer();
        return gameServer;
    }
    private Session session;
    private String playerName;

    @OnOpen
    public void onOpen(Session session, @PathParam("playerId") String playerName) throws IOException {
        out.println(playerName + " connected!");
        this.session = session;
        this.playerName = playerName;

        session.getBasicRemote().setBatchingAllowed(false);
        session.getAsyncRemote().setBatchingAllowed(false);
        session.setMaxIdleTimeout(0);
        session.setMaxBinaryMessageBufferSize(65536 * 16);
        getGameServer();
        out.println(playerName + " connected!");
        gameServer.addConnection(playerName, this);
    }

    @OnMessage
    public void onMessage(Session session, byte[] message) throws IOException {
        ClientMessage cm = ClientMessage.parseFrom(message);
        out.println("Profile request: bytes=" + message.length + ", payload=" + cm.getPayloadCase());
        handleMessage(cm);
    }

    @OnClose
    public void onClose(Session session) {
        out.println(playerName + " disconnected!");
        if (gameServer != null)
            gameServer.removeConnection(playerName, this);
        this.session = null;
    }

    @OnError
    public void onError(Session session, Throwable throwable) {
        out.println("General " + playerName + " ERROR!");
        throwable.printStackTrace();
    }

    public void send(ServerMessage message) throws IOException, EncodeException {
        out.println("Profile response: bytes=" + message.getSerializedSize() + ", payload=" + message.getPayloadCase());
        session.getBasicRemote().sendBinary(ByteBuffer.wrap(message.toByteArray()));
    }

    public void send(ServerMessage.Builder builder) throws IOException, EncodeException {
        ServerMessage message = builder.build();
        out.println("Profile response: bytes=" + message.getSerializedSize() + ", payload=" + message.getPayloadCase());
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
                            draftId.equals("") ? null : UUID.fromString(draftId));
                } catch (IllegalArgumentException e) {
                    out.println("Rejected JOINQUEUE for " + playerName + ": " + e.getMessage());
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
                out.println("Gotcollection");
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
                out.println("Some other" + cm.toString());
        }
    }
}
