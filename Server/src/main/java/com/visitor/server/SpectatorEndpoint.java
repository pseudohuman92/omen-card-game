package com.visitor.server;

import com.google.protobuf.InvalidProtocolBufferException;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;

import javax.websocket.CloseReason;
import javax.websocket.EncodeException;
import javax.websocket.OnClose;
import javax.websocket.OnError;
import javax.websocket.OnMessage;
import javax.websocket.OnOpen;
import javax.websocket.Session;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Strictly read-only live spectator WebSocket endpoint ({@code OMEN-SOCIAL-001}).
 *
 * <p>Honors all {@code OMEN-SEC-001} transport invariants (CSWSH Origin check, frame size cap,
 * rate limit, first-message {@code AuthenticateGame} session token auth). Post-authentication,
 * ONLY {@code RequestResync} and {@code LeaveSpectate} are permitted; any gameplay action frame
 * is immediately rejected with {@code VIOLATED_POLICY (1008)} and zero match mutation.
 */
@ServerEndpoint(value = "/spectate/{gameID}", configurator = OmenEndpointConfigurator.class)
public class SpectatorEndpoint implements GameEndpointInterface {
    private static final Logger LOG = Logger.getLogger(SpectatorEndpoint.class.getName());

    volatile Session session;
    volatile OutboundFrameSender outboundSender;
    private volatile boolean authenticated;
    private volatile boolean terminalSent;
    private volatile ScheduledFuture<?> authTimeoutFuture;
    private TokenBucketRateLimiter rateLimiter;
    UUID gameID;
    UUID spectatorSessionId;

    @OnOpen
    public void onOpen(Session session, @PathParam("gameID") String gameID) throws IOException {
        this.session = session;
        this.authenticated = false;
        this.terminalSent = false;
        this.rateLimiter = TokenBucketRateLimiter.forGameplay();
        this.gameID = EndpointSecuritySupport.parseUuidOrClose(session, gameID, "gameID");
        if (this.gameID == null) {
            return;
        }
        session.getBasicRemote().setBatchingAllowed(false);
        session.getAsyncRemote().setBatchingAllowed(false);
        session.setMaxIdleTimeout(EndpointSecuritySupport.gameIdleTimeoutMillis());
        session.setMaxBinaryMessageBufferSize(EndpointSecuritySupport.MAX_GAME_FRAME_BYTES);
        this.outboundSender = GeneralEndpoint.getGameServer().newOutboundSender(
                session, "spectate matchId=" + this.gameID);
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
            LOG.warning(() -> "Malformed spectator message matchId=" + gameID);
            EndpointSecuritySupport.closePolicyViolation(session, "Malformed spectator message");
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
            this.spectatorSessionId = record.sessionId;
            this.authenticated = true;
            EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
            this.authTimeoutFuture = null;
            server.addAuthenticatedSpectatorConnection(this.gameID, record.sessionId, this);
            return;
        }

        // Strict read-only enforcement: only LeaveSpectate and RequestResync are permitted.
        switch (message.getPayloadCase()) {
            case LEAVESPECTATE:
                GameServer server = GeneralEndpoint.gameServer;
                if (server != null && gameID != null && spectatorSessionId != null) {
                    server.removeSpectatorConnection(gameID, spectatorSessionId, this);
                }
                closeNormal("Spectator left match");
                return;
            case REQUESTRESYNC:
                GameServer gs = GeneralEndpoint.gameServer;
                if (gs != null && gameID != null && spectatorSessionId != null) {
                    gs.resyncSpectator(gameID, spectatorSessionId);
                }
                return;
            default:
                LOG.warning(() -> "Rejected write action from spectator matchId=" + gameID
                        + " sessionId=" + spectatorSessionId + " payload=" + message.getPayloadCase());
                EndpointSecuritySupport.closePolicyViolation(session, "Spectator connections are read-only");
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
        GameServer server = GeneralEndpoint.gameServer;
        if (authenticated && server != null && gameID != null && spectatorSessionId != null) {
            server.removeSpectatorConnection(gameID, spectatorSessionId, this);
        }
    }

    @OnError
    public void onError(Session session, Throwable error) {
        LOG.log(Level.SEVERE, "Spectator socket failed matchId=" + gameID + " sessionId=" + spectatorSessionId, error);
    }

    @Override
    public void send(ServerGameMessage.Builder builder, UUID targetId) throws IOException, EncodeException {
        if (spectatorSessionId != null && targetId != null && !spectatorSessionId.equals(targetId)) {
            return;
        }
        ServerGameMessage message = builder.build();
        Session current = session;
        if (current != null && current.isOpen()) {
            boolean isBo3Intermediate = message.hasGameEnd()
                    && message.getGameEnd().hasSeries()
                    && !message.getGameEnd().getSeriesComplete();
            boolean isTerminal = message.hasGameEnd() && !isBo3Intermediate;
            if (isTerminal) {
                terminalSent = true;
            }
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
                current, "spectate matchId=" + this.gameID + " sessionId=" + this.spectatorSessionId);
        this.outboundSender = created;
        return created;
    }

    private void closeNormal(String reason) {
        EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
        this.authTimeoutFuture = null;
        OutboundFrameSender sender = this.outboundSender;
        this.outboundSender = null;
        Session current = session;
        session = null;
        CloseReason closeReason = new CloseReason(CloseReason.CloseCodes.NORMAL_CLOSURE, reason);
        if (sender != null) {
            sender.closeWithReason(closeReason);
            return;
        }
        EndpointSecuritySupport.closeWithReason(current, CloseReason.CloseCodes.NORMAL_CLOSURE, reason);
    }

    @Override
    public void close() {
        EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
        this.authTimeoutFuture = null;
        OutboundFrameSender sender = this.outboundSender;
        this.outboundSender = null;
        Session current = session;
        session = null;
        if (current == null) {
            if (sender != null) sender.dispose();
            return;
        }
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
        if (current == null) {
            if (sender != null) sender.dispose();
            return;
        }
        closeSenderOrSession(sender, current,
                new CloseReason(CloseReason.CloseCodes.GOING_AWAY, "Server shutting down"));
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
        EndpointSecuritySupport.closePolicyViolation(current, "Unauthorized spectator connection");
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
        } else if (current != null && current.isOpen()) {
            try {
                if (reason != null) current.close(reason);
                else current.close();
            } catch (IOException e) {
                LOG.log(Level.FINE, "Could not close spectator socket matchId=" + gameID, e);
            }
        }
    }

    @Override
    public void resendLastMessage(UUID targetId) throws IOException, EncodeException {
        GameServer server = GeneralEndpoint.gameServer;
        if (server != null && gameID != null && spectatorSessionId != null) {
            server.resyncSpectator(gameID, spectatorSessionId);
        }
    }
}
