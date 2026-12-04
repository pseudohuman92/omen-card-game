package com.visitor.server;

import com.google.protobuf.InvalidProtocolBufferException;
import com.visitor.game.AiPlayer;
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

@ServerEndpoint(value = "/ai/{playerId}/{gameID}/{aiId}")
public class AiEndpoint implements GameEndpointInterface {
    private static final int ACTION_DELAY_MS = Math.max(0, Integer.getInteger("visitor.ai.actionDelayMillis", 700));
    private static final boolean TRACE = Boolean.getBoolean("visitor.integration.trace");
    private static void trace(String event) { if (TRACE) System.out.println(event); }
    volatile Session session;
    private volatile boolean terminalSent;
    UUID playerId;
    UUID gameID;
    UUID aiId;

    @OnOpen
    public void onOpen(Session session, @PathParam("gameID") String gameID, @PathParam("playerId") String playerId, @PathParam("aiId") String aiId) throws IOException {
        this.session = session;
        this.playerId = UUID.fromString(playerId);
        this.gameID = UUID.fromString(gameID);
        this.aiId = UUID.fromString(aiId);
        session.getBasicRemote().setBatchingAllowed(false);
        session.getAsyncRemote().setBatchingAllowed(false);
        session.setMaxIdleTimeout(0);
        GeneralEndpoint.getGameServer().addGameConnections(this.gameID, this, this.playerId, this.aiId);
    }

    @OnMessage(maxMessageSize = 5242880)
    public void onMessage(Session session, byte[] bytes) {
        try {
            ClientGameMessage message = ClientGameMessage.parseFrom(bytes);
            if (message.hasConcede()) trace("OMEN_AI_CONCEDE_RECEIVED");
            gameServer.handleGameMessage(gameID, playerId, message);
        } catch (InvalidProtocolBufferException | IllegalArgumentException e) {
            getLogger(AiEndpoint.class.getName()).log(SEVERE, "Invalid game message", e);
        }
    }

    @OnClose
    public void onClose(Session session) {
        trace("OMEN_AI_CLOSE_CALLBACK");
        if (gameServer != null) {
            gameServer.removeGameConnection(gameID, playerId, this);
            gameServer.removeGameConnection(gameID, aiId, this);
        }
    }

    @OnError
    public void onError(Session session, Throwable error) {
        getLogger(AiEndpoint.class.getName()).log(SEVERE, "AI game socket failed", error);
    }

    @Override
    public void send(ServerGameMessage.Builder builder, UUID targetId) throws IOException, EncodeException {
        ServerGameMessage message = builder.build();
        gameServer.appendToHistory(gameID, message);
        if (playerId.equals(targetId)) {
            Session current = session;
            if (current != null && current.isOpen()) {
                if (message.hasGameEnd()) trace("OMEN_AI_TERMINAL_SEND_BEGIN");
                current.getBasicRemote().sendBinary(ByteBuffer.wrap(message.toByteArray()));
                if (message.hasGameEnd()) {
                    terminalSent = true;
                    trace("OMEN_AI_TERMINAL_SEND_COMPLETE");
                }
            } else if (message.hasGameEnd()) trace("OMEN_AI_TERMINAL_SESSION_UNAVAILABLE");
        } else if (aiId.equals(targetId)) {
            ClientGameMessage response = AiPlayer.getResponse(message, aiId);
            if (response != null) CompletableFuture.delayedExecutor(ACTION_DELAY_MS, TimeUnit.MILLISECONDS)
                    .execute(() -> gameServer.handleGameMessage(gameID, aiId, response));
        }
    }

    @Override
    public void close() {
        trace("OMEN_AI_CLOSE_REQUESTED");
        Session current = session;
        session = null;
        if (current == null) return;
        // Give polling clients a bounded opportunity to consume the final frame.
        // Match cleanup remains synchronous; only transport closure is deferred.
        if (terminalSent) {
            CompletableFuture.delayedExecutor(1, TimeUnit.SECONDS).execute(() -> closeSession(current));
        } else closeSession(current);
    }

    private void closeSession(Session current) {
        try {
            if (current.isOpen()) current.close();
        } catch (IOException e) {
            getLogger(AiEndpoint.class.getName()).log(SEVERE, "Could not close AI socket", e);
        }
    }

    @Override
    public void resendLastMessage(UUID targetId) throws IOException, EncodeException {
        ServerGameMessage message = gameServer.getLastMessage(gameID, targetId);
        if (message != null) send(message.toBuilder(), targetId);
    }
}
