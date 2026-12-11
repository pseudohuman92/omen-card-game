package com.visitor.game.events;

import com.visitor.game.Event;
import com.visitor.game.parts.Base.Zone;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types.Knowledge;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Full declarative staged match state over an isolated rules view.
 * Evaluates ordered active/inactive zone moves, damage packets, player resource
 * deltas, facts, triggers, legacy events, outbound messages, recorder entries,
 * and terminal claims without mutating live Game/Card objects. Any invalid child
 * invalidates the entire parent plan so zero partial state can be committed.
 */
public final class StagedGamePlan implements EventAbilities.RulesView {

    public static final class CardState {
        public final UUID cardId;
        public UUID controllerId;
        public Zone zone;
        public long battlefieldGeneration;
        public final boolean unit;

        public CardState(UUID cardId, UUID controllerId, Zone zone,
                long battlefieldGeneration, boolean unit) {
            this.cardId = Objects.requireNonNull(cardId, "cardId");
            this.controllerId = Objects.requireNonNull(controllerId, "controllerId");
            this.zone = Objects.requireNonNull(zone, "zone");
            this.battlefieldGeneration = battlefieldGeneration;
            this.unit = unit;
        }

        SourceSnapshot toSnapshot() {
            return new SourceSnapshot(cardId, controllerId, zone.name(), battlefieldGeneration);
        }
    }

    public static final class PlayerResourceState {
        public final UUID playerId;
        public int health;
        public int energy;
        public int turnlyEnergy;
        public int maxEnergy;
        public int debt;
        public final EnumMap<Knowledge, Integer> knowledge;

        public PlayerResourceState(UUID playerId, int health, int energy, int turnlyEnergy,
                int maxEnergy, int debt, Map<Knowledge, Integer> knowledge) {
            this.playerId = Objects.requireNonNull(playerId, "playerId");
            this.health = health;
            this.energy = energy;
            this.turnlyEnergy = turnlyEnergy;
            this.maxEnergy = maxEnergy;
            this.debt = debt;
            this.knowledge = new EnumMap<>(Knowledge.class);
            if (knowledge != null) {
                for (Map.Entry<Knowledge, Integer> e : knowledge.entrySet()) {
                    if (e.getKey() != null && e.getValue() != null && e.getValue() > 0)
                        this.knowledge.put(e.getKey(), e.getValue());
                }
            }
        }
    }

    public static final class ZoneMoveOp {
        public final UUID cardId;
        public final UUID fromController;
        public final UUID toController;
        public final Zone fromZone;
        public final Zone toZone;
        public final boolean toTopOfDeck;
        public final EventCause cause;
        public final UUID combatKillerId;
        public final SourceSnapshot preMoveSnapshot;
        public final boolean leftPlay;
        public final boolean enteredPlay;
        public final boolean controllerChangedInPlay;
        public final boolean death;
        public final boolean sacrifice;

        private ZoneMoveOp(UUID cardId, UUID fromController, UUID toController,
                Zone fromZone, Zone toZone, boolean toTopOfDeck, EventCause cause,
                UUID combatKillerId, SourceSnapshot preMoveSnapshot,
                boolean leftPlay, boolean enteredPlay, boolean controllerChangedInPlay,
                boolean death, boolean sacrifice) {
            this.cardId = cardId;
            this.fromController = fromController;
            this.toController = toController;
            this.fromZone = fromZone;
            this.toZone = toZone;
            this.toTopOfDeck = toTopOfDeck;
            this.cause = cause;
            this.combatKillerId = combatKillerId;
            this.preMoveSnapshot = preMoveSnapshot;
            this.leftPlay = leftPlay;
            this.enteredPlay = enteredPlay;
            this.controllerChangedInPlay = controllerChangedInPlay;
            this.death = death;
            this.sacrifice = sacrifice;
        }
    }

    public enum ResourceKind {
        HEALTH_DELTA, ENERGY_DELTA, TURNLY_ENERGY_DELTA, MAX_ENERGY_DELTA, DEBT_DELTA, KNOWLEDGE_ADD
    }

    public static final class ResourceOp {
        public final UUID playerId;
        public final ResourceKind kind;
        public final int amount;
        public final Knowledge knowledgeColor;

