package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.game.Player;
import com.visitor.game.MatchExecutor;
import com.visitor.game.PendingDecision;
import com.visitor.game.PendingTransform;
import com.visitor.game.PendingTransformQueue;
import com.visitor.helpers.Arraylist;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types.Phase;
import com.visitor.server.GameEndpointInterface;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CompletionException;
import java.util.concurrent.RejectedExecutionException;

import static java.util.UUID.randomUUID;

/**
 * Shared mutable state for the rules-part inheritance chain ending in Game. MatchExecutor owns
 * mutations; endpoints submit actions or controls instead of editing these collections directly.
 * Turn-scoped counters here are cleared together when a new turn begins.
 */
public class Base implements AutoCloseable {
    Arraylist<String> history;
    MatchRecorder matchRecorder;

    public transient java.util.Map<UUID, GameEndpointInterface> connections;
    public UUID activePlayer;
    protected PendingDecision pendingDecision;
    private final MatchExecutor executor;
    // Isolated typed card-state root; legacy live Card objects remain unchanged.
    private final java.util.concurrent.atomic.AtomicReference<com.visitor.game.events.StagedCardState.Snapshot> stagedCards =
            new java.util.concurrent.atomic.AtomicReference<>(new com.visitor.game.events.StagedCardState.Snapshot(java.util.Collections.emptyMap()));
    protected final java.util.concurrent.atomic.AtomicReference<com.visitor.game.events.StagedCardState.Snapshot> stagedCardsRoot(){return stagedCards;}

    // Isolated typed-event staging root. Not yet authoritative for legacy card/zone state.
    private final java.util.concurrent.atomic.AtomicReference<com.visitor.game.events.StagedMatchTransaction.Snapshot> eventStagingRoot =
            new java.util.concurrent.atomic.AtomicReference<>(new com.visitor.game.events.StagedMatchTransaction.Snapshot(java.util.Collections.emptyMap()));

    protected final MatchExecutor eventStagingExecutor() { return executor; }

    protected final java.util.concurrent.atomic.AtomicReference<com.visitor.game.events.StagedMatchTransaction.Snapshot> eventStagingRoot() {
        return eventStagingRoot;
    }

    protected volatile boolean ended;
    protected volatile UUID winnerId;
    private volatile boolean closed;

    public final UUID getWinnerId() { return winnerId; }
    java.util.Map<UUID, Player> players;
    protected UUID primarySeatId;
    protected UUID secondarySeatId;

    public final UUID getPrimarySpectatorSeatId() {
        if (primarySeatId != null && players != null && players.containsKey(primarySeatId)) {
            return primarySeatId;
        }
        if (players == null || players.isEmpty()) {
            return null;
        }
        return players.keySet().iterator().next();
    }

    public final UUID getSecondarySpectatorSeatId() {
        UUID primary = getPrimarySpectatorSeatId();
        if (secondarySeatId != null && players != null && players.containsKey(secondarySeatId)
                && !secondarySeatId.equals(primary)) {
            return secondarySeatId;
        }
        if (players == null || players.size() < 2) {
            return null;
        }
        for (UUID pid : players.keySet()) {
            if (!pid.equals(primary)) {
                return pid;
            }
        }
        return null;
    }

    public final com.visitor.card.CardVariantRegistry.CardVariantSpec resolvePlayerCardVariant(
            UUID playerId, String canonicalCardId) {
        if (playerId == null || players == null) {
            return com.visitor.card.CardVariantRegistry.CardVariantSpec.STANDARD;
        }
        Player p = players.get(playerId);
        return p == null
                ? com.visitor.card.CardVariantRegistry.CardVariantSpec.STANDARD
                : p.resolveVariantForCard(canonicalCardId);
    }
    ConcurrentMap<UUID, ServerGameMessage> lastMessages;
    UUID turnPlayer;
    Arraylist<Card> stack;
    Card currentlyResolving;
    Phase phase;
    int turnCount;

    /** Global turn ordinal, shared by both players for per-turn Transform credit. */
    public final int currentGlobalTurn() { return turnCount; }

