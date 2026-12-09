package com.visitor.game.parts;

import com.visitor.card.Card;

import java.util.UUID;

import static java.lang.System.out;

/** Stack storage and resolution; index zero is the topmost card or ability. */
public class Stack extends Events {
    /** Adding an effect restarts the consecutive-pass count and processes its immediate events. */
    public void addToStack(Card c) {
        if (ended) return;
        if(hasActiveRecordedActionTransaction())
            throw new IllegalStateException("Stack insertion during staged event transaction");
        if(!isMatchThread())
            throw new IllegalStateException("Match owner required for stack insertion");
        java.util.Objects.requireNonNull(c,"stack card");
        passCount = 0;
        c.zone = Zone.Stack;
        stack.add(0, c);
        processEvents();
    }

    /**
     * Typed ability stack lane. Captured facts have immutable source snapshots
     * and are never converted to Card instances or executed during placement.
     * The existing card stack keeps its legacy resolution protocol.
     */
    private final java.util.ArrayList<com.visitor.game.events.EventAbilities.CapturedTrigger>
            typedAbilityStack = new java.util.ArrayList<>();

    protected final void placeTypedTriggersOnStack(
            java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> triggers) {
        if(!isMatchThread() || ended)throw new IllegalStateException("Active match owner required");
        java.util.Objects.requireNonNull(triggers,"triggers");
        if(triggers.contains(null))throw new IllegalArgumentException("Null typed trigger");
        if(isDispatchingLegacyEvents() || currentlyResolving != null)
            throw new IllegalStateException("Typed placement inside an enclosing event or card");
        typedAbilityStack.ensureCapacity(typedAbilityStack.size()+triggers.size());
        // The first capture is placed first, so the last capture is topmost.
        for(com.visitor.game.events.EventAbilities.CapturedTrigger trigger:triggers)
            typedAbilityStack.add(0,trigger);
        if(!triggers.isEmpty())passCount=0;
    }

    /**
     * A typed ability can leave the stack only at an owner-controlled
     * resolution checkpoint. No legacy Card is synthesized or resolved here.
     * The caller must dispatch the captured ability through the typed engine.
     */
    protected final com.visitor.game.events.EventAbilities.CapturedTrigger
            takeTopTypedTriggerAtCheckpoint() {
        if(!isMatchThread() || ended)throw new IllegalStateException("Active match owner required");
        if(hasActiveRecordedActionTransaction())
            throw new IllegalStateException("Typed resolution during staged transaction");
        if(isDispatchingLegacyEvents() || currentlyResolving != null)
            throw new IllegalStateException("Typed resolution inside an enclosing event or card");
        if(passCount!=2 || typedAbilityStack.isEmpty())
            throw new IllegalStateException("Typed stack is not ready to resolve");
        if(!stack.isEmpty())
            throw new IllegalStateException("Cannot select typed item without unified stack ordering");
        com.visitor.game.events.EventAbilities.CapturedTrigger next=typedAbilityStack.remove(0);
        passCount=0;
        activePlayer=turnPlayer;
        return next;
    }

    /**
     * Bind the match-owned typed trigger executor. A captured trigger is not
     * executable until a concrete ability resolver has been installed.
     * The resolver must preserve source snapshots and own its effect transaction.
     */
    private java.util.function.Consumer<com.visitor.game.events.EventAbilities.CapturedTrigger>
            typedTriggerExecutor;

    protected final void bindTypedTriggerExecutor(
            java.util.function.Consumer<com.visitor.game.events.EventAbilities.CapturedTrigger> executor) {
        if(!isMatchThread() || ended)throw new IllegalStateException("Active match owner required");
        if(hasActiveRecordedActionTransaction() || currentlyResolving!=null || isDispatchingLegacyEvents())
            throw new IllegalStateException("Cannot rebind typed executor during resolution");
        typedTriggerExecutor=java.util.Objects.requireNonNull(executor,"executor");
    }

    /** Resolve one typed item at an ordinary two-pass priority checkpoint. */
    protected final void resolveTopTypedTriggerAtCheckpoint() {
        if(!isMatchThread() || ended)throw new IllegalStateException("Active match owner required");
        if(typedTriggerExecutor==null)throw new IllegalStateException("No typed trigger executor");
        if(hasActiveRecordedActionTransaction() || currentlyResolving!=null || isDispatchingLegacyEvents())
            throw new IllegalStateException("Typed resolution during enclosing operation");
        if(passCount!=2 || typedAbilityStack.isEmpty() || !stack.isEmpty())
            throw new IllegalStateException("Typed stack not ready or ordering ambiguous");
        com.visitor.game.events.EventAbilities.CapturedTrigger next=typedAbilityStack.get(0);
        // Keep the item on the stack if its executor rejects the operation.
        typedTriggerExecutor.accept(next);
        if(typedAbilityStack.isEmpty() || typedAbilityStack.get(0)!=next)
            throw new IllegalStateException("Typed executor modified the pending stack item");
        typedAbilityStack.remove(0);
        passCount=0;
        activePlayer=turnPlayer;
    }

    protected final boolean hasPendingTypedStackItems() {
        return !typedAbilityStack.isEmpty();
    }

    public final java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger>
            typedAbilityStackSnapshot() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        return java.util.Collections.unmodifiableList(new java.util.ArrayList<>(typedAbilityStack));
    }

    // TODO: switch prevSize check to flag system
    /** Resolve while both players have passed; a newly added stack item restores initiative. */
    void resolveStack() {
        // The legacy card lane must not overtake a pending typed ability.
        // Until both lanes share an authoritative dispatcher, fail closed
        // rather than silently resolving the wrong stack item.
        if(hasActiveRecordedActionTransaction() || isDispatchingLegacyEvents())
            throw new IllegalStateException("Stack resolution during event transaction");
        if(!typedAbilityStack.isEmpty()) {
            if(!stack.isEmpty())
                throw new IllegalStateException("Mixed stack ordering requires unified dispatch");
            resolveTopTypedTriggerAtCheckpoint();
            if(!ended)processEvents();
            return;
        }
        activePlayer = UUID.randomUUID();
        out.println("Updating players from resolveStack beginning. AP: " + activePlayer);
        updatePlayers();
        while (!ended && !stack.isEmpty() && passCount == 2) {
            currentlyResolving = stack.remove(0);
            int prevSize = stack.size();
            try {
                // A stack object moved to another zone is fully invalidated.
                if (currentlyResolving.zone == Zone.Stack)
                    currentlyResolving.resolve();
                if (!ended) processEvents();
            } finally {
                currentlyResolving = null;
            }
            if (ended) {
                return;
            }
            if (passCount != 2 || stack.isEmpty() || prevSize != stack.size()) {
                passCount = 0;
                activePlayer = turnPlayer;
            } else {
                out.println("Updating players from resolveStack loop. AP: " + activePlayer);
                updatePlayers();
            }
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
    }
    /*
    // This is stop after each resolution version.
    private void resolveStack() {
        if (passCount == 2) {
            activePlayer = " ";
            updatePlayers();
            Card c = stack.remove(0);
            c.resolve(this);
            passCount = 0;
            activePlayer = turnPlayer;
        }
    }
    */
}
