package com.visitor.server;

import com.google.protobuf.InvalidProtocolBufferException;
import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.ClientMessages.Authenticate;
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
import java.util.concurrent.ScheduledFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Profile socket: queue entry and collection requests precede the per-match game socket. */
@ServerEndpoint(value = "/profiles/{playerId}", configurator = OmenEndpointConfigurator.class)
public class GeneralEndpoint {
    private static final Logger LOG = Logger.getLogger(GeneralEndpoint.class.getName());

    public static volatile GameServer gameServer = null;

    public static synchronized GameServer getGameServer() {
        if (gameServer == null) gameServer = new GameServer();
        return gameServer;
    }

    private volatile Session session;
    volatile OutboundFrameSender outboundSender;
    private volatile String playerName;
    private volatile UUID sessionId;
    private volatile String tokenHashHex;
    private volatile String clientIp;
    private volatile boolean ipSlotAcquired;
    private volatile boolean authenticated;
    private volatile ScheduledFuture<?> authTimeoutFuture;
    private TokenBucketRateLimiter rateLimiter;

    @OnOpen
    public void onOpen(Session session, @PathParam("playerId") String playerName) throws IOException {
        this.session = session;
        this.playerName = EndpointSecuritySupport.sanitizeForLog(playerName);
        this.authenticated = false;
        this.rateLimiter = TokenBucketRateLimiter.forProfile();
        this.clientIp = OmenEndpointConfigurator.resolveClientIp(session);
        GameServer server = getGameServer();
        if (!server.tryAcquireIpConnection(this.clientIp)) {
            LOG.warning(() -> "Rejected profile socket: per-IP rate/concurrency limit ip="
                    + EndpointSecuritySupport.sanitizeForLog(this.clientIp));
            EndpointSecuritySupport.closePolicyViolation(session, "Too many connections from this IP");
            return;
        }
        this.ipSlotAcquired = true;

        session.getBasicRemote().setBatchingAllowed(false);
        session.getAsyncRemote().setBatchingAllowed(false);
        session.setMaxIdleTimeout(EndpointSecuritySupport.profileIdleTimeoutMillis());
        session.setMaxBinaryMessageBufferSize(EndpointSecuritySupport.MAX_PROFILE_FRAME_BYTES);
        this.outboundSender = server.newOutboundSender(session, "profile player=" + this.playerName);
        this.authTimeoutFuture = EndpointSecuritySupport.scheduleAuthTimeout(session, () -> this.authenticated);
        LOG.fine(() -> "Profile socket opened awaiting authentication");
    }

    @OnMessage(maxMessageSize = EndpointSecuritySupport.MAX_PROFILE_FRAME_BYTES)
    public void onMessage(Session session, byte[] message) {
        if (rateLimiter != null && !rateLimiter.tryConsume()) {
            LOG.warning(() -> "Profile rate limit exceeded sessionId=" + sessionId);
            EndpointSecuritySupport.closePolicyViolation(session, "Rate limit exceeded");
            return;
        }
        ClientMessage cm;
        try {
            cm = ClientMessage.parseFrom(message);
        } catch (InvalidProtocolBufferException e) {
            LOG.warning(() -> "Malformed profile protobuf sessionId=" + sessionId);
            EndpointSecuritySupport.closePolicyViolation(session, "Malformed profile message");
            return;
        }
        if (!authenticated) {
            handleAuthentication(session, cm);
            return;
        }
        LOG.fine(() -> "Profile request sessionId=" + sessionId + " bytes=" + message.length
                + " payload=" + cm.getPayloadCase());
        handleMessage(cm);
    }