    /** Whether the given player owns the active turn, independent of initiative. */
    public final boolean isControllerTurn(UUID controller) {
        return controller != null && controller.equals(turnPlayer);
    }
    int passCount;
    UUID id;
    private com.visitor.game.MatchRng matchRng;
    protected final com.visitor.game.events.LiveEventCoordinator liveEventCoordinator =
            new com.visitor.game.events.LiveEventCoordinator();

    public com.visitor.game.events.LiveEventCoordinator liveEventCoordinator() {
        return liveEventCoordinator;
    }

    public final long getMatchSeed() { return matchRng.seed(); }
    public final java.util.Random random() { return matchRng.random(); }
    public final int nextInt(int bound) { return matchRng.nextInt(bound); }
    public final boolean nextBoolean() { return matchRng.nextBoolean(); }
    public final UUID nextUuid() { return matchRng.nextUuid(); }

    /** Re-initialize deterministic match RNG and ID before players or recording begin. */
    protected final void reseed(long seed) {
        if (!players.isEmpty() || matchRecorder != null || ended) {
            throw new IllegalStateException("Match seed can only be set before players or recording start");
        }
        matchRng = new com.visitor.game.MatchRng(seed);
        id = matchRng.nextUuid();
        liveEventCoordinator.setUuidSupplier(matchRng::nextUuid);
    }

    private final Map<UUID, Integer> unitDeathsThisTurn = new HashMap<>();
    private final Map<UUID, Integer> attacksThisTurn = new HashMap<>();
    private final Map<UUID, Integer> healthLostThisTurn = new HashMap<>();
    private final Map<UUID, Integer> debtDue = new HashMap<>();
    protected final com.visitor.game.CardVisibilityState cardVisibility = new com.visitor.game.CardVisibilityState();
    private final Map<UUID, Zone> lastExtractedZoneByCard = new HashMap<>();

    public final void revealCardTo(UUID viewerId, UUID cardId) {
        if (viewerId == null || cardId == null || !players.containsKey(viewerId)) {
            return;
        }
        cardVisibility.revealTo(cardId, viewerId);
    }

    public final void revealCardTo(UUID viewerId, Card card) {
        if (card == null) {
            return;
        }
        revealCardTo(viewerId, card.getId());
    }

    public final void revealCardsTo(UUID viewerId, java.util.Collection<Card> cards) {
        if (viewerId == null || cards == null || !players.containsKey(viewerId)) {
            return;
        }
        for (Card card : cards) {
            if (card != null) {
                cardVisibility.revealTo(card.getId(), viewerId);
            }
        }
    }

    public final void revealCardToAllPlayers(Card card) {
        if (card == null || card.getId() == null) {
            return;
        }
        cardVisibility.revealToAll(card.getId(), players.keySet());
    }

    public final boolean isCardRevealedTo(UUID viewerId, UUID cardId) {
        return cardVisibility.isRevealedTo(cardId, viewerId);
    }

    public final java.util.Set<UUID> getRevealedCardIdsFor(UUID viewerId) {
        return cardVisibility.getRevealedCardsFor(viewerId);
    }

    /**
     * Returns {@code true} iff the hidden-zone card has been explicitly revealed publicly to all
     * match players (e.g. {@code revealCardToAllPlayers} / public bounce / public reveal prompt).
     * Private single-player hand peeks (e.g. Ledger Audit / Compliance Hold) return {@code false}.
     */
    public final boolean isCardPubliclyRevealed(UUID cardId) {
        if (cardId == null || players == null || players.size() < 2) {
            return false;
        }
        for (UUID pid : players.keySet()) {
            if (!cardVisibility.isRevealedTo(cardId, pid)) {
                return false;
            }
        }
        return true;
    }

