package com.visitor.game.parts;

import com.visitor.card.Card;

import java.util.UUID;

import static java.lang.System.out;

/** Stack storage and resolution; index zero is the topmost card or ability. */
public class Stack extends Events {
    /** Enclosing stack-item boundary after all legacy callbacks have returned. */
    protected void afterStackItemResolved() {}

    /** Subclasses may suspend all ordinary priority/stack mutations for a parent. */
    protected boolean hasSuspendedParentOperation() { return false; }

    // One LIFO ordering ledger for typed captures and legacy stack cards.
    // Existing card storage is retained for serialization and compatibility.
    private final java.util.ArrayList<Object> stackOrder = new java.util.ArrayList<>();
    private volatile boolean typedStackItemsActive;

    /** Legacy fixtures can insert stack cards directly until typed stack state exists. */
    protected boolean typedStackStateRequiresOwner() {
        return typedStackItemsActive;
    }

    /** Keep legacy extraction and card substitution in the shared order. */
    protected final void removeLegacyStackOrder(Card card) {
        stackOrder.removeIf(item -> item==card);
    }
    @Override
    protected void onLegacyStackCardExtracted(Card card) {
        removeLegacyStackOrder(card);
    }
    protected final void replaceLegacyStackOrder(Card before,Card after) {
        for(int i=0;i<stackOrder.size();i++)
            if(stackOrder.get(i)==before)stackOrder.set(i,after);
    }

    private void validateStackOrder() {
        int cards=0, abilities=0;
        for(Object item:stackOrder) {
            if(item instanceof Card) {
                if(cards>=stack.size() || stack.get(cards)!=item)
                    throw new IllegalStateException("Untracked legacy stack mutation");
                cards++;
            } else {
                if(abilities>=typedAbilityStack.size() || typedAbilityStack.get(abilities)!=item)
                    throw new IllegalStateException("Untracked typed stack mutation");
                abilities++;
            }
        }
        if(cards!=stack.size() || abilities!=typedAbilityStack.size())
            throw new IllegalStateException("Stack lanes and ordering ledger diverged");
    }

