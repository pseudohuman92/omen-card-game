package com.visitor.game.parts;

import com.visitor.card.properties.Targetable;
import com.visitor.card.Card;
import com.visitor.game.Player;
import com.visitor.game.PendingDecision;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types;
import com.visitor.server.GameEndpointInterface;

import javax.websocket.EncodeException;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static com.visitor.game.parts.Base.Zone.Both_Play;
import static com.visitor.protocol.Types.SelectFromType.LIST;
import static com.visitor.server.GeneralEndpoint.gameServer;
import static java.util.logging.Level.SEVERE;
import static java.util.logging.Logger.getLogger;

/**
 * Builds player-facing prompts and state messages. Normal snapshots hide the opponent's hand;
 * the match recorder separately constructs an unredacted snapshot for later replay.
 */
public class Messaging extends ZoneAndLegality {
    // ── Connection & Pending Decision Transport (consolidated from Connections) ──
    /**
     * Connection Methods
     * To deal with client connections
     */
    public void addConnection(UUID playerId, GameEndpointInterface connection) {
        if (ended || playerId == null || connection == null || !players.containsKey(playerId)) return;
        GameEndpointInterface previous = connections.get(playerId);
        connections.put(playerId, connection);
        if (previous != null && previous != connection) {
            previous.closeReplaced();
        }
    }

    public void removeConnection(UUID playerId, GameEndpointInterface expected) {
        if (playerId == null) return;
        if (connections.get(playerId) == expected) {
            connections.remove(playerId);
        }
    }

    public void setLastMessage(UUID playerId, ServerGameMessage lastMessage) {
        if (playerId == null || lastMessage == null || !players.containsKey(playerId)) return;
        lastMessages.put(playerId, lastMessage);
    }

    public ServerGameMessage getLastMessage(UUID playerId) {
        if (playerId == null) return null;
        if (!ended && pendingDecision != null && !pendingDecision.answer.isDone()
                && pendingDecision.getPlayerId().equals(playerId)) {
            return pendingDecision.getRequest();
        }
        return lastMessages.get(playerId);
    }

    public boolean acceptResponse(UUID senderId, ClientGameMessage message) {
        return !ended && pendingDecision != null && pendingDecision.accept(senderId, message);
    }

    public boolean isAiPlayer(UUID playerId) {
        return playerId != null && players.get(playerId) instanceof com.visitor.game.AiPlayer;
    }


    /**
     * Client Prompt Methods
     * When you need client to do something.
     */
    //// Helpers
    // Explicit match-owner-only outward message buffer. This does not stage
    // live Game mutations or recorder snapshots; callers must commit those
    // independently before releasing messages.
    // Per-viewer revision & last published snapshot baseline (match-thread owned).
    private static final class ViewerSyncState {
        long revision = 0L;
        Types.GameStateP lastPublishedSnapshot = null;
    }

    private final java.util.Map<UUID, ViewerSyncState> viewerSyncStates = new java.util.HashMap<>();
    private final java.util.Set<UUID> fullSnapshotOnlyPlayers = new java.util.HashSet<>();
    private volatile Boolean deltaSyncEnabledOverride = null;

    public static boolean isDeltaSyncEnabledGlobally() {
        return Boolean.parseBoolean(System.getProperty("visitor.proto.deltaEnabled", "true"));
    }

    public boolean isDeltaSyncEnabled() {
        Boolean override = deltaSyncEnabledOverride;
        return override != null ? override : isDeltaSyncEnabledGlobally();
    }

    public void setDeltaSyncEnabled(Boolean enabled) {
        this.deltaSyncEnabledOverride = enabled;
    }

    public void setFullSnapshotOnlyPlayer(UUID playerId) {
        if (playerId != null) {
            fullSnapshotOnlyPlayers.add(playerId);
        }
    }

    private boolean isDeltaSyncEnabledFor(UUID playerId) {
        if (!isDeltaSyncEnabled() || playerId == null || fullSnapshotOnlyPlayers.contains(playerId)) {
            return false;
        }
        Player p = getPlayer(playerId);
        return p != null && !(p instanceof com.visitor.game.AiPlayer);
    }

    private ViewerSyncState syncState(UUID playerId) {
        return viewerSyncStates.computeIfAbsent(playerId, k -> new ViewerSyncState());
    }

    public long getViewerRevision(UUID playerId) {
        ViewerSyncState state = viewerSyncStates.get(playerId);
        return state != null ? state.revision : 0L;
    }

    protected Types.GameStateP.Builder nextSnapshotForPrompt(UUID playerId, boolean noAction) {
        ViewerSyncState state = syncState(playerId);
        long nextRev = state.revision + 1L;
        return toGameState(playerId, noAction).setRevision(nextRev);
    }

    private static Types.GameStateP extractEmbeddedGameState(ServerGameMessages.ServerGameMessage message) {
        if (message == null) return null;
        switch (message.getPayloadCase()) {
            case UPDATEGAMESTATEP: return message.getUpdateGameStateP().getGame();
            case SELECTFROM: return message.getSelectFrom().getGame();
            case ORDERCARDS: return message.getOrderCards().getGame();
            case REVEALCARDS: return message.getRevealCards().getGame();
            case ASSIGNDAMAGE: return message.getAssignDamage().getGame();
            case SELECTXVALUE: return message.getSelectXValue().getGame();
            case SELECTKNOWLEDGE: return message.getSelectKnowledge().getGame();
            case OPTIONALREPLACEMENTCHOICE: return message.getOptionalReplacementChoice().getGame();
            case GAMEEND: return message.getGameEnd().getGame();
            default: return null;
        }
    }

    private java.util.ArrayList<java.util.Map.Entry<UUID,ServerGameMessages.ServerGameMessage>>
            bufferedOutboundMessages;

    public void beginBufferedOutboundMessages() {
        if(!isMatchThread() || ended || bufferedOutboundMessages!=null)
            throw new IllegalStateException("Active match owner and no existing buffer required");
        bufferedOutboundMessages=new java.util.ArrayList<>();
    }

    public void abortBufferedOutboundMessages() {
        if(!isMatchThread() || bufferedOutboundMessages==null)
            throw new IllegalStateException("No match-owned outbound buffer");
        bufferedOutboundMessages=null;
        // Clear cached baselines so the next update falls back cleanly to a full snapshot
        // while keeping revisions strictly monotonic.
        for (ViewerSyncState state : viewerSyncStates.values()) {
            state.lastPublishedSnapshot = null;
        }
    }