    /** Set of hand-zone card UUIDs currently revealed publicly to both players (safe for spectators). */
    public final java.util.Set<UUID> getPubliclyRevealedHandCardIds() {
        if (players == null || players.size() < 2) {
            return java.util.Collections.emptySet();
        }
        java.util.Set<UUID> result = new java.util.HashSet<>();
        for (Player player : players.values()) {
            if (player == null || player.hand == null) {
                continue;
            }
            for (Card card : player.hand) {
                if (card != null && isCardPubliclyRevealed(card.getId())) {
                    result.add(card.getId());
                }
            }
        }
        return java.util.Collections.unmodifiableSet(result);
    }

    public final void clearCardVisibility(UUID cardId) {
        cardVisibility.clearCard(cardId);
    }

    public final void clearCardVisibilityForViewer(UUID cardId, UUID viewerId) {
        cardVisibility.clearCardForViewer(cardId, viewerId);
    }

    public final void clearCardVisibilityForCards(java.util.Collection<Card> cards) {
        cardVisibility.clearCardInstances(cards);
    }

    public final void clearDeckVisibility(UUID playerId) {
        Player player = players.get(playerId);
        if (player != null) {
            cardVisibility.clearCardInstances(player.deck);
        }
    }

    public final void clearHandVisibility(UUID playerId) {
        Player player = players.get(playerId);
        if (player != null) {
            cardVisibility.clearCardInstances(player.hand);
        }
    }

    protected final Map<UUID, java.util.Set<UUID>> snapshotCardVisibility() {
        return cardVisibility.snapshot();
    }

    protected final void restoreCardVisibility(Map<UUID, java.util.Set<UUID>> snapshot) {
        cardVisibility.restore(snapshot);
    }

    protected final void recordLastExtractedZone(UUID cardId, Zone fromZone) {
        if (cardId != null && fromZone != null) {
            lastExtractedZoneByCard.put(cardId, fromZone);
        }
    }

    protected final Zone consumeLastExtractedZone(UUID cardId) {
        return cardId == null ? null : lastExtractedZoneByCard.remove(cardId);
    }

    protected static boolean isIndistinguishableCopy(Card first, Card second) {
        if (first == null || second == null) {
            return false;
        }
        return java.util.Objects.equals(first.name, second.name)
                && first.getClass().equals(second.getClass());
    }

    /**
     * Update authoritative visibility when a card leaves a player's hand.
     * Clears direct visibility on the departing card; if an unrevealed card leaves
     * hand, resolves indistinguishable-copy ambiguity (or hidden-exit ambiguity).
     */
    public final void onCardExitedHand(UUID ownerId, Card departingCard, boolean hiddenDestination) {
        if (departingCard == null || departingCard.getId() == null) {
            return;
        }
        Player owner = ownerId != null ? players.get(ownerId) : null;
        for (UUID viewerId : players.keySet()) {
            if (viewerId.equals(ownerId)) {
                continue;
            }
            if (cardVisibility.isRevealedTo(departingCard.getId(), viewerId)) {
                cardVisibility.clearCardForViewer(departingCard.getId(), viewerId);
                continue;
            }
            if (owner == null) {
                continue;
            }
            if (hiddenDestination) {
                // Hidden-destination exit from hand makes it ambiguous whether a
                // previously revealed card in hand was the one moved out.
                for (Card remaining : owner.hand) {
                    if (remaining != null && !departingCard.getId().equals(remaining.getId())) {
                        cardVisibility.clearCardForViewer(remaining.getId(), viewerId);
                    }
                }
            } else {
                // Public exit of an unrevealed copy is indistinguishable from one
                // revealed copy of the same card remaining in hand.
                for (Card remaining : owner.hand) {
                    if (remaining != null
                            && !departingCard.getId().equals(remaining.getId())
                            && cardVisibility.isRevealedTo(remaining.getId(), viewerId)
                            && isIndistinguishableCopy(departingCard, remaining)) {
                        cardVisibility.clearCardForViewer(remaining.getId(), viewerId);
                        break;
                    }
                }
            }
        }
        cardVisibility.clearCard(departingCard.getId());
    }

