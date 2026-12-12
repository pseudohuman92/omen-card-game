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
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static com.visitor.server.GeneralEndpoint.gameServer;
import static java.util.logging.Level.SEVERE;

/** Player match socket. It decodes protobuf and delegates all state changes to GameServer. */
@ServerEndpoint(value = "/games/{playerId}/{gameID}", configurator = OmenEndpointConfigurator.class)
public class GameEndpoint implements GameEndpointInterface {
    private static final Logger LOG = Logger.getLogger(GameEndpoint.class.getName());
    private static final boolean TRACE = Boolean.getBoolean("visitor.integration.trace");
    private void trace(String event) {
        if (TRACE) LOG.info(event + " matchId=" + gameID + " playerId=" + playerId);
    }
    volatile Session session;
    volatile OutboundFrameSender outboundSender;
    private volatile boolean terminalSent;
    volatile boolean authenticated;
    private volatile ScheduledFuture<?> authTimeoutFuture;
    private TokenBucketRateLimiter rateLimiter;
    private volatile String clientIp;
    private volatile boolean ipSlotAcquired;
    UUID playerId;
    UUID gameID;

    @OnOpen
    public void onOpen(Session session, @PathParam("gameID") String gameID, @PathParam("playerId") String playerId) throws IOException {
        this.session = session;
        this.authenticated = false;
        this.rateLimiter = TokenBucketRateLimiter.forGameplay();
        this.clientIp = OmenEndpointConfigurator.resolveClientIp(session);
        GameServer server = GeneralEndpoint.getGameServer();
        if (!server.tryAcquireIpConnection(this.clientIp)) {
            EndpointSecuritySupport.closePolicyViolation(session, "Too many connections from this IP");
            return;
        }
        this.ipSlotAcquired = true;
        this.playerId = EndpointSecuritySupport.parseUuidOrClose(session, playerId, "playerId");
        if (this.playerId == null) return;
        this.gameID = EndpointSecuritySupport.parseUuidOrClose(session, gameID, "gameID");
        if (this.gameID == null) return;
        session.getBasicRemote().setBatchingAllowed(false);
        session.getAsyncRemote().setBatchingAllowed(false);
        session.setMaxIdleTimeout(EndpointSecuritySupport.gameIdleTimeoutMillis());
        session.setMaxBinaryMessageBufferSize(EndpointSecuritySupport.MAX_GAME_FRAME_BYTES);
        this.outboundSender = server.newOutboundSender(
                session, "game matchId=" + this.gameID + " playerId=" + this.playerId);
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
            LOG.warning(() -> "Invalid game message matchId=" + gameID + " playerId=" + playerId);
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
            server.addAuthenticatedGameConnection(this.gameID, this.playerId, record.sessionId, this);
            return;
        }
        if (message.hasAuthenticate()) {
            EndpointSecuritySupport.closePolicyViolation(session, "Already authenticated");
            return;
        }
        if (message.hasConcede()) trace("OMEN_PVP_CONCEDE_RECEIVED");
        try {
            gameServer.handleGameMessage(gameID, playerId, message);
        } catch (IllegalArgumentException e) {
            LOG.warning(() -> "Rejected game message matchId=" + gameID + " playerId=" + playerId);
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
        if (ipSlotAcquired) {
            ipSlotAcquired = false;
            if (gameServer != null) {
                gameServer.releaseIpConnection(clientIp);
            }
        }
        this.session = null;
        trace("OMEN_PVP_CLOSE_CALLBACK");
        if (authenticated && gameServer != null && gameID != null && playerId != null) {
            gameServer.removeGameConnection(gameID, playerId, this);
        }
    }

    @OnError
    public void onError(Session session, Throwable error) {
        LOG.log(SEVERE, "Game socket failed matchId=" + gameID + " playerId=" + playerId, error);
    }

    @Override
    public void send(ServerGameMessage.Builder builder, UUID targetId) throws IOException, EncodeException {
        if (playerId == null || !playerId.equals(targetId)) return;
        if (builder.hasGameEnd() && gameServer != null && !builder.getGameEnd().hasSeries()) {
            gameServer.enrichGameEndWithRankUpdate(gameID, targetId, builder);
        }
        ServerGameMessage message = builder.build();
        if (!message.hasEmoteEvent()) {
            gameServer.appendToHistory(gameID, message);
        }
        Session current = session;
        if (current != null && current.isOpen()) {
            boolean isBo3Intermediate = message.hasGameEnd()
                    && message.getGameEnd().hasSeries()
                    && !message.getGameEnd().getSeriesComplete();
            boolean isTerminal = message.hasGameEnd() && !isBo3Intermediate;
            if (isTerminal) {
                trace("OMEN_PVP_TERMINAL_SEND_BEGIN");
                terminalSent = true;
            }
            OutboundFrameSender sender = getOrCreateOutboundSender(current);
            sender.enqueue(message.toByteArray(), isTerminal ? () -> trace("OMEN_PVP_TERMINAL_SEND_COMPLETE") : null);
        } else if (message.hasGameEnd()) trace("OMEN_PVP_TERMINAL_SESSION_UNAVAILABLE");
    }

    private OutboundFrameSender getOrCreateOutboundSender(Session current) {
        OutboundFrameSender sender = this.outboundSender;
        if (sender != null && sender.getSession() == current) {
            return sender;
        }
        OutboundFrameSender created = GeneralEndpoint.getGameServer().newOutboundSender(
                current, "game matchId=" + this.gameID + " playerId=" + this.playerId);
        this.outboundSender = created;
        return created;
    }

    @Override
    public void close() {
        EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
        this.authTimeoutFuture = null;
        OutboundFrameSender sender = this.outboundSender;
        this.outboundSender = null;
        Session current = session;
        session = null;
        trace("OMEN_PVP_CLOSE_REQUESTED");
        if (current == null) {
            if (sender != null) sender.dispose();
            return;
        }
        // Match the AI endpoint: defer only transport closure after a terminal send so GameEnd drains first.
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
        OutboundFrameSender sender = this.outboundSender;
        this.outboundSender = null;
        Session current = session;
        session = null;
        trace("OMEN_PVP_CLOSE_REQUESTED");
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
            LOG.log(SEVERE, "Could not close game socket matchId=" + gameID + " playerId=" + playerId, e);
        }
    }

    @Override
    public void resendLastMessage(UUID targetId) throws IOException, EncodeException {
        // Reconnecting clients resume from the last prompt or state rather than guessing an action.
        ServerGameMessage message = gameServer.getLastMessage(gameID, targetId);
        if (message != null) send(message.toBuilder(), targetId);
    }
}
