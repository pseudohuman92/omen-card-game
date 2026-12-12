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
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static com.visitor.server.GeneralEndpoint.gameServer;
import static java.util.logging.Level.SEVERE;

@ServerEndpoint(value = "/ai/{playerId}/{gameID}/{aiId}", configurator = OmenEndpointConfigurator.class)
public class AiEndpoint implements GameEndpointInterface {
    private static final Logger LOG = Logger.getLogger(AiEndpoint.class.getName());
    private static final int ACTION_DELAY_MS = Math.max(0, Integer.getInteger("visitor.ai.actionDelayMillis", 700));
    private static final boolean TRACE = Boolean.getBoolean("visitor.integration.trace");
    private void trace(String event) {
        if (TRACE) LOG.info(event + " matchId=" + gameID + " playerId=" + playerId);
    }
    volatile Session session;
    volatile OutboundFrameSender outboundSender;
    private volatile boolean terminalSent;
    private volatile boolean authenticated;
    private volatile ScheduledFuture<?> authTimeoutFuture;
    private TokenBucketRateLimiter rateLimiter;
    UUID playerId;
    UUID gameID;
    UUID aiId;

    @OnOpen
    public void onOpen(Session session, @PathParam("gameID") String gameID, @PathParam("playerId") String playerId, @PathParam("aiId") String aiId) throws IOException {
        this.session = session;
        this.authenticated = false;
        this.rateLimiter = TokenBucketRateLimiter.forGameplay();
        this.playerId = EndpointSecuritySupport.parseUuidOrClose(session, playerId, "playerId");
        if (this.playerId == null) return;
        this.gameID = EndpointSecuritySupport.parseUuidOrClose(session, gameID, "gameID");
        if (this.gameID == null) return;
        this.aiId = EndpointSecuritySupport.parseUuidOrClose(session, aiId, "aiId");
        if (this.aiId == null) return;
        session.getBasicRemote().setBatchingAllowed(false);
        session.getAsyncRemote().setBatchingAllowed(false);
        session.setMaxIdleTimeout(EndpointSecuritySupport.gameIdleTimeoutMillis());
        session.setMaxBinaryMessageBufferSize(EndpointSecuritySupport.MAX_GAME_FRAME_BYTES);
        this.outboundSender = GeneralEndpoint.getGameServer().newOutboundSender(
                session, "ai matchId=" + this.gameID + " playerId=" + this.playerId);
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
            LOG.warning(() -> "Invalid AI game message matchId=" + gameID + " playerId=" + playerId);
            EndpointSecuritySupport.closePolicyViolation(session, "Malformed game message");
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
            server.addAuthenticatedAiConnection(this.gameID, this.playerId, this.aiId, record.sessionId, this);
            return;
        }
        if (message.hasAuthenticate()) {
            EndpointSecuritySupport.closePolicyViolation(session, "Already authenticated");
            return;
        }
        if (message.hasConcede()) trace("OMEN_AI_CONCEDE_RECEIVED");
        try {
            gameServer.handleGameMessage(gameID, playerId, message);
        } catch (IllegalArgumentException e) {
            LOG.warning(() -> "Rejected AI game message matchId=" + gameID + " playerId=" + playerId);
            EndpointSecuritySupport.closePolicyViolation(session, "Invalid game command");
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
        trace("OMEN_AI_CLOSE_CALLBACK");
        if (authenticated && gameServer != null && gameID != null && playerId != null && aiId != null) {
            gameServer.removeGameConnection(gameID, playerId, this);
            gameServer.removeGameConnection(gameID, aiId, this);
        }
    }

    @OnError
    public void onError(Session session, Throwable error) {
        LOG.log(SEVERE, "AI game socket failed matchId=" + gameID + " playerId=" + playerId, error);
    }

