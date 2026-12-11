package com.visitor.game.events;

import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types.Knowledge;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/** Test-only convenience factories for constructing strongly-typed EventFact instances. */
public final class TestFacts {
    private TestFacts() {}

    private static EventCause ruleCause(UUID sourceId) {
        return new EventCause(EventCause.Kind.RULE, sourceId, null);
    }

    private static SourceSnapshot snap(Card c) {
        return new SourceSnapshot(c.getId(), c.controller, c.zone.name(), c.getBattlefieldGeneration());
    }

    public static TypedFacts.TurnStarted turnStart(UUID turnPlayer) {
        return new TypedFacts.TurnStarted(EventId.fresh(), ruleCause(null), 0, turnPlayer);
    }

    public static TypedFacts.TurnEnded turnEnd(UUID turnPlayer) {
        return new TypedFacts.TurnEnded(EventId.fresh(), ruleCause(null), 0, turnPlayer);
    }

    public static TypedFacts.DamageDealt damage(Card source, UUID targetId, Damage damage) {
        return damage(source, targetId, damage, null);
    }

    public static TypedFacts.DamageDealt damage(Card source, UUID targetId, Damage damage, Card targetSnapshot) {
        if (damage == null || damage.amount <= 0) return null;
        SourceSnapshot srcSnap = source == null ? null : snap(source);
        return new TypedFacts.DamageDealt(
                EventId.fresh(),
                new EventCause(damage.combat ? EventCause.Kind.COMBAT : EventCause.Kind.ACTION,
                        source == null ? null : source.getId(), null),
                0, targetId, damage.amount, damage.combat, damage.mayKill, damage.shieldedBefore,
                srcSnap, targetSnapshot == null ? targetId : targetSnapshot.controller,
                targetSnapshot != null && targetSnapshot.hasType(Card.CardType.Unit));
    }

    public static TypedFacts.CardPlayed playCard(Card card) {
        return playCard(card, card.getCost());
    }

    public static TypedFacts.CardPlayed playCard(Card card, int essencePaid) {
        return new TypedFacts.CardPlayed(EventId.fresh(),
                new EventCause(EventCause.Kind.ACTION, card.getId(), null),
                0, card.getId(), card.controller, essencePaid);
    }

    public static TypedFacts.CardSacrificed sacrifice(Card card) {
        return new TypedFacts.CardSacrificed(EventId.fresh(),
                new EventCause(EventCause.Kind.COST, card.getId(), null),
                0, card.getId(), snap(card), card.hasType(Card.CardType.Unit));
    }

    public static TypedFacts.ForecastCompleted forecastCompleted(UUID playerId, int inspectedCount) {
        return forecastCompleted(playerId, inspectedCount, 0);
    }

    public static TypedFacts.ForecastCompleted forecastCompleted(UUID playerId, int inspectedCount, int bottomCount) {
        return new TypedFacts.ForecastCompleted(EventId.fresh(), ruleCause(null), 0,
                playerId, inspectedCount, bottomCount);
    }

    public static TypedFacts.CardDied death(Card card) {
        return death(card, null);
    }

    public static TypedFacts.CardDied death(Card card, UUID combatKillerId) {
        EnumSet<Card.Keyword> keywords = EnumSet.noneOf(Card.Keyword.class);
        card.getCombatKeywords().keySet().forEach(keywords::add);
        EnumSet<Card.CardType> types = EnumSet.noneOf(Card.CardType.class);
        types.addAll(card.types);
        SourceSnapshot preExit = new SourceSnapshot(card.getId(), card.controller, "Play", card.getBattlefieldGeneration());
        return new TypedFacts.CardDied(EventId.fresh(), ruleCause(combatKillerId), 0,
                card.getId(), preExit, combatKillerId, keywords, types);
    }

    public static TypedFacts.CardTransformed transform(Card card, String sourceId, String destinationId) {
        if (card == null) throw new IllegalArgumentException("Missing transformed card");
        return new TypedFacts.CardTransformed(EventId.fresh(), ruleCause(card.getId()), 0,
                card.getId(), snap(card), sourceId, destinationId);
    }