    /**
     * Update authoritative visibility when a card transitions between zones.
     */
    public final void onCardExitedZone(UUID ownerId, Card card, Zone fromZone, Zone toZone) {
        if (card == null || card.getId() == null) {
            return;
        }
        if (fromZone == Zone.Deck) {
            if (toZone != Zone.Hand) {
                cardVisibility.clearCard(card.getId());
            }
            return;
        }
        if (fromZone == Zone.Hand) {
            boolean hiddenDest = (toZone == Zone.Deck);
            onCardExitedHand(ownerId, card, hiddenDest);
            return;
        }
        if ((fromZone == Zone.Play || fromZone == Zone.Discard_Pile || fromZone == Zone.Stack)
                && toZone == Zone.Hand) {
            revealCardToAllPlayers(card);
            return;
        }
        cardVisibility.clearCard(card.getId());
    }

    /** Clear opponent visibility for remaining hand cards after a hidden Hand->Deck exit. */
    protected final void clearHandVisibilityForHiddenExit(UUID ownerId) {
        Player owner = ownerId != null ? players.get(ownerId) : null;
        if (owner == null) {
            return;
        }
        for (UUID viewerId : players.keySet()) {
            if (viewerId.equals(ownerId)) {
                continue;
            }
            for (Card remaining : owner.hand) {
                if (remaining != null) {
                    cardVisibility.clearCardForViewer(remaining.getId(), viewerId);
                }
            }
        }
    }

    /** Debt is a player obligation and persists independently of the source card. */
    public final void incurDebt(UUID player, int amount) {
        if (ended) return;
        if (player == null || !players.containsKey(player) || amount <= 0)
            throw new IllegalArgumentException("Invalid Debt incurrence");
        debtDue.merge(player, amount, Math::addExact);
        onDebtIncurred(player, amount);
    }

    public final int getDebtDue(UUID player) {
        return debtDue.getOrDefault(player, 0);
    }

    protected final void clearDebtDue(UUID player) { debtDue.remove(player); }

    protected void onDebtRepaid(UUID player, int amount) {}
    protected void onDebtIncurred(UUID player, int amount) {}


    private int costPaymentDepth;
    protected final int getCostPaymentDepth() { return costPaymentDepth; }

    /** Remove a departing card from active combat rosters while preserving blocked-attacker state. */
    public final void removeCombatParticipantOnExit(UUID cardId) {
        if (cardId == null) return;
        attackers.remove(cardId);
        blockers.remove(cardId);
    }

    private final PendingTransformQueue pendingTransforms = new PendingTransformQueue();
    private Consumer<PendingTransform> transformCheckpointExecutor;
    private boolean processingTransformCheckpoint;

    Arraylist<UUID> attackers;
    Arraylist<UUID> blockers;

    public Base() {
        history = new Arraylist<>();
        matchRng = new com.visitor.game.MatchRng(com.visitor.game.MatchRng.randomSeed());
        id = matchRng.nextUuid();
        liveEventCoordinator.setUuidSupplier(matchRng::nextUuid);
        executor = new MatchExecutor(id.toString());
        players = new java.util.LinkedHashMap<>();
        connections = new java.util.LinkedHashMap<>();
        stack = new Arraylist<>();
        lastMessages = new ConcurrentHashMap<>();
        attackers = new Arraylist<>();
        blockers = new Arraylist<>();
    }

    private java.util.ArrayList<String> pendingRecordedActions;
    /** A restricted authoritative transaction must not settle terminal state. */
    protected final boolean hasActiveRecordedActionTransaction() {
        return pendingRecordedActions!=null;
    }


    /** Stage history and replay actions together on the authoritative match owner. */
    protected final void beginRecordedActionTransaction() {
        if(!isMatchThread() || ended || pendingRecordedActions!=null)
            throw new IllegalStateException("Active match owner and no recorder transaction required");
        if(matchRecorder!=null)matchRecorder.beginTransaction();
        pendingRecordedActions=new java.util.ArrayList<>();
    }