    /** Queue an already-built immutable message without network delivery. */
    protected void bufferCommittedOutboundMessage(UUID playerId,
            ServerGameMessages.ServerGameMessage message) {
        if(!isMatchThread() || bufferedOutboundMessages==null)
            throw new IllegalStateException("Match-owned outbound buffer required");
        java.util.Objects.requireNonNull(playerId,"playerId");
        java.util.Objects.requireNonNull(message,"message");
        if(!players.containsKey(playerId))throw new IllegalArgumentException("Unknown message recipient");
        bufferedOutboundMessages.add(new java.util.AbstractMap.SimpleImmutableEntry<>(playerId,message));
    }

    public void commitBufferedOutboundMessages() {
        if(!isMatchThread() || bufferedOutboundMessages==null)
            throw new IllegalStateException("No match-owned outbound buffer");
        java.util.ArrayList<java.util.Map.Entry<UUID,ServerGameMessages.ServerGameMessage>>
                pending=bufferedOutboundMessages;
        // Validate the complete immutable publication transcript before
        // exposing even the first message to a network endpoint.
        for(java.util.Map.Entry<UUID,ServerGameMessages.ServerGameMessage> entry:pending)
            if(entry==null || entry.getKey()==null || entry.getValue()==null
                    || !players.containsKey(entry.getKey()))
                throw new IllegalStateException("Invalid outbound recipient or message");
        bufferedOutboundMessages=null;
        for(java.util.Map.Entry<UUID,ServerGameMessages.ServerGameMessage> entry:pending)
            deliverBuiltMessage(entry.getKey(),entry.getValue());
    }

    private void deliverBuiltMessage(UUID playerId,ServerGameMessages.ServerGameMessage message) {
        try {
            Types.GameStateP embedded = extractEmbeddedGameState(message);
            if (embedded != null && embedded.getRevision() > 0L) {
                ViewerSyncState state = syncState(playerId);
                if (embedded.getRevision() >= state.revision) {
                    state.revision = embedded.getRevision();
                    state.lastPublishedSnapshot = embedded;
                }
            }
            if (!message.hasApplyGameStateDeltaP()) {
                setLastMessage(playerId,message);
            }
            GameEndpointInterface endpoint=connections.get(playerId);
            if(endpoint!=null)endpoint.send(message.toBuilder(),playerId);
        } catch(IOException | EncodeException ex) {
            getLogger(Game.class.getName()).log(SEVERE,null,ex);
        }
    }

    protected final void send(UUID playerId, ServerGameMessages.ServerGameMessage.Builder builder) {
        ServerGameMessages.ServerGameMessage message=builder.build();
        if(bufferedOutboundMessages!=null) {
            if(!isMatchThread())throw new IllegalStateException("Match owner required");
            bufferedOutboundMessages.add(new java.util.AbstractMap.SimpleImmutableEntry<>(playerId,message));
            return;
        }
        deliverBuiltMessage(playerId,message);
    }

    public transient java.util.Map<UUID, GameEndpointInterface> spectatorConnections = new java.util.LinkedHashMap<>();
    private final java.util.Map<UUID, ViewerSyncState> spectatorSyncStates = new java.util.HashMap<>();

    public void addSpectatorConnection(UUID spectatorSessionId, GameEndpointInterface connection) {
        if (ended || spectatorSessionId == null || connection == null) return;
        GameEndpointInterface previous = spectatorConnections.put(spectatorSessionId, connection);
        if (previous != null && previous != connection) {
            previous.closeReplaced();
        }
        ViewerSyncState state = spectatorSyncState(spectatorSessionId);
        state.lastPublishedSnapshot = null;
        resyncSpectator(spectatorSessionId);
    }

    /** Attach a spectator transferred from a Bo3 series with an already-sent initial snapshot baseline. */
    public void attachSpectatorWithBaseline(UUID spectatorSessionId,
                                            GameEndpointInterface connection,
                                            Types.GameStateP baselineSnapshot) {
        if (ended || spectatorSessionId == null || connection == null) return;
        spectatorConnections.put(spectatorSessionId, connection);
        ViewerSyncState state = spectatorSyncState(spectatorSessionId);
        if (baselineSnapshot != null) {
            state.revision = Math.max(1L, baselineSnapshot.getRevision());
            state.lastPublishedSnapshot = baselineSnapshot;
        } else {
            state.lastPublishedSnapshot = null;
        }
    }

    public void removeSpectatorConnection(UUID spectatorSessionId, GameEndpointInterface expected) {
        if (spectatorSessionId == null) return;
        if (expected == null || spectatorConnections.get(spectatorSessionId) == expected) {
            spectatorConnections.remove(spectatorSessionId);
            spectatorSyncStates.remove(spectatorSessionId);
        }
    }

    public int getSpectatorCount() {
        return spectatorConnections.size();
    }

    public java.util.Map<UUID, GameEndpointInterface> snapshotSpectatorConnections() {
        return java.util.Collections.unmodifiableMap(new java.util.LinkedHashMap<>(spectatorConnections));
    }

    public void clearSpectatorConnections() {
        spectatorConnections.clear();
        spectatorSyncStates.clear();
    }

    private ViewerSyncState spectatorSyncState(UUID spectatorSessionId) {
        return spectatorSyncStates.computeIfAbsent(spectatorSessionId, k -> new ViewerSyncState());
    }

    protected Types.GameStateP nextSpectatorSnapshot(UUID spectatorSessionId) {
        ViewerSyncState state = spectatorSyncState(spectatorSessionId);
        long nextRev = state.revision + 1L;
        Types.GameStateP snap = toSpectatorGameState().setRevision(nextRev).build();
        state.revision = nextRev;
        state.lastPublishedSnapshot = snap;
        return snap;
    }

    protected void deliverSpectatorMessage(UUID spectatorSessionId,
                                           GameEndpointInterface endpoint,
                                           ServerGameMessages.ServerGameMessage message) {
        if (endpoint == null || message == null) return;
        try {
            endpoint.send(message.toBuilder(), spectatorSessionId);
        } catch (IOException | EncodeException ex) {
            getLogger(Game.class.getName()).log(SEVERE, null, ex);
        }
    }

    public final void resyncSpectator(UUID spectatorSessionId) {
        if (ended || spectatorSessionId == null) return;
        GameEndpointInterface endpoint = spectatorConnections.get(spectatorSessionId);
        if (endpoint == null) return;
        Types.GameStateP snap = nextSpectatorSnapshot(spectatorSessionId);
        ServerGameMessages.ServerGameMessage fullMsg = ServerGameMessages.ServerGameMessage.newBuilder()
                .setUpdateGameStateP(ServerGameMessages.UpdateGameStateP.newBuilder()
                        .setGame(snap))
                .build();
        deliverSpectatorMessage(spectatorSessionId, endpoint, fullMsg);
    }