    public static TypedFacts.ShieldDamageAbsorbed shieldDamageAbsorbed(Card card, int amount) {
        return new TypedFacts.ShieldDamageAbsorbed(EventId.fresh(), ruleCause(card.getId()), 0,
                card.getId(), card.controller, amount);
    }

    public static TypedFacts.AttackersDeclared attack(Arraylist<Card> attackers) {
        List<UUID> ids = new ArrayList<>();
        for (Card c : attackers) ids.add(c.getId());
        return new TypedFacts.AttackersDeclared(EventId.fresh(),
                new EventCause(EventCause.Kind.COMBAT, null, null), 0, ids);
    }

    public static TypedFacts.DebtRepaid debtRepaid(UUID playerId, int amount) {
        return new TypedFacts.DebtRepaid(EventId.fresh(), ruleCause(null), 0, playerId, amount);
    }

    public static TypedFacts.DebtIncurred debtIncurred(UUID playerId, int amount) {
        return new TypedFacts.DebtIncurred(EventId.fresh(), ruleCause(null), 0, playerId, amount);
    }

    public static TypedFacts.KnowledgeGained knowledgeGained(UUID playerId, CounterMap<Knowledge> gained) {
        return knowledgeGained(playerId, gained, false, null);
    }

    public static TypedFacts.KnowledgeGained knowledgeGained(UUID playerId, CounterMap<Knowledge> gained, boolean fromStudy) {
        return knowledgeGained(playerId, gained, fromStudy, null);
    }

    public static TypedFacts.KnowledgeGained knowledgeGained(UUID playerId, CounterMap<Knowledge> gained, boolean fromStudy, UUID sourceId) {
        return new TypedFacts.KnowledgeGained(EventId.fresh(),
                new EventCause(fromStudy ? EventCause.Kind.COST : EventCause.Kind.ACTION, sourceId, null),
                0, playerId, gained, fromStudy, sourceId);
    }

    public static TypedFacts.HealthDamageSurvived healthDamageSurvived(Card card, int amount) {
        return new TypedFacts.HealthDamageSurvived(EventId.fresh(), ruleCause(card.getId()), 0,
                card.getId(), card.controller, amount);
    }

    public static TypedFacts.CardEnteredPlay enterPlay(Card card) {
        return new TypedFacts.CardEnteredPlay(EventId.fresh(), ruleCause(card.getId()), 0,
                card.getId(), card.controller);
    }

    public static TypedFacts.ActionUnitKilled actionUnitKilled(Card source, Card target) {
        if (source == null || target == null) throw new IllegalArgumentException("Missing kill attribution");
        return new TypedFacts.ActionUnitKilled(EventId.fresh(),
                new EventCause(EventCause.Kind.ACTION, source.getId(), null),
                0, source.getId(), source.controller, target.getId(), target.controller);
    }

    public static TypedFacts.HealthHealed healthHealed(Card card, int amount) {
        return new TypedFacts.HealthHealed(EventId.fresh(), ruleCause(card.getId()), 0,
                card.getId(), card.controller, amount);
    }

    public static TypedFacts.CardMobilized mobilized(UUID sourceId, Card target) {
        return new TypedFacts.CardMobilized(EventId.fresh(),
                new EventCause(EventCause.Kind.ACTION, sourceId, null),
                0, sourceId, target.getId(), target.controller);
    }

    public static TypedFacts.BlockerCombatSurvived blockerCombatSurvived(Card card) {
        return new TypedFacts.BlockerCombatSurvived(EventId.fresh(),
                new EventCause(EventCause.Kind.COMBAT, card.getId(), null),
                0, card.getId(), card.controller);
    }

    public static TypedFacts.CardsDiscarded discard(UUID playerId, Card... cards) {
        List<UUID> ids = new ArrayList<>();
        for (Card c : cards) ids.add(c.getId());
        return new TypedFacts.CardsDiscarded(EventId.fresh(), ruleCause(null), 0, playerId, ids);
    }
}
