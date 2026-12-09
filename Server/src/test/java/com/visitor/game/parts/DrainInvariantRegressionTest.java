package com.visitor.game.parts;

import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import static org.junit.Assert.*;

/** Drain must validate participants atomically and credit only actual health removed. */
public class DrainInvariantRegressionTest {
    @Test public void missingTargetOrPlayerDoesNotMutateHealth() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper target = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            int health = target.getHealth();
            int playerHealth = f.player.damagable.getHealth();
            f.game.drain(f.player.getId(), java.util.UUID.randomUUID(), 2);
            f.game.drain(java.util.UUID.randomUUID(), target.getId(), 2);
            f.game.drain(null, target.getId(), 2);
            f.game.drain(f.player.getId(), null, 2);
            assertEquals(health, target.getHealth());
            assertEquals(playerHealth, f.player.damagable.getHealth());
            assertEquals(Base.Zone.Play, target.zone);
        }
    }

    @Test public void departedTargetAndNonpositiveAmountAreNoOps() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper target = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            int health = target.getHealth();
            int playerHealth = f.player.damagable.getHealth();
            f.game.drain(f.player.getId(), target.getId(), 0);
            f.game.drain(f.player.getId(), target.getId(), -2);
            assertEquals(health, target.getHealth());
            target.moveToZone(Base.Zone.Hand);
            f.game.drain(f.player.getId(), target.getId(), 2);
            assertEquals(health, target.getHealth());
            assertEquals(playerHealth, f.player.damagable.getHealth());
        }
    }

    @Test public void validDrainCreditsOnlyHealthActuallyRemoved() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper target = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            int before = f.player.damagable.getHealth();
            f.game.drain(f.player.getId(), target.getId(), 3);
            assertEquals(Base.Zone.Discard_Pile, target.zone);
            assertEquals(before + 1, f.player.damagable.getHealth());
        }
    }
}