    public final void updateSpectators() {
        if (ended || spectatorConnections.isEmpty() || bufferedOutboundMessages != null) {
            return;
        }
        Types.GameStateP baseSnap = toSpectatorGameState().build();
        for (java.util.Map.Entry<UUID, GameEndpointInterface> entry : new java.util.ArrayList<>(spectatorConnections.entrySet())) {
            UUID spectatorId = entry.getKey();
            GameEndpointInterface endpoint = entry.getValue();
            if (spectatorId == null || endpoint == null) continue;
            ViewerSyncState state = spectatorSyncState(spectatorId);
            long nextRevision = state.revision + 1L;
            Types.GameStateP nextSnapshot = baseSnap.toBuilder().setRevision(nextRevision).build();
            ServerGameMessages.ServerGameMessage fullMsg = ServerGameMessages.ServerGameMessage.newBuilder()
                    .setUpdateGameStateP(ServerGameMessages.UpdateGameStateP.newBuilder()
                            .setGame(nextSnapshot))
                    .build();
            if (isDeltaSyncEnabled()
                    && state.lastPublishedSnapshot != null
                    && state.revision > 0L) {
                Types.GameStateDeltaP delta = com.visitor.game.GameStateDeltaBuilder.buildDelta(
                        state.lastPublishedSnapshot, nextSnapshot);
                ServerGameMessages.ServerGameMessage deltaMsg = ServerGameMessages.ServerGameMessage.newBuilder()
                        .setApplyGameStateDeltaP(ServerGameMessages.ApplyGameStateDeltaP.newBuilder()
                                .setDelta(delta))
                        .build();
                if (deltaMsg.getSerializedSize() < Math.ceil(
                        fullMsg.getSerializedSize() * com.visitor.game.GameStateDeltaBuilder.DEFAULT_FALLBACK_RATIO)) {
                    state.revision = nextRevision;
                    state.lastPublishedSnapshot = nextSnapshot;
                    deliverSpectatorMessage(spectatorId, endpoint, deltaMsg);
                    continue;
                }
            }
            state.revision = nextRevision;
            state.lastPublishedSnapshot = nextSnapshot;
            deliverSpectatorMessage(spectatorId, endpoint, fullMsg);
        }
    }

    public final void broadcastSpectatorStatus(String roomCode, boolean sideboarding, Types.SeriesStateP seriesState) {
        if (ended) return;
        int count = spectatorConnections.size();
        String safeRoomCode = roomCode == null ? "" : roomCode;
        if (!spectatorConnections.isEmpty()) {
            ServerGameMessages.SpectatorStatusUpdate.Builder specStatus = ServerGameMessages.SpectatorStatusUpdate.newBuilder()
                    .setMatchId(id.toString())
                    .setRoomCode(safeRoomCode)
                    .setSpectatorCount(count)
                    .setIsSpectator(true)
                    .setSideboarding(sideboarding);
            if (seriesState != null) {
                specStatus.setSeries(seriesState);
            }
            ServerGameMessages.ServerGameMessage msg = ServerGameMessages.ServerGameMessage.newBuilder()
                    .setSpectatorStatusUpdate(specStatus)
                    .build();
            for (java.util.Map.Entry<UUID, GameEndpointInterface> entry : new java.util.ArrayList<>(spectatorConnections.entrySet())) {
                deliverSpectatorMessage(entry.getKey(), entry.getValue(), msg);
            }
        }
        if (!safeRoomCode.isEmpty() || count > 0) {
            ServerGameMessages.SpectatorStatusUpdate.Builder playerStatus = ServerGameMessages.SpectatorStatusUpdate.newBuilder()
                    .setMatchId(id.toString())
                    .setRoomCode(safeRoomCode)
                    .setSpectatorCount(count)
                    .setIsSpectator(false)
                    .setSideboarding(sideboarding);
            if (seriesState != null) {
                playerStatus.setSeries(seriesState);
            }
            ServerGameMessages.ServerGameMessage playerMsg = ServerGameMessages.ServerGameMessage.newBuilder()
                    .setSpectatorStatusUpdate(playerStatus)
                    .build();
            for (UUID recipientId : players.keySet()) {
                GameEndpointInterface endpoint = connections.get(recipientId);
                if (endpoint == null) continue;
                try {
                    endpoint.send(playerMsg.toBuilder(), recipientId);
                } catch (IOException | EncodeException ex) {
                    getLogger(Game.class.getName()).log(SEVERE, null, ex);
                }
            }
        }
    }

    /**
     * Broadcast a validated in-match sticker emote directly to all connected match participants
     * and live spectators. Deliberately bypasses {@code lastMessages}, snapshot revisions, and
     * {@code MatchRecorder} so reconnect/resync state and deterministic replays remain untouched.
     */
    public boolean broadcastEmote(UUID senderId, String emoteId, long sentAtMs) {
        if (ended || senderId == null || emoteId == null || !players.containsKey(senderId)) {
            return false;
        }
        ServerGameMessages.ServerGameMessage emoteMessage = ServerGameMessages.ServerGameMessage.newBuilder()
                .setEmoteEvent(ServerGameMessages.EmoteEvent.newBuilder()
                        .setSenderId(senderId.toString())
                        .setEmoteId(emoteId)
                        .setSentAtMs(sentAtMs))
                .build();
        for (UUID recipientId : players.keySet()) {
            GameEndpointInterface endpoint = connections.get(recipientId);
            if (endpoint == null) {
                continue;
            }
            try {
                endpoint.send(emoteMessage.toBuilder(), recipientId);
            } catch (IOException | EncodeException ex) {
                getLogger(Game.class.getName()).log(SEVERE, null, ex);
            }
        }
        for (java.util.Map.Entry<UUID, GameEndpointInterface> entry : new java.util.ArrayList<>(spectatorConnections.entrySet())) {
            deliverSpectatorMessage(entry.getKey(), entry.getValue(), emoteMessage);
        }
        return true;
    }

    /** Publish a suspended optional replacement as the reconnectable last message. */
    protected final void sendOptionalReplacementChoice(
            com.visitor.game.events.PendingOptionalReplacement pending) {
        if(!isMatchThread() || ended || pendingDecision!=null || bufferedOutboundMessages!=null)
            throw new IllegalStateException("Optional choice requires an unoccupied match owner");
        if(pending.approvedText()==null || pending.approvedText().trim().isEmpty()
                || pending.proposedAttempt()==null)
            throw new IllegalArgumentException("Optional choice has no approved display content");
        String eventSummary=optionalEventSummary(pending.proposedAttempt(), pending.controllerId());
        send(pending.controllerId(),ServerGameMessages.ServerGameMessage.newBuilder()
                .setOptionalReplacementChoice(ServerGameMessages.OptionalReplacementChoice.newBuilder()
                        .setGame(nextSnapshotForPrompt(pending.controllerId(),true))
                        .setDecisionId(pending.decisionId().toString())
                        .setAbilityId(pending.abilityId().toString())
                        .setSourceCardId(pending.sourceAtIssue().cardId().toString())
                        .setAbilityText(pending.approvedText())
                        .setEventSummary(eventSummary)));
    }