        private ResourceOp(UUID playerId, ResourceKind kind, int amount, Knowledge knowledgeColor) {
            this.playerId = playerId;
            this.kind = kind;
            this.amount = amount;
            this.knowledgeColor = knowledgeColor;
        }
    }

    public static final class OutboundMessage {
        public final UUID playerId;
        public final ServerGameMessage message;

        public OutboundMessage(UUID playerId, ServerGameMessage message) {
            this.playerId = Objects.requireNonNull(playerId, "playerId");
            this.message = Objects.requireNonNull(message, "message");
        }
    }

    public static final class TerminalClaim {
        public final UUID playerId;
        public final boolean win;
        public final String reason;

        public TerminalClaim(UUID playerId, boolean win, String reason) {
            this.playerId = Objects.requireNonNull(playerId, "playerId");
            this.win = win;
            this.reason = Objects.requireNonNull(reason, "reason");
        }
    }

    public static final class CommitLog {
        public final List<ZoneMoveOp> zoneMoves;
        public final StagedDamagePlan.Result damageResult;
        public final List<ResourceOp> resourceOps;
        public final List<EventFact> facts;
        public final List<EventAbilities.CapturedTrigger> capturedTriggers;
        public final List<Event> legacyEvents;
        public final List<OutboundMessage> outboundMessages;
        public final List<String> recorderEntries;
        public final List<TerminalClaim> terminalClaims;

        private CommitLog(List<ZoneMoveOp> zoneMoves, StagedDamagePlan.Result damageResult,
                List<ResourceOp> resourceOps, List<EventFact> facts,
                List<EventAbilities.CapturedTrigger> capturedTriggers,
                List<Event> legacyEvents, List<OutboundMessage> outboundMessages,
                List<String> recorderEntries, List<TerminalClaim> terminalClaims) {
            this.zoneMoves = Collections.unmodifiableList(new ArrayList<>(zoneMoves));
            this.damageResult = damageResult;
            this.resourceOps = Collections.unmodifiableList(new ArrayList<>(resourceOps));
            this.facts = Collections.unmodifiableList(new ArrayList<>(facts));
            this.capturedTriggers = Collections.unmodifiableList(new ArrayList<>(capturedTriggers));
            this.legacyEvents = Collections.unmodifiableList(new ArrayList<>(legacyEvents));
            this.outboundMessages = Collections.unmodifiableList(new ArrayList<>(outboundMessages));
            this.recorderEntries = Collections.unmodifiableList(new ArrayList<>(recorderEntries));
            this.terminalClaims = Collections.unmodifiableList(new ArrayList<>(terminalClaims));
        }
    }

    private final Map<UUID, CardState> cards = new LinkedHashMap<>();
    private final Map<UUID, EnumMap<Zone, List<UUID>>> playerZones = new LinkedHashMap<>();
    private final List<UUID> stackZone = new ArrayList<>();
    private final Map<UUID, PlayerResourceState> resources = new LinkedHashMap<>();
    private final StagedDamagePlan damagePlan;

    private final List<ZoneMoveOp> zoneMoves = new ArrayList<>();
    private final List<ResourceOp> resourceOps = new ArrayList<>();
    private final List<EventFact> facts = new ArrayList<>();
    private final List<EventAbilities.CapturedTrigger> capturedTriggers = new ArrayList<>();
    private final List<Event> legacyEvents = new ArrayList<>();
    private final List<OutboundMessage> outboundMessages = new ArrayList<>();
    private final List<String> recorderEntries = new ArrayList<>();
    private final List<TerminalClaim> terminalClaims = new ArrayList<>();

    private long nextFactSequence;
    private boolean sealed;
    private boolean invalidated;

