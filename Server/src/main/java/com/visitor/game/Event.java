/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.card.Card.Keyword;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types.Knowledge;

import java.util.EnumSet;
import java.util.UUID;

import static com.visitor.game.Event.EventType.*;

/**
 * @author pseudo
 */
public class Event {

    public EventType type;
    public Arraylist<Object> data;
    private UUID knowledgeSourceId;
    private UUID damageSourceControllerAtEvent;
    private UUID damageTargetControllerAtEvent;
    private final EnumSet<Keyword> combatAbilitiesAtDeath = EnumSet.noneOf(Keyword.class);
    private UUID combatKillerId;
    private boolean combatKillerHadDeadly;
    private int healthAtDeath;
    private UUID controllerAtDeath;
    private Card transformedCard;
    private String transformSourceId;
    private String transformDestinationId;

    private Event(EventType l) {
        type = l;
        data = new Arraylist<>();
    }

    //Creators
    public static Event draw(UUID playerId, Arraylist<Card> drawnCards) {
        Event e = new Event(Draw);
        e.data.add(playerId);
        e.data.add(drawnCards);
        return e;
    }

    public static Event discard(UUID playerId, Arraylist<Card> discardedCards) {
        Event e = new Event(Discard);
        e.data.add(playerId);
        e.data.add(discardedCards);
        return e;
    }

    public static Event discard(UUID playerId, Card... discardedCard) {
        Event e = new Event(Discard);
        e.data.add(playerId);
        e.data.add(new Arraylist<>(discardedCard));
        return e;
    }

    public static Event healthDamageSurvived(Card card, int amount) {
        Event event = new Event(Health_Damage_Survived);
        event.data.add(card);
        event.data.add(amount);
        return event;
    }

    public static Event healthHealed(Card card, int amount) {
        Event event = new Event(Health_Healed);
        event.data.add(card);
        event.data.add(amount);
        return event;
    }

    public static Event attack(Arraylist<Card> attackers) {
        Event e = new Event(Attack);
        e.data.add(attackers);
        return e;
    }

    public static Event turnStart(UUID turnPlayer) {
        Event e = new Event(Turn_Start);
        e.data.add(turnPlayer);
        return e;
    }

    public static Event turnEnd(UUID turnPlayer) {
        Event e = new Event(Turn_End);
        e.data.add(turnPlayer);
        return e;
    }

    public static Event study(UUID studyingPlayer, Card studiedCard) {
        Event e = new Event(Study);
        e.data.add(studyingPlayer);
        e.data.add(studiedCard);
        return e;
    }

    public static Event death(Card diedCard) {
        Event e = new Event(Death);
        e.data.add(diedCard);
        e.healthAtDeath = diedCard == null || diedCard.damagable == null ? 0 : diedCard.getHealth();
        e.controllerAtDeath = diedCard == null ? null : diedCard.controller;
        if (diedCard != null) {
            diedCard.getCombatKeywords().keySet().forEach(e.combatAbilitiesAtDeath::add);
        }
        return e;
    }

    public static Event death(Card diedCard, UUID combatKillerId) {
        return death(diedCard, combatKillerId, false);
    }

    public static Event death(Card diedCard, UUID combatKillerId, boolean combatKillerHadDeadly) {
        Event event = death(diedCard);
        event.combatKillerId = combatKillerId;
        event.combatKillerHadDeadly = combatKillerHadDeadly;
        return event;
    }

    public UUID getCombatKillerId() { return combatKillerId; }
    public boolean didCombatKillerHaveDeadly() { return combatKillerHadDeadly; }
    public int getHealthAtDeath() { return healthAtDeath; }
    public UUID getControllerAtDeath() { return controllerAtDeath; }

    public boolean hadCombatAbility(Keyword ability) {
        return combatAbilitiesAtDeath.contains(ability);
    }

    public static Event sacrifice(Card sacrificedCard) {
        Event e = new Event(Sacrifice);
        e.data.add(sacrificedCard);
        return e;
    }