    private void handleAuthentication(Session currentSession, ClientMessage cm) {
        GameServer server = getGameServer();
        if (cm.hasGetAuthProviders()) {
            server.handleGetAuthProviders(this);
            return;
        }
        if (cm.hasAuthenticateOAuth()) {
            com.visitor.protocol.ClientMessages.AuthenticateOAuth req = cm.getAuthenticateOAuth();
            SessionRegistry.IssuedSession issued = server.authenticateOAuth(
                    null,
                    req.getProviderId(),
                    req.getAuthorizationCode(),
                    req.getState(),
                    req.getRedirectUri(),
                    req.getDisplayName(),
                    this);
            if (issued == null) {
                return;
            }
            this.sessionId = issued.record.sessionId;
            this.tokenHashHex = issued.record.tokenHashHex;
            this.playerName = issued.record.displayName;
            this.authenticated = true;
            EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
            this.authTimeoutFuture = null;
            LOG.info(() -> "Profile authenticated via OAuth provider=" + req.getProviderId() + " sessionId=" + sessionId);
            server.addAuthenticatedConnection(issued.record, issued.rawToken, this);
            return;
        }
        if (cm.hasAccountLogin()) {
            com.visitor.protocol.ClientMessages.AccountLogin req = cm.getAccountLogin();
            SessionRegistry.IssuedSession issued = server.authenticateRegisteredAccount(
                    req.getEmail(), req.getPassword(), this);
            if (issued == null) {
                return;
            }
            this.sessionId = issued.record.sessionId;
            this.tokenHashHex = issued.record.tokenHashHex;
            this.playerName = issued.record.displayName;
            this.authenticated = true;
            EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
            this.authTimeoutFuture = null;
            LOG.info(() -> "Profile authenticated via registered account sessionId=" + sessionId);
            server.addAuthenticatedConnection(issued.record, issued.rawToken, this);
            return;
        }
        if (!cm.hasAuthenticate()) {
            LOG.warning(() -> "Rejected unauthenticated profile frame payload=" + cm.getPayloadCase());
            EndpointSecuritySupport.closePolicyViolation(currentSession, "Authentication required");
            return;
        }
        Authenticate auth = cm.getAuthenticate();
        SessionRegistry registry = server.getSessionRegistry();
        SessionRegistry.SessionRecord record = registry.authenticateToken(auth.getSessionToken());
        String issuedToken;
        if (record != null) {
            issuedToken = auth.getSessionToken();
        } else {
            String preferredName = auth.getDisplayName().isEmpty() ? this.playerName : auth.getDisplayName();
            SessionRegistry.IssuedSession issued = registry.createGuestSession(preferredName);
            record = issued.record;
            issuedToken = issued.rawToken;
        }
        this.sessionId = record.sessionId;
        this.tokenHashHex = record.tokenHashHex;
        this.playerName = record.displayName;
        this.authenticated = true;
        EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
        this.authTimeoutFuture = null;
        LOG.info(() -> "Profile authenticated sessionId=" + sessionId + " displayName=" + playerName);
        server.addAuthenticatedConnection(record, issuedToken, this);
    }

    public String getTokenHashHex() {
        return tokenHashHex;
    }

