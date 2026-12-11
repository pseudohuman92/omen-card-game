package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.helpers.Arraylist;
import com.visitor.card.containers.Damage;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.helpers.Predicates;
import com.visitor.protocol.Types;

import java.util.ArrayList;
import java.util.UUID;
import java.util.HashSet;
import java.util.function.Predicate;
import java.util.logging.Logger;

import static com.visitor.card.Card.Keyword.FirstStrike;
import static com.visitor.game.parts.Base.Zone.Play;
import static java.util.UUID.fromString;

/** Combat damage and the Killer unit-to-unit action share the same damage/death rules. */
public class Combat extends Stack {
    private static final Logger LOG = Logger.getLogger(Combat.class.getName());
    private final HashSet<UUID> killerUsed = new HashSet<>();

    public void resetKiller(UUID cardId) {
        // A card may use Killer once per battlefield entry, so leaving play restores its keyword.
        if (killerUsed.remove(cardId)) {
            Card card = getCard(cardId);
            if (card != null) card.addKeyword(Card.Keyword.Killer, false);
        }
    }

    public void enableKiller(Card card) {
        // The once-per-entry marker is paid as an activation cost, before the target resolves.
        ActivatedAbility ability = new ActivatedAbility((Game) this, card, 0, "Killer: Attack an enemy unit.")
                .setSlow().setDepleting()
                .addCanActivateAdditional(() -> !killerUsed.contains(card.getId())
                        && card.hasKeyword(Card.Keyword.Killer) && card.zone == Play)
                .addAbility("Killer used", () -> {
                    killerUsed.add(card.getId());
                    card.removeKeyword(Card.Keyword.Killer);
                }, true)
                .addTargeting(Zone.Both_Play, Predicates.isEnemyUnit(card.controller), 1, 1,
                        "Choose an enemy unit to attack.", target -> killerAttack(card.getId(), target), false);
        card.addActivatedAbility(ability);
    }

