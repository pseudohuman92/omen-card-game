package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.game.Event;
import com.visitor.sets.base.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Approved Mobilize and Command behavior at threshold boundaries. */
public class MobilizeCommandCardsTest {
    @Test public void headquartersCommandSixAuraRecalculates() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            DirectorateHeadquarters h = f.play(new DirectorateHeadquarters(f.game, f.player.getId()), f.player);
            Stormtrooper[] units = new Stormtrooper[6];
            for (int i = 0; i < units.length; i++) units[i] = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            assertEquals(2, h.getContinuousAttackBonusFor(units[0]));
            assertEquals(2, h.getContinuousHealthBonusFor(units[0]));
            units[5].deplete();
            assertEquals(0, h.getContinuousAttackBonusFor(units[0]));
            assertEquals(0, h.getContinuousHealthBonusFor(units[0]));
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            assertEquals(0, h.getContinuousAttackBonusFor(enemy));
        }
    }

    @Test public void coordinatorCommandThreeExcludesItself() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            LogisticsCoordinator coordinator = f.play(new LogisticsCoordinator(f.game, f.player.getId()), f.player);
            Stormtrooper a = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper b = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper c = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            assertEquals(1, coordinator.getContinuousHealthBonusFor(a));
            c.deplete();
            assertEquals(0, coordinator.getContinuousHealthBonusFor(a));
            assertEquals(0, coordinator.getContinuousHealthBonusFor(coordinator));
        }
    }

    @Test public void coordinatorObservesMobilizeOnlyOnAlliedUnits() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            LogisticsCoordinator coordinator = f.play(new LogisticsCoordinator(f.game, f.player.getId()), f.player);
            coordinator.enterPlay();
            Stormtrooper ally = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            int shield = ally.getShield();
            f.game.addEvent(Event.mobilized(coordinator.getId(), ally), true);
            assertEquals(shield + 1, ally.getShield());
            int enemyShield = enemy.getShield();
            f.game.addEvent(Event.mobilized(coordinator.getId(), enemy), true);
            assertEquals(enemyShield, enemy.getShield());
        }
    }
}