    public void updatePlayerName(String nextName) {
        if (nextName != null && !nextName.isBlank()) {
            this.playerName = nextName;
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
        LOG.info(() -> "Profile disconnected sessionId=" + sessionId);
        if (gameServer != null && sessionId != null) {
            gameServer.removeAuthenticatedConnection(sessionId, this);
        }
        this.session = null;
    }

    @OnError
    public void onError(Session session, Throwable throwable) {
        LOG.log(Level.SEVERE, "Profile socket error sessionId=" + sessionId, throwable);
    }

    public void closeForShutdown() {
        EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
        this.authTimeoutFuture = null;
        OutboundFrameSender sender = this.outboundSender;
        this.outboundSender = null;
        Session current = this.session;
        this.session = null;
        if (sender != null) {
            sender.closeWithReason(CloseReason.CloseCodes.GOING_AWAY, "Server shutting down");
            return;
        }
        if (current == null) return;
        EndpointSecuritySupport.closeWithReason(current, CloseReason.CloseCodes.GOING_AWAY, "Server shutting down");
    }

    public void closeReplaced() {
        EndpointSecuritySupport.cancelFuture(this.authTimeoutFuture);
        this.authTimeoutFuture = null;
        OutboundFrameSender sender = this.outboundSender;
        this.outboundSender = null;
        Session current = this.session;
        this.session = null;
        if (sender != null) {
            sender.dispose();
        }
        if (current == null) return;
        EndpointSecuritySupport.closeReplaced(current);
    }

    public void send(ServerMessage message) throws IOException, EncodeException {
        Session current = this.session;
        if (current == null || !current.isOpen()) return;
        LOG.fine(() -> "Profile response sessionId=" + sessionId + " bytes=" + message.getSerializedSize()
                + " payload=" + message.getPayloadCase());
        OutboundFrameSender sender = getOrCreateOutboundSender(current);
        sender.enqueue(message.toByteArray());
    }

    public void send(ServerMessage.Builder builder) throws IOException, EncodeException {
        send(builder.build());
    }

    private OutboundFrameSender getOrCreateOutboundSender(Session current) {
        OutboundFrameSender sender = this.outboundSender;
        if (sender != null && sender.getSession() == current) {
            return sender;
        }
        OutboundFrameSender created = getGameServer().newOutboundSender(current, "profile sessionId=" + sessionId);
        this.outboundSender = created;
        return created;
    }

    private void handleMessage(ClientMessage cm) {
        // Matchmaking creates a separate game/draft endpoint; this socket stays profile-scoped.
        switch (cm.getPayloadCase()) {
            case JOINQUEUE:
                JoinQueue jqm = cm.getJoinQueue();
                String draftId = jqm.getDraftId();
                try {
                    if (jqm.getDecklistCount() > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES
                            || jqm.getAiDecklistCount() > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES
                            || jqm.getSideboardCount() > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES
                            || jqm.getAiSideboardCount() > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES) {
                        throw new IllegalArgumentException("Decklist exceeds maximum allowed entry count");
                    }
                    if (jqm.getVariantPreferencesCount() > 0 && sessionId != null) {
                        gameServer.applyBatchVariantPreferences(sessionId, jqm.getVariantPreferencesList());
                    }
                    String sealedPoolId = jqm.getSealedPoolId();
                    gameServer.joinQueue(sessionId, playerName, jqm.getGameType(),
                            jqm.getDecklistList().toArray(new String[jqm.getDecklistCount()]),
                            jqm.getSideboardList().toArray(new String[jqm.getSideboardCount()]),
                            jqm.getAiDecklistList().toArray(new String[jqm.getAiDecklistCount()]),
                            jqm.getAiSideboardList().toArray(new String[jqm.getAiSideboardCount()]),
                            draftId.isEmpty() ? null : UUID.fromString(draftId),
                            jqm.getTutorialScenarioId(),
                            jqm.getCardFormat(),
                            jqm.getAiDifficulty(),
                            sealedPoolId.isEmpty() ? null : UUID.fromString(sealedPoolId));
                } catch (IllegalArgumentException e) {
                    LOG.warning(() -> "Rejected JOINQUEUE sessionId=" + sessionId + " reason="
                            + EndpointSecuritySupport.sanitizeForLog(e.getMessage()));
                    EndpointSecuritySupport.closePolicyViolation(this.session,
                            e.getMessage() == null ? "Invalid queue request" : e.getMessage());
                }
                break;
            case CANCELQUEUE: {
                com.visitor.protocol.ClientMessages.CancelQueue req = cm.getCancelQueue();
                ServerMessages.CancelQueueResponse resp = gameServer.cancelQueue(sessionId, playerName, req.getGameType());
                try {
                    send(ServerMessage.newBuilder().setCancelQueueResponse(resp));
                } catch (IOException | EncodeException e) {
                    LOG.log(Level.WARNING, "Could not send cancel queue response sessionId=" + sessionId, e);
                }
                break;
            }
            case OPENSEALEDPOOL: {
                com.visitor.protocol.ClientMessages.OpenSealedPool req = cm.getOpenSealedPool();
                gameServer.openSealedPool(sessionId, playerName, req.getCardFormat());
                break;
            }
            case GETCOLLECTION:
                LOG.fine(() -> "Collection requested sessionId=" + sessionId);
                ServerMessages.GetCollectionResponse.Builder c = gameServer.buildCollectionResponse(sessionId);
                ServerMessage.Builder b = ServerMessage.newBuilder();
                b.setGetCollectionResponse(c);
                try {
                    send(b);
                } catch (IOException | EncodeException e) {
                    LOG.log(Level.WARNING, "Could not send collection response sessionId=" + sessionId, e);
                }
                break;
            case LOADGAME:
            case REGISTERGAMECONNECTION:
                LOG.warning(() -> "Rejected deprecated profile message sessionId=" + sessionId
                        + " payload=" + cm.getPayloadCase());
                EndpointSecuritySupport.closePolicyViolation(this.session, "Unsupported legacy profile message");
                break;
            case STARTRUN: {
                com.visitor.protocol.ClientMessages.StartRun req = cm.getStartRun();
                try {
                    if (req.getDecklistCount() > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES
                            || req.getSideboardCount() > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES) {
                        throw new IllegalArgumentException("Decklist exceeds maximum allowed entry count");
                    }
                    if (req.getVariantPreferencesCount() > 0 && sessionId != null) {
                        gameServer.applyBatchVariantPreferences(sessionId, req.getVariantPreferencesList());
                    }
                    String[] deckArr = req.getDecklistList().toArray(new String[req.getDecklistCount()]);
                    String[] sbArr = req.getSideboardList().toArray(new String[req.getSideboardCount()]);
                    boolean bo3 = req.getBestOfThree();
                    com.visitor.protocol.Types.CardFormat cardFormat = req.getCardFormat();
                    com.visitor.protocol.Types.AiDifficulty aiDifficulty = req.getAiDifficulty();
                    boolean vsAi = req.getVsAi();
                    if (req.getFormat() == com.visitor.protocol.Types.RunFormat.RUN_FORMAT_DRAFT) {
                        UUID draftUuid = req.getDraftId().isEmpty() ? null : UUID.fromString(req.getDraftId());
                        gameServer.startDraftRun(sessionId, playerName, draftUuid, deckArr, bo3, cardFormat, aiDifficulty, vsAi);
                    } else if (req.getFormat() == com.visitor.protocol.Types.RunFormat.RUN_FORMAT_CONSTRUCTED) {
                        gameServer.startConstructedRun(sessionId, playerName, deckArr, sbArr, bo3, cardFormat, aiDifficulty, vsAi);
                    } else if (req.getFormat() == com.visitor.protocol.Types.RunFormat.RUN_FORMAT_SEALED) {
                        UUID poolUuid = req.getSealedPoolId().isEmpty() ? null : UUID.fromString(req.getSealedPoolId());
                        gameServer.startSealedRun(sessionId, playerName, poolUuid, deckArr, bo3, cardFormat, aiDifficulty, vsAi);
                    } else if (req.getFormat() == com.visitor.protocol.Types.RunFormat.RUN_FORMAT_AI_GAUNTLET) {
                        gameServer.startConstructedRun(sessionId, playerName, deckArr, sbArr, bo3, cardFormat, aiDifficulty, true);
                    } else {
                        gameServer.sendRunError(sessionId, playerName, null, "Unsupported tournament run format.");
                    }
                } catch (IllegalArgumentException e) {
                    LOG.warning(() -> "Rejected STARTRUN sessionId=" + sessionId + " reason="
                            + EndpointSecuritySupport.sanitizeForLog(e.getMessage()));
                    EndpointSecuritySupport.closePolicyViolation(this.session,
                            e.getMessage() == null ? "Invalid start run request" : e.getMessage());
                }
                break;
            }
            case QUEUERUNMATCH: {
                String rawRunId = cm.getQueueRunMatch().getRunId();
                try {
                    UUID runUuid = UUID.fromString(rawRunId);
                    gameServer.queueRunMatch(sessionId, playerName, runUuid);
                } catch (IllegalArgumentException e) {
                    EndpointSecuritySupport.closePolicyViolation(this.session, "Invalid runId");
                }
                break;
            }
            case CANCELRUNQUEUE: {
                String rawRunId = cm.getCancelRunQueue().getRunId();
                try {
                    UUID runUuid = UUID.fromString(rawRunId);
                    gameServer.cancelRunQueue(sessionId, playerName, runUuid);
                } catch (IllegalArgumentException e) {
                    EndpointSecuritySupport.closePolicyViolation(this.session, "Invalid runId");
                }
                break;
            }
            case RESIGNRUN: {
                String rawRunId = cm.getResignRun().getRunId();
                try {
                    UUID runUuid = UUID.fromString(rawRunId);
                    gameServer.resignRun(sessionId, playerName, runUuid);
                } catch (IllegalArgumentException e) {
                    EndpointSecuritySupport.closePolicyViolation(this.session, "Invalid runId");
                }
                break;
            }
            case GETACTIVERUNS:
                gameServer.sendActiveRuns(sessionId, playerName);
                break;
            case UPDATEDRAFTRUNDECK: {
                com.visitor.protocol.ClientMessages.UpdateDraftRunDeck req = cm.getUpdateDraftRunDeck();
                try {
                    if (req.getDecklistCount() > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES) {
                        throw new IllegalArgumentException("Decklist exceeds maximum allowed entry count");
                    }
                    UUID runUuid = UUID.fromString(req.getRunId());
                    String[] deckArr = req.getDecklistList().toArray(new String[req.getDecklistCount()]);
                    gameServer.updateDraftRunDeck(sessionId, playerName, runUuid, deckArr);
                } catch (IllegalArgumentException e) {
                    EndpointSecuritySupport.closePolicyViolation(this.session,
                            e.getMessage() == null ? "Invalid draft run deck update" : e.getMessage());
                }
                break;
            }
            case SETCARDVARIANTPREFERENCE: {
                com.visitor.protocol.ClientMessages.SetCardVariantPreference req = cm.getSetCardVariantPreference();
                gameServer.setCardVariantPreference(sessionId, playerName,
                        req.getCardId(), req.getArtVariantId(), req.getFoilStyle(),
                        req.getTextless(), req.getParallaxEnabled());
                break;
            }
            case GETCARDVARIANTS:
                gameServer.sendCardVariants(sessionId, playerName);
                break;
            case GETSTORECATALOG:
                gameServer.sendStoreCatalog(sessionId, playerName);
                break;
            case PURCHASECOSMETIC:
                gameServer.purchaseCosmetic(sessionId, playerName, cm.getPurchaseCosmetic());
                break;
            case EQUIPCOSMETIC:
                gameServer.equipCosmetic(sessionId, playerName, cm.getEquipCosmetic());
                break;
            case CREATEPRIVATELOBBY: {
                com.visitor.protocol.ClientMessages.CreatePrivateLobby req = cm.getCreatePrivateLobby();
                if (req.getDecklistCount() > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES
                        || req.getSideboardCount() > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES) {
                    EndpointSecuritySupport.closePolicyViolation(this.session,
                            "Decklist exceeds maximum allowed entry count");
                    return;
                }
                if (req.getVariantPreferencesCount() > 0 && sessionId != null) {
                    gameServer.applyBatchVariantPreferences(sessionId, req.getVariantPreferencesList());
                }
                gameServer.createPrivateLobby(sessionId, playerName, req);
                break;
            }
            case JOINPRIVATELOBBY: {
                com.visitor.protocol.ClientMessages.JoinPrivateLobby req = cm.getJoinPrivateLobby();
                if (req.getDecklistCount() > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES
                        || req.getSideboardCount() > EndpointSecuritySupport.MAX_DECKLIST_ENTRIES) {
                    EndpointSecuritySupport.closePolicyViolation(this.session,
                            "Decklist exceeds maximum allowed entry count");
                    return;
                }
                if (req.getVariantPreferencesCount() > 0 && sessionId != null) {
                    gameServer.applyBatchVariantPreferences(sessionId, req.getVariantPreferencesList());
                }
                gameServer.joinPrivateLobby(sessionId, playerName, req);
                break;
            }
            case CANCELPRIVATELOBBY:
                gameServer.cancelPrivateLobby(sessionId, playerName, cm.getCancelPrivateLobby().getRoomCode());
                break;
            case JOINSPECTATE:
                gameServer.joinSpectate(sessionId, playerName, cm.getJoinSpectate().getMatchOrRoomCode());
                break;
            case LOGOUT:
                gameServer.handleLogout(sessionId, tokenHashHex, cm.getLogout().getAllDevices(), this);
                this.authenticated = false;
                break;
            case UPGRADEACCOUNT: {
                com.visitor.protocol.ClientMessages.UpgradeAccount req = cm.getUpgradeAccount();
                gameServer.upgradeGuestAccount(sessionId, playerName,
                        req.getEmail(), req.getPassword(), req.getDisplayName(), this);
                break;
            }
            case ACCOUNTLOGIN: {
                com.visitor.protocol.ClientMessages.AccountLogin req = cm.getAccountLogin();
                SessionRegistry.IssuedSession issued = gameServer.authenticateRegisteredAccount(
                        req.getEmail(), req.getPassword(), this);
                if (issued != null) {
                    UUID oldSessionId = this.sessionId;
                    if (oldSessionId != null && !oldSessionId.equals(issued.record.sessionId)) {
                        gameServer.removeAuthenticatedConnection(oldSessionId, this);
                    }
                    this.sessionId = issued.record.sessionId;
                    this.tokenHashHex = issued.record.tokenHashHex;
                    this.playerName = issued.record.displayName;
                    gameServer.addAuthenticatedConnection(issued.record, issued.rawToken, this);
                }
                break;
            }
            case UPDATEDISPLAYNAME: {
                com.visitor.protocol.ClientMessages.UpdateDisplayName req = cm.getUpdateDisplayName();
                gameServer.updateDisplayName(sessionId, req.getDisplayName(), this);
                break;
            }
            case GETAUTHPROVIDERS:
                gameServer.handleGetAuthProviders(this);
                break;
            case AUTHENTICATEOAUTH: {
                com.visitor.protocol.ClientMessages.AuthenticateOAuth req = cm.getAuthenticateOAuth();
                SessionRegistry.IssuedSession issued = gameServer.authenticateOAuth(
                        sessionId,
                        req.getProviderId(),
                        req.getAuthorizationCode(),
                        req.getState(),
                        req.getRedirectUri(),
                        req.getDisplayName(),
                        this);
                if (issued != null) {
                    UUID oldSessionId = this.sessionId;
                    if (oldSessionId != null && !oldSessionId.equals(issued.record.sessionId)) {
                        gameServer.removeAuthenticatedConnection(oldSessionId, this);
                    }
                    this.sessionId = issued.record.sessionId;
                    this.tokenHashHex = issued.record.tokenHashHex;
                    this.playerName = issued.record.displayName;
                    gameServer.addAuthenticatedConnection(issued.record, issued.rawToken, this);
                }
                break;
            }
            case LISTDECKS: {
                ServerMessages.ListDecksResponse resp = gameServer.listCloudDecks(sessionId);
                try {
                    send(ServerMessage.newBuilder().setListDecksResponse(resp));
                } catch (IOException | EncodeException e) {
                    LOG.log(Level.WARNING, "Could not send list decks response sessionId=" + sessionId, e);
                }
                break;
            }
            case SAVEDECK: {
                ServerMessages.SaveDeckResponse resp = gameServer.saveCloudDeck(sessionId, cm.getSaveDeck());
                try {
                    send(ServerMessage.newBuilder().setSaveDeckResponse(resp));
                } catch (IOException | EncodeException e) {
                    LOG.log(Level.WARNING, "Could not send save deck response sessionId=" + sessionId, e);
                }
                break;
            }
            case DELETEDECK: {
                ServerMessages.DeleteDeckResponse resp = gameServer.deleteCloudDeck(sessionId, cm.getDeleteDeck());
                try {
                    send(ServerMessage.newBuilder().setDeleteDeckResponse(resp));
                } catch (IOException | EncodeException e) {
                    LOG.log(Level.WARNING, "Could not send delete deck response sessionId=" + sessionId, e);
                }
                break;
            }
            case GETPLAYERPROFILE: {
                ServerMessages.PlayerProfileResponse resp = gameServer.getPlayerProfile(sessionId, playerName);
                try {
                    send(ServerMessage.newBuilder().setPlayerProfileResponse(resp));
                } catch (IOException | EncodeException e) {
                    LOG.log(Level.WARNING, "Could not send player profile response sessionId=" + sessionId, e);
                }
                break;
            }
            case GETMATCHHISTORY: {
                ServerMessages.MatchHistoryResponse resp = gameServer.getMatchHistory(
                        sessionId, cm.getGetMatchHistory().getLimit());
                try {
                    send(ServerMessage.newBuilder().setMatchHistoryResponse(resp));
                } catch (IOException | EncodeException e) {
                    LOG.log(Level.WARNING, "Could not send match history response sessionId=" + sessionId, e);
                }
                break;
            }
            case GETMATCHREPLAY: {
                ServerMessages.MatchReplayResponse resp = gameServer.getMatchReplay(
                        sessionId, cm.getGetMatchReplay());
                try {
                    send(ServerMessage.newBuilder().setMatchReplayResponse(resp));
                } catch (IOException | EncodeException e) {
                    LOG.log(Level.WARNING, "Could not send match replay response sessionId=" + sessionId, e);
                }
                break;
            }
            default:
                LOG.warning(() -> "Unexpected profile message sessionId=" + sessionId
                        + " payload=" + cm.getPayloadCase());
                EndpointSecuritySupport.closePolicyViolation(this.session, "Unexpected profile message");
        }
    }
}