    /** Resolve Killer as two combat-damage waves, respecting First Strike and lethal cleanup. */
    public void killerAttack(UUID attackerId, UUID defenderId) {
        Card attacker = getCard(attackerId);
        Card defender = getCard(defenderId);
        if (isEnded() || attacker == null || defender == null || attacker.zone != Play || defender.zone != Play
                || !attacker.hasType(Card.CardType.Unit) || !defender.hasType(Card.CardType.Unit)
                || attacker.controller.equals(defender.controller)) return;
        // An accepted Killer attack belongs to the current battlefield entries.
        // Attack triggers can move or replace either participant before damage.
        long attackerEntry = attacker.getBattlefieldGeneration();
        long defenderEntry = defender.getBattlefieldGeneration();
        publishFact(new com.visitor.game.events.TypedFacts.AttackersDeclared(
                com.visitor.game.events.EventId.fresh(),
                new com.visitor.game.events.EventCause(com.visitor.game.events.EventCause.Kind.COMBAT, attackerId, null),
                liveEventCoordinator.nextFactSequence(), java.util.Collections.singletonList(attackerId)), true);
        attacker = getCard(attackerId);
        defender = getCard(defenderId);
        if (isEnded() || attacker == null || defender == null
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
        flushFacts();
        // First-wave events may bounce, reenter or Transform either participant.
        // Never direct deferred combat damage at a different battlefield entry.
        Card currentAttacker = getCard(attackerId);
        Card currentDefender = getCard(defenderId);
        if (!isEnded() && currentAttacker != null && currentDefender != null
                && currentAttacker.zone == Play && currentDefender.zone == Play
                && currentAttacker.getBattlefieldGeneration() == attackerEntry
                && currentDefender.getBattlefieldGeneration() == defenderEntry
                && currentAttacker.hasType(Card.CardType.Unit) && currentDefender.hasType(Card.CardType.Unit)
                && !currentAttacker.controller.equals(currentDefender.controller)) {
            if (!attackerFirst) dealDamage(attackerId, defenderId, new Damage(currentAttacker.getAttack(), false, true));
            if (!defenderFirst) dealDamage(defenderId, attackerId, new Damage(currentDefender.getAttack(), false, true));
            currentDefender.maybeDieFromAttack();
            currentAttacker.maybeDieFromBlock();
            flushFacts();
        }
        if (currentAttacker != null && currentAttacker.damagable != null)
            currentAttacker.damagable.clearCombatTargetData();
        if (currentDefender != null && currentDefender.damagable != null)
            currentDefender.damagable.clearCombatTargetData();
    }

    public final boolean isDeclaredAttacker(UUID cardId) {
        return cardId != null && attackers.contains(cardId);
    }

    public final boolean isDeclaredBlocker(UUID cardId) {
        return cardId != null && blockers.contains(cardId);
    }

    /** Remove a unit whose controller changes in Play from active combat without survival events. */
    protected final void clearCombatParticipationOnControlChange(Card c) {
        if (c == null) return;
        UUID id = c.getId();
        boolean wasAttacker = attackers.remove(id);
        blockers.remove(id);
        if (c.damagable != null) c.damagable.clearCombatTargetData();
        if (wasAttacker) {
            for (UUID blockerId : new Arraylist<>(blockers)) {
                Card blocker = getCard(blockerId);
                if (blocker != null && blocker.damagable != null
                        && id.equals(blocker.damagable.transformCombatSnapshot().blockedAttacker())) {
                    blockers.remove(blockerId);
                    blocker.damagable.clearCombatTargetData();
                }
            }
        }
    }

    // Does nothing if called with non-positive amount of damage
    public void dealDamage(UUID sourceId, UUID targetId, Damage damage) {
        if (ended || damage == null || targetId == null || damage.amount <= 0) return;
        if (((Game) this).hasActiveLiveReplacements()) {
            ((Game) this).executeLiveDamageThroughCoordinator(sourceId, targetId, damage);
            return;
        }
        Card source = getCard(sourceId);
        if (isPlayer(targetId)) {
            getPlayer(targetId).receiveDamage(damage, source);
        } else {
            Card c = getCard(targetId);
            if (c != null) {
                c.receiveDamage(damage, source);
            }
        }
    }

    public void dealDamage(UUID sourceId, UUID targetId, int damage) {
        dealDamage(sourceId, targetId, new Damage(damage));
    }

    public void dealDamageToAll(UUID playerId, UUID sourceId, Damage damage) {
        if (ended || damage == null || damage.amount <= 0) return;
        for (com.visitor.game.Player p : new java.util.ArrayList<>(players.values())) {
            if (ended) return;
            dealDamage(sourceId, p.getId(), damage);
        }
        for (Card c : getBothZones(Play)) {
            if (ended) return;
            dealDamage(sourceId, c.getId(), damage);
        }
    }

    /**
     * Damagable Helper Methods
    */



    /** First Strike damage and deaths settle before ordinary attackers/blockers deal damage. */
    void dealCombatDamage() {
        if (ended) return;
        ArrayList<Card> allAttackers = new Arraylist<>(getAllCardsById(attackers));
        allAttackers.removeIf(c -> c == null || c.zone != Play);
        ArrayList<Card> allBlockers = new Arraylist<>(getAllCardsById(blockers));
        allBlockers.removeIf(c -> c == null || c.zone != Play);
        ArrayList<Card> firstStrikeAttackers = new Arraylist<>(allAttackers);
        firstStrikeAttackers.removeIf(a -> !a.hasCombatAbility(FirstStrike));
        ArrayList<Card> firstStrikeBlockers = new Arraylist<>(allBlockers);
        firstStrikeBlockers.removeIf(c -> !c.hasCombatAbility(FirstStrike));
        // Wave membership is fixed before first-wave triggers can alter combat keywords.
        java.util.Set<UUID> firstStrikeAttackerIds = new HashSet<>();
        java.util.Set<UUID> firstStrikeBlockerIds = new HashSet<>();
        firstStrikeAttackers.forEach(c -> firstStrikeAttackerIds.add(c.getId()));
        firstStrikeBlockers.forEach(c -> firstStrikeBlockerIds.add(c.getId()));
        firstStrikeAttackers.forEach(Card::dealAttackDamage);
        firstStrikeBlockers.forEach(Card::dealBlockDamage);
        allAttackers.forEach(Card::maybeDieFromBlock);
        allBlockers.forEach(Card::maybeDieFromAttack);

        flushFacts();
        if (ended) return;

        ArrayList<Card> normalAttackers = new Arraylist<>(getAllCardsById(attackers));
        normalAttackers.removeIf(a -> a == null || a.zone != Play || firstStrikeAttackerIds.contains(a.getId()));
        ArrayList<Card> normalBlockers = new Arraylist<>(getAllCardsById(blockers));
        normalBlockers.removeIf(c -> c == null || c.zone != Play || firstStrikeBlockerIds.contains(c.getId()));

        normalAttackers.forEach(Card::dealAttackDamage);
        normalBlockers.forEach(Card::dealBlockDamage);
        ArrayList<Card> survivingAttackers = new Arraylist<>(getAllCardsById(attackers));
        survivingAttackers.removeIf(a -> a == null || a.zone != Play);
        ArrayList<Card> survivingBlockers = new Arraylist<>(getAllCardsById(blockers));
        survivingBlockers.removeIf(c -> c == null || c.zone != Play);
        survivingAttackers.forEach(Card::maybeDieFromBlock);
        survivingBlockers.forEach(Card::maybeDieFromAttack);

        flushFacts();
    }

    void unsetAttackers() {
        for (UUID u : new Arraylist<>(attackers)) {
            Card c = getCard(u);
            if (c != null) c.unsetAttacking();
        }
        attackers.clear();
    }

    void unsetBlockers() {
        for (UUID u : new Arraylist<>(blockers)) {
            Card c = getCard(u);
            if (c != null) {
                if (!ended) c.unsetBlocking();
                else if (c.damagable != null) c.damagable.clearCombatTargetData();
            }
        }
        blockers.clear();
    }


    public void assignDamage(UUID id, Arraylist<UUID> possibleTargets, Damage damage, boolean trample) {
        LOG.fine(() -> "Updating players from assignDamage matchId=" + this.id + " activePlayer=" + activePlayer);
        updatePlayers();
        Arraylist<Types.DamageAssignment> assignedDamages = assignDamage(turnPlayer, id, possibleTargets, damage.amount, trample);
        LOG.fine(() -> "Damage distribution matchId=" + this.id + " sourceId=" + id + " assignments=" + assignedDamages);
        assignedDamages.forEach(c -> {
            UUID targetId = fromString(c.getTargetId());
            int assignedDamage = c.getDamage();
            dealDamage(id, targetId, new Damage(assignedDamage, damage.mayKill, damage.combat));
        });
    }

    public Arraylist<Card> getPossibleBlockTargets(Predicate<Card> pred) {
        Arraylist<Card> targets = new Arraylist<>();
        attackers.forEach(i -> {
            Card attacker = getCard(i);
            if (attacker != null && attacker.zone == Play && pred.test(attacker)) targets.add(attacker);
        });
        return targets;
    }
}
