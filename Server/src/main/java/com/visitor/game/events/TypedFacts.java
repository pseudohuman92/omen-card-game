package com.visitor.game.events;

import java.util.Objects;
import java.util.UUID;

/** Committed facts contain final outcomes, never proposed amounts or mutable cards. */
public final class TypedFacts {
    private TypedFacts() {}
    public static final class CardMoved extends EventFact {
        private final UUID cardId;
        private final String fromZone;
        private final String toZone;
        private final SourceSnapshot before;
        public CardMoved(EventId id, EventCause cause, long sequence, UUID cardId,
                String fromZone, String toZone, SourceSnapshot before) {
            super(id, cause, sequence);
            this.cardId = Objects.requireNonNull(cardId, "card");
            this.fromZone = Objects.requireNonNull(fromZone, "from");
            this.toZone = Objects.requireNonNull(toZone, "to");
            this.before = Objects.requireNonNull(before, "before");
        }
        public UUID cardId() { return cardId; }
        public String fromZone() { return fromZone; }
        public String toZone() { return toZone; }
        public SourceSnapshot before() { return before; }
    }
    public static final class DamageDealt extends EventFact {
        private final UUID targetId;
        private final int actualAmount;
        private final boolean combat;
        private final SourceSnapshot sourceAtOccurrence;
        public DamageDealt(EventId id, EventCause cause, long sequence, UUID targetId,
                int actualAmount, boolean combat) {
            this(id,cause,sequence,targetId,actualAmount,combat,null);
        }
        public DamageDealt(EventId id, EventCause cause, long sequence, UUID targetId,
                int actualAmount, boolean combat, SourceSnapshot sourceAtOccurrence) {
            super(id, cause, sequence);
            this.targetId = Objects.requireNonNull(targetId, "target");
            if (actualAmount <= 0) throw new IllegalArgumentException("No actual damage fact for zero damage");
            if(sourceAtOccurrence!=null && cause.sourceCardId()!=null
                    && !sourceAtOccurrence.cardId().equals(cause.sourceCardId()))
                throw new IllegalArgumentException("Damage source attribution mismatch");
            this.actualAmount = actualAmount;
            this.combat = combat;
            this.sourceAtOccurrence=sourceAtOccurrence;
        }
        public UUID targetId() { return targetId; }
        public int actualAmount() { return actualAmount; }
        public boolean combat() { return combat; }
        public SourceSnapshot sourceAtOccurrence() { return sourceAtOccurrence; }
    }
    /** Actual battlefield departure, never a proposed or prevented death. */
    public static final class CardDied extends EventFact {
        private final UUID cardId;
        private final SourceSnapshot before;
        private final UUID combatKillerId;
        public CardDied(EventId id,EventCause cause,long sequence,UUID cardId,
                SourceSnapshot before,UUID combatKillerId) {
            super(id,cause,sequence);
            this.cardId=Objects.requireNonNull(cardId,"card");
            this.before=Objects.requireNonNull(before,"before");
            if(!cardId.equals(before.cardId()) || !"Play".equals(before.zone()))
                throw new IllegalArgumentException("Death must reference pre-exit battlefield incarnation");
            this.combatKillerId=combatKillerId;
        }
        public UUID cardId(){return cardId;}
        public SourceSnapshot before(){return before;}
        public UUID combatKillerId(){return combatKillerId;}
    }

    public static final class CardDrawn extends EventFact {
        private final UUID playerId;
        private final UUID cardId;
        public CardDrawn(EventId id, EventCause cause, long sequence, UUID playerId, UUID cardId) {
            super(id, cause, sequence);
            this.playerId = Objects.requireNonNull(playerId, "player");
            this.cardId = Objects.requireNonNull(cardId, "card");
        }
        public UUID playerId() { return playerId; }
        public UUID cardId() { return cardId; }
    }
}