    public static Event knowledgeGained(UUID playerId, CounterMap<Knowledge> gained) {
        return knowledgeGained(playerId, gained, false);
    }

    public static Event knowledgeGained(UUID playerId, CounterMap<Knowledge> gained, boolean fromStudy) {
        return knowledgeGained(playerId, gained, fromStudy, null);
    }

    public static Event knowledgeGained(UUID playerId, CounterMap<Knowledge> gained, boolean fromStudy,
                                        UUID sourceId) {
        Event e = new Event(Knowledge_Gained);
        e.knowledgeSourceId = sourceId;
        e.data.add(playerId);
        CounterMap<Knowledge> snapshot = new CounterMap<>();
        snapshot.merge(gained);
        e.data.add(snapshot);
        e.data.add(fromStudy);
        return e;
    }

    public UUID getKnowledgeSourceId() { return knowledgeSourceId; }

    public int getGainedKnowledge(Knowledge color) {
        if (type != Knowledge_Gained) return 0;
        @SuppressWarnings("unchecked")
        CounterMap<Knowledge> gained = (CounterMap<Knowledge>) data.get(1);
        return gained.getOrDefault(color, 0);
    }

    public boolean isStudyKnowledgeGain() {
        return type == Knowledge_Gained && Boolean.TRUE.equals(data.get(2));
    }

    /** Identity-preserving Transform event: one live card instance changes form. */
    public static Event transform(Card card, String sourceId, String destinationId) {
        if (card == null || sourceId == null || destinationId == null
                || !sourceId.startsWith("base.") || !destinationId.startsWith("base.")
                || !destinationId.equals(TransformCatalog.destinationFor(sourceId)))
            throw new IllegalArgumentException("Invalid Transform event");
        Event event = new Event(Transform);
        event.transformedCard = card;
        event.transformSourceId = sourceId;
        event.transformDestinationId = destinationId;
        event.data.add(card);
        event.data.add(sourceId);
        event.data.add(destinationId);
        return event;
    }

    public Card getTransformedCard() { return transformedCard; }
    public String getTransformSourceId() { return transformSourceId; }
    public String getTransformDestinationId() { return transformDestinationId; }

    public static Event playCard(Card card) {
        return playCard(card, card.getCost());
    }

    /** Captures actual essence paid on accepted play, not mutable current cost. */
    public static Event playCard(Card card, int essencePaid) {
        if (card == null || essencePaid < 0)
            throw new IllegalArgumentException("Invalid accepted play payment");
        Event e = new Event(Play_Card);
        e.data.add(card);
        e.data.add(essencePaid);
        return e;
    }

    public int getEssencePaid() {
        if (type != Play_Card || data.size() < 2)
            throw new IllegalStateException("Accepted play payment is unavailable");
        return (Integer) data.get(1);
    }

    public static Event enterPlay(Card card) {
        Event e = new Event(Enter_Play);
        e.data.add(card);
        return e;
    }

    public static Event damage(Card card, UUID targetId, com.visitor.card.containers.Damage damage) {
        Event e = new Event(Damage);
        e.data.add(card);
        e.data.add(targetId);
        e.data.add(damage);
        e.damageSourceControllerAtEvent = card == null ? null : card.controller;
        return e;
    }

    /** Preserve the actual unit target even if lethal damage moves it out of Play. */
    public static Event damage(Card source, UUID targetId, com.visitor.card.containers.Damage damage, Card targetSnapshot) {
        Event event = damage(source, targetId, damage);
        event.data.add(targetSnapshot);
        event.damageTargetControllerAtEvent = targetSnapshot == null ? null : targetSnapshot.controller;
        return event;
    }

    public UUID getDamageSourceControllerAtEvent() { return damageSourceControllerAtEvent; }
    public UUID getDamageTargetControllerAtEvent() { return damageTargetControllerAtEvent; }

    /** Emitted only after a nonempty Forecast choice has been committed. */
    public static Event forecastCompleted(UUID playerId, int inspectedCount) {
        return forecastCompleted(playerId, inspectedCount, 0);
    }

