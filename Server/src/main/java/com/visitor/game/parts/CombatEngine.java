package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.Damage;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.Predicates;
import com.visitor.protocol.Types;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.logging.Logger;

import static com.visitor.card.Card.Keyword.FirstStrike;
import static com.visitor.game.parts.Base.Zone.Play;
import static java.util.UUID.fromString;

/**
 * Combat damage resolution, attacker/blocker cleanup, and Killer unit-to-unit
 * combat extracted from the {@code Game} inheritance chain.
 */
public final class CombatEngine {
    private static final Logger LOG = Logger.getLogger(CombatEngine.class.getName());
    private final Stack game;
    private final Set<UUID> killerUsed = new HashSet<>();

    public CombatEngine(Stack game) {
        this.game = game;
    }

    public boolean isKillerUsed(UUID cardId) {
        return cardId != null && killerUsed.contains(cardId);
    }

    public void resetKiller(UUID cardId) {
        // A card may use Killer once per battlefield entry, so leaving play restores its keyword.
        if (killerUsed.remove(cardId)) {
            Card card = game.getCard(cardId);
            if (card != null) card.addKeyword(Card.Keyword.Killer, false);
        }
    }

    public void enableKiller(Card card) {
        // The once-per-entry marker is paid as an activation cost, before the target resolves.
        ActivatedAbility ability = new ActivatedAbility((Game) game, card, 0, "Killer: Attack an enemy unit.")
                .setSlow().setDepleting()
                .addCanActivateAdditional(() -> !killerUsed.contains(card.getId())
                        && card.hasKeyword(Card.Keyword.Killer) && card.zone == Play)
                .addAbility("Killer used", () -> {
                    killerUsed.add(card.getId());
                    card.removeKeyword(Card.Keyword.Killer);
                }, true)
                .addTargeting(Base.Zone.Both_Play, target -> Predicates.isEnemyUnit(card.controller).test(target), 1, 1,
                        "Choose an enemy unit to attack.", target -> killerAttack(card.getId(), target), false);
        card.addActivatedAbility(ability);
    }

    /** Resolve Killer as two combat-damage waves, respecting First Strike and lethal cleanup. */
    public void killerAttack(UUID attackerId, UUID defenderId) {
        Card attacker = game.getCard(attackerId);
        Card defender = game.getCard(defenderId);
        if (game.isEnded() || attacker == null || defender == null || attacker.zone != Play || defender.zone != Play
                || !attacker.hasType(Card.CardType.Unit) || !defender.hasType(Card.CardType.Unit)
                || attacker.controller.equals(defender.controller)) return;
        long attackerEntry = attacker.getBattlefieldGeneration();
        long defenderEntry = defender.getBattlefieldGeneration();
        game.publishFact(new com.visitor.game.events.TypedFacts.AttackersDeclared(
                com.visitor.game.events.EventId.fresh(),
                new com.visitor.game.events.EventCause(com.visitor.game.events.EventCause.Kind.COMBAT, attackerId, null),
                game.liveEventCoordinator.nextFactSequence(), java.util.Collections.singletonList(attackerId)), true);
        attacker = game.getCard(attackerId);
        defender = game.getCard(defenderId);
        if (game.isEnded() || attacker == null || defender == null
                || attacker.zone != Play || defender.zone != Play
                || attacker.getBattlefieldGeneration() != attackerEntry
                || defender.getBattlefieldGeneration() != defenderEntry
                || !attacker.hasType(Card.CardType.Unit) || !defender.hasType(Card.CardType.Unit)
                || attacker.controller.equals(defender.controller)) return;
        boolean attackerFirst = attacker.hasCombatAbility(Card.Keyword.FirstStrike);
        boolean defenderFirst = defender.hasCombatAbility(Card.Keyword.FirstStrike);
        if (attackerFirst) dealDamage(attackerId, defenderId, new Damage(attacker.getAttack(), false, true));
        if (defenderFirst) dealDamage(defenderId, attackerId, new Damage(defender.getAttack(), false, true));
        defender.maybeDieFromAttack();
        attacker.maybeDieFromBlock();
        game.flushFacts();
        Card currentAttacker = game.getCard(attackerId);
        Card currentDefender = game.getCard(defenderId);
        if (!game.isEnded() && currentAttacker != null && currentDefender != null
                && currentAttacker.zone == Play && currentDefender.zone == Play
                && currentAttacker.getBattlefieldGeneration() == attackerEntry
                && currentDefender.getBattlefieldGeneration() == defenderEntry
                && currentAttacker.hasType(Card.CardType.Unit) && currentDefender.hasType(Card.CardType.Unit)
                && !currentAttacker.controller.equals(currentDefender.controller)) {
            if (!attackerFirst) dealDamage(attackerId, defenderId, new Damage(currentAttacker.getAttack(), false, true));
            if (!defenderFirst) dealDamage(defenderId, attackerId, new Damage(currentDefender.getAttack(), false, true));
            currentDefender.maybeDieFromAttack();
            currentAttacker.maybeDieFromBlock();
            game.flushFacts();
        }
        if (currentAttacker != null && currentAttacker.damagable != null)
            currentAttacker.damagable.clearCombatTargetData();
        if (currentDefender != null && currentDefender.damagable != null)
            currentDefender.damagable.clearCombatTargetData();
    }

