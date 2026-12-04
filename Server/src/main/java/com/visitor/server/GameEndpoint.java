package com.visitor.server;

import com.google.protobuf.InvalidProtocolBufferException;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;

import javax.websocket.*;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static com.visitor.server.GeneralEndpoint.gameServer;
import static java.util.logging.Level.SEVERE;
import static java.util.logging.Logger.getLogger;

/** Player match socket. It decodes protobuf and delegates all state changes to GameServer. */
@ServerEndpoint(value = "/games/{playerId}/{gameID}")
public class GameEndpoint implements GameEndpointInterface {
    private static final boolean TRACE = Boolean.getBoolean("visitor.integration.trace");
    private static void trace(String event) { if (TRACE) System.out.println(event); }
    volatile Session session;
    private volatile boolean terminalSent;
    UUID playerId;
    UUID gameID;

    @OnOpen
    public void onOpen(Session session, @PathParam("gameID") String gameID, @PathParam("playerId") String playerId) throws IOException {
        this.session = session;
        this.playerId = UUID.fromString(playerId);
        this.gameID = UUID.fromString(gameID);
        session.getBasicRemote().setBatchingAllowed(false);
        session.getAsyncRemote().setBatchingAllowed(false);
        session.setMaxIdleTimeout(0);
        GeneralEndpoint.getGameServer().addGameConnection(this.gameID, this.playerId, this);
    }

    @OnMessage(maxMessageSize = 5242880)
    public void onMessage(Session session, byte[] bytes) {
        try {
            ClientGameMessage message = ClientGameMessage.parseFrom(bytes);
            if (message.hasConcede()) trace("OMEN_PVP_CONCEDE_RECEIVED");
            gameServer.handleGameMessage(gameID, playerId, message);
        } catch (InvalidProtocolBufferException | IllegalArgumentException e) {
            getLogger(GameEndpoint.class.getName()).log(SEVERE, "Invalid game message", e);
        }
    }

    @OnClose
    public void onClose(Session session) {
        trace("OMEN_PVP_CLOSE_CALLBACK");
        if (gameServer != null) gameServer.removeGameConnection(gameID, playerId, this);
    }

    @OnError
    public void onError(Session session, Throwable error) {
        getLogger(GameEndpoint.class.getName()).log(SEVERE, "Game socket failed", error);
    }

    @Override
    public void send(ServerGameMessage.Builder builder, UUID targetId) throws IOException, EncodeException {
        if (!playerId.equals(targetId)) return;
        ServerGameMessage message = builder.build();
        gameServer.appendToHistory(gameID, message);
        Session current = session;
        if (current != null && current.isOpen()) {
            if (message.hasGameEnd()) trace("OMEN_PVP_TERMINAL_SEND_BEGIN");
            current.getBasicRemote().sendBinary(ByteBuffer.wrap(message.toByteArray()));
            if (message.hasGameEnd()) {
                terminalSent = true;
                trace("OMEN_PVP_TERMINAL_SEND_COMPLETE");
            }
        } else if (message.hasGameEnd()) trace("OMEN_PVP_TERMINAL_SESSION_UNAVAILABLE");
    }

    @Override
    public void close() {
        Session current = session;
        session = null;
        trace("OMEN_PVP_CLOSE_REQUESTED");
        if (current == null) return;
        // Match the AI endpoint: defer only transport closure after a terminal send.
        if (terminalSent) {
            CompletableFuture.delayedExecutor(1, TimeUnit.SECONDS).execute(() -> closeSession(current));
        } else closeSession(current);
    }

    private void closeSession(Session current) {
        try {
            if (current.isOpen()) current.close();
        } catch (IOException e) {
            getLogger(GameEndpoint.class.getName()).log(SEVERE, "Could not close game socket", e);
        }
    }

    @Override
    public void resendLastMessage(UUID targetId) throws IOException, EncodeException {
        // Reconnecting clients resume from the last prompt or state rather than guessing an action.
        ServerGameMessage message = gameServer.getLastMessage(gameID, targetId);
        if (message != null) send(message.toBuilder(), targetId);
    }
}
