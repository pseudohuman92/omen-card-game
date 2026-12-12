package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.sets.base.CinderMilitant;
import org.junit.Test;
import java.util.UUID;
import static org.junit.Assert.*;

public class TransformCombatStateTest {
    @Test public void printedStatsChangeWithoutHealingOrRefreshing() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        int attack = card.damagable.getPrintedAttack();
        int health = card.damagable.getPrintedHealth();
        int beforeHealth = card.getHealth();
        card.addAttackAndHealth(2, 2, false);
        card.addAttackAndHealth(1, 1, true);
        card.damagable.applyTransformedPrintedStats(attack + 3, health + 4, 2);
        assertEquals(attack + 3, card.damagable.getPrintedAttack());
        assertEquals(health + 4, card.damagable.getPrintedHealth());
        assertEquals(attack + 6, card.getAttack());
        assertEquals(beforeHealth + 7, card.getHealth());
        assertEquals(2, card.getShields());
        card.damagable.removeShield(1);
        card.damagable.applyTransformedPrintedStats(attack + 4, health + 5, 3);
        assertEquals(2, card.getShields()); // One spent shield stays spent.
    }

    @Test public void combatSnapshotRetainsRuntimeFlagsAndTemporaryBonuses() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        card.deplete();
        card.addAttackAndHealth(1, 2, true);
        com.visitor.card.properties.Damagable.TransformCombatSnapshot before = card.damagable.transformCombatSnapshot();
        UUID id = card.getId();
        int attack = before.printedAttack(), health = before.printedHealth();
        card.damagable.applyTransformedPrintedStats(attack + 2, health + 3, 1);
        com.visitor.card.properties.Damagable.TransformCombatSnapshot after = card.damagable.transformCombatSnapshot();
        assertEquals(id, card.getId());
        assertTrue(card.isDepleted());
        assertEquals(before.temporaryAttack(), after.temporaryAttack());
        assertEquals(before.temporaryHealth(), after.temporaryHealth());
        assertEquals(before.deploying(), after.deploying());
        assertEquals(before.attackedThisTurn(), after.attackedThisTurn());
        assertEquals(before.blockedAttacker(), after.blockedAttacker());
        assertEquals(before.blockedBy(), after.blockedBy());
        assertEquals(before.attackTarget(), after.attackTarget());
        assertEquals(attack + 2, after.printedAttack());
        assertEquals(health + 3, after.printedHealth());
    }

    @Test public void overflowingTransformStatsAreAtomic() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        card.addAttackAndHealth(2, 2, false);
        com.visitor.card.properties.Damagable.TransformCombatSnapshot before = card.damagable.transformCombatSnapshot();
        assertThrows(ArithmeticException.class, () ->
                card.damagable.applyTransformedPrintedStats(Integer.MAX_VALUE, before.printedHealth(), before.printedShield()));
        com.visitor.card.properties.Damagable.TransformCombatSnapshot after = card.damagable.transformCombatSnapshot();
        assertEquals(before.printedAttack(), after.printedAttack());
        assertEquals(before.attack(), after.attack());
        assertEquals(before.health(), after.health());
        assertEquals(before.maxHealth(), after.maxHealth());
        assertEquals(before.shield(), after.shield());
        assertEquals(before.maxShield(), after.maxShield());
        card.damagable.applyTransformedPrintedStats(before.printedAttack() + 1, before.printedHealth() + 1, before.printedShield());
        assertEquals(before.attack() + 1, card.damagable.transformCombatSnapshot().attack());
    }

    @Test public void shieldCapacityReplacementPreservesSpentCapacityAcrossForms() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        int attack = card.damagable.getPrintedAttack();
        int health = card.damagable.getPrintedHealth();
        card.damagable.applyTransformedPrintedStats(attack, health, Integer.MAX_VALUE);
        card.damagable.removeShield(2);
        card.damagable.applyTransformedPrintedStats(attack, health, 1);
        assertEquals(0, card.getShields());
        card.damagable.applyTransformedPrintedStats(attack, health, 4);
        assertEquals(3, card.getShields()); // Spent capacity is bounded by the prior maximum.
        assertEquals(4, card.damagable.transformCombatSnapshot().maxShield());
    }

    @Test public void shieldCapacityReductionToZeroPreservesValidLargeSpentState() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        int attack = card.damagable.getPrintedAttack();
        int health = card.damagable.getPrintedHealth();
        card.damagable.applyTransformedPrintedStats(attack, health, Integer.MAX_VALUE);
        card.damagable.removeShield(Integer.MAX_VALUE);
        card.damagable.applyTransformedPrintedStats(attack, health, 0);
        assertEquals(0, card.getShields());
        assertEquals(0, card.damagable.transformCombatSnapshot().maxShield());
        card.damagable.applyTransformedPrintedStats(attack, health, 3);
        assertEquals(3, card.getShields());
    }

    @Test public void transformPreservesCombatLocksAndDamageHistorySnapshot() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        card.damagable.lockDuringNextControllerTurn();
        com.visitor.card.properties.Damagable.TransformCombatSnapshot before = card.damagable.transformCombatSnapshot();
        card.damagable.applyTransformedPrintedStats(before.printedAttack() + 1, before.printedHealth() + 1, before.printedShield());
        com.visitor.card.properties.Damagable.TransformCombatSnapshot after = card.damagable.transformCombatSnapshot();
        assertTrue(before.lockNextControllerTurn());
        assertEquals(before.lockNextControllerTurn(), after.lockNextControllerTurn());
        assertEquals(before.lockedThisControllerTurn(), after.lockedThisControllerTurn());
        assertEquals(before.receivedDeadlyCombatDamage(), after.receivedDeadlyCombatDamage());
        assertEquals(before.lastCombatDamageSource(), after.lastCombatDamageSource());
    }

    @Test public void transformPreservesActiveLockAcrossControllerTurnCheckpoint() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        card.damagable.lockDuringNextControllerTurn();
        card.damagable.newTurn();
        com.visitor.card.properties.Damagable.TransformCombatSnapshot before = card.damagable.transformCombatSnapshot();
        assertTrue(before.lockedThisControllerTurn());
        assertFalse(before.lockNextControllerTurn());
        card.damagable.applyTransformedPrintedStats(before.printedAttack() + 1,
                before.printedHealth() + 1, before.printedShield());
        com.visitor.card.properties.Damagable.TransformCombatSnapshot after = card.damagable.transformCombatSnapshot();
        assertTrue(after.lockedThisControllerTurn());
        assertFalse(after.lockNextControllerTurn());
        assertEquals(before.attackedThisTurn(), after.attackedThisTurn());
        assertEquals(before.deploying(), after.deploying());
    }

    @Test public void transformPreservesActiveCombatAssignmentsAndDepletion() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        UUID target = UUID.randomUUID();
        UUID blocker = UUID.randomUUID();
        card.damagable.setAttacking(target);
        card.damagable.addBlocker(blocker);
        card.damagable.markAttackedThisTurn();
        card.damagable.setDeploying();
        com.visitor.card.properties.Damagable.TransformCombatSnapshot before = card.damagable.transformCombatSnapshot();
        assertTrue(card.isDepleted());
        assertEquals(target, before.attackTarget());
        assertEquals(blocker, before.blockedBy());
        card.damagable.applyTransformedPrintedStats(before.printedAttack() + 2,
                before.printedHealth() + 1, before.printedShield());
        com.visitor.card.properties.Damagable.TransformCombatSnapshot after = card.damagable.transformCombatSnapshot();
        assertTrue(card.isDepleted());
        assertEquals(before.attackTarget(), after.attackTarget());
        assertEquals(before.blockedBy(), after.blockedBy());
        assertTrue(after.attackedThisTurn());
        assertTrue(after.deploying());
    }

    @Test public void transformPreservesActiveBlockerAssignmentAndDepletion() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        UUID attacker = UUID.randomUUID();
        card.damagable.setBlocking(attacker);
        com.visitor.card.properties.Damagable.TransformCombatSnapshot before = card.damagable.transformCombatSnapshot();
        assertTrue(card.isDepleted());
        assertEquals(attacker, before.blockedAttacker());
        card.damagable.applyTransformedPrintedStats(before.printedAttack() + 1,
                before.printedHealth() + 2, before.printedShield());
        com.visitor.card.properties.Damagable.TransformCombatSnapshot after = card.damagable.transformCombatSnapshot();
        assertTrue(card.isDepleted());
        assertEquals(attacker, after.blockedAttacker());
        assertEquals(before.attackTarget(), after.attackTarget());
        assertEquals(before.blockedBy(), after.blockedBy());
        assertEquals(before.attackedThisTurn(), after.attackedThisTurn());
    }

    @Test public void transformPreservesTemporaryModifiersDuringCombat() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        UUID attacker = UUID.randomUUID();
        card.damagable.setBlocking(attacker);
        card.addAttackAndHealth(3, 2, true);
        com.visitor.card.properties.Damagable.TransformCombatSnapshot before = card.damagable.transformCombatSnapshot();
        card.damagable.applyTransformedPrintedStats(before.printedAttack() + 2,
                before.printedHealth() + 3, before.printedShield());
        com.visitor.card.properties.Damagable.TransformCombatSnapshot after = card.damagable.transformCombatSnapshot();
        assertEquals(before.temporaryAttack(), after.temporaryAttack());
        assertEquals(before.temporaryHealth(), after.temporaryHealth());
        assertEquals(attacker, after.blockedAttacker());
        assertTrue(card.isDepleted());
        assertEquals(before.attack() + 2, after.attack());
        assertEquals(before.health() + 3, after.health());
    }

    @Test public void transformPreservesPermanentModifiersAndMarkedDamage() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        card.addAttackAndHealth(2, 3, false);
        card.damagable.loseHealth(1);
        com.visitor.card.properties.Damagable.TransformCombatSnapshot before = card.damagable.transformCombatSnapshot();
        int markedDamage = before.maxHealth() - before.health();
        card.damagable.applyTransformedPrintedStats(before.printedAttack() + 1,
                before.printedHealth() + 2, before.printedShield());
        com.visitor.card.properties.Damagable.TransformCombatSnapshot after = card.damagable.transformCombatSnapshot();
        assertEquals(before.persistentAttackBonus(), after.persistentAttackBonus());
        assertEquals(before.persistentHealthBonus(), after.persistentHealthBonus());
        assertEquals(markedDamage, after.maxHealth() - after.health());
        assertEquals(before.attack() + 1, after.attack());
        assertEquals(before.health() + 2, after.health());
    }

    @Test public void transformPreservesTemporaryShieldAndSpentPrintedCapacity() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        int attack = card.damagable.getPrintedAttack();
        int health = card.damagable.getPrintedHealth();
        card.damagable.applyTransformedPrintedStats(attack, health, 5);
        card.damagable.removeShield(2);
        card.damagable.addShield(3, true);
        com.visitor.card.properties.Damagable.TransformCombatSnapshot before = card.damagable.transformCombatSnapshot();
        assertEquals(3, before.temporaryShield());
        card.damagable.applyTransformedPrintedStats(attack + 1, health + 1, 7);
        com.visitor.card.properties.Damagable.TransformCombatSnapshot after = card.damagable.transformCombatSnapshot();
        assertEquals(3, after.temporaryShield());
        assertEquals(5, after.shield());
        assertEquals(8, card.getShields());
        card.damagable.clearTurnly();
        assertEquals(5, card.getShields());
    }

    @Test public void transformPreservesLastingShieldBonusAndSpentCapacity() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        int attack = card.damagable.getPrintedAttack();
        int health = card.damagable.getPrintedHealth();
        card.damagable.applyTransformedPrintedStats(attack, health, 2);
        // Lasting shield grants in Play must not alter the printed baseline.
        card.zone = com.visitor.game.parts.Base.Zone.Play;
        card.damagable.addShield(3, false);
        // This isolated fixture has no registered battlefield container; restore
        // None before the public shield removal's lethal-state callback.
        card.zone = com.visitor.game.parts.Base.Zone.None;
        card.damagable.removeShield(2);
        com.visitor.card.properties.Damagable.TransformCombatSnapshot before = card.damagable.transformCombatSnapshot();
        assertEquals(5, before.maxShield());
        assertEquals(3, before.shield());
        card.damagable.applyTransformedPrintedStats(attack + 1, health + 1, 4);
        com.visitor.card.properties.Damagable.TransformCombatSnapshot after = card.damagable.transformCombatSnapshot();
        assertEquals(7, after.maxShield());
        assertEquals(5, after.shield());
        assertEquals(4, after.printedShield());
        assertEquals(before.maxShield() - before.shield(), after.maxShield() - after.shield());
    }

    @Test public void transformShieldCapacitySurvivesTurnCleanupWithoutRefresh() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        int attack = card.damagable.getPrintedAttack();
        int health = card.damagable.getPrintedHealth();
        card.damagable.applyTransformedPrintedStats(attack, health, 5);
        card.damagable.removeShield(2);
        card.damagable.addShield(2, true);
        card.damagable.applyTransformedPrintedStats(attack + 1, health + 1, 7);
        com.visitor.card.properties.Damagable.TransformCombatSnapshot after = card.damagable.transformCombatSnapshot();
        assertEquals(5, after.shield());
        assertEquals(2, after.temporaryShield());
        assertEquals(7, after.maxShield());
        card.damagable.clearTurnly();
        assertEquals(5, card.getShields());
        assertEquals(7, card.damagable.transformCombatSnapshot().maxShield());
    }

    @Test public void transformShieldCapacityRemainsReadyForTurnEndRegeneration() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        int attack = card.damagable.getPrintedAttack();
        int health = card.damagable.getPrintedHealth();
        card.damagable.applyTransformedPrintedStats(attack, health, 5);
        card.damagable.removeShield(3);
        card.damagable.applyTransformedPrintedStats(attack + 1, health + 1, 7);
        assertEquals(4, card.getShields());
        // The controller's next turn replenishes Shield; end-turn cleanup does not.
        card.zone = com.visitor.game.parts.Base.Zone.Play;
        card.damagable.endTurn();
        assertEquals(4, card.getShields());
        // Standalone combat-state fixture has no registered players; refresh the stat layer directly.
        card.damagable.replenishPermanentShield();
        assertEquals(7, card.getShields());
        assertEquals(7, card.damagable.transformCombatSnapshot().maxShield());
    }

    @Test public void transformPreservesMarkedDamageUntilFreshBattlefieldEntry() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        int attack = card.damagable.getPrintedAttack();
        int health = card.damagable.getPrintedHealth();
        card.damagable.addPersistentAttackAndHealth(1, 2);
        card.damagable.loseHealth(1);
        card.damagable.applyTransformedPrintedStats(attack + 2, health + 3, 1);
        com.visitor.card.properties.Damagable.TransformCombatSnapshot transformed = card.damagable.transformCombatSnapshot();
        assertEquals(1, transformed.maxHealth() - transformed.health());
        card.damagable.resetForBattlefieldEntry();
        com.visitor.card.properties.Damagable.TransformCombatSnapshot entered = card.damagable.transformCombatSnapshot();
        assertEquals(0, entered.maxHealth() - entered.health());
        assertEquals(attack + 3, entered.attack());
        assertEquals(health + 5, entered.health());
        assertEquals(1, entered.shield());
    }

    @Test public void transformedBattlefieldReentryDropsTemporaryCombatBonusesAfterCleanup() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        int attack = card.damagable.getPrintedAttack();
        int health = card.damagable.getPrintedHealth();
        card.damagable.addPersistentAttackAndHealth(2, 1);
        card.addAttackAndHealth(3, 2, true);
        card.damagable.applyTransformedPrintedStats(attack + 1, health + 2, 2);
        card.damagable.clearTurnly();
        card.damagable.resetForBattlefieldEntry();
        com.visitor.card.properties.Damagable.TransformCombatSnapshot entered = card.damagable.transformCombatSnapshot();
        assertEquals(attack + 3, entered.attack());
        assertEquals(health + 3, entered.health());
        assertEquals(0, entered.temporaryAttack());
        assertEquals(0, entered.temporaryHealth());
        assertEquals(2, entered.shield());
    }

    @Test public void transformedBattlefieldReentryResetsSpentShieldToNewPrintedCapacity() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        int attack = card.damagable.getPrintedAttack();
        int health = card.damagable.getPrintedHealth();
        card.damagable.applyTransformedPrintedStats(attack, health, 5);
        card.damagable.removeShield(4);
        card.damagable.applyTransformedPrintedStats(attack + 1, health + 1, 3);
        assertEquals(0, card.getShields());
        card.damagable.resetForBattlefieldEntry();
        com.visitor.card.properties.Damagable.TransformCombatSnapshot entered = card.damagable.transformCombatSnapshot();
        assertEquals(3, entered.shield());
        assertEquals(3, entered.maxShield());
        assertEquals(3, entered.printedShield());
    }

    @Test public void transformPreservesDepletionUntilOrdinaryNewTurn() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        card.deplete();
        card.damagable.setDeploying();
        com.visitor.card.properties.Damagable.TransformCombatSnapshot before = card.damagable.transformCombatSnapshot();
        card.damagable.applyTransformedPrintedStats(before.printedAttack() + 1,
                before.printedHealth() + 1, before.printedShield());
        assertTrue(card.isDepleted());
        assertTrue(card.damagable.transformCombatSnapshot().deploying());
        card.newTurn();
        assertFalse(card.isDepleted());
        assertFalse(card.damagable.transformCombatSnapshot().deploying());
    }

    @Test public void transformPreservesPendingCombatLockThroughNextTurn() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        card.damagable.lockDuringNextControllerTurn();
        com.visitor.card.properties.Damagable.TransformCombatSnapshot before = card.damagable.transformCombatSnapshot();
        assertTrue(before.lockNextControllerTurn());
        card.damagable.applyTransformedPrintedStats(before.printedAttack() + 1,
                before.printedHealth() + 1, before.printedShield());
        card.newTurn();
        com.visitor.card.properties.Damagable.TransformCombatSnapshot active = card.damagable.transformCombatSnapshot();
        assertTrue(active.lockedThisControllerTurn());
        assertFalse(active.lockNextControllerTurn());
        card.newTurn();
        assertFalse(card.damagable.transformCombatSnapshot().lockedThisControllerTurn());
    }

    @Test public void transformPreservesAttackHistoryUntilOrdinaryEndTurn() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        card.damagable.markAttackedThisTurn();
        com.visitor.card.properties.Damagable.TransformCombatSnapshot before = card.damagable.transformCombatSnapshot();
        assertTrue(before.attackedThisTurn());
        card.damagable.applyTransformedPrintedStats(before.printedAttack() + 1,
                before.printedHealth() + 1, before.printedShield());
        assertTrue(card.damagable.transformCombatSnapshot().attackedThisTurn());
        card.damagable.endTurn();
        assertFalse(card.damagable.transformCombatSnapshot().attackedThisTurn());
    }

    @Test public void transformPreservesCombatTargetHistoryUntilEndTurn() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        UUID target = UUID.randomUUID();
        UUID blocker = UUID.randomUUID();
        card.damagable.setAttacking(target);
        card.damagable.addBlocker(blocker);
        com.visitor.card.properties.Damagable.TransformCombatSnapshot before = card.damagable.transformCombatSnapshot();
        card.damagable.applyTransformedPrintedStats(before.printedAttack() + 1,
                before.printedHealth() + 1, before.printedShield());
        com.visitor.card.properties.Damagable.TransformCombatSnapshot after = card.damagable.transformCombatSnapshot();
        assertEquals(target, after.attackTarget());
        assertEquals(blocker, after.blockedBy());
        card.damagable.endTurn();
        com.visitor.card.properties.Damagable.TransformCombatSnapshot ended = card.damagable.transformCombatSnapshot();
        assertNull(ended.attackTarget());
        assertNull(ended.blockedBy());
    }

    @Test public void transformPreservesDeadlyCombatDamageHistoryUntilEndTurn() {
        Card target = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        Card source = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        source.addKeyword(Card.Keyword.Deadly, false);
        target.damagable.receiveDamage(new com.visitor.card.containers.Damage(1, false, true), source);
        com.visitor.card.properties.Damagable.TransformCombatSnapshot before = target.damagable.transformCombatSnapshot();
        assertTrue(before.receivedDeadlyCombatDamage());
        assertEquals(source.getId(), before.lastCombatDamageSource());
        target.damagable.applyTransformedPrintedStats(before.printedAttack() + 1,
                before.printedHealth() + 1, before.printedShield());
        com.visitor.card.properties.Damagable.TransformCombatSnapshot transformed = target.damagable.transformCombatSnapshot();
        assertTrue(transformed.receivedDeadlyCombatDamage());
        assertEquals(source.getId(), transformed.lastCombatDamageSource());
        target.damagable.endTurn();
        com.visitor.card.properties.Damagable.TransformCombatSnapshot ended = target.damagable.transformCombatSnapshot();
        assertFalse(ended.receivedDeadlyCombatDamage());
        assertNull(ended.lastCombatDamageSource());
    }

    @Test public void deadlyCombatLethalEligibilitySurvivesTransformUntilEndTurn() {
        Card target = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        Card source = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        source.addKeyword(Card.Keyword.Deadly, false);
        target.damagable.receiveDamage(new com.visitor.card.containers.Damage(1, false, true), source);
        assertTrue(target.damagable.canDieFromAttack());
        com.visitor.card.properties.Damagable.TransformCombatSnapshot before = target.damagable.transformCombatSnapshot();
        target.damagable.applyTransformedPrintedStats(before.printedAttack() + 1,
                before.printedHealth() + 2, before.printedShield());
        assertTrue(target.damagable.canDieFromAttack());
        assertTrue(target.damagable.canDieFromBlock());
        target.damagable.endTurn();
        assertFalse(target.damagable.canDieFromAttack());
        assertFalse(target.damagable.canDieFromBlock());
    }

    @Test public void invalidPrintedStatsLeaveCombatStateUnchanged() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        int attack = card.getAttack(), health = card.getHealth(), shields = card.getShields();
        assertThrows(IllegalArgumentException.class,
                () -> card.damagable.applyTransformedPrintedStats(-1, 4, 0));
        assertThrows(IllegalArgumentException.class,
                () -> card.damagable.applyTransformedPrintedStats(2, 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> card.damagable.applyTransformedPrintedStats(2, 3, -1));
        assertEquals(attack, card.getAttack());
        assertEquals(health, card.getHealth());
        assertEquals(shields, card.getShields());
    }
    @Test public void shieldRefreshIsControllerTurnOnlyAndDoesNotRestoreTemporaryShield() throws Exception {
        try (com.visitor.game.parts.GameTestFixture f = new com.visitor.game.parts.GameTestFixture()) {
            CinderMilitant ally = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant enemy = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            ally.addShield(3, false);
            enemy.addShield(3, false);
            ally.damagable.removeShield(2);
            enemy.damagable.removeShield(2);
            int allySpent = ally.getShield();
            int enemySpent = enemy.getShield();
            f.player.endTurn();
            f.opponent.endTurn();
            assertEquals(allySpent, ally.getShield());
            assertEquals(enemySpent, enemy.getShield());
            f.player.newTurn();
            assertEquals(ally.damagable.transformCombatSnapshot().maxShield(), ally.getShield());
            assertEquals(enemySpent, enemy.getShield());
            ally.addShield(2, true);
            f.player.endTurn();
            assertEquals(ally.damagable.transformCombatSnapshot().maxShield(), ally.getShield());
            f.opponent.newTurn();
            assertEquals(enemy.damagable.transformCombatSnapshot().maxShield(), enemy.getShield());
        }
    }

}