    public boolean isDeclaredAttacker(UUID cardId) {
        return cardId != null && game.attackers.contains(cardId);
    }

    public boolean isDeclaredBlocker(UUID cardId) {
        return cardId != null && game.blockers.contains(cardId);
    }

    /** Remove a unit whose controller changes in Play from active combat without survival events. */
    public void clearCombatParticipationOnControlChange(Card c) {
        if (c == null) return;
        UUID id = c.getId();
        boolean wasAttacker = game.attackers.remove(id);
        game.blockers.remove(id);
        if (c.damagable != null) c.damagable.clearCombatTargetData();
        if (wasAttacker) {
            for (UUID blockerId : new ArrayList<>(game.blockers)) {
                Card blocker = game.getCard(blockerId);
                if (blocker != null && blocker.damagable != null
                        && id.equals(blocker.damagable.transformCombatSnapshot().blockedAttacker())) {
                    game.blockers.remove(blockerId);
                    blocker.damagable.clearCombatTargetData();
                }
            }
        }
    }

    public void dealDamage(UUID sourceId, UUID targetId, Damage damage) {
        if (game.ended || damage == null || targetId == null || damage.amount <= 0) return;
        if (((Game) game).hasActiveLiveReplacements()) {
            ((Game) game).executeLiveDamageThroughCoordinator(sourceId, targetId, damage);
            return;
        }
        Card source = game.getCard(sourceId);
        if (game.isPlayer(targetId)) {
            game.getPlayer(targetId).receiveDamage(damage, source);
        } else {
            Card c = game.getCard(targetId);
            if (c != null) {
                c.receiveDamage(damage, source);
            }
        }
    }

    public void dealDamage(UUID sourceId, UUID targetId, int damage) {
        dealDamage(sourceId, targetId, new Damage(damage));
    }

    public void dealDamageToAll(UUID playerId, UUID sourceId, Damage damage) {
        if (game.ended || damage == null || damage.amount <= 0) return;
        for (com.visitor.game.Player p : new ArrayList<>(game.players.values())) {
            if (game.ended) return;
            dealDamage(sourceId, p.getId(), damage);
        }
        for (Card c : game.getBothZones(Play)) {
            if (game.ended) return;
            dealDamage(sourceId, c.getId(), damage);
        }
    }

