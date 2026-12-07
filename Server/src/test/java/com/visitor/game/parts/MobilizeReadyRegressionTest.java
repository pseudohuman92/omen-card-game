package com.visitor.game.parts;

import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import static org.junit.Assert.*;

/** Suppression and Mobilize never perform full turn cleanup. */
public class MobilizeReadyRegressionTest {
    @Test public void suppressionStacksAndConsumesOnePerReadyStep() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper unit = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            unit.deplete();
            unit.addCounters("suppression", 2);
            assertFalse(unit.readyIndependently());
            assertFalse(unit.readyByMobilize());
            assertTrue(unit.hasCounters("suppression", 1));
            assertTrue(unit.isDepleted());
            unit.newTurn();
            assertFalse(unit.hasCounters("suppression", 1));
            assertTrue(unit.isDepleted());
            assertTrue(unit.readyByMobilize());
            assertFalse(unit.isDepleted());
        }
    }

    @Test public void mobilizeDoesNotResetAttackHistory() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper unit = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            unit.markAttackedThisTurn();
            unit.deplete();
            assertTrue(unit.readyByMobilize());
            assertTrue(unit.attackedThisTurn());
            assertFalse(unit.readyByMobilize());
        }
    }
}
