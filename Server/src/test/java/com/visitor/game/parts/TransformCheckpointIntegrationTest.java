package com.visitor.game.parts;

import com.visitor.game.PendingTransform;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import static org.junit.Assert.*;

public class TransformCheckpointIntegrationTest {
    @Test public void queuedTransformRunsBeforePhaseAdvances() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper card = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            PendingTransform request = new PendingTransform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
            assertTrue(f.game.enqueuePendingTransform(request));
            f.game.setTransformCheckpointExecutor(pending -> {
                assertSame(card, pending.card());
                card.getTransformProgress().markTransformedFrom(pending.sourceId());
            });
            f.game.changePhase();
            assertEquals(0, f.game.pendingTransformCount());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            assertEquals("base.PredictiveDrone", card.getTransformProgress().transformedDestination());
        }
    }

    @Test public void missingOrFailingTransformExecutorBlocksPhaseAndRetainsRequest() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper card = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            PendingTransform request = new PendingTransform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
            f.game.enqueuePendingTransform(request);
            f.game.changePhase();
            assertEquals(com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
            assertEquals(1, f.game.pendingTransformCount());
            f.game.setTransformCheckpointExecutor(pending -> { throw new IllegalStateException("Transition incomplete"); });
            assertThrows(IllegalStateException.class, f.game::changePhase);
            assertEquals(com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
            assertEquals(1, f.game.pendingTransformCount());
        }
    }
}