    /** First Strike damage and deaths settle before ordinary attackers/blockers deal damage. */
    public void dealCombatDamage() {
        if (game.ended) return;
        ArrayList<Card> allAttackers = new ArrayList<>(game.getAllCardsById(game.attackers));
        allAttackers.removeIf(c -> c == null || c.zone != Play);
        ArrayList<Card> allBlockers = new ArrayList<>(game.getAllCardsById(game.blockers));
        allBlockers.removeIf(c -> c == null || c.zone != Play);
        ArrayList<Card> firstStrikeAttackers = new ArrayList<>(allAttackers);
        firstStrikeAttackers.removeIf(a -> !a.hasCombatAbility(FirstStrike));
        ArrayList<Card> firstStrikeBlockers = new ArrayList<>(allBlockers);
        firstStrikeBlockers.removeIf(c -> !c.hasCombatAbility(FirstStrike));
        Set<UUID> firstStrikeAttackerIds = new HashSet<>();
        Set<UUID> firstStrikeBlockerIds = new HashSet<>();
        firstStrikeAttackers.forEach(c -> firstStrikeAttackerIds.add(c.getId()));
        firstStrikeBlockers.forEach(c -> firstStrikeBlockerIds.add(c.getId()));
        firstStrikeAttackers.forEach(Card::dealAttackDamage);
        firstStrikeBlockers.forEach(Card::dealBlockDamage);
        allAttackers.forEach(Card::maybeDieFromBlock);
        allBlockers.forEach(Card::maybeDieFromAttack);

        game.flushFacts();
        if (game.ended) return;

        ArrayList<Card> normalAttackers = new ArrayList<>(game.getAllCardsById(game.attackers));
        normalAttackers.removeIf(a -> a == null || a.zone != Play || firstStrikeAttackerIds.contains(a.getId()));
        ArrayList<Card> normalBlockers = new ArrayList<>(game.getAllCardsById(game.blockers));
        normalBlockers.removeIf(c -> c == null || c.zone != Play || firstStrikeBlockerIds.contains(c.getId()));

        normalAttackers.forEach(Card::dealAttackDamage);
        normalBlockers.forEach(Card::dealBlockDamage);
        ArrayList<Card> survivingAttackers = new ArrayList<>(game.getAllCardsById(game.attackers));
        survivingAttackers.removeIf(a -> a == null || a.zone != Play);
        ArrayList<Card> survivingBlockers = new ArrayList<>(game.getAllCardsById(game.blockers));
        survivingBlockers.removeIf(c -> c == null || c.zone != Play);
        survivingAttackers.forEach(Card::maybeDieFromBlock);
        survivingBlockers.forEach(Card::maybeDieFromAttack);

        game.flushFacts();
    }

    public void unsetAttackers() {
        for (UUID u : new ArrayList<>(game.attackers)) {
            Card c = game.getCard(u);
            if (c != null) c.unsetAttacking();
        }
        game.attackers.clear();
    }

    public void unsetBlockers() {
        for (UUID u : new ArrayList<>(game.blockers)) {
            Card c = game.getCard(u);
            if (c != null) {
                if (!game.ended) c.unsetBlocking();
                else if (c.damagable != null) c.damagable.clearCombatTargetData();
            }
        }
        game.blockers.clear();
    }

    public void assignDamage(UUID id, Arraylist<UUID> possibleTargets, Damage damage, boolean trample) {
        LOG.fine(() -> "Updating players from assignDamage matchId=" + game.id + " activePlayer=" + game.activePlayer);
        game.updatePlayers();
        Arraylist<Types.DamageAssignment> assignedDamages = game.assignDamage(game.turnPlayer, id, possibleTargets, damage.amount, trample);
        LOG.fine(() -> "Damage distribution matchId=" + game.id + " sourceId=" + id + " assignments=" + assignedDamages);
        assignedDamages.forEach(c -> {
            UUID targetId = fromString(c.getTargetId());
            int assignedDamage = c.getDamage();
            dealDamage(id, targetId, new Damage(assignedDamage, damage.mayKill, damage.combat));
        });
    }

    public Arraylist<Card> getPossibleBlockTargets(Predicate<Card> pred) {
        Arraylist<Card> targets = new Arraylist<>();
        for (UUID i : game.attackers) {
            Card attacker = game.getCard(i);
            if (attacker != null && attacker.zone == Play && pred.test(attacker)) targets.add(attacker);
        }
        return targets;
    }
}
