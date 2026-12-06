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
    @Test public void gameInstallsCompleteRegistryBackedExecutorAndProcessesRealTransactionAtPhaseCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper card = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            com.visitor.game.TransformFormRegistry registry = new com.visitor.game.TransformFormRegistry();
            for (String source : com.visitor.game.TransformCatalog.links().keySet()) {
                String destination = com.visitor.game.TransformCatalog.destinationFor(source);
                registry.register(source, live -> new com.visitor.game.TransformFormDefinition(destination,
                        new Stormtrooper(f.game, live.controller),
                        java.util.Collections.emptyList(), java.util.Collections.emptyList()));
            }
            f.game.installTransformFormRegistry(registry);
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    card, "base.ExperimentalDrone", "base.PredictiveDrone")));
            f.game.changePhase();
            assertEquals(0, f.game.pendingTransformCount());
            assertEquals("base.PredictiveDrone", card.getTransformProgress().transformedDestination());
            com.visitor.card.Card active = f.game.getCard(card.getId());
            assertNotSame(card, active);
            assertEquals(card.getId(), active.getId());
            assertSame(active, active.getTransforming().activeForm());
            assertTrue(active.toCardMessage().hasTransforming());
            assertEquals("base.ExperimentalDrone", active.toCardMessage().getTransforming().getSourceFormId());
            assertEquals("base.PredictiveDrone", active.toCardMessage().getTransforming().getDestinationFormId());
            assertTrue(active.toCardMessage().getTransforming().getTransformed());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
        }
    }

}
