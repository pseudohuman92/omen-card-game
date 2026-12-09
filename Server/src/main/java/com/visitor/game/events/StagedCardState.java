package com.visitor.game.events;

import com.visitor.game.MatchExecutor;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Immutable, isolated card zone/health representation. This is a transaction
 * model, not a live Card mutation adapter. No callbacks, replay or prompts.
 */
public final class StagedCardState {
    public static final class CardValue {
        public final UUID controller;
        public final String zone;
        public final int health;
        public CardValue(UUID controller, String zone, int health) {
            this.controller=Objects.requireNonNull(controller,"controller");
            this.zone=Objects.requireNonNull(zone,"zone");
            if (health<0) throw new IllegalArgumentException("Negative health");
            this.health=health;
        }
    }
    public static final class Snapshot {
        private final Map<UUID,CardValue> cards;
        public Snapshot(Map<UUID,CardValue> cards) {
            Objects.requireNonNull(cards,"cards");
            if(cards.containsKey(null)||cards.containsValue(null))
                throw new IllegalArgumentException("Null card");
            this.cards=Collections.unmodifiableMap(new LinkedHashMap<>(cards));
        }
        public Map<UUID,CardValue> cards(){return cards;}
    }
    private final MatchExecutor owner;
    private final Snapshot expected;
    private final Map<UUID,CardValue> staged;
    private boolean closed;
    private boolean invalidated;
    public StagedCardState(MatchExecutor owner,Snapshot original) {
        this.owner=Objects.requireNonNull(owner,"owner");
        if(!owner.isOwnerThread())throw new IllegalStateException("Match owner required");
        expected=Objects.requireNonNull(original,"original");
        staged=new LinkedHashMap<>(expected.cards());
    }
    private void open() {
        if(!owner.isOwnerThread())throw new IllegalStateException("Match owner required");
        if(closed)throw new IllegalStateException("Transaction closed");
        if(invalidated)throw new IllegalStateException("Transaction invalidated by failed child");
    }
    public CardValue card(UUID id) {
        open();
        CardValue c=staged.get(Objects.requireNonNull(id,"id"));
        if(c==null)throw new IllegalArgumentException("Unknown card");
        return c;
    }
    public void move(UUID id,String from,String to) {
        open();
        try {
            CardValue c=card(id);
            if(!c.zone.equals(Objects.requireNonNull(from,"from")))
                throw new IllegalArgumentException("Stale source zone");
            if(from.equals(Objects.requireNonNull(to,"to")))
                throw new IllegalArgumentException("No-op zone transition");
            staged.put(id,new CardValue(c.controller,to,c.health));
        } catch(RuntimeException | Error failure) {
            invalidated=true;
            throw failure;
        }
    }
    public void damage(UUID id,int amount) {
        open();
        try {
            CardValue c=card(id);
            if(amount<0||amount>c.health)throw new IllegalArgumentException("Invalid damage");
            staged.put(id,new CardValue(c.controller,c.zone,c.health-amount));
        } catch(RuntimeException | Error failure) {
            invalidated=true;
            throw failure;
        }
    }

    /** Stage only typed attempts supported by this isolated card model.
     * Unknown attempts fail closed rather than invoking legacy Game mutations. */
    public void apply(EventAttempt attempt) {
        open();
        try {
            Objects.requireNonNull(attempt,"attempt");
            if(attempt instanceof TypedAttempts.MoveCard) {
                TypedAttempts.MoveCard move=(TypedAttempts.MoveCard)attempt;
                CardValue value=card(move.cardId());
                if(!value.controller.equals(move.affectedPlayer()))
                    throw new IllegalArgumentException("Controller mismatch");
                move(move.cardId(),move.fromZone(),move.toZone());
            } else if(attempt instanceof TypedAttempts.DealDamage) {
                TypedAttempts.DealDamage damage=(TypedAttempts.DealDamage)attempt;
                damage(damage.targetId(),damage.amount());
            } else {
                throw new IllegalArgumentException("Unsupported typed card attempt");
            }
        } catch(RuntimeException | Error failure) {
            // A caller catching a later-child failure must not publish earlier
            // staged siblings. Keep abort available for deterministic cleanup.
            invalidated=true;
            throw failure;
        }
    }

    public Snapshot preview(){open();return new Snapshot(staged);}
    public void abort(){
        if(!owner.isOwnerThread())throw new IllegalStateException("Match owner required");
        if(closed)throw new IllegalStateException("Transaction closed");
        closed=true;staged.clear();
    }
    public Snapshot publish(AtomicReference<Snapshot> root,java.util.function.Consumer<Snapshot> validate) {
        open();
        Objects.requireNonNull(root,"root");Objects.requireNonNull(validate,"validate");
        Snapshot next=new Snapshot(staged);
        closed=true;
        try {validate.accept(next);}catch(RuntimeException|Error e){staged.clear();throw e;}
        if(!root.compareAndSet(expected,next)){
            staged.clear();throw new IllegalStateException("Stale card-state root");
        }
        return next;
    }
}
