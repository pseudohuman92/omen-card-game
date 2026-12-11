package com.visitor.server;

import com.google.protobuf.InvalidProtocolBufferException;
import com.visitor.game.AiPlayer;
import com.visitor.game.parts.Game;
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
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Read-only client stream for a match with two server-controlled seats. Both AI identities share
 * this socket, but only one spectator-facing state update is sent per logical snapshot.
 */
@ServerEndpoint(value = "/ai-vs-ai/{playerId}/{gameID}/{aiId}", configurator = OmenEndpointConfigurator.class)
public class AiVsAiEndpoint implements GameEndpointInterface {
    private static final Logger LOG = Logger.getLogger(AiVsAiEndpoint.class.getName());
    private static final int ACTION_DELAY_MS = Math.max(0, Integer.getInteger("visitor.ai.actionDelayMillis", 700));

    volatile Session session;
    volatile OutboundFrameSender outboundSender;
    private volatile boolean authenticated;
    private volatile ScheduledFuture<?> authTimeoutFuture;
    private TokenBucketRateLimiter rateLimiter;
    UUID playerId;
    UUID gameID;
    UUID aiId;
    private byte[] lastSnapshot;
    private volatile boolean gameEndSent;

    @OnOpen
    public void onOpen(Session session, @PathParam("gameID") String gameID,
                       @PathParam("playerId") String playerId, @PathParam("aiId") String aiId)
            throws IOException {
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
                session, "ai-vs-ai matchId=" + this.gameID);
        this.authTimeoutFuture = EndpointSecuritySupport.scheduleAuthTimeout(session, () -> this.authenticated);
    }

    /** First message must authenticate the owning spectator session; all subsequent frames are rejected. */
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
            LOG.log(Level.WARNING, "Invalid spectator message");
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
            this.authenticated = true;
            EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
            this.authTimeoutFuture = null;
            server.addAuthenticatedAiVsAiConnection(this.gameID, this.playerId, this.aiId, record.sessionId, this);
            return;
        }
        EndpointSecuritySupport.closePolicyViolation(this.session, "AI mirror matches are read-only");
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
        if (authenticated && GeneralEndpoint.gameServer != null && gameID != null && playerId != null && aiId != null) {
            GeneralEndpoint.gameServer.removeGameConnection(gameID, playerId, this);
            GeneralEndpoint.gameServer.removeGameConnection(gameID, aiId, this);
        }
    }

    @OnError
    public void onError(Session session, Throwable error) {
        LOG.log(Level.SEVERE, "AI mirror spectator connection failed", error);
    }

    @Override
    public void send(ServerGameMessage.Builder builder, UUID targetId) throws IOException, EncodeException {
        ServerGameMessage message = builder.build();
        GeneralEndpoint.getGameServer().appendToHistory(gameID, message);

        if (message.hasGameEnd()) {
            if (playerId != null && playerId.equals(targetId)) {
                sendToSpectator(message);
                gameEndSent = true;
            }
        } else if (message.hasRevealCards() && playerId != null && playerId.equals(targetId)) {
            sendToSpectator(message);
        } else if (message.hasUpdateGameStateP()) {
            sendSnapshot();
        }

        if ((playerId != null && playerId.equals(targetId)) || (aiId != null && aiId.equals(targetId))) {
            ClientGameMessage response = AiPlayer.getResponse(message, targetId);
            if (response != null) {
                CompletableFuture.delayedExecutor(ACTION_DELAY_MS, TimeUnit.MILLISECONDS)
                        .execute(() -> GeneralEndpoint.getGameServer().handleGameMessage(gameID, targetId, response));
            }
        }
    }

    private void sendSnapshot() throws IOException {
        Game game = GeneralEndpoint.getGameServer().games.get(gameID);
        if (game == null || game.isEnded()) return;
        ServerGameMessage snapshot = ServerGameMessage.newBuilder()
                .setUpdateGameStateP(com.visitor.protocol.ServerGameMessages.UpdateGameStateP.newBuilder()
                        .setGame(game.toGameState(playerId, false))).build();
        byte[] bytes = snapshot.toByteArray();
        if (!Arrays.equals(lastSnapshot, bytes)) {
            lastSnapshot = bytes;
            sendToSpectator(snapshot);
        }
    }

    private void sendToSpectator(ServerGameMessage message) throws IOException {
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
                current, "ai-vs-ai matchId=" + this.gameID);
        this.outboundSender = created;
        return created;
    }

    @Override
    public void close() {
        EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
        this.authTimeoutFuture = null;
        // Keep the read-only socket open after the final result so the client
        // can consume GameEnd and display its winner screen. The client closes
        // the connection when it leaves that screen.
        if (gameEndSent) return;
        closeSession(null);
    }

    @Override
    public void closeImmediately() {
        EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
        this.authTimeoutFuture = null;
        closeSession(new CloseReason(CloseReason.CloseCodes.GOING_AWAY, "Server shutting down"));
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

    private void closeSession(CloseReason reason) {
        OutboundFrameSender sender = this.outboundSender;
        this.outboundSender = null;
        Session current = session;
        session = null;
        if (sender != null) {
            sender.closeWithReason(reason);
            return;
        }
        try {
            if (current != null && current.isOpen()) {
                if (reason != null) current.close(reason);
                else current.close();
            }
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Could not close AI mirror spectator socket matchId=" + gameID, e);
        }
    }

    @Override
    public void resendLastMessage(UUID targetId) throws IOException, EncodeException {
        ServerGameMessage message = GeneralEndpoint.getGameServer().getLastMessage(gameID, targetId);
        if (message != null) send(message.toBuilder(), targetId);
    }
}