    private String optionalEventSummary(com.visitor.game.events.EventAttempt attempt, UUID viewerId) {
        if(attempt instanceof com.visitor.game.events.TypedAttempts.DrawOne) {
            com.visitor.game.Player player=getPlayer(
                    ((com.visitor.game.events.TypedAttempts.DrawOne)attempt).playerId());
            if(player==null)throw new IllegalStateException("Unknown proposed draw player");
            return player.username+" draws a card.";
        }
        if(attempt instanceof com.visitor.game.events.TypedAttempts.MoveCard) {
            com.visitor.game.events.TypedAttempts.MoveCard move=
                    (com.visitor.game.events.TypedAttempts.MoveCard)attempt;
            Card card=getCard(move.cardId());
            if(card==null)throw new IllegalStateException("Unknown proposed moving card");
            boolean hiddenFromViewer = "Deck".equalsIgnoreCase(move.fromZone())
                    || "Opponent_Deck".equalsIgnoreCase(move.fromZone())
                    || (viewerId != null && hiddenCardIds(viewerId).contains(move.cardId()));
            String displayName = hiddenFromViewer ? "a hidden card" : card.name;
            return displayName+" moves from "+move.fromZone()+" to "+move.toZone()+".";
        }
        if(attempt instanceof com.visitor.game.events.TypedAttempts.DealDamage) {
            com.visitor.game.events.TypedAttempts.DealDamage damage=
                    (com.visitor.game.events.TypedAttempts.DealDamage)attempt;
            com.visitor.game.Player player=getPlayer(damage.targetId());
            Card card=player==null?getCard(damage.targetId()):null;
            if(player==null && card==null)
                throw new IllegalStateException("Unknown proposed damage target");
            Card source=damage.sourceId()==null?null:getCard(damage.sourceId());
            if(damage.sourceId()!=null && source==null)
                throw new IllegalStateException("Unknown proposed damage source");
            return (source==null?"Deal":source.name+" deals")+" "
                    +damage.amount()+" damage to "
                    +(player!=null?player.username:card.name)+".";
        }
        throw new IllegalArgumentException("Unsupported optional event summary type");
    }

    private static ServerGameMessages.ServerGameMessage.Builder withDecisionId(
            ServerGameMessages.ServerGameMessage.Builder builder, String decisionId) {
        switch (builder.getPayloadCase()) {
            case SELECTFROM:
                if (builder.getSelectFrom().getDecisionId().isEmpty()) {
                    builder.getSelectFromBuilder().setDecisionId(decisionId);
                }
                break;
            case ORDERCARDS:
                if (builder.getOrderCards().getDecisionId().isEmpty()) {
                    builder.getOrderCardsBuilder().setDecisionId(decisionId);
                }
                break;
            case SELECTXVALUE:
                if (builder.getSelectXValue().getDecisionId().isEmpty()) {
                    builder.getSelectXValueBuilder().setDecisionId(decisionId);
                }
                break;
            case ASSIGNDAMAGE:
                if (builder.getAssignDamage().getDecisionId().isEmpty()) {
                    builder.getAssignDamageBuilder().setDecisionId(decisionId);
                }
                break;
            case SELECTKNOWLEDGE:
                if (builder.getSelectKnowledge().getDecisionId().isEmpty()) {
                    builder.getSelectKnowledgeBuilder().setDecisionId(decisionId);
                }
                break;
            default:
                throw new IllegalArgumentException("Unsupported decision prompt: " + builder.getPayloadCase());
        }
        return builder;
    }

    private Object ask(UUID playerId, ServerGameMessages.ServerGameMessage.Builder builder) {
        if (ended) throw new java.util.concurrent.CancellationException("Match has ended");
        if(bufferedOutboundMessages!=null)
            throw new IllegalStateException("Cannot prompt while outbound publication is staged");
        // Only one prompt may be outstanding because its reply is matched to this exact request.
        if (pendingDecision != null || ((Game) this).hasSuspendedParentOperation())
            throw new IllegalStateException("Another decision is already pending");
        Player choosingPlayer = getPlayer(playerId);
        if (choosingPlayer == null) throw new IllegalArgumentException("Unknown decision player");
        ServerGameMessages.ServerGameMessage request = withDecisionId(builder, nextUuid().toString()).build();
        PendingDecision decision = new PendingDecision(playerId, request);
        pendingDecision = decision;
        try {
            choosingPlayer.clock.activate();
            send(playerId, request.toBuilder());
            return awaitDecision(decision);
        } finally {
            choosingPlayer.clock.pause();
            if (pendingDecision == decision) pendingDecision = null;
        }
    }

    private Arraylist<UUID> selectFrom(UUID playerId, Types.SelectFromType type, Arraylist<Targetable> candidates, Arraylist<UUID> canSelect,
                                       Arraylist<UUID> canSelectPlayers, int minCount, int maxCount, String message) {
        if (minCount < 0 || maxCount < minCount)
            throw new IllegalArgumentException("Invalid selection bounds");
        Set<UUID> distinctSelectable = new java.util.HashSet<>(canSelect);
        distinctSelectable.addAll(canSelectPlayers);
        if (minCount > distinctSelectable.size())
            throw new IllegalArgumentException("Unsatisfiable selection bounds");
        Types.Targeting.Builder t = Types.Targeting.newBuilder()
                .addAllPossibleTargets(canSelect.transformToStringList())
                .addAllPossibleTargets(canSelectPlayers.transformToStringList())
                .setMinTargets(minCount)
                .setMaxTargets(maxCount)
                .setTargetMessage(message != null ? message : "")
                .setTargetingZone(type);

        ServerGameMessages.SelectFrom.Builder b = ServerGameMessages.SelectFrom.newBuilder()
                .setTargets(t)
                .setMessageType(type)
                .setMessageP(message != null ? message : "")
                .setGame(nextSnapshotForPrompt(playerId, true));
        if (type == LIST) {
            Set<String> hidden = hiddenCardIds(playerId);
            for (Targetable candidate : candidates) {
                if (candidate instanceof Card) {
                    Types.CardP.Builder card = ((Card) candidate).toCardMessage();
                    redactCandidates(card, hidden);
                    b.addCandidates(card);
                }
            }
        }
        String[] selected = (String[]) ask(playerId, ServerGameMessages.ServerGameMessage.newBuilder().setSelectFrom(b));
        Arraylist<UUID> uuids = new Arraylist<>();
        for (String s : selected) {
            uuids.add(UUID.fromString(s));
        }
        return uuids;
    }

