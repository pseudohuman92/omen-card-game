package com.visitor.game.events;

import com.visitor.card.Card;
import com.visitor.game.TransformCatalog;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types.Knowledge;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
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
        private final boolean mayKill;
        private final boolean shieldedBefore;
        private final SourceSnapshot sourceAtOccurrence;
        private final UUID targetControllerId;
        private final boolean targetIsUnit;

        public DamageDealt(EventId id, EventCause cause, long sequence, UUID targetId,
                int actualAmount, boolean combat) {
            this(id, cause, sequence, targetId, actualAmount, combat, true, false, null, null, false);
        }

        public DamageDealt(EventId id, EventCause cause, long sequence, UUID targetId,
                int actualAmount, boolean combat, SourceSnapshot sourceAtOccurrence) {
            this(id, cause, sequence, targetId, actualAmount, combat, true, false, sourceAtOccurrence, null, false);
        }

        public DamageDealt(EventId id, EventCause cause, long sequence, UUID targetId,
                int actualAmount, boolean combat, boolean mayKill, boolean shieldedBefore,
                SourceSnapshot sourceAtOccurrence, UUID targetControllerId, boolean targetIsUnit) {
            super(id, cause, sequence);
            this.targetId = Objects.requireNonNull(targetId, "target");
            if (actualAmount <= 0) throw new IllegalArgumentException("No actual damage fact for zero damage");
            if (sourceAtOccurrence != null && cause.sourceCardId() != null
                    && !sourceAtOccurrence.cardId().equals(cause.sourceCardId()))
                throw new IllegalArgumentException("Damage source attribution mismatch");
            this.actualAmount = actualAmount;
            this.combat = combat;
            this.mayKill = mayKill;
            this.shieldedBefore = shieldedBefore;
            this.sourceAtOccurrence = sourceAtOccurrence;
            this.targetControllerId = targetControllerId;
            this.targetIsUnit = targetIsUnit;
        }

        public UUID targetId() { return targetId; }
        public int actualAmount() { return actualAmount; }
        public boolean combat() { return combat; }
        public boolean mayKill() { return mayKill; }
        public boolean shieldedBefore() { return shieldedBefore; }
        public SourceSnapshot sourceAtOccurrence() { return sourceAtOccurrence; }
        public UUID sourceCardId() { return cause().sourceCardId(); }
        public UUID sourceControllerId() {
            return sourceAtOccurrence != null ? sourceAtOccurrence.controllerId() : null;
        }
        public UUID targetControllerId() { return targetControllerId; }
        public boolean targetIsUnit() { return targetIsUnit; }
    }

    /** Actual battlefield departure, never a proposed or prevented death. */
    public static final class CardDied extends EventFact {
        private final UUID cardId;
        private final SourceSnapshot before;
        private final UUID combatKillerId;
        private final Set<Card.Keyword> combatKeywordsAtDeath;
        private final Set<Card.CardType> cardTypesAtDeath;

        public CardDied(EventId id, EventCause cause, long sequence, UUID cardId,
                SourceSnapshot before, UUID combatKillerId) {
            this(id, cause, sequence, cardId, before, combatKillerId,
                    Collections.emptySet(), Collections.emptySet());
        }

        public CardDied(EventId id, EventCause cause, long sequence, UUID cardId,
                SourceSnapshot before, UUID combatKillerId,
                Set<Card.Keyword> combatKeywordsAtDeath, Set<Card.CardType> cardTypesAtDeath) {
            super(id, cause, sequence);
            this.cardId = Objects.requireNonNull(cardId, "card");
            this.before = Objects.requireNonNull(before, "before");
            if (!cardId.equals(before.cardId()) || !"Play".equals(before.zone()))
                throw new IllegalArgumentException("Death must reference pre-exit battlefield incarnation");
            this.combatKillerId = combatKillerId;
            this.combatKeywordsAtDeath = combatKeywordsAtDeath == null || combatKeywordsAtDeath.isEmpty()
                    ? Collections.emptySet()
                    : Collections.unmodifiableSet(EnumSet.copyOf(combatKeywordsAtDeath));
            this.cardTypesAtDeath = cardTypesAtDeath == null || cardTypesAtDeath.isEmpty()
                    ? Collections.emptySet()
                    : Collections.unmodifiableSet(EnumSet.copyOf(cardTypesAtDeath));
        }

        public UUID cardId() { return cardId; }
        public SourceSnapshot before() { return before; }
        public UUID combatKillerId() { return combatKillerId; }
        public boolean hadCombatAbility(Card.Keyword ability) {
            return ability != null && combatKeywordsAtDeath.contains(ability);
        }
        public boolean hadCardType(Card.CardType type) {
            return type != null && cardTypesAtDeath.contains(type);
        }
        public boolean wasUnit() { return hadCardType(Card.CardType.Unit); }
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

    public static final class TurnStarted extends EventFact {
        private final UUID turnPlayerId;
        public TurnStarted(EventId id, EventCause cause, long sequence, UUID turnPlayerId) {
            super(id, cause, sequence);
            this.turnPlayerId = Objects.requireNonNull(turnPlayerId, "turnPlayerId");
        }
        public UUID turnPlayerId() { return turnPlayerId; }
        public boolean isPlayersTurn(UUID playerId) { return turnPlayerId.equals(playerId); }
    }

    public static final class TurnEnded extends EventFact {
        private final UUID turnPlayerId;
        public TurnEnded(EventId id, EventCause cause, long sequence, UUID turnPlayerId) {
            super(id, cause, sequence);
            this.turnPlayerId = Objects.requireNonNull(turnPlayerId, "turnPlayerId");
        }
        public UUID turnPlayerId() { return turnPlayerId; }
        public boolean isPlayersTurn(UUID playerId) { return turnPlayerId.equals(playerId); }
    }

    public static final class CardsDiscarded extends EventFact {
        private final UUID playerId;
        private final List<UUID> discardedCardIds;
        public CardsDiscarded(EventId id, EventCause cause, long sequence, UUID playerId, List<UUID> discardedCardIds) {
            super(id, cause, sequence);
            this.playerId = Objects.requireNonNull(playerId, "playerId");
            this.discardedCardIds = Collections.unmodifiableList(new ArrayList<>(
                    Objects.requireNonNull(discardedCardIds, "discardedCardIds")));
        }
        public UUID playerId() { return playerId; }
        public List<UUID> discardedCardIds() { return discardedCardIds; }
    }

    public static final class CardStudied extends EventFact {
        private final UUID studyingPlayerId;
        private final UUID studiedCardId;
        public CardStudied(EventId id, EventCause cause, long sequence, UUID studyingPlayerId, UUID studiedCardId) {
            super(id, cause, sequence);
            this.studyingPlayerId = Objects.requireNonNull(studyingPlayerId, "studyingPlayerId");
            this.studiedCardId = Objects.requireNonNull(studiedCardId, "studiedCardId");
        }
        public UUID studyingPlayerId() { return studyingPlayerId; }
        public UUID studiedCardId() { return studiedCardId; }
    }

    public static final class KnowledgeGained extends EventFact {
        private final UUID playerId;
        private final CounterMap<Knowledge> gained;
        private final boolean fromStudy;
        private final UUID sourceId;
        public KnowledgeGained(EventId id, EventCause cause, long sequence, UUID playerId,
                CounterMap<Knowledge> gained, boolean fromStudy, UUID sourceId) {
            super(id, cause, sequence);
            this.playerId = Objects.requireNonNull(playerId, "playerId");
            CounterMap<Knowledge> copy = new CounterMap<>();
            if (gained != null) copy.merge(gained);
            this.gained = copy;
            this.fromStudy = fromStudy;
            this.sourceId = sourceId;
        }
        public UUID playerId() { return playerId; }
        public int getGainedKnowledge(Knowledge color) {
            return color == null ? 0 : gained.getOrDefault(color, 0);
        }
        public int totalGained() {
            int total = 0;
            for (Integer v : gained.values()) if (v != null && v > 0) total += v;
            return total;
        }
        public CounterMap<Knowledge> gainedSnapshot() {
            CounterMap<Knowledge> copy = new CounterMap<>();
            copy.merge(gained);
            return copy;
        }
        public boolean isStudyKnowledgeGain() { return fromStudy; }
        public UUID sourceId() { return sourceId; }
    }

    public static final class CardSacrificed extends EventFact {
        private final UUID cardId;
        private final SourceSnapshot before;
        private final boolean wasUnit;
        public CardSacrificed(EventId id, EventCause cause, long sequence, UUID cardId,
                SourceSnapshot before, boolean wasUnit) {
            super(id, cause, sequence);
            this.cardId = Objects.requireNonNull(cardId, "cardId");
            this.before = Objects.requireNonNull(before, "before");
            this.wasUnit = wasUnit;
        }
        public UUID cardId() { return cardId; }
        public SourceSnapshot before() { return before; }
        public boolean wasUnit() { return wasUnit; }
    }

    public static final class ForecastCompleted extends EventFact {
        private final UUID playerId;
        private final int inspectedCount;
        private final int bottomCount;
        public ForecastCompleted(EventId id, EventCause cause, long sequence, UUID playerId,
                int inspectedCount, int bottomCount) {
            super(id, cause, sequence);
            if (playerId == null || inspectedCount <= 0 || bottomCount < 0 || bottomCount > inspectedCount)
                throw new IllegalArgumentException("Invalid Forecast completion counts");
            this.playerId = playerId;
            this.inspectedCount = inspectedCount;
            this.bottomCount = bottomCount;
        }
        public UUID playerId() { return playerId; }
        public int inspectedCount() { return inspectedCount; }
        public int bottomCount() { return bottomCount; }
    }

    public static final class DebtIncurred extends EventFact {
        private final UUID playerId;
        private final int amount;
        public DebtIncurred(EventId id, EventCause cause, long sequence, UUID playerId, int amount) {
            super(id, cause, sequence);
            if (playerId == null || amount <= 0)
                throw new IllegalArgumentException("Invalid Debt incurrence");
            this.playerId = playerId;
            this.amount = amount;
        }
        public UUID playerId() { return playerId; }
        public int amount() { return amount; }
    }

    public static final class DebtRepaid extends EventFact {
        private final UUID playerId;
        private final int amount;
        public DebtRepaid(EventId id, EventCause cause, long sequence, UUID playerId, int amount) {
            super(id, cause, sequence);
            if (playerId == null || amount <= 0)
                throw new IllegalArgumentException("Invalid Debt repayment");
            this.playerId = playerId;
            this.amount = amount;
        }
        public UUID playerId() { return playerId; }
        public int amount() { return amount; }
    }

    public static final class CardTransformed extends EventFact {
        private final UUID cardId;
        private final SourceSnapshot before;
        private final String sourceDefinitionId;
        private final String destinationDefinitionId;
        public CardTransformed(EventId id, EventCause cause, long sequence, UUID cardId,
                SourceSnapshot before, String sourceDefinitionId, String destinationDefinitionId) {
            super(id, cause, sequence);
            if (cardId == null || before == null || sourceDefinitionId == null || destinationDefinitionId == null
                    || !sourceDefinitionId.startsWith("base.") || !destinationDefinitionId.startsWith("base.")
                    || !destinationDefinitionId.equals(TransformCatalog.destinationFor(sourceDefinitionId)))
                throw new IllegalArgumentException("Invalid Transform fact");
            this.cardId = cardId;
            this.before = before;
            this.sourceDefinitionId = sourceDefinitionId;
            this.destinationDefinitionId = destinationDefinitionId;
        }
        public UUID cardId() { return cardId; }
        public SourceSnapshot before() { return before; }
        public String sourceDefinitionId() { return sourceDefinitionId; }
        public String destinationDefinitionId() { return destinationDefinitionId; }
    }

    public static final class CardMobilized extends EventFact {
        private final UUID sourceId;
        private final UUID targetCardId;
        private final UUID targetControllerId;
        public CardMobilized(EventId id, EventCause cause, long sequence, UUID sourceId,
                UUID targetCardId, UUID targetControllerId) {
            super(id, cause, sequence);
            this.sourceId = sourceId;
            this.targetCardId = Objects.requireNonNull(targetCardId, "targetCardId");
            this.targetControllerId = Objects.requireNonNull(targetControllerId, "targetControllerId");
        }
        public UUID sourceId() { return sourceId; }
        public UUID targetCardId() { return targetCardId; }
        public UUID targetControllerId() { return targetControllerId; }
    }

    public static final class PermanentAttackGained extends EventFact {
        private final UUID targetCardId;
        private final UUID targetControllerId;
        private final int amount;
        public PermanentAttackGained(EventId id, EventCause cause, long sequence, UUID targetCardId,
                UUID targetControllerId, int amount) {
            super(id, cause, sequence);
            if (targetCardId == null || targetControllerId == null || amount <= 0)
                throw new IllegalArgumentException("Invalid Attack gain");
            this.targetCardId = targetCardId;
            this.targetControllerId = targetControllerId;
            this.amount = amount;
        }
        public UUID targetCardId() { return targetCardId; }
        public UUID targetControllerId() { return targetControllerId; }
        public int amount() { return amount; }
    }

    public static final class ActionUnitKilled extends EventFact {
        private final UUID sourceCardId;
        private final UUID sourceControllerId;
        private final UUID targetCardId;
        private final UUID targetControllerId;
        public ActionUnitKilled(EventId id, EventCause cause, long sequence,
                UUID sourceCardId, UUID sourceControllerId, UUID targetCardId, UUID targetControllerId) {
            super(id, cause, sequence);
            this.sourceCardId = Objects.requireNonNull(sourceCardId, "sourceCardId");
            this.sourceControllerId = Objects.requireNonNull(sourceControllerId, "sourceControllerId");
            this.targetCardId = Objects.requireNonNull(targetCardId, "targetCardId");
            this.targetControllerId = Objects.requireNonNull(targetControllerId, "targetControllerId");
        }
        public UUID sourceCardId() { return sourceCardId; }
        public UUID sourceControllerId() { return sourceControllerId; }
        public UUID targetCardId() { return targetCardId; }
        public UUID targetControllerId() { return targetControllerId; }
    }

    public static final class CardPlayed extends EventFact {
        private final UUID cardId;
        private final UUID controllerId;
        private final int essencePaid;
        public CardPlayed(EventId id, EventCause cause, long sequence, UUID cardId,
                UUID controllerId, int essencePaid) {
            super(id, cause, sequence);
            if (cardId == null || controllerId == null || essencePaid < 0)
                throw new IllegalArgumentException("Invalid accepted play payment");
            this.cardId = cardId;
            this.controllerId = controllerId;
            this.essencePaid = essencePaid;
        }
        public UUID cardId() { return cardId; }
        public UUID controllerId() { return controllerId; }
        public int essencePaid() { return essencePaid; }
    }

    public static final class CardEnteredPlay extends EventFact {
        private final UUID cardId;
        private final UUID controllerId;
        public CardEnteredPlay(EventId id, EventCause cause, long sequence, UUID cardId, UUID controllerId) {
            super(id, cause, sequence);
            this.cardId = Objects.requireNonNull(cardId, "cardId");
            this.controllerId = Objects.requireNonNull(controllerId, "controllerId");
        }
        public UUID cardId() { return cardId; }
        public UUID controllerId() { return controllerId; }
    }

    public static final class AttackersDeclared extends EventFact {
        private final List<UUID> attackerIds;
        public AttackersDeclared(EventId id, EventCause cause, long sequence, List<UUID> attackerIds) {
            super(id, cause, sequence);
            this.attackerIds = Collections.unmodifiableList(new ArrayList<>(
                    Objects.requireNonNull(attackerIds, "attackerIds")));
        }
        public List<UUID> attackerIds() { return attackerIds; }
    }

    public static final class HealthDamageSurvived extends EventFact {
        private final UUID cardId;
        private final UUID controllerId;
        private final int amount;
        public HealthDamageSurvived(EventId id, EventCause cause, long sequence, UUID cardId,
                UUID controllerId, int amount) {
            super(id, cause, sequence);
            this.cardId = Objects.requireNonNull(cardId, "cardId");
            this.controllerId = Objects.requireNonNull(controllerId, "controllerId");
            this.amount = amount;
        }
        public UUID cardId() { return cardId; }
        public UUID controllerId() { return controllerId; }
        public int amount() { return amount; }
    }

    public static final class HealthHealed extends EventFact {
        private final UUID cardId;
        private final UUID controllerId;
        private final int amount;
        public HealthHealed(EventId id, EventCause cause, long sequence, UUID cardId,
                UUID controllerId, int amount) {
            super(id, cause, sequence);
            this.cardId = Objects.requireNonNull(cardId, "cardId");
            this.controllerId = Objects.requireNonNull(controllerId, "controllerId");
            this.amount = amount;
        }
        public UUID cardId() { return cardId; }
        public UUID controllerId() { return controllerId; }
        public int amount() { return amount; }
    }

    public static final class ShieldDamageAbsorbed extends EventFact {
        private final UUID cardId;
        private final UUID controllerId;
        private final int amount;
        public ShieldDamageAbsorbed(EventId id, EventCause cause, long sequence, UUID cardId,
                UUID controllerId, int amount) {
            super(id, cause, sequence);
            this.cardId = Objects.requireNonNull(cardId, "cardId");
            this.controllerId = Objects.requireNonNull(controllerId, "controllerId");
            this.amount = amount;
        }
        public UUID cardId() { return cardId; }
        public UUID controllerId() { return controllerId; }
        public int amount() { return amount; }
    }

    public static final class BlockerCombatSurvived extends EventFact {
        private final UUID cardId;
        private final UUID controllerId;
        public BlockerCombatSurvived(EventId id, EventCause cause, long sequence, UUID cardId, UUID controllerId) {
            super(id, cause, sequence);
            this.cardId = Objects.requireNonNull(cardId, "cardId");
            this.controllerId = Objects.requireNonNull(controllerId, "controllerId");
        }
        public UUID cardId() { return cardId; }
        public UUID controllerId() { return controllerId; }
    }
}