    protected final void abortRecordedActionTransaction() {
        if(!isMatchThread() || pendingRecordedActions==null)
            throw new IllegalStateException("No active recorded-action transaction");
        pendingRecordedActions=null;
        if(matchRecorder!=null)matchRecorder.abortTransaction();
    }

    protected final void commitRecordedActionTransaction() {
        if(!isMatchThread() || pendingRecordedActions==null)
            throw new IllegalStateException("No active recorded-action transaction");
        java.util.ArrayList<String> actions=pendingRecordedActions;
        // Reserve history publication before releasing the replay outbox.
        // Allocation failure must leave the recorder transaction abortable.
        history.ensureCapacity(history.size()+actions.size());
        if(matchRecorder!=null)matchRecorder.commitTransaction();
        history.addAll(actions);
        pendingRecordedActions=null;
    }

    public void addToHistory(Object message) {
        addToHistory(null, message);
    }

    public void addToHistory(UUID sender, Object message) {
        if(pendingRecordedActions!=null) {
            if(!isMatchThread())throw new IllegalStateException("Match owner required");
            java.util.Objects.requireNonNull(message,"message");
            String rendered = sender == null ? message.toString() : sender + ": " + message;
            if(matchRecorder!=null)matchRecorder.action(sender, message);
            pendingRecordedActions.add(rendered);
            return;
        }
        String rendered = sender == null ? message.toString() : sender + ": " + message;
        history.add(rendered);
        if (matchRecorder != null) matchRecorder.action(sender, message);
    }

    protected com.visitor.server.GameServer ownerServer;

    public void setOwnerServer(com.visitor.server.GameServer server) {
        this.ownerServer = server;
    }

    protected com.visitor.server.GameServer resolveGameServer() {
        return ownerServer != null ? ownerServer : com.visitor.server.GeneralEndpoint.gameServer;
    }

    public void enableRecording() { matchRecorder = MatchRecorder.create(id); }

    public void enableRecording(UUID recordingId) {
        matchRecorder = MatchRecorder.create(recordingId != null ? recordingId : id);
    }

    public void enableRecording(java.nio.file.Path file) { matchRecorder = MatchRecorder.create(file); }

    public java.nio.file.Path getMatchLogPath() {
        return matchRecorder == null ? null : matchRecorder.getFile();
    }

    /** Mark nested cost payment so effects can distinguish a sacrifice cost from a later effect. */
    public void payAdditionalCosts(Runnable action) {
        costPaymentDepth++;
        try {
            action.run();
        } finally {
            costPaymentDepth--;
        }
    }

    public boolean isPayingAdditionalCost() {
        return costPaymentDepth > 0;
    }

    public void recordUnitDeath(UUID controller) {
        unitDeathsThisTurn.merge(controller, 1, Integer::sum);
    }

    public int getUnitDeathsThisTurn(UUID controller) {
        return unitDeathsThisTurn.getOrDefault(controller, 0);
    }

    private final java.util.Map<UUID, Integer> shieldAbsorbedThisTurn = new java.util.HashMap<>();
    public void recordShieldAbsorbed(UUID controller) { if (controller != null) shieldAbsorbedThisTurn.merge(controller, 1, Integer::sum); }
    public boolean hasShieldAbsorbedThisTurn(UUID controller) { return shieldAbsorbedThisTurn.getOrDefault(controller, 0) > 0; }

    public void recordUnitAttack(UUID controller) { attacksThisTurn.merge(controller, 1, Integer::sum); }
    public boolean hasAttackedThisTurn(UUID controller) { return attacksThisTurn.getOrDefault(controller, 0) > 0; }
    public void recordPlayerHealthLoss(UUID player) { healthLostThisTurn.merge(player, 1, Integer::sum); }
    public boolean hasLostHealthThisTurn(UUID player) { return healthLostThisTurn.getOrDefault(player, 0) > 0; }
    /** Restricted owner-transaction snapshot for damage-related turn history. */
    protected final java.util.Map<UUID,Integer> snapshotPlayerHealthLossHistory() {
        return new java.util.HashMap<>(healthLostThisTurn);
    }
    protected final void restorePlayerHealthLossHistory(java.util.Map<UUID,Integer> prior) {
        healthLostThisTurn.clear();
        healthLostThisTurn.putAll(prior);
    }