    @Override
    public void send(ServerGameMessage.Builder builder, UUID targetId) throws IOException, EncodeException {
        ServerGameMessage message = builder.build();
        if (!message.hasEmoteEvent()) {
            gameServer.appendToHistory(gameID, message);
        }
        if (playerId != null && playerId.equals(targetId)) {
            Session current = session;
            if (current != null && current.isOpen()) {
                boolean isBo3Intermediate = message.hasGameEnd()
                        && message.getGameEnd().hasSeries()
                        && !message.getGameEnd().getSeriesComplete();
                boolean isTerminal = message.hasGameEnd() && !isBo3Intermediate;
                if (isTerminal) {
                    trace("OMEN_AI_TERMINAL_SEND_BEGIN");
                    terminalSent = true;
                }
                OutboundFrameSender sender = getOrCreateOutboundSender(current);
                sender.enqueue(message.toByteArray(), isTerminal ? () -> trace("OMEN_AI_TERMINAL_SEND_COMPLETE") : null);
            } else if (message.hasGameEnd()) trace("OMEN_AI_TERMINAL_SESSION_UNAVAILABLE");
        } else if (aiId != null && aiId.equals(targetId)) {
            com.visitor.game.AiStrategy.StrategyProfile profile = gameServer.getAiStrategyProfile(gameID);
            ClientGameMessage response = AiPlayer.getResponse(message, aiId, profile);
            if (response != null) CompletableFuture.delayedExecutor(ACTION_DELAY_MS, TimeUnit.MILLISECONDS)
                    .execute(() -> gameServer.handleGameMessage(gameID, aiId, response));
        }
    }

    private OutboundFrameSender getOrCreateOutboundSender(Session current) {
        OutboundFrameSender sender = this.outboundSender;
        if (sender != null && sender.getSession() == current) {
            return sender;
        }
        OutboundFrameSender created = GeneralEndpoint.getGameServer().newOutboundSender(
                current, "ai matchId=" + this.gameID + " playerId=" + this.playerId);
        this.outboundSender = created;
        return created;
    }

    @Override
    public void close() {
        EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
        this.authTimeoutFuture = null;
        trace("OMEN_AI_CLOSE_REQUESTED");
        OutboundFrameSender sender = this.outboundSender;
        this.outboundSender = null;
        Session current = session;
        session = null;
        if (current == null) {
            if (sender != null) sender.dispose();
            return;
        }
        // Give polling clients a bounded opportunity to consume the final frame.
        // Match cleanup remains synchronous; only transport closure is deferred.
        if (terminalSent) {
            CompletableFuture.delayedExecutor(1, TimeUnit.SECONDS)
                    .execute(() -> closeSenderOrSession(sender, current, null));
        } else {
            closeSenderOrSession(sender, current, null);
        }
    }

    @Override
    public void closeImmediately() {
        EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
        this.authTimeoutFuture = null;
        trace("OMEN_AI_CLOSE_REQUESTED");
        OutboundFrameSender sender = this.outboundSender;
        this.outboundSender = null;
        Session current = session;
        session = null;
        if (current == null) {
            if (sender != null) sender.dispose();
            return;
        }
        closeSenderOrSession(sender, current, new CloseReason(CloseReason.CloseCodes.GOING_AWAY, "Server shutting down"));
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

    private void closeSenderOrSession(OutboundFrameSender sender, Session current, CloseReason reason) {
        if (sender != null) {
            sender.closeWithReason(reason);
        } else {
            closeSession(current, reason);
        }
    }

    private void closeSession(Session current, CloseReason reason) {
        try {
            if (current.isOpen()) {
                if (reason != null) current.close(reason);
                else current.close();
            }
        } catch (IOException e) {
            LOG.log(SEVERE, "Could not close AI socket matchId=" + gameID + " playerId=" + playerId, e);
        }
    }

    @Override
    public void resendLastMessage(UUID targetId) throws IOException, EncodeException {
        ServerGameMessage message = gameServer.getLastMessage(gameID, targetId);
        if (message != null) send(message.toBuilder(), targetId);
    }
}
