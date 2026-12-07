package com.visitor.game.parts;

import com.visitor.game.Event;
import com.visitor.sets.base.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Real damage, permanent growth and threshold checks on authoritative engine objects. */
public class CardLifecycleThresholdRegressionTest {
    @Test public void overseerHealsOnlyOtherAlliedPermanentAttackGains() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            EvolutionaryOverseer observer = f.play(new EvolutionaryOverseer(f.game, f.player.getId()), f.player);
            observer.enterPlay();
            Stormtrooper ally = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            ally.addAttackAndHealth(0, 2, false);
            f.game.dealDamage(enemy.getId(), ally.getId(), 1);
            f.game.processEvents();
            int wounded = ally.getHealth();
            assertTrue(wounded < ally.getMaxHealth());
            ally.addAttackAndHealth(1, 0, true);
            f.game.processEvents();
            assertEquals(wounded, ally.getHealth());
            enemy.addAttackAndHealth(1, 0, false);
            f.game.processEvents();
            assertEquals(wounded, ally.getHealth());
            ally.addAttackAndHealth(1, 0, false);
            f.game.processEvents();
            assertEquals(wounded + 1, ally.getHealth());
        }
    }

    @Test public void dominionAndTotalWarThresholdsRequireControllerTurnAndEnoughCounters() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            AbsoluteDominion dominion = f.play(new AbsoluteDominion(f.game, f.player.getId()), f.player);
            TotalWar war = f.play(new TotalWar(f.game, f.player.getId()), f.player);
            dominion.enterPlay();
            war.enterPlay();
            dominion.addCounters("dominion", 4);
            war.addCounters("assault", 24);
            f.game.addEvent(Event.turnEnd(f.opponent.getId()), true);
            assertFalse(f.game.isEnded());
            f.game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertFalse(f.game.isEnded());
            assertTrue(dominion.hasCounters("dominion", 4));
            assertTrue(war.hasCounters("assault", 24));
        }
    }

    @Test public void finalEvolutionRejectsOrdinaryUntransformedUnits() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TheFinalEvolution evolution = f.play(new TheFinalEvolution(f.game, f.player.getId()), f.player);
            evolution.enterPlay();
            for (int i = 0; i < 3; i++) {
                Stormtrooper unit = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
                unit.addAttackAndHealth(10, 10, false);
            }
            f.game.processEvents();
            f.game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertFalse(f.game.isEnded());
        }
    }
}