    protected void clearTurnHistory() {
        unitDeathsThisTurn.clear();
        attacksThisTurn.clear();
        healthLostThisTurn.clear();
        shieldAbsorbedThisTurn.clear();
    }

    /** Queue an approved form change for the next safe phase checkpoint. */
    public boolean enqueuePendingTransform(PendingTransform request) {
        return pendingTransforms.enqueue(request);
    }

    /** Install the rules-owned atomic form/ability/attachment/lethal transition. */
    public void setTransformCheckpointExecutor(Consumer<PendingTransform> executor) {
        if (processingTransformCheckpoint)
            throw new IllegalStateException("Cannot replace Transform executor during checkpoint");
        transformCheckpointExecutor = executor;
    }

    /** Cancel a queued Transform request when its source card leaves Play before the checkpoint. */
    public boolean cancelPendingTransform(UUID cardId) {
        if (cardId == null) return false;
        if (processingTransformCheckpoint && pendingTransforms.peek() != null
                && cardId.equals(pendingTransforms.peek().cardId())) {
            return false;
        }
        return pendingTransforms.remove(cardId);
    }

    public int pendingTransformCount() { return pendingTransforms.size(); }

    /** Process queued form changes before the phase machine exposes another player action. */
    protected boolean processPendingTransformsAtCheckpoint() {
        if (pendingTransforms.isEmpty()) return true;
        if (transformCheckpointExecutor == null) return false;
        if (processingTransformCheckpoint)
            throw new IllegalStateException("Reentrant Transform phase checkpoint");
        processingTransformCheckpoint = true;
        try {
            while (!pendingTransforms.isEmpty()) {
                PendingTransform head = pendingTransforms.peek();
                if (head != null && head.card().zone != Zone.Play) {
                    pendingTransforms.remove(head.cardId());
                    continue;
                }
                if (!pendingTransforms.processNextAtCheckpoint(transformCheckpointExecutor)) break;
            }
            return pendingTransforms.isEmpty();
        } finally {
            processingTransformCheckpoint = false;
        }
    }

    public CompletableFuture<Void> executeAction(Runnable action) {
        if (ended) return CompletableFuture.completedFuture(null);
        return executor.action(() -> {
            if (!ended) action.run();
        });
    }

    public CompletableFuture<Void> executeControl(Runnable control) {
        return executor.control(control);
    }

    public boolean isMatchThread() {
        return executor.isOwnerThread();
    }

    public boolean isEnded() {
        return ended;
    }

    public java.util.Collection<Player> getPlayersSnapshot() {
        return players == null ? java.util.Collections.emptyList() : new java.util.ArrayList<>(players.values());
    }

    protected Object awaitDecision(PendingDecision decision) {
        return executor.await(decision.answer);
    }

    @Override
    public void close() {
        if (closed) return;
        // Shutdown is a control task so it can cancel a pending decision without waiting for the
        // blocked action to finish. External callers then wait for that task to complete.
        CompletableFuture<Void> completion = executeControl(() -> {
            if (closed) return;
            closed = true;
            ended = true;
            if (pendingDecision != null) pendingDecision.answer.cancel(false);
            players.values().forEach(player -> player.clock.interrupt());
            if (matchRecorder != null) {
                MatchRecorder recorder = matchRecorder;
                matchRecorder = null;
                recorder.close();
            }
            executor.close();
        });
        if (!isMatchThread()) {
            try {
                completion.join();
            } catch (CompletionException e) {
                if (!closed || !(e.getCause() instanceof RejectedExecutionException)) throw e;
            }
        }
    }

    public enum Zone {
        Deck, Hand, Play, Both_Play, Discard_Pile, Both_Discard_Pile, Opponent_Discard_Pile, None, Players, Play_With_Player, Both_Play_With_Players, Stack
    }
}
