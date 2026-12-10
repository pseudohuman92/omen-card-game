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

import static com.visitor.card.Card.Keyword.FirstStrike;
import static com.visitor.game.parts.Base.Zone.Play;
import static java.lang.System.out;
import static java.util.UUID.fromString;

/** Combat damage and the Killer unit-to-unit action share the same damage/death rules. */
public class Combat extends Stack {
    private final HashSet<UUID> killerUsed = new HashSet<>();

    public boolean isKillerUsed(UUID cardId) {
        return cardId != null && killerUsed.contains(cardId);
    }

    public void resetKiller(UUID cardId) {
        // A card may use Killer once per battlefield entry, so leaving play restores its keyword.
        killerUsed.remove(cardId);
    }

    public void enableKiller(Card card) {
        // The once-per-entry marker is paid as an activation cost, before the target resolves.
        ActivatedAbility ability = new ActivatedAbility((Game) this, card, 0, "Killer: Attack an enemy unit.")
                .setSlow().setDepleting()
                .addCanActivateAdditional(() -> !killerUsed.contains(card.getId())
                        && card.hasKeyword(Card.Keyword.Killer) && card.zone == Play)
                .addAbility("Killer used", () -> killerUsed.add(card.getId()), true)
                .addTargeting(Zone.Both_Play, target -> Predicates.isEnemyUnit(card.controller).test(target), 1, 1,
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
        Arraylist<Card> acceptedAttackers = new Arraylist<>();
        acceptedAttackers.add(attacker);
        addEvent(com.visitor.game.Event.attack(acceptedAttackers), true);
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
        clearDeadlyCombatSources();
        if (attacker.hasCombatAbility(Card.Keyword.Deadly)) markDeadlyCombatSource(attackerId);
        if (defender.hasCombatAbility(Card.Keyword.Deadly)) markDeadlyCombatSource(defenderId);
        try {
            defender.maybeDieFromAttack();
            attacker.maybeDieFromBlock();
            processEvents();
        } finally {
            clearDeadlyCombatSources();
        }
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
            clearDeadlyCombatSources();
            if (currentAttacker.hasCombatAbility(Card.Keyword.Deadly)) markDeadlyCombatSource(attackerId);
            if (currentDefender.hasCombatAbility(Card.Keyword.Deadly)) markDeadlyCombatSource(defenderId);
            try {
                currentDefender.maybeDieFromAttack();
                currentAttacker.maybeDieFromBlock();
                processEvents();
            } finally {
                clearDeadlyCombatSources();
            }
        }
        if (currentAttacker != null && currentAttacker.damagable != null)
            currentAttacker.damagable.clearCombatTargetData();
        if (currentDefender != null && currentDefender.damagable != null)
            currentDefender.damagable.clearCombatTargetData();
    }

    // Does nothing if called with non-positive amount of damage
    public void dealDamage(UUID sourceId, UUID targetId, Damage damage) {
        if (damage.amount > 0) {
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
    }

    public void dealDamage(UUID sourceId, UUID targetId, int damage) {
        dealDamage(sourceId, targetId, new Damage(damage));
    }

    public void dealDamageToAll(UUID playerId, UUID sourceId, Damage damage) {
        players.values().forEach(p -> dealDamage(sourceId, p.getId(), damage));
        getBothZones(Play).forEach(c -> dealDamage(sourceId, c.getId(), damage));
    }

    /**
     * Damagable Helper Methods
    */



    /** First Strike damage and deaths settle before ordinary attackers/blockers deal damage. */
    void dealCombatDamage() {
        ArrayList<Card> allAttackers = new Arraylist<>(getAllCardsById(attackers));
        ArrayList<Card> allBlockers = new Arraylist<>(getAllCardsById(blockers));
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
        clearDeadlyCombatSources();
        allAttackers.forEach(a -> { if (a.zone == Play && a.hasCombatAbility(Card.Keyword.Deadly)) markDeadlyCombatSource(a.getId()); });
        allBlockers.forEach(b -> { if (b.zone == Play && b.hasCombatAbility(Card.Keyword.Deadly)) markDeadlyCombatSource(b.getId()); });
        try {
            allAttackers.forEach(Card::maybeDieFromBlock);
            allBlockers.forEach(Card::maybeDieFromAttack);
            processEvents();
        } finally {
            clearDeadlyCombatSources();
        }

        ArrayList<Card> normalAttackers = new Arraylist<>(getAllCardsById(attackers));
        normalAttackers.removeIf(a -> firstStrikeAttackerIds.contains(a.getId()));
        ArrayList<Card> normalBlockers = new Arraylist<>(getAllCardsById(blockers));
        normalBlockers.removeIf(c -> firstStrikeBlockerIds.contains(c.getId()));

        normalAttackers.forEach(Card::dealAttackDamage);
        normalBlockers.forEach(Card::dealBlockDamage);
        clearDeadlyCombatSources();
        allAttackers.forEach(a -> { if (a.zone == Play && a.hasCombatAbility(Card.Keyword.Deadly)) markDeadlyCombatSource(a.getId()); });
        allBlockers.forEach(b -> { if (b.zone == Play && b.hasCombatAbility(Card.Keyword.Deadly)) markDeadlyCombatSource(b.getId()); });
        try {
            allAttackers.forEach(Card::maybeDieFromBlock);
            allBlockers.forEach(Card::maybeDieFromAttack);
            processEvents();
        } finally {
            clearDeadlyCombatSources();
        }
    }

    void unsetAttackers() {
        attackers.forEach(u -> getCard(u).unsetAttacking());
        attackers.clear();
    }

    void unsetBlockers() {
        blockers.forEach(u -> getCard(u).unsetBlocking());
        blockers.clear();
        processEvents();
    }


    public void assignDamage(UUID id, Arraylist<UUID> possibleTargets, Damage damage, boolean trample) {
        out.println("Updating players from assignDamage. AP: " + activePlayer);
        updatePlayers();
        Arraylist<Types.DamageAssignment> assignedDamages = assignDamage(turnPlayer, id, possibleTargets, damage.amount, trample);
        out.println("Damage distribution: " + assignedDamages);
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