    /** Forecast is private: only the choosing player receives inspected card identities. */
    public void forecast(UUID playerId, int count) {
        if (count < 0) throw new IllegalArgumentException("Negative Forecast count");
        if (ended) return;
        Player player = getPlayer(playerId);
        if (player == null) throw new IllegalArgumentException("Unknown Forecast player");
        com.visitor.game.Deck deck = player.deck;
        Arraylist<Card> inspected = deck.getFromTop(count);
        if (inspected.isEmpty()) return;
        ServerGameMessages.OrderCards.Builder prompt = ServerGameMessages.OrderCards.newBuilder()
                .setGame(nextSnapshotForPrompt(playerId, true))
                .setMessageP("Forecast: order cards kept on top and cards moved to bottom.")
                .setForecast(true);
        Set<String> hidden = hiddenCardIds(playerId);
        for (Card card : inspected) {
            Types.CardP.Builder visible = card.toCardMessage();
            redactCandidates(visible, hidden);
            prompt.addCardsToOrder(visible);
        }
        String[][] result = (String[][]) ask(playerId,
                ServerGameMessages.ServerGameMessage.newBuilder().setOrderCards(prompt));
        java.util.List<UUID> top = new java.util.ArrayList<>();
        java.util.List<UUID> bottom = new java.util.ArrayList<>();
        for (String id : result[0]) top.add(UUID.fromString(id));
        for (String id : result[1]) bottom.add(UUID.fromString(id));
        deck.reorderForecast(inspected.size(), top, bottom);
        onForecastCompleted(playerId, inspected.size(), bottom.size());
    }

    /** Hook invoked only after a nonempty Forecast has been committed. */
    protected void onForecastCompleted(UUID playerId, int inspectedCount, int bottomCount) {
        // The event-dispatch layer overrides this hook.
    }

    /** Show temporarily visible cards to both players and live spectators, recording hidden-zone visibility. */
    public void revealCards(Arraylist<Card> cards, String message) {
        if (cards != null) {
            for (Card card : cards) {
                if (card != null && (card.zone == Zone.Hand || card.zone == Zone.Deck)) {
                    revealCardToAllPlayers(card);
                }
            }
        }
        for (UUID playerId : players.keySet()) {
            ServerGameMessages.RevealCards.Builder reveal = ServerGameMessages.RevealCards.newBuilder()
                    .setGame(nextSnapshotForPrompt(playerId, true))
                    .setMessageP(message);
            Set<String> hidden = hiddenCardIds(playerId);
            for (Card card : cards) {
                Types.CardP.Builder visible = card.toCardMessage();
                redactCandidates(visible, hidden);
                reveal.addCards(visible);
            }
            send(playerId, ServerGameMessages.ServerGameMessage.newBuilder().setRevealCards(reveal));
        }
        if (!spectatorConnections.isEmpty() && bufferedOutboundMessages == null) {
            Set<String> specHidden = spectatorHiddenCardIds();
            for (java.util.Map.Entry<UUID, GameEndpointInterface> entry : new java.util.ArrayList<>(spectatorConnections.entrySet())) {
                UUID specId = entry.getKey();
                ServerGameMessages.RevealCards.Builder reveal = ServerGameMessages.RevealCards.newBuilder()
                        .setGame(nextSpectatorSnapshot(specId))
                        .setMessageP(message != null ? message : "");
                if (cards != null) {
                    for (Card card : cards) {
                        if (card == null) continue;
                        Types.CardP.Builder visible = card.toCardMessage();
                        sanitizeCardForSpectator(visible, specHidden);
                        reveal.addCards(visible);
                    }
                }
                deliverSpectatorMessage(specId, entry.getValue(),
                        ServerGameMessages.ServerGameMessage.newBuilder().setRevealCards(reveal).build());
            }
        }
    }

    Arraylist<Types.DamageAssignment> assignDamage(UUID playerId, UUID id, Arraylist<UUID> possibleTargets, int damage, boolean trample) {
        getLogger(Messaging.class.getName()).fine(() -> "Sending assignDamage prompt matchId=" + this.id + " playerId=" + playerId + " sourceId=" + id);
        ServerGameMessages.AssignDamage.Builder b = ServerGameMessages.AssignDamage.newBuilder()
                .setDamageSource(id.toString())
                .addAllPossibleTargets(possibleTargets.transformToStringList())
                .setTotalDamage(damage)
                .setTrample(trample)
                .setGame(nextSnapshotForPrompt(playerId, true));
        Types.DamageAssignment[] selected = (Types.DamageAssignment[]) ask(playerId,
                ServerGameMessages.ServerGameMessage.newBuilder().setAssignDamage(b));
        return new Arraylist<>(selected);
    }

    //// Prompters
    public Arraylist<UUID> selectFromZone(UUID playerId, Game.Zone zone, Predicate<Targetable> validTarget,
                                          int minCount, int maxCount, String message) {
        Arraylist<UUID> canSelect = new Arraylist<>(getZone(playerId, zone).parallelStream()
                .filter(validTarget).map(Targetable::getId).collect(Collectors.toList()));
        return selectFrom(playerId, getZoneLabel(zone), ((Arraylist<Targetable>)getZone(playerId, zone)), canSelect, new Arraylist<>(), minCount, maxCount, message);
    }

    public Arraylist<UUID> selectFromZoneWithPlayers(UUID playerId, Game.Zone zone, Predicate<Targetable> validTarget,
                 Predicate<com.visitor.game.Player> validPlayer, int minCount, int maxCount, String message) {
        Arraylist<UUID> canSelect = new Arraylist<>(getZone(playerId, zone).parallelStream()
                .filter(validTarget).map(Targetable::getId).collect(Collectors.toList()));
        Arraylist<UUID> canSelectPlayers = new Arraylist<>(players.values().parallelStream()
                .filter(validPlayer).map(Player::getId).collect(Collectors.toList()));
        return selectFrom(playerId, getZoneLabel(zone), ((Arraylist<Targetable>)getZone(playerId, zone)), canSelect, canSelectPlayers, minCount, maxCount, message);
    }

    public Arraylist<UUID> selectFromList(UUID playerId, Arraylist<Targetable> candidates, Predicate<Targetable> validTarget, int minCount, int maxCount, String message) {
        if (message == null || message.isEmpty()) {
            message = "Select between " + minCount + " and " + maxCount;
        }
        Arraylist<UUID> canSelect = new Arraylist<>(candidates.parallelStream()
                .filter(validTarget).map(Targetable::getId).collect(Collectors.toList()));
        return selectFrom(playerId, LIST, candidates, canSelect, new Arraylist<>(), minCount, maxCount, message);
    }

