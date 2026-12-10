package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.game.Event;
import com.visitor.game.Player;
import com.visitor.game.MatchExecutor;
import com.visitor.game.PendingDecision;
import com.visitor.game.PendingTransform;
import com.visitor.game.PendingTransformQueue;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.Hashmap;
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

    public transient Hashmap<UUID, GameEndpointInterface> connections;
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
    private volatile boolean closed;
    Hashmap<UUID, Player> players;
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
    Hashmap<UUID, Arraylist<Card>> triggeringCards;
    Arraylist<Event> eventQueue;
    private final Map<UUID, Integer> unitDeathsThisTurn = new HashMap<>();
    private final Map<UUID, Integer> attacksThisTurn = new HashMap<>();
    private final Map<UUID, Integer> maxAttackDeclarationSizeThisTurn = new HashMap<>();
    private final Map<UUID, Integer> healthLostThisTurn = new HashMap<>();
    private final Map<UUID, Integer> debtDue = new HashMap<>();

    /** Debt is a player obligation and persists independently of the source card. */
    public final void incurDebt(UUID player, int amount) {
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


    Arraylist<Card> toDeregister;
    private int costPaymentDepth;
    private final PendingTransformQueue pendingTransforms = new PendingTransformQueue();
    private Consumer<PendingTransform> transformCheckpointExecutor;
    private boolean processingTransformCheckpoint;

    Arraylist<UUID> attackers;
    Arraylist<UUID> blockers;

    public Base() {
        history = new Arraylist<>();
        id = randomUUID();
        executor = new MatchExecutor(id.toString());
        players = new Hashmap<>();
        connections = new Hashmap<UUID, GameEndpointInterface>();
        stack = new Arraylist<>();
        lastMessages = new ConcurrentHashMap<>();
        triggeringCards = new Hashmap<>();
        toDeregister = new Arraylist<>();

        eventQueue = new Arraylist<>();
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
        if(pendingRecordedActions!=null) {
            if(!isMatchThread())throw new IllegalStateException("Match owner required");
            java.util.Objects.requireNonNull(message,"message");
            String rendered=message.toString();
            if(matchRecorder!=null)matchRecorder.action(message);
            pendingRecordedActions.add(rendered);
            return;
        }
        history.add(message.toString());
        if (matchRecorder != null) matchRecorder.action(message);
    }

    public void enableRecording() { matchRecorder = MatchRecorder.create(id); }

    /** Mark nested cost payment so effects can distinguish a sacrifice cost from a later effect. */
    public void payAdditionalCosts(Runnable action) {
        costPaymentDepth++;
        try {
            action.run();
        } finally {
            costPaymentDepth--;
        }
    }

    private int lethalCheckDepth;
    private final java.util.HashSet<UUID> deadlyCombatSourcesSnapshot = new java.util.HashSet<>();

    protected final void enterLethalCheck() { lethalCheckDepth++; }
    protected final void exitLethalCheck() { lethalCheckDepth--; }
    protected final void markDeadlyCombatSource(UUID sourceId) {
        if (sourceId != null) deadlyCombatSourcesSnapshot.add(sourceId);
    }
    protected final void clearDeadlyCombatSources() { deadlyCombatSourcesSnapshot.clear(); }
    public final boolean wasDeadlyCombatSource(UUID sourceId) {
        return sourceId != null && deadlyCombatSourcesSnapshot.contains(sourceId);
    }

    public boolean isPayingAdditionalCost() {
        return costPaymentDepth > 0 && lethalCheckDepth == 0;
    }

    public void recordUnitDeath(UUID controller) {
        unitDeathsThisTurn.merge(controller, 1, Integer::sum);
    }

    public int getUnitDeathsThisTurn(UUID controller) {
        return unitDeathsThisTurn.getOrDefault(controller, 0);
    }

    public void recordUnitAttack(UUID controller) { attacksThisTurn.merge(controller, 1, Integer::sum); }
    public boolean hasAttackedThisTurn(UUID controller) { return attacksThisTurn.getOrDefault(controller, 0) > 0; }
    public void recordAttackDeclaration(UUID controller, int attackerCount) {
        if (controller != null && attackerCount > 0) {
            maxAttackDeclarationSizeThisTurn.merge(controller, attackerCount, Math::max);
        }
    }
    public int getMaxAttackDeclarationSizeThisTurn(UUID controller) {
        return maxAttackDeclarationSizeThisTurn.getOrDefault(controller, 0);
    }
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
        maxAttackDeclarationSizeThisTurn.clear();
        healthLostThisTurn.clear();
    }

    /** Queue an approved form change for the next safe phase checkpoint. */
    public boolean enqueuePendingTransform(PendingTransform request) {
        return pendingTransforms.enqueue(request);
    }

    /** Cancel any queued form change when a card leaves Play before the checkpoint. */
    public boolean cancelPendingTransform(UUID cardId) {
        return pendingTransforms.remove(cardId);
    }

    /** Install the rules-owned atomic form/ability/attachment/lethal transition. */
    public void setTransformCheckpointExecutor(Consumer<PendingTransform> executor) {
        if (processingTransformCheckpoint)
            throw new IllegalStateException("Cannot replace Transform executor during checkpoint");
        transformCheckpointExecutor = executor;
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
        Deck, Hand, Play, Both_Play, Discard_Pile, None, Players, Play_With_Player, Both_Play_With_Players, Stack
    }
}