    public StagedGamePlan(
            Map<UUID, CardState> initialCards,
            Map<UUID, Map<Zone, List<UUID>>> initialPlayerZones,
            List<UUID> initialStack,
            Map<UUID, PlayerResourceState> initialResources,
            StagedDamagePlan damagePlan) {
        Objects.requireNonNull(initialCards, "initialCards");
        Objects.requireNonNull(initialPlayerZones, "initialPlayerZones");
        Objects.requireNonNull(initialStack, "initialStack");
        Objects.requireNonNull(initialResources, "initialResources");
        this.damagePlan = Objects.requireNonNull(damagePlan, "damagePlan");

        for (Map.Entry<UUID, CardState> e : initialCards.entrySet()) {
            CardState s = Objects.requireNonNull(e.getValue(), "cardState");
            cards.put(e.getKey(), new CardState(s.cardId, s.controllerId, s.zone,
                    s.battlefieldGeneration, s.unit));
        }
        for (Map.Entry<UUID, Map<Zone, List<UUID>>> p : initialPlayerZones.entrySet()) {
            EnumMap<Zone, List<UUID>> zm = new EnumMap<>(Zone.class);
            for (Zone z : new Zone[]{Zone.Deck, Zone.Hand, Zone.Play, Zone.Discard_Pile}) {
                List<UUID> list = p.getValue().get(z);
                zm.put(z, new ArrayList<>(list == null ? Collections.<UUID>emptyList() : list));
            }
            playerZones.put(p.getKey(), zm);
        }
        stackZone.addAll(initialStack);
        for (Map.Entry<UUID, PlayerResourceState> e : initialResources.entrySet()) {
            PlayerResourceState r = Objects.requireNonNull(e.getValue(), "resourceState");
            resources.put(e.getKey(), new PlayerResourceState(r.playerId, r.health, r.energy,
                    r.turnlyEnergy, r.maxEnergy, r.debt, r.knowledge));
        }
    }

    @Override
    public SourceSnapshot source(UUID cardId) {
        CardState state = cards.get(cardId);
        return state == null ? null : state.toSnapshot();
    }

    public Zone zoneOf(UUID cardId) {
        CardState state = cards.get(cardId);
        return state == null ? null : state.zone;
    }

    public List<UUID> zoneCards(UUID playerId, Zone zone) {
        if (zone == Zone.Stack) return Collections.unmodifiableList(new ArrayList<>(stackZone));
        EnumMap<Zone, List<UUID>> zm = playerZones.get(playerId);
        if (zm == null || !zm.containsKey(zone)) return Collections.emptyList();
        return Collections.unmodifiableList(new ArrayList<>(zm.get(zone)));
    }

    public PlayerResourceState playerResources(UUID playerId) {
        return resources.get(playerId);
    }

    private void requireOpen() {
        if (sealed) throw new IllegalStateException("StagedGamePlan already sealed");
        if (invalidated) throw new IllegalStateException("StagedGamePlan invalidated by failed child");
    }

    public ZoneMoveOp stageMoveCard(UUID cardId, UUID toController, Zone toZone, boolean toTopOfDeck,
            EventCause cause, UUID combatKillerId, boolean sacrifice) {
        requireOpen();
        try {
            if (cardId == null || toZone == null || cause == null)
                throw new IllegalArgumentException("Null move arguments");
            CardState state = cards.get(cardId);
            if (state == null)
                throw new IllegalArgumentException("Unknown staged card: " + cardId);
            if (toZone != Zone.None && toZone != Zone.Stack && !playerZones.containsKey(toController))
                throw new IllegalArgumentException("Unknown destination controller: " + toController);

            UUID fromController = state.controllerId;
            Zone fromZone = state.zone;
            SourceSnapshot preMove = state.toSnapshot();

            // Remove from current container
            if (fromZone == Zone.Stack) {
                if (!stackZone.remove(cardId))
                    throw new IllegalStateException("Card missing from staged Stack: " + cardId);
            } else if (fromZone != Zone.None) {
                EnumMap<Zone, List<UUID>> fromMap = playerZones.get(fromController);
                if (fromMap == null || !fromMap.get(fromZone).remove(cardId))
                    throw new IllegalStateException("Card missing from staged " + fromZone + ": " + cardId);
            }

            // Insert into destination container
            if (toZone == Zone.Stack) {
                stackZone.add(0, cardId);
            } else if (toZone != Zone.None) {
                List<UUID> dest = playerZones.get(toController).get(toZone);
                if (toZone == Zone.Deck && toTopOfDeck) dest.add(0, cardId);
                else dest.add(cardId);
            }

            boolean leftPlay = fromZone == Zone.Play && toZone != Zone.Play;
            boolean enteredPlay = fromZone != Zone.Play && toZone == Zone.Play;
            boolean controllerChangedInPlay = fromZone == Zone.Play && toZone == Zone.Play
                    && !fromController.equals(toController);
            // Death is strictly derived from an actual Play -> Discard_Pile move.
            // Redirected moves (e.g. Play -> None / Hand / Deck) emit NO CardDied fact.
            boolean death = fromZone == Zone.Play && toZone == Zone.Discard_Pile;

            state.controllerId = toController != null ? toController : fromController;
            state.zone = toZone;
            if (enteredPlay) state.battlefieldGeneration++;

            ZoneMoveOp op = new ZoneMoveOp(cardId, fromController, state.controllerId,
                    fromZone, toZone, toTopOfDeck, cause, combatKillerId, preMove,
                    leftPlay, enteredPlay, controllerChangedInPlay, death, sacrifice && death);
            zoneMoves.add(op);

            // Emit typed facts only for real zone transitions (not same-zone Deck reorder).
            if (fromZone != toZone || !fromController.equals(state.controllerId)) {
                if (fromZone == Zone.Deck && toZone == Zone.Hand && fromController.equals(state.controllerId)) {
                    facts.add(new TypedFacts.CardDrawn(EventId.fresh(), cause, nextFactSequence++,
                            state.controllerId, cardId));
                } else {
                    facts.add(new TypedFacts.CardMoved(EventId.fresh(), cause, nextFactSequence++,
                            cardId, fromZone.name(), toZone.name(), preMove));
                }
                if (death) {
                    facts.add(new TypedFacts.CardDied(EventId.fresh(), cause, nextFactSequence++,
                            cardId, preMove, combatKillerId));
                }
            }
            return op;
        } catch (RuntimeException | Error failure) {
            invalidated = true;
            throw failure;
        }
    }