    public Arraylist<UUID> selectPlayers(UUID playerId, Predicate<com.visitor.game.Player> validPlayer, int minCount, int maxCount) {
        Arraylist<UUID> canSelectPlayers = new Arraylist<>(players.values().parallelStream()
                .filter(validPlayer).map(Player::getId).collect(Collectors.toList()));
        String message = "Select between " + minCount + " and " + maxCount + " players.";
        return selectFrom(playerId, getZoneLabel(Game.Zone.Play), new Arraylist<>(), new Arraylist<>(), canSelectPlayers, minCount, maxCount, message);
    }

    public Arraylist<UUID> selectDamageTargetsConditional(UUID playerId, Predicate<Targetable> validTarget,
                              Predicate<com.visitor.game.Player> validPlayer, int minCount, int maxCount, String message) {
        return selectFromZoneWithPlayers(playerId, Both_Play, validTarget, validPlayer, minCount, maxCount, message);
    }

    /*
    public Arraylist<UUID> selectDamageTargets(UUID playerId, int minCount, int maxCount, String message) {
        return selectFromZoneWithPlayers(playerId, Both_Play, Predicates::isDamageable, Predicates::any, minCount, maxCount, message);
    }
    */

    public int selectX(UUID playerId, int maxX) {
        if (maxX < 0) throw new IllegalArgumentException("Negative maxX");
        if (playerId == null || !players.containsKey(playerId))
            throw new IllegalArgumentException("Unknown decision player");
        if (maxX == 0) {
            return maxX;
        }
        ServerGameMessages.SelectXValue.Builder b = ServerGameMessages.SelectXValue.newBuilder()
                .setMaxXValue(maxX)
                .setGame(nextSnapshotForPrompt(playerId, true));
        return (int) ask(playerId, ServerGameMessages.ServerGameMessage.newBuilder().setSelectXValue(b));
    }

    public CounterMap<Types.Knowledge> selectKnowledge(UUID playerId, Set<Types.Knowledge> knowledgeSet) {
        if (knowledgeSet == null || knowledgeSet.isEmpty()
                || knowledgeSet.stream().anyMatch(k -> k == null || k == Types.Knowledge.NONE || k == Types.Knowledge.UNRECOGNIZED)) {
            throw new IllegalArgumentException("Invalid knowledge selection options");
        }
        ServerGameMessages.SelectKnowledge.Builder b = ServerGameMessages.SelectKnowledge.newBuilder()
                .addAllKnowledgeList(knowledgeSet)
                .setGame(nextSnapshotForPrompt(playerId, true));
        return new CounterMap<>((Types.Knowledge) ask(playerId,
                ServerGameMessages.ServerGameMessage.newBuilder().setSelectKnowledge(b)), 1);
    }

    private volatile ServerGameMessages.GameEndReason pendingGameEndReason =
            ServerGameMessages.GameEndReason.GAME_END_UNSPECIFIED;

    public void gameEnd(UUID playerId, boolean win, ServerGameMessages.GameEndReason reason) {
        ServerGameMessages.GameEndReason previous = this.pendingGameEndReason;
        this.pendingGameEndReason =
                reason == null ? ServerGameMessages.GameEndReason.GAME_END_UNSPECIFIED : reason;
        try {
            gameEnd(playerId, win);
        } finally {
            this.pendingGameEndReason = previous;
        }
    }

    public void gameEnd(UUID playerId, boolean win) {
        ServerGameMessages.GameEndReason effectiveReason =
                this.pendingGameEndReason == null
                        ? ServerGameMessages.GameEndReason.GAME_END_UNSPECIFIED
                        : this.pendingGameEndReason;
        if (ended) return;
        if (!isMatchThread()) {
            executeControl(() -> gameEnd(playerId, win, effectiveReason));
            return;
        }
        if (ended) return;
        if (hasActiveRecordedActionTransaction())
            throw new IllegalStateException("Terminal outcome during staged transaction");
        if (bufferedOutboundMessages!=null)
            throw new IllegalStateException("Terminal outcome during staged outbound publication");
        // Build both recipient-specific terminal payloads before changing
        // terminal state, cancelling prompts, writing the recorder or sending.
        // A serializer failure therefore cannot publish a one-sided outcome.
        UUID opponentId=getOpponentId(playerId);
        UUID resolvedWinnerId = win ? playerId : opponentId;
        ServerGameMessages.ServerGameMessage winnerView=
                ServerGameMessages.ServerGameMessage.newBuilder()
                        .setGameEnd(ServerGameMessages.GameEnd.newBuilder()
                                .setGame(nextSnapshotForPrompt(playerId,true)).setWin(win)
                                .setReason(effectiveReason)
                                .setWinnerPlayerId(resolvedWinnerId != null ? resolvedWinnerId.toString() : "")).build();
        ServerGameMessages.ServerGameMessage opponentView=
                ServerGameMessages.ServerGameMessage.newBuilder()
                        .setGameEnd(ServerGameMessages.GameEnd.newBuilder()
                                .setGame(nextSnapshotForPrompt(opponentId,true)).setWin(!win)
                                .setReason(effectiveReason)
                                .setWinnerPlayerId(resolvedWinnerId != null ? resolvedWinnerId.toString() : "")).build();
        Types.GameStateP spectatorTerminalBase = !spectatorConnections.isEmpty()
                ? toSpectatorGameState().build() : null;
        // Terminal settlement cancels unanswered replacement prompts without
        // inventing Apply/Decline outcomes or committing suspended draw children.
        ((Game)this).cancelRegisteredDrawOperation();
        ((Game)this).cancelRegisteredZoneParent();
        ((Game)this).cancelRegisteredDamageParent();
        ((Game)this).cancelPendingOptionalReplacements();
        ended = true;
        winnerId = resolvedWinnerId;
        if (matchRecorder != null)
            matchRecorder.terminal((Game)this, winnerId);
        com.visitor.server.GameServer serverRef = resolveGameServer();
        if (serverRef != null && serverRef.isBo3SeriesGame(id)) {
            boolean keepSocketsOpen = false;
            try {
                keepSocketsOpen = serverRef.handleBo3GameEnded(
                        id, (Game) this, winnerId, effectiveReason,
                        playerId, winnerView, opponentId, opponentView);
            } finally {
                if (keepSocketsOpen) {
                    // Sockets are now owned by the active Bo3Series during sideboarding.
                    connections.clear();
                    clearSpectatorConnections();
                    close();
                } else {
                    try {
                        connections.values().stream().distinct().forEach(GameEndpointInterface::close);
                        spectatorConnections.values().stream().distinct().forEach(GameEndpointInterface::close);
                    } finally {
                        connections.clear();
                        clearSpectatorConnections();
                        serverRef.removeGame(id, history);
                        close();
                    }
                }
            }
            return;
        }
        try {
            send(playerId,winnerView.toBuilder());
            send(opponentId,opponentView.toBuilder());
            if (spectatorTerminalBase != null && !spectatorConnections.isEmpty()) {
                UUID primarySeat = getPrimarySpectatorSeatId();
                boolean seat1Won = primarySeat != null && primarySeat.equals(winnerId);
                for (java.util.Map.Entry<UUID, GameEndpointInterface> entry : new java.util.ArrayList<>(spectatorConnections.entrySet())) {
                    UUID specId = entry.getKey();
                    ViewerSyncState st = spectatorSyncState(specId);
                    long nextRev = st.revision + 1L;
                    st.revision = nextRev;
                    Types.GameStateP snap = spectatorTerminalBase.toBuilder().setRevision(nextRev).build();
                    ServerGameMessages.ServerGameMessage specEnd = ServerGameMessages.ServerGameMessage.newBuilder()
                            .setGameEnd(ServerGameMessages.GameEnd.newBuilder()
                                    .setGame(snap)
                                    .setWin(seat1Won)
                                    .setReason(effectiveReason)
                                    .setIsSpectator(true)
                                    .setWinnerPlayerId(winnerId != null ? winnerId.toString() : ""))
                            .build();
                    deliverSpectatorMessage(specId, entry.getValue(), specEnd);
                }
            }
        } finally {
            try {
                connections.values().stream().distinct().forEach(GameEndpointInterface::close);
                spectatorConnections.values().stream().distinct().forEach(GameEndpointInterface::close);
            } finally {
                connections.clear();
                clearSpectatorConnections();
                if (serverRef != null) serverRef.removeGame(id, history);
                close();
            }
        }
    }

