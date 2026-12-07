package com.visitor.game.parts;

import com.visitor.sets.base.AegisCommander;
import com.visitor.sets.base.AegisHighCommander;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import static org.junit.Assert.*;

/** Command counts other ready allies, with independent thresholds and immediate recalculation. */
public class CommandAuraRegressionTest {
    @Test public void commanderCommandAuraTracksReadyAllies() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            AegisCommander source = f.play(new AegisCommander(f.game, f.player.getId()), f.player);
            Stormtrooper first = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper second = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            assertEquals(1, source.getContinuousAttackBonusFor(first));
            second.deplete();
            assertEquals(0, source.getContinuousAttackBonusFor(first));
            assertEquals(0, source.getContinuousHealthBonusFor(first));
        }
    }

    @Test public void highCommanderThresholdsStackAndExcludeSource() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            AegisHighCommander source = f.play(new AegisHighCommander(f.game, f.player.getId()), f.player);
            Stormtrooper first = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper second = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper third = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            assertEquals(2, source.getContinuousAttackBonusFor(first));
            assertEquals(2, source.getContinuousHealthBonusFor(first));
            third.deplete();
            assertEquals(1, source.getContinuousAttackBonusFor(first));
            second.deplete();
            assertEquals(0, source.getContinuousHealthBonusFor(first));
            assertEquals(0, source.getContinuousAttackBonusFor(source));
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            assertEquals(0, source.getContinuousAttackBonusFor(enemy));
        }
    }
}
