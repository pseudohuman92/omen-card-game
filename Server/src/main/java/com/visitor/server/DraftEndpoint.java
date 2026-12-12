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
import java.util.concurrent.ScheduledFuture;
import java.util.logging.Logger;

import static com.visitor.protocol.ClientGameMessages.ClientGameMessage.PayloadCase.PICKCARDRESPONSE;
import static com.visitor.server.GeneralEndpoint.gameServer;
import static java.util.UUID.fromString;
import static java.util.logging.Level.SEVERE;

/**
 * Draft WebSocket endpoint. Authenticates via first-message {@code AuthenticateGame} and dispatches
 * picks through the draft's serialized single-thread executor ({@code D2}, {@code D3}, {@code D5}).
 */
@ServerEndpoint(value = "/drafts/{playerId}/{draftID}", configurator = OmenEndpointConfigurator.class)
public class DraftEndpoint {
    private static final Logger LOG = Logger.getLogger(DraftEndpoint.class.getName());

    volatile Session session;
    volatile OutboundFrameSender outboundSender;
    private volatile boolean authenticated;
    private volatile ScheduledFuture<?> authTimeoutFuture;
    private TokenBucketRateLimiter rateLimiter;
    private volatile String clientIp;
    private volatile boolean ipSlotAcquired;
    UUID playerId;
    UUID draftID;

    @OnOpen
    public void onOpen(Session session, @PathParam("playerId") String playerId, @PathParam("draftID") String gameID) throws IOException, EncodeException {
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
        this.draftID = EndpointSecuritySupport.parseUuidOrClose(session, gameID, "draftID");
        if (this.draftID == null) return;
        session.getBasicRemote().setBatchingAllowed(false);
        session.getAsyncRemote().setBatchingAllowed(false);
        session.setMaxIdleTimeout(EndpointSecuritySupport.gameIdleTimeoutMillis());
        session.setMaxBinaryMessageBufferSize(EndpointSecuritySupport.MAX_GAME_FRAME_BYTES);
        this.outboundSender = server.newOutboundSender(
                session, "draft draftId=" + this.draftID + " playerId=" + this.playerId);
        this.authTimeoutFuture = EndpointSecuritySupport.scheduleAuthTimeout(session, () -> this.authenticated);
    }

    @OnMessage(maxMessageSize = EndpointSecuritySupport.MAX_GAME_FRAME_BYTES)
    public void onMessage(Session session, byte[] message) {
        if (rateLimiter != null && !rateLimiter.tryConsume()) {
            EndpointSecuritySupport.closePolicyViolation(session, "Rate limit exceeded");
            return;
        }
        ClientGameMessage cgm;
        try {
            cgm = ClientGameMessage.parseFrom(message);
        } catch (InvalidProtocolBufferException ex) {
            LOG.warning(() -> "Invalid draft message draftId=" + draftID + " playerId=" + playerId);
            EndpointSecuritySupport.closePolicyViolation(session, "Malformed draft message");
            return;
        }
        if (!authenticated) {
            if (!cgm.hasAuthenticate()) {
                EndpointSecuritySupport.closePolicyViolation(session, "Authentication required");
                return;
            }
            GameServer server = GeneralEndpoint.getGameServer();
            SessionRegistry.SessionRecord record = server.getSessionRegistry()
                    .authenticateToken(cgm.getAuthenticate().getSessionToken());
            if (record == null) {
                EndpointSecuritySupport.closePolicyViolation(session, "Invalid session token");
                return;
            }
            this.authenticated = true;
            EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
            this.authTimeoutFuture = null;
            server.addAuthenticatedDraftConnection(this.draftID, this.playerId, record.sessionId, this);
            return;
        }
        if (cgm.hasAuthenticate()) {
            EndpointSecuritySupport.closePolicyViolation(session, "Already authenticated");
            return;
        }
        processMessage(session, cgm);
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
        if (authenticated && gameServer != null && draftID != null && playerId != null) {
            gameServer.removeDraftConnection(draftID, playerId, this);
        }
    }

    @OnError
    public void onError(Session session, Throwable throwable) {
        LOG.log(SEVERE, "Draft socket error draftId=" + draftID + " playerId=" + playerId, throwable);
    }

    public void send(ServerGameMessage.Builder builder) throws IOException, EncodeException {
        Session current = this.session;
        if (current == null || !current.isOpen()) return;
        ServerGameMessage message = builder.build();
        OutboundFrameSender sender = getOrCreateOutboundSender(current);
        sender.enqueue(message.toByteArray());
    }

    private OutboundFrameSender getOrCreateOutboundSender(Session current) {
        OutboundFrameSender sender = this.outboundSender;
        if (sender != null && sender.getSession() == current) {
            return sender;
        }
        OutboundFrameSender created = GeneralEndpoint.getGameServer().newOutboundSender(
                current, "draft draftId=" + this.draftID + " playerId=" + this.playerId);
        this.outboundSender = created;
        return created;
    }

    public void close() {
        closeWithReason(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY,
                "Draft participant is not authorized for this draft"));
    }

    public void closeForShutdown() {
        closeWithReason(new CloseReason(CloseReason.CloseCodes.GOING_AWAY, "Server shutting down"));
    }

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

    private void closeWithReason(CloseReason reason) {
        EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
        this.authTimeoutFuture = null;
        OutboundFrameSender sender = this.outboundSender;
        this.outboundSender = null;
        Session current = session;
        session = null;
        if (sender != null) {
            sender.closeWithReason(reason);
            return;
        }
        if (current == null) return;
        try {
            if (current.isOpen()) {
                current.close(reason);
            }
        } catch (IOException ex) {
            LOG.log(SEVERE, "Could not close draft socket draftId=" + draftID + " playerId=" + playerId, ex);
        }
    }

    public void resendLastMessage() throws IOException, EncodeException {
        Session current = this.session;
        if (current == null || !current.isOpen() || gameServer == null) return;
        ServerGameMessage lastMessage = gameServer.getDraftLastMessage(draftID, playerId);
        if (lastMessage != null) {
            OutboundFrameSender sender = getOrCreateOutboundSender(current);
            sender.enqueue(lastMessage.toByteArray());
        }
    }

    private void processMessage(Session currentSession, ClientGameMessage message) {
        if (message.getPayloadCase() == PICKCARDRESPONSE) {
            String pickedCardRaw = message.getPickCardResponse().getPickedCard();
            String decisionIdRaw = message.getPickCardResponse().getDecisionId();
            if (pickedCardRaw.isEmpty() || decisionIdRaw.isEmpty()) {
                return;
            }
            try {
                UUID cardUuid = fromString(pickedCardRaw);
                UUID decisionUuid = fromString(decisionIdRaw);
                gameServer.dispatchDraftPick(draftID, playerId, cardUuid, decisionUuid);
            } catch (IllegalArgumentException ignored) {
                EndpointSecuritySupport.closePolicyViolation(currentSession, "Malformed draft pick UUID");
            }
        } else {
            LOG.warning(() -> "Unexpected draft message draftId=" + draftID + " playerId=" + playerId
                    + " payload=" + message.getPayloadCase());
            EndpointSecuritySupport.closePolicyViolation(currentSession, "Unexpected draft message");
        }
    }
}