    public void stageDamage(UUID sourceId, UUID targetId, int amount, boolean combat, boolean mayKill) {
        requireOpen();
        try {
            int beforePackets = 0;
            damagePlan.stageDamage(sourceId, targetId, amount, combat, mayKill);
            // Resource/fact derivation happens when seal() inspects the damage plan result
            // so Trample spillover, Lifelink, and Drain stay in exact causal order.
            if (beforePackets < 0) throw new IllegalStateException();
        } catch (RuntimeException | Error failure) {
            invalidated = true;
            throw failure;
        }
    }

    public void stageHealthDelta(UUID playerId, int delta) {
        requireOpen();
        try {
            PlayerResourceState r = resources.get(playerId);
            if (r == null) throw new IllegalArgumentException("Unknown player: " + playerId);
            r.health += delta;
            resourceOps.add(new ResourceOp(playerId, ResourceKind.HEALTH_DELTA, delta, null));
            if (r.health <= 0) {
                terminalClaims.add(new TerminalClaim(playerId, false, "health_zero"));
            }
        } catch (RuntimeException | Error failure) {
            invalidated = true;
            throw failure;
        }
    }

    public void stageEnergyDelta(UUID playerId, int delta, boolean turnly) {
        requireOpen();
        try {
            PlayerResourceState r = resources.get(playerId);
            if (r == null) throw new IllegalArgumentException("Unknown player: " + playerId);
            if (turnly) {
                if (r.turnlyEnergy + delta < 0)
                    throw new IllegalArgumentException("Negative staged turnly energy");
                r.turnlyEnergy += delta;
                resourceOps.add(new ResourceOp(playerId, ResourceKind.TURNLY_ENERGY_DELTA, delta, null));
            } else {
                if (r.energy + delta < 0)
                    throw new IllegalArgumentException("Negative staged energy");
                r.energy += delta;
                resourceOps.add(new ResourceOp(playerId, ResourceKind.ENERGY_DELTA, delta, null));
            }
        } catch (RuntimeException | Error failure) {
            invalidated = true;
            throw failure;
        }
    }

    public void stageMaxEnergyDelta(UUID playerId, int delta) {
        requireOpen();
        try {
            PlayerResourceState r = resources.get(playerId);
            if (r == null) throw new IllegalArgumentException("Unknown player: " + playerId);
            if (r.maxEnergy + delta < 0)
                throw new IllegalArgumentException("Negative staged max energy");
            r.maxEnergy += delta;
            resourceOps.add(new ResourceOp(playerId, ResourceKind.MAX_ENERGY_DELTA, delta, null));
        } catch (RuntimeException | Error failure) {
            invalidated = true;
            throw failure;
        }
    }

