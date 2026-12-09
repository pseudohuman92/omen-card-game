package com.visitor.game.events;

import java.util.Objects;
import java.util.UUID;

/** Proposed mutation values, independent of legacy Event.data and live Card objects. */
public final class TypedAttempts {
    private TypedAttempts() {}

    public static final class MoveCard extends EventAttempt {
        private final UUID cardId;
        private final String fromZone;
        private final String toZone;
        public MoveCard(EventId id, EventId parent, EventCause cause, UUID affected,
                UUID cardId, String fromZone, String toZone) {
            super(id, parent, cause, affected);
            this.cardId = Objects.requireNonNull(cardId, "card");
            this.fromZone = Objects.requireNonNull(fromZone, "from");
            this.toZone = Objects.requireNonNull(toZone, "to");
        }
        public UUID cardId() { return cardId; }
        public String fromZone() { return fromZone; }
        public String toZone() { return toZone; }
    }

    public static final class DealDamage extends EventAttempt {
        private final UUID sourceId;
        private final UUID targetId;
        private final int amount;
        private final boolean combat;
        public DealDamage(EventId id, EventId parent, EventCause cause, UUID affected,
                UUID sourceId, UUID targetId, int amount, boolean combat) {
            super(id, parent, cause, affected);
            this.sourceId = sourceId;
            this.targetId = Objects.requireNonNull(targetId, "target");
            if (amount < 0) throw new IllegalArgumentException("Negative proposed damage");
            this.amount = amount;
            this.combat = combat;
        }
        public UUID sourceId() { return sourceId; }
        public UUID targetId() { return targetId; }
        public int amount() { return amount; }
        public boolean combat() { return combat; }
    }

    public static final class DrawOne extends EventAttempt {
        public DrawOne(EventId id, EventId parent, EventCause cause, UUID playerId) {
            super(id, parent, cause, Objects.requireNonNull(playerId, "player"));
        }
        public UUID playerId() { return affectedPlayer(); }
    }
}