    public final void updatePlayers() {
        if (ended) return;
        if (bufferedOutboundMessages!=null)
            throw new IllegalStateException("Recorder snapshot cannot run during outbound staging");
        // Record complete information once, then send each player and spectator their filtered view.
        if (matchRecorder != null) matchRecorder.snapshot((Game) this);
        players.keySet().forEach(this::updatePlayer);
        updateSpectators();
    }

    public final void updatePlayer(UUID playerId) {
        if (ended || !players.containsKey(playerId)) {
            return;
        }
        ViewerSyncState state = syncState(playerId);
        long nextRevision = state.revision + 1L;
        Types.GameStateP nextSnapshot = toGameState(playerId, false)
                .setRevision(nextRevision)
                .build();
        ServerGameMessages.ServerGameMessage fullMsg = ServerGameMessages.ServerGameMessage.newBuilder()
                .setUpdateGameStateP(ServerGameMessages.UpdateGameStateP.newBuilder()
                        .setGame(nextSnapshot))
                .build();

        if (isDeltaSyncEnabledFor(playerId)
                && bufferedOutboundMessages == null
                && state.lastPublishedSnapshot != null
                && state.revision > 0L) {
            Types.GameStateDeltaP delta = com.visitor.game.GameStateDeltaBuilder.buildDelta(
                    state.lastPublishedSnapshot, nextSnapshot);
            ServerGameMessages.ServerGameMessage deltaMsg = ServerGameMessages.ServerGameMessage.newBuilder()
                    .setApplyGameStateDeltaP(ServerGameMessages.ApplyGameStateDeltaP.newBuilder()
                            .setDelta(delta))
                    .build();
            int deltaBytes = deltaMsg.getSerializedSize();
            int fullBytes = fullMsg.getSerializedSize();
            if (deltaBytes < Math.ceil(fullBytes * com.visitor.game.GameStateDeltaBuilder.DEFAULT_FALLBACK_RATIO)) {
                state.revision = nextRevision;
                state.lastPublishedSnapshot = nextSnapshot;
                // Keep reconnect baseline as the full snapshot, never a raw delta.
                setLastMessage(playerId, fullMsg);
                deliverBuiltMessage(playerId, deltaMsg);
                return;
            }
        }

        send(playerId, fullMsg.toBuilder());
    }

    /**
     * Authoritative control-lane resync handler for {@code ClientGameMessage.RequestResync}.
     * Always responds with either the active {@code pendingDecision} prompt (which embeds a full
     * {@code GameStateP}) or a fresh full {@code UpdateGameStateP} at {@code revision + 1}.
     */
    public final void resyncPlayer(UUID playerId, long lastKnownRevision, String reason) {
        if (ended || playerId == null || !players.containsKey(playerId)) {
            return;
        }
        if (pendingDecision != null && !pendingDecision.answer.isDone()
                && pendingDecision.getPlayerId().equals(playerId)) {
            deliverBuiltMessage(playerId, pendingDecision.getRequest());
            return;
        }
        ViewerSyncState state = syncState(playerId);
        long nextRevision = state.revision + 1L;
        Types.GameStateP nextSnapshot = toGameState(playerId, false)
                .setRevision(nextRevision)
                .build();
        ServerGameMessages.ServerGameMessage fullMsg = ServerGameMessages.ServerGameMessage.newBuilder()
                .setUpdateGameStateP(ServerGameMessages.UpdateGameStateP.newBuilder()
                        .setGame(nextSnapshot))
                .build();
        deliverBuiltMessage(playerId, fullMsg);
    }

    /** Build the board from one player's perspective, including own hand and authorized revealed opponent-hand cards. */
    public Types.GameStateP.Builder toGameState(UUID playerId, boolean noAction) {
        Player viewer = playerId != null ? getPlayer(playerId) : null;
        UUID opponentId = playerId != null ? this.getOpponentId(playerId) : null;
        Player opponent = opponentId != null ? getPlayer(opponentId) : null;
        if (viewer == null || opponent == null) {
            throw new IllegalArgumentException("Unknown player perspective: " + playerId);
        }
        Set<UUID> revealedForViewer = getRevealedCardIdsFor(playerId);
        Types.GameStateP.Builder b =
                Types.GameStateP.newBuilder()
                        .setId(id.toString())
                        .setPlayer(viewer.toPlayerMessage(true))
                        .setOpponent(opponent.toPlayerMessage(false, revealedForViewer))
                        .setTurnPlayer(turnPlayer.toString())
                        .setActivePlayer(activePlayer.toString())
                        .setPhase(phase);
        for (Card card : stack) {
            b.addStack(card.toCardMessage());
        }


        for (UUID attacker : attackers) {
            b.addAttackers(attacker.toString());
        }

        for (UUID blocker : blockers) {
            b.addBlockers(blocker.toString());
        }

        // Public cards also contain prospective targeting metadata. Do not expose
        // hidden card identities through those candidate lists.
        Set<String> hidden = hiddenCardIds(playerId);
        redactCandidates(b.getPlayerBuilder(), hidden);
        redactCandidates(b.getOpponentBuilder(), hidden);
        for (Types.CardP.Builder card : b.getStackBuilderList()) redactCandidates(card, hidden);
        return b;
    }

