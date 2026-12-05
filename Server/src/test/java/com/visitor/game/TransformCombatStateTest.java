package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import java.util.UUID;
import static org.junit.Assert.*;

public class TransformCombatStateTest {
    @Test public void printedStatsChangeWithoutHealingOrRefreshing() {
        Card card = new Stormtrooper(new com.visitor.game.parts.Game(), UUID.randomUUID());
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

    @Test public void invalidPrintedStatsLeaveCombatStateUnchanged() {
        Card card = new Stormtrooper(new com.visitor.game.parts.Game(), UUID.randomUUID());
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
}