    /** Adding an effect restarts the consecutive-pass count and processes its immediate events. */
    public void addToStack(Card c) {
        if (ended) return;
        if(hasActiveRecordedActionTransaction() || hasSuspendedParentOperation())
            throw new IllegalStateException("Stack insertion during staged or suspended parent");
        if(!isMatchThread() && typedStackStateRequiresOwner())
            throw new IllegalStateException("Match owner required for stack insertion");
        java.util.Objects.requireNonNull(c,"stack card");
        // Prepare both storage lanes before publishing the new topmost card.
        // An allocation failure cannot leave the ordering ledger behind the
        // legacy card stack.
        stack.ensureCapacity(stack.size()+1);
        if(typedAbilityStack.isEmpty()) {
            // Direct legacy callers may have changed the card-only lane.
            stackOrder.clear();
            stackOrder.addAll(stack);
        } else {
            validateStackOrder();
        }
        stackOrder.ensureCapacity(stackOrder.size()+1);
        passCount = 0;
        c.zone = Zone.Stack;
        stack.add(0, c);
        stackOrder.add(0,c);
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
        if(hasSuspendedParentOperation())throw new IllegalStateException("Parent operation suspended");
        java.util.Objects.requireNonNull(triggers,"triggers");
        if(triggers.contains(null))throw new IllegalArgumentException("Null typed trigger");
        if(isDispatchingLegacyEvents() || currentlyResolving != null)
            throw new IllegalStateException("Typed placement inside an enclosing event or card");
        if(typedAbilityStack.isEmpty()) {
            stackOrder.clear();
            stackOrder.addAll(stack);
        }
        typedAbilityStack.ensureCapacity(typedAbilityStack.size()+triggers.size());
        stackOrder.ensureCapacity(stackOrder.size()+triggers.size());
        // The first capture is placed first, so the last capture is topmost.
        for(com.visitor.game.events.EventAbilities.CapturedTrigger trigger:triggers)
            { typedAbilityStack.add(0,trigger); stackOrder.add(0,trigger); }
        typedStackItemsActive=!typedAbilityStack.isEmpty();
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
        validateStackOrder();
        if(stackOrder.isEmpty() || stackOrder.get(0)!=typedAbilityStack.get(0))
            throw new IllegalStateException("Typed item is not topmost");
        com.visitor.game.events.EventAbilities.CapturedTrigger next=typedAbilityStack.remove(0);
        stackOrder.remove(0);
        typedStackItemsActive=!typedAbilityStack.isEmpty();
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

    private boolean resolvingTypedTrigger;

    /** Resolve one typed item at an ordinary two-pass priority checkpoint. */
    protected final void resolveTopTypedTriggerAtCheckpoint() {
        if(!isMatchThread() || ended)throw new IllegalStateException("Active match owner required");
        if(typedTriggerExecutor==null)throw new IllegalStateException("No typed trigger executor");
        if(hasActiveRecordedActionTransaction() || currentlyResolving!=null || isDispatchingLegacyEvents())
            throw new IllegalStateException("Typed resolution during enclosing operation");
        if(passCount!=2 || typedAbilityStack.isEmpty())
            throw new IllegalStateException("Typed stack not ready");
        validateStackOrder();
        if(stackOrder.isEmpty() || stackOrder.get(0)!=typedAbilityStack.get(0))
            throw new IllegalStateException("Typed item is not topmost");
        if(resolvingTypedTrigger)
            throw new IllegalStateException("Nested typed trigger resolution");
        com.visitor.game.events.EventAbilities.CapturedTrigger next=typedAbilityStack.get(0);
        // A resolving trigger may legitimately place a newer stack item.
        // Remove only the original capture by identity, preserving new entries
        // and their priority order. An exception retains the capture for retry.
        resolvingTypedTrigger=true;
        try {
            typedTriggerExecutor.accept(next);
            validateStackOrder();
            int typedIndex=-1, orderIndex=-1;
            for(int i=0;i<typedAbilityStack.size();i++)
                if(typedAbilityStack.get(i)==next) {
                    if(typedIndex!=-1)throw new IllegalStateException("Duplicate resolving trigger");
                    typedIndex=i;
                }
            for(int i=0;i<stackOrder.size();i++)
                if(stackOrder.get(i)==next) {
                    if(orderIndex!=-1)throw new IllegalStateException("Duplicate stack ledger trigger");
                    orderIndex=i;
                }
            if(typedIndex<0 || orderIndex<0)
                throw new IllegalStateException("Typed executor consumed its own stack item");
            typedAbilityStack.remove(typedIndex);
            stackOrder.remove(orderIndex);
            typedStackItemsActive=!typedAbilityStack.isEmpty();
            passCount=0;
            activePlayer=turnPlayer;
        } finally {
            resolvingTypedTrigger=false;
        }
    }

    @Override
    protected final boolean hasPendingTypedStackItems() {
        return !typedAbilityStack.isEmpty();
    }

    protected final void assertUnifiedStackOrderInvariant() {
        java.util.Set<Card> seenCards = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (Card card : stack) {
            if (card == null || !seenCards.add(card))
                throw new IllegalStateException("Null or duplicate card on stack");
        }
        if (!typedAbilityStack.isEmpty()) {
            validateStackOrder();
        }
    }

    public final java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger>
            typedAbilityStackSnapshot() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        return java.util.Collections.unmodifiableList(new java.util.ArrayList<>(typedAbilityStack));
    }

    /**
     * Unified priority checkpoint: resolve exactly one topmost card or typed
     * ability after two passes. Any new stack entries wait for a fresh pass
     * cycle. The shared order ledger is authoritative when typed items exist.
     */
    void resolveStack() {
        if(ended)return;
        if(!isMatchThread() && typedStackStateRequiresOwner())
            throw new IllegalStateException("Match owner required for typed stack resolution");
        if(hasActiveRecordedActionTransaction() || hasSuspendedParentOperation()
                || isDispatchingLegacyEvents() || currentlyResolving!=null)
            throw new IllegalStateException("Stack resolution during enclosing operation");
        if(passCount!=2)return;
        if(typedAbilityStack.isEmpty()) {
            // Legacy callers can still mutate the card-only lane directly.
            stackOrder.clear();
            stackOrder.addAll(stack);
        } else {
            validateStackOrder();
        }
        if(stackOrder.isEmpty())return;
        Object top=stackOrder.get(0);
        if(top instanceof com.visitor.game.events.EventAbilities.CapturedTrigger) {
            resolveTopTypedTriggerAtCheckpoint();
            if(!ended) {
                processEvents();
                if(!ended)afterStackItemResolved();
            }
            return;
        }
        if(!(top instanceof Card) || stack.isEmpty() || stack.get(0)!=top)
            throw new IllegalStateException("Unified stack top mismatch");
        Card resolving=stack.remove(0);
        stackOrder.remove(0);
        currentlyResolving=resolving;
        try {
            if(resolving.zone==Zone.Stack)resolving.resolve();
            if(!ended)processEvents();
        } finally {
            currentlyResolving=null;
            if(!ended) {
                passCount=0;
                activePlayer=turnPlayer;
            }
        }
        if(!ended)afterStackItemResolved();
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