    /**
     * Build a strictly read-only spectator projection of the match ({@code OMEN-SOCIAL-001}).
     *
     * <p>Both seats' unrevealed hands and remaining deck compositions/orders are strictly hidden;
     * only public zones, counts, and explicitly publicly revealed hand cards are included, with all
     * actionable flags and prospective target candidate lists stripped.
     */
    public Types.GameStateP.Builder toSpectatorGameState() {
        UUID seat1Id = getPrimarySpectatorSeatId();
        UUID seat2Id = getSecondarySpectatorSeatId();
        Player seat1 = seat1Id != null ? getPlayer(seat1Id) : null;
        Player seat2 = seat2Id != null ? getPlayer(seat2Id) : null;
        if (seat1 == null || seat2 == null) {
            throw new IllegalStateException("Spectator snapshot requires two initialized players");
        }
        Set<UUID> publiclyRevealed = getPubliclyRevealedHandCardIds();
        Types.GameStateP.Builder b = Types.GameStateP.newBuilder()
                .setId(id.toString())
                .setPlayer(seat1.toPlayerMessage(false, publiclyRevealed))
                .setOpponent(seat2.toPlayerMessage(false, publiclyRevealed))
                .setTurnPlayer(turnPlayer != null ? turnPlayer.toString() : "")
                .setActivePlayer(activePlayer != null ? activePlayer.toString() : "")
                .setPhase(phase != null ? phase : Types.Phase.NOPHASE);
        for (Card card : stack) {
            b.addStack(card.toCardMessage());
        }
        for (UUID attacker : attackers) {
            b.addAttackers(attacker.toString());
        }
        for (UUID blocker : blockers) {
            b.addBlockers(blocker.toString());
        }

        Set<String> hidden = spectatorHiddenCardIds();
        sanitizePlayerForSpectator(b.getPlayerBuilder(), hidden);
        sanitizePlayerForSpectator(b.getOpponentBuilder(), hidden);
        for (Types.CardP.Builder card : b.getStackBuilderList()) {
            sanitizeCardForSpectator(card, hidden);
        }
        return b;
    }

    private Set<String> spectatorHiddenCardIds() {
        Set<String> hidden = new java.util.HashSet<>();
        for (Player player : players.values()) {
            if (player == null) continue;
            player.deck.forEach(card -> hidden.add(card.getId().toString()));
            for (Card card : player.hand) {
                if (card != null && !isCardPubliclyRevealed(card.getId())) {
                    hidden.add(card.getId().toString());
                }
            }
        }
        return hidden;
    }

    private void sanitizePlayerForSpectator(Types.Player.Builder player, Set<String> hidden) {
        player.clearDeckColors();
        for (Types.CardP.Builder card : player.getHandBuilderList()) {
            sanitizeCardForSpectator(card, hidden);
        }
        for (Types.CardP.Builder card : player.getPlayBuilderList()) {
            sanitizeCardForSpectator(card, hidden);
        }
        for (Types.CardP.Builder card : player.getDiscardPileBuilderList()) {
            sanitizeCardForSpectator(card, hidden);
        }
    }

    private void sanitizeCardForSpectator(Types.CardP.Builder card, Set<String> hidden) {
        if (card.hasPlayable()) {
            card.getPlayableBuilder().setCanPlay(false).clearPlayTargets();
        }
        if (card.hasStudiable()) {
            card.getStudiableBuilder().setCanStudy(false);
        }
        if (card.hasActivatable()) {
            card.getActivatableBuilder().setCanActivate(false).clearActivateTargets();
        }
        if (card.hasDamagable()) {
            card.getDamagableBuilder().setCanAttack(false).setCanBlock(false);
            if (card.getDamagable().hasCombat()) {
                card.getDamagableBuilder().getCombatBuilder().clearPossibleBlockTargets();
            }
        }
        if (card.getTargetsCount() > 0 && !hidden.isEmpty()) {
            java.util.List<String> visibleTargets = card.getTargetsList().stream()
                    .filter(tid -> !hidden.contains(tid)).collect(Collectors.toList());
            card.clearTargets().addAllTargets(visibleTargets);
        }
        if (card.getAttachmentsCount() > 0 && !hidden.isEmpty()) {
            java.util.List<String> visibleAttachments = card.getAttachmentsList().stream()
                    .filter(aid -> !hidden.contains(aid)).collect(Collectors.toList());
            card.clearAttachments().addAllAttachments(visibleAttachments);
        }
    }

    private Set<String> hiddenCardIds(UUID playerId) {
        Set<String> hidden = new java.util.HashSet<>();
        getPlayer(getOpponentId(playerId)).hand.forEach(card -> hidden.add(card.getId().toString()));
        players.values().forEach(player -> player.deck.forEach(card -> hidden.add(card.getId().toString())));
        return hidden;
    }

    private void redactCandidates(Types.Player.Builder player, Set<String> hidden) {
        for (Types.CardP.Builder card : player.getHandBuilderList()) redactCandidates(card, hidden);
        for (Types.CardP.Builder card : player.getPlayBuilderList()) redactCandidates(card, hidden);
        for (Types.CardP.Builder card : player.getDiscardPileBuilderList()) redactCandidates(card, hidden);
    }

    private void redactCandidates(Types.CardP.Builder card, Set<String> hidden) {
        if (card.hasPlayable()) {
            for (Types.Targeting.Builder group : card.getPlayableBuilder().getPlayTargetsBuilderList())
                redactCandidates(group, hidden);
        }
        if (card.hasActivatable()) {
            for (Types.TargetingAbility.Builder ability : card.getActivatableBuilder().getActivateTargetsBuilderList())
                for (Types.Targeting.Builder group : ability.getTargetsBuilderList())
                    redactCandidates(group, hidden);
        }
    }

    private void redactCandidates(Types.Targeting.Builder group, Set<String> hidden) {
        java.util.List<String> visible = group.getPossibleTargetsList().stream()
                .filter(id -> !hidden.contains(id)).collect(Collectors.toList());
        group.clearPossibleTargets().addAllPossibleTargets(visible);
    }

    public Types.GameStateP.Builder toGameState(String username) {
        UUID playerId = getPlayerId(username);
        Types.GameStateP.Builder b = toGameState(playerId, false);
        long rev = getViewerRevision(playerId);
        if (rev > 0L) {
            b.setRevision(rev);
        }
        return b;
    }
}
