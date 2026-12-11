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
import java.util.concurrent.ScheduledFuture;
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
@ServerEndpoint(value = "/tutorial/{playerId}/{gameID}/{opponentId}", configurator = OmenEndpointConfigurator.class)
public class TutorialEndpoint implements GameEndpointInterface {
    private static final Logger LOG = Logger.getLogger(TutorialEndpoint.class.getName());
    private static final int ACTION_DELAY_MS = Math.max(0, Integer.getInteger("visitor.tutorial.actionDelayMillis", 350));

    volatile Session session;
    volatile OutboundFrameSender outboundSender;
    private volatile boolean authenticated;
    private volatile ScheduledFuture<?> authTimeoutFuture;
    private TokenBucketRateLimiter rateLimiter;
    UUID playerId;
    UUID gameID;
    UUID opponentId;

    @OnOpen
    public void onOpen(Session session,
                       @PathParam("gameID") String gameID,
                       @PathParam("playerId") String playerId,
                       @PathParam("opponentId") String opponentId) throws IOException {
        this.session = session;
        this.authenticated = false;
        this.rateLimiter = TokenBucketRateLimiter.forGameplay();
        this.playerId = EndpointSecuritySupport.parseUuidOrClose(session, playerId, "playerId");
        if (this.playerId == null) return;
        this.gameID = EndpointSecuritySupport.parseUuidOrClose(session, gameID, "gameID");
        if (this.gameID == null) return;
        this.opponentId = EndpointSecuritySupport.parseUuidOrClose(session, opponentId, "opponentId");
        if (this.opponentId == null) return;
        session.getBasicRemote().setBatchingAllowed(false);
        session.getAsyncRemote().setBatchingAllowed(false);
        session.setMaxIdleTimeout(EndpointSecuritySupport.gameIdleTimeoutMillis());
        session.setMaxBinaryMessageBufferSize(EndpointSecuritySupport.MAX_GAME_FRAME_BYTES);
        this.outboundSender = GeneralEndpoint.getGameServer().newOutboundSender(
                session, "tutorial matchId=" + this.gameID + " playerId=" + this.playerId);
        this.authTimeoutFuture = EndpointSecuritySupport.scheduleAuthTimeout(session, () -> this.authenticated);
    }

    @OnMessage(maxMessageSize = EndpointSecuritySupport.MAX_GAME_FRAME_BYTES)
    public void onMessage(Session session, byte[] bytes) {
        if (rateLimiter != null && !rateLimiter.tryConsume()) {
            EndpointSecuritySupport.closePolicyViolation(session, "Rate limit exceeded");
            return;
        }
        ClientGameMessage message;
        try {
            message = ClientGameMessage.parseFrom(bytes);
        } catch (InvalidProtocolBufferException e) {
            LOG.warning(() -> "Invalid tutorial message matchId=" + gameID + " playerId=" + playerId);
            EndpointSecuritySupport.closePolicyViolation(session, "Malformed tutorial message");
            return;
        }
        if (!authenticated) {
            if (!message.hasAuthenticate()) {
                EndpointSecuritySupport.closePolicyViolation(session, "Authentication required");
                return;
            }
            GameServer server = GeneralEndpoint.getGameServer();
            SessionRegistry.SessionRecord record = server.getSessionRegistry()
                    .authenticateToken(message.getAuthenticate().getSessionToken());
            if (record == null) {
                EndpointSecuritySupport.closePolicyViolation(session, "Invalid session token");
                return;
            }
            this.authenticated = true;
            EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
            this.authTimeoutFuture = null;
            server.addAuthenticatedTutorialConnection(this.gameID, this, this.playerId, this.opponentId, record.sessionId);
            return;
        }
        if (message.hasAuthenticate()) {
            EndpointSecuritySupport.closePolicyViolation(session, "Already authenticated");
            return;
        }
        try {
            gameServer.handleTutorialMessage(gameID, playerId, message);
        } catch (IllegalArgumentException e) {
            LOG.warning(() -> "Rejected tutorial message matchId=" + gameID + " playerId=" + playerId);
            EndpointSecuritySupport.closePolicyViolation(session, "Invalid tutorial command");
        }
    }

    @OnClose
    public void onClose(Session session) {
        EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
        this.authTimeoutFuture = null;
        OutboundFrameSender sender = this.outboundSender;
        this.outboundSender = null;
        if (sender != null) {
            sender.dispose();
        }
        this.session = null;
        if (authenticated && gameServer != null && gameID != null && playerId != null && opponentId != null) {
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
        if (gameServer != null && !message.hasEmoteEvent()) {
            gameServer.appendToHistory(gameID, message);
        }
        if (playerId != null && playerId.equals(targetId)) {
            sendBinary(message);
            if (!message.hasTutorialStateUpdate() && !message.hasEmoteEvent() && gameServer != null) {
                TutorialStateUpdate tutorialUpdate = gameServer.evaluateTutorialAfterState(gameID, message);
                if (tutorialUpdate != null) {
                    sendBinary(ServerGameMessage.newBuilder()
                            .setTutorialStateUpdate(tutorialUpdate)
                            .build());
                }
            }
        } else if (opponentId != null && opponentId.equals(targetId) && gameServer != null) {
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

    private void sendBinary(ServerGameMessage message) throws IOException {
        Session current = session;
        if (current != null && current.isOpen()) {
            OutboundFrameSender sender = getOrCreateOutboundSender(current);
            sender.enqueue(message.toByteArray());
        }
    }

    private OutboundFrameSender getOrCreateOutboundSender(Session current) {
        OutboundFrameSender sender = this.outboundSender;
        if (sender != null && sender.getSession() == current) {
            return sender;
        }
        OutboundFrameSender created = GeneralEndpoint.getGameServer().newOutboundSender(
                current, "tutorial matchId=" + this.gameID + " playerId=" + this.playerId);
        this.outboundSender = created;
        return created;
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
        EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
        this.authTimeoutFuture = null;
        OutboundFrameSender sender = this.outboundSender;
        this.outboundSender = null;
        Session current = session;
        session = null;
        if (sender != null) {
            sender.closeWithReason(CloseReason.CloseCodes.NORMAL_CLOSURE, "Tutorial ended");
            return;
        }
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
    public void closeUnauthorized() {
        EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
        this.authTimeoutFuture = null;
        OutboundFrameSender sender = this.outboundSender;
        this.outboundSender = null;
        if (sender != null) sender.dispose();
        Session current = session;
        session = null;
        if (current == null) return;
        EndpointSecuritySupport.closePolicyViolation(current, "Unauthorized");
    }

    @Override
    public void closeReplaced() {
        EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
        this.authTimeoutFuture = null;
        OutboundFrameSender sender = this.outboundSender;
        this.outboundSender = null;
        if (sender != null) sender.dispose();
        Session current = session;
        session = null;
        if (current == null) return;
        EndpointSecuritySupport.closeReplaced(current);
    }

    @Override
    public void resendLastMessage(UUID targetId) throws IOException, EncodeException {
        if (gameServer == null) return;
        ServerGameMessage message = gameServer.getLastMessage(gameID, targetId);
        if (message != null) {
            send(message.toBuilder(), targetId);
        } else if (playerId != null && playerId.equals(targetId)) {
            TutorialStateUpdate cached = gameServer.getLastTutorialUpdate(gameID);
            if (cached != null) {
                sendTutorialUpdate(cached);
            }
        }
    }
}
