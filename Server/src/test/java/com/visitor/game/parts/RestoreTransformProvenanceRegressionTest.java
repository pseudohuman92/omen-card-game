package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.game.Event;
import com.visitor.sets.base.AlphaPredator;
import com.visitor.sets.base.ApexPredator;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import static org.junit.Assert.*;

/** Restore must create a fresh physical identity without erasing an evolved printed form. */
public class RestoreTransformProvenanceRegressionTest {
    @Test public void restoreOrdinaryDiscardedUnitUsesFreshIdentityAndPrintedStats() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper original = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            original.addAttackAndHealth(4, 4, false);
            original.moveToZone(Base.Zone.Discard_Pile);
            Card restored = f.game.restore(original.getId());
            assertNotNull(restored);
            assertTrue(restored instanceof Stormtrooper);
            assertNotEquals(original.getId(), restored.getId());
            assertEquals(1, restored.getAttack());
            assertEquals(Base.Zone.None, restored.zone);
            assertNull(f.game.getCard(original.getId()));
        }
    }

    @Test public void restoreEvolvedDiscardedUnitKeepsDestinationAndFreshIdentity() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            AlphaPredator predator = f.play(new AlphaPredator(f.game, f.player.getId()), f.player);
            Stormtrooper first = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            Stormtrooper second = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            predator.triggeringForTransform().checkEvent(Event.death(first, predator.getId()));
            predator.triggeringForTransform().checkEvent(Event.death(second, predator.getId()));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            Card evolved = f.game.getCard(predator.getId());
            assertTrue(evolved instanceof ApexPredator);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            Card restored = f.game.restore(evolved.getId());
            assertNotNull(restored);
            assertTrue(restored instanceof ApexPredator);
            assertNotEquals(evolved.getId(), restored.getId());
            assertEquals("base.AlphaPredator", restored.getTransforming().sourceFormId());
            assertEquals("base.ApexPredator", restored.getTransformProgress().transformedDestination());
            assertEquals(Base.Zone.None, restored.zone);
            assertNull(f.game.getCard(evolved.getId()));
        }
    }
}