    public static Event forecastCompleted(UUID playerId, int inspectedCount, int bottomCount) {
        if (playerId == null || inspectedCount <= 0 || bottomCount < 0 || bottomCount > inspectedCount)
            throw new IllegalArgumentException("Invalid Forecast completion counts");
        Event event = new Event(Forecast_Completed);
        event.data.add(playerId);
        event.data.add(inspectedCount);
        event.data.add(bottomCount);
        return event;
    }

    public static Event debtIncurred(UUID player, int amount) {
        if (player == null || amount <= 0) throw new IllegalArgumentException("Invalid Debt incurrence");
        Event event = new Event(Debt_Incurred);
        event.data.add(player);
        event.data.add(amount);
        return event;
    }

    public static Event debtRepaid(UUID player, int amount) {
        if (player == null || amount <= 0) throw new IllegalArgumentException("Invalid Debt repayment");
        Event event = new Event(Debt_Repaid);
        event.data.add(player);
        event.data.add(amount);
        return event;
    }

    //Checkers
    public boolean playersTurnStart(UUID playerId) {
        return (type == Turn_Start && data.get(0).equals(playerId));
    }

    public boolean playersTurnEnd(UUID playerId) {
        return (type == Turn_End && data.get(0).equals(playerId));
    }

    public static Event shieldDamageAbsorbed(Card card, int amount) {
        Event event = new Event(Shield_Damage_Absorbed);
        event.data.add(card);
        event.data.add(amount);
        return event;
    }

    public static Event blockerCombatSurvived(Card card) {
        Event event = new Event(Blocker_Combat_Survived);
        event.data.add(card);
        return event;
    }

    /** A permanent positive Attack gain on a battlefield unit. */
    /** Lethal health damage from an Action, before the target leaves Play. */
    public static Event actionUnitKilled(Card source, Card target) {
        if (source == null || target == null) throw new IllegalArgumentException("Missing kill attribution");
        Event event = new Event(Action_Unit_Killed);
        event.data.add(source);
        event.data.add(target);
        event.damageSourceControllerAtEvent = source.controller;
        event.damageTargetControllerAtEvent = target.controller;
        return event;
    }

    public static Event permanentAttackGained(Card target, int amount) {
        if (target == null || amount <= 0) throw new IllegalArgumentException("Invalid Attack gain");
        Event event = new Event(Permanent_Attack_Gained);
        event.data.add(target);
        event.data.add(amount);
        return event;
    }

    public static Event mobilized(UUID sourceId, Card target) {
        Event event = new Event(Mobilized);
        event.data.add(sourceId);
        event.data.add(target);
        return event;
    }

    public static Event block(Arraylist<Card> blockers) {
        Event event = new Event(Block);
        event.data.add(blockers);
        return event;
    }

    public static Event shieldGranted(Card target, int amount) {
        if (target == null || amount <= 0) throw new IllegalArgumentException("Invalid Shield grant");
        Event event = new Event(Shield_Granted);
        event.data.add(target);
        event.data.add(amount);
        return event;
    }

    public static Event discardUnitReturnedToHand(UUID controller, Card unitCard) {
        if (controller == null || unitCard == null) throw new IllegalArgumentException("Invalid returned unit card");
        Event event = new Event(Discard_Unit_Returned_To_Hand);
        event.data.add(controller);
        event.data.add(unitCard);
        return event;
    }

    public enum EventType {
        Turn_Start, Turn_End,
        Draw, Discard, Study, Knowledge_Gained, Sacrifice, Forecast_Completed, Debt_Incurred, Debt_Repaid,
        Transform, Mobilized, Permanent_Attack_Gained, Action_Unit_Killed, Shield_Granted, Discard_Unit_Returned_To_Hand,
        Play_Card, Enter_Play, Damage, Death, Attack, Block, Health_Damage_Survived, Health_Healed, Shield_Damage_Absorbed, Blocker_Combat_Survived
    }

}