    public void stageDebtDelta(UUID playerId, int delta) {
        requireOpen();
        try {
            PlayerResourceState r = resources.get(playerId);
            if (r == null) throw new IllegalArgumentException("Unknown player: " + playerId);
            if (r.debt + delta < 0)
                throw new IllegalArgumentException("Negative staged debt");
            r.debt += delta;
            resourceOps.add(new ResourceOp(playerId, ResourceKind.DEBT_DELTA, delta, null));
        } catch (RuntimeException | Error failure) {
            invalidated = true;
            throw failure;
        }
    }

    public void stageKnowledgeAdd(UUID playerId, Knowledge color, int count) {
        requireOpen();
        try {
            PlayerResourceState r = resources.get(playerId);
            if (r == null || color == null || count < 0
                    || (count > 0 && (color == Knowledge.NONE || color == Knowledge.UNRECOGNIZED)))
                throw new IllegalArgumentException("Invalid staged knowledge grant");
            if (count == 0) return;
            r.knowledge.put(color, r.knowledge.getOrDefault(color, 0) + count);
            resourceOps.add(new ResourceOp(playerId, ResourceKind.KNOWLEDGE_ADD, count, color));
        } catch (RuntimeException | Error failure) {
            invalidated = true;
            throw failure;
        }
    }

    public void bufferTrigger(EventAbilities.CapturedTrigger trigger) {
        requireOpen();
        capturedTriggers.add(Objects.requireNonNull(trigger, "trigger"));
    }

    public void bufferLegacyEvent(Event event) {
        requireOpen();
        legacyEvents.add(Objects.requireNonNull(event, "event"));
    }

    public void bufferOutboundMessage(UUID playerId, ServerGameMessage message) {
        requireOpen();
        outboundMessages.add(new OutboundMessage(playerId, message));
    }

    public void bufferRecorderEntry(String entry) {
        requireOpen();
        recorderEntries.add(Objects.requireNonNull(entry, "entry"));
    }

    public void bufferTerminalClaim(UUID playerId, boolean win, String reason) {
        requireOpen();
        terminalClaims.add(new TerminalClaim(playerId, win, reason));
    }

    public CommitLog seal() {
        if (invalidated) throw new IllegalStateException("StagedGamePlan invalidated by failed child");
        sealed = true;
        StagedDamagePlan.Result damageResult = damagePlan.seal();
        // Publish DamageDealt facts in explicit causal order BEFORE any resulting death facts.
        List<EventFact> orderedFacts = new ArrayList<>();
        long seq = 0;
        for (StagedDamagePlan.Packet p : damageResult.packets) {
            if (p.dealt > 0) {
                SourceSnapshot srcSnap = p.sourceId == null ? null : source(p.sourceId);
                EventCause cause = new EventCause(
                        p.combat ? EventCause.Kind.COMBAT : EventCause.Kind.ACTION,
                        p.sourceId, null);
                orderedFacts.add(new TypedFacts.DamageDealt(
                        EventId.fresh(), cause, seq++, p.targetId, p.dealt, p.combat, srcSnap));
            }
        }
        for (EventFact existing : facts) {
            // Re-sequence move/draw/death facts contiguously after damage facts.
            if (existing instanceof TypedFacts.CardMoved) {
                TypedFacts.CardMoved m = (TypedFacts.CardMoved) existing;
                orderedFacts.add(new TypedFacts.CardMoved(m.id(), m.cause(), seq++,
                        m.cardId(), m.fromZone(), m.toZone(), m.before()));
            } else if (existing instanceof TypedFacts.CardDied) {
                TypedFacts.CardDied d = (TypedFacts.CardDied) existing;
                orderedFacts.add(new TypedFacts.CardDied(d.id(), d.cause(), seq++,
                        d.cardId(), d.before(), d.combatKillerId()));
            } else if (existing instanceof TypedFacts.CardDrawn) {
                TypedFacts.CardDrawn dr = (TypedFacts.CardDrawn) existing;
                orderedFacts.add(new TypedFacts.CardDrawn(dr.id(), dr.cause(), seq++,
                        dr.playerId(), dr.cardId()));
            } else {
                orderedFacts.add(existing);
                seq++;
            }
        }
        return new CommitLog(zoneMoves, damageResult, resourceOps, orderedFacts,
                capturedTriggers, legacyEvents, outboundMessages, recorderEntries, terminalClaims);
    }
}
