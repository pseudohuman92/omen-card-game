package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import static org.junit.Assert.*;

/** Real combat waves must not reclassify attackers when first-wave triggers change keywords. */
public class FirstStrikeWaveSnapshotRegressionTest {
    @Test public void losingFirstStrikeDuringFirstWaveDoesNotDealDamageTwice() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper attacker = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            attacker.addKeyword(Card.Keyword.FirstStrike, false);
            attacker.damagable.setAttacking(f.opponent.getId());
            f.game.attackers.add(attacker.getId());
            Stormtrooper observer = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            observer.triggeringForTransform().addEventChecker(EventChecker.damageChecker(f.game, observer,
                    (source, target, damage) -> source == attacker && target.equals(f.opponent.getId())
                            && damage.combat && damage.amount > 0,
                    (source, target, damage) -> attacker.removeKeyword(Card.Keyword.FirstStrike)));
            observer.enterPlay();
            int before = f.opponent.damagable.getHealth();
            f.game.dealCombatDamage();
            assertFalse(attacker.hasKeyword(Card.Keyword.FirstStrike));
            assertEquals("First-wave attacker cannot deal ordinary-wave damage", before - 1,
                    f.opponent.damagable.getHealth());
        }
    }

    @Test public void gainingFirstStrikeDuringFirstWaveDoesNotSkipOrdinaryDamage() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper first = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            first.addKeyword(Card.Keyword.FirstStrike, false);
            first.damagable.setAttacking(f.opponent.getId());
            f.game.attackers.add(first.getId());
            Stormtrooper ordinary = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            ordinary.damagable.setAttacking(f.opponent.getId());
            f.game.attackers.add(ordinary.getId());
            Stormtrooper observer = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            observer.triggeringForTransform().addEventChecker(EventChecker.damageChecker(f.game, observer,
                    (source, target, damage) -> source == first && target.equals(f.opponent.getId())
                            && damage.combat && damage.amount > 0,
                    (source, target, damage) -> ordinary.addKeyword(Card.Keyword.FirstStrike, false)));
            observer.enterPlay();
            int before = f.opponent.damagable.getHealth();
            f.game.dealCombatDamage();
            assertTrue(ordinary.hasKeyword(Card.Keyword.FirstStrike));
            assertEquals("Ordinary-wave attacker remains eligible after gaining First Strike",
                    before - 2, f.opponent.damagable.getHealth());
        }
    }
}
