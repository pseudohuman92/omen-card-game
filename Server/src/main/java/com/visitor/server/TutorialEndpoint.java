package com.visitor.server;

import com.google.protobuf.InvalidProtocolBufferException;
import com.visitor.game.tutorial.ScriptedTutorialOpponent;
import com.visitor.game.tutorial.TutorialSession;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.ServerGameMessages.TutorialStateUpdate;

import javax.websocket.*;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static com.visitor.server.GeneralEndpoint.gameServer;
import static java.util.logging.Level.SEVERE;

/**
 * WebSocket endpoint for server-backed interactive tutorial sessions.
 * Mirrors {@link AiEndpoint} by binding both human and tutorial-opponent IDs to one socket,
 * enforcing {@link com.visitor.game.tutorial.TutorialStepGuard}, driving
 * {@link ScriptedTutorialOpponent}, and keeping the socket open across chapter transitions.
 */
@ServerEndpoint(value = "/tutorial/{playerId}/{gameID}/{opponentId}")
public class TutorialEndpoint implements GameEndpointInterface {
    private static final Logger LOG = Logger.getLogger(TutorialEndpoint.class.getName());
    private static final int ACTION_DELAY_MS = Math.max(0, Integer.getInteger("visitor.tutorial.actionDelayMillis", 350));

    volatile Session session;
    UUID playerId;
    UUID gameID;
    UUID opponentId;

    @OnOpen
    public void onOpen(Session session,
                       @PathParam("gameID") String gameID,
                       @PathParam("playerId") String playerId,
                       @PathParam("opponentId") String opponentId) throws IOException {
        this.session = session;
        this.playerId = UUID.fromString(playerId);
        this.gameID = UUID.fromString(gameID);
        this.opponentId = UUID.fromString(opponentId);
        session.getBasicRemote().setBatchingAllowed(false);
        session.getAsyncRemote().setBatchingAllowed(false);
        session.setMaxIdleTimeout(0);
        GeneralEndpoint.getGameServer().addTutorialConnection(this.gameID, this, this.playerId, this.opponentId);
    }

    @OnMessage(maxMessageSize = 5242880)
    public void onMessage(Session session, byte[] bytes) {
        try {
            ClientGameMessage message = ClientGameMessage.parseFrom(bytes);
            gameServer.handleTutorialMessage(gameID, playerId, message);
        } catch (InvalidProtocolBufferException | IllegalArgumentException e) {
            LOG.log(SEVERE, "Invalid tutorial message matchId=" + gameID + " playerId=" + playerId, e);
        }
    }

    @OnClose
    public void onClose(Session session) {
        if (gameServer != null) {
            gameServer.removeTutorialConnection(gameID, playerId, opponentId, this);
        }
    }

    @OnError
    public void onError(Session session, Throwable error) {
        LOG.log(SEVERE, "Tutorial socket failed matchId=" + gameID + " playerId=" + playerId, error);
    }

    @Override
    public void send(ServerGameMessage.Builder builder, UUID targetId) throws IOException, EncodeException {
        ServerGameMessage message = builder.build();
        if (gameServer != null) {
            gameServer.appendToHistory(gameID, message);
        }
        if (playerId.equals(targetId)) {
            sendBinary(message);
            if (!message.hasTutorialStateUpdate() && gameServer != null) {
                TutorialStateUpdate tutorialUpdate = gameServer.evaluateTutorialAfterState(gameID, message);
                if (tutorialUpdate != null) {
                    sendBinary(ServerGameMessage.newBuilder()
                            .setTutorialStateUpdate(tutorialUpdate)
                            .build());
                }
            }
        } else if (opponentId.equals(targetId) && gameServer != null) {
            TutorialSession tutorialSession = gameServer.getTutorialSession(gameID);
            if (tutorialSession != null) {
                ClientGameMessage response = ScriptedTutorialOpponent.getResponse(tutorialSession, message, opponentId);
                if (response != null) {
                    Runnable dispatch = () -> gameServer.handleTutorialOpponentMessage(gameID, opponentId, response);
                    if (ACTION_DELAY_MS <= 0) {
                        CompletableFuture.runAsync(dispatch);
                    } else {
                        CompletableFuture.delayedExecutor(ACTION_DELAY_MS, TimeUnit.MILLISECONDS).execute(dispatch);
                    }
                }
            }
        }
    }

    public void sendTutorialUpdate(TutorialStateUpdate update) throws IOException {
        if (update == null) return;
        sendBinary(ServerGameMessage.newBuilder().setTutorialStateUpdate(update).build());
    }

    private synchronized void sendBinary(ServerGameMessage message) throws IOException {
        Session current = session;
        if (current != null && current.isOpen()) {
            current.getBasicRemote().sendBinary(ByteBuffer.wrap(message.toByteArray()));
        }
    }

    @Override
    public void close() {
        // Keep the tutorial WebSocket open when an individual chapter's Game ends
        // so the client can select Next Chapter / Restart / Jump Chapter seamlessly.
        if (gameServer != null && gameServer.hasTutorialSession(gameID)) {
            return;
        }
        closeImmediately();
    }

    @Override
    public void closeImmediately() {
        Session current = session;
        session = null;
        if (current == null) return;
        try {
            if (current.isOpen()) {
                current.close(new CloseReason(CloseReason.CloseCodes.NORMAL_CLOSURE, "Tutorial ended"));
            }
        } catch (IOException e) {
            LOG.log(SEVERE, "Could not close tutorial socket matchId=" + gameID + " playerId=" + playerId, e);
        }
    }

    @Override
    public void resendLastMessage(UUID targetId) throws IOException, EncodeException {
        if (gameServer == null) return;
        ServerGameMessage message = gameServer.getLastMessage(gameID, targetId);
        if (message != null) {
            send(message.toBuilder(), targetId);
        } else if (playerId.equals(targetId)) {
            TutorialStateUpdate cached = gameServer.getLastTutorialUpdate(gameID);
            if (cached != null) {
                sendTutorialUpdate(cached);
            }
        }
    }
}
