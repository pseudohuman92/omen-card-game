package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import java.util.Collections;
import java.util.UUID;
import static org.junit.Assert.*;

public class TransformSourceOwnedDefinitionTest {
    @Test public void allApprovedSourcesHaveDistinctValidDestinationDefinitions() throws Exception {
        assertEquals(26, TransformCatalog.links().size());
        try (GameTestFixture fixture = new GameTestFixture()) {
            for (java.util.Map.Entry<String, String> entry : TransformCatalog.links().entrySet()) {
                String sourceId = entry.getKey();
                Class<?> type = Class.forName("com.visitor.sets.base."
                        + sourceId.substring("base.".length()));
                Card source = (Card) type.getConstructor(com.visitor.game.parts.Game.class, UUID.class)
                        .newInstance(fixture.game, fixture.player.getId());
                TransformFormDefinition definition =
                        TransformCheckpointTransaction.sourceOwnedDefinition(source, entry.getValue());
                assertEquals(sourceId, entry.getValue(), definition.destinationId());
                assertFalse(sourceId, source.getTransformProgress().isTransformed());
            }
        }
    }

    @Test public void rejectsUnknownMissingAndMismatchedSourceOwnedDefinitions() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Stormtrooper unknown = new Stormtrooper(fixture.game, fixture.player.getId());
            assertThrows(IllegalArgumentException.class, () ->
                    TransformCheckpointTransaction.sourceOwnedDefinition(unknown, "base.PredictiveDrone"));
            com.visitor.sets.base.CitadelConstructionSite source =
                    new com.visitor.sets.base.CitadelConstructionSite(fixture.game, fixture.player.getId());
            assertThrows(IllegalArgumentException.class, () ->
                    TransformCheckpointTransaction.sourceOwnedDefinition(source, "base.Unknown"));
            assertThrows(IllegalArgumentException.class, () ->
                    TransformCheckpointTransaction.sourceOwnedDefinition(source, null));
            assertThrows(IllegalArgumentException.class, () ->
                    TransformCheckpointTransaction.sourceOwnedDefinition(null, "base.TheIronCitadel"));
            assertEquals("base.TheIronCitadel",
                    TransformCheckpointTransaction.sourceOwnedDefinition(source, "base.TheIronCitadel")
                            .destinationId());
        }
    }

    @Test public void injectedFactoryRejectsMissingDependencies() {
        com.visitor.game.parts.Game game = new com.visitor.game.parts.Game();
        assertThrows(IllegalArgumentException.class, () -> game.installTransformFactories(null, (c, id) -> null));
        assertThrows(IllegalArgumentException.class, () -> game.installTransformFactories(p -> null, null));
    }

    @Test public void transactionRestoresPrintedMetadataAndHandlersWhenAttachmentStageFails() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Stormtrooper live = fixture.play(new Stormtrooper(fixture.game, fixture.player.getId()), fixture.player);
            UUID identity = live.getId();
            Stormtrooper prototype = new Stormtrooper(fixture.game, fixture.player.getId());
            prototype.name = "Failed Evolved Form";
            TransformFormDefinition definition = new TransformFormDefinition("base.PredictiveDrone", prototype,
                    Collections.emptyList(), Collections.emptyList());
            PendingTransform request = new PendingTransform(live, "base.ExperimentalDrone", "base.PredictiveDrone");
            // Force failure after replacement installation but before Transform event/commit.
            TransformCheckpointTransaction failing = new TransformCheckpointTransaction(fixture.game,
                    pending -> definition, card -> { throw new IllegalStateException("attachment reconciliation failed"); },
                    event -> {}, () -> {});
            assertThrows(IllegalStateException.class, () -> failing.execute(request));
            assertEquals(identity, live.getId());
            assertEquals("Cinder Militant", live.name);
            assertFalse(live.getTransformProgress().isTransformed());
        }
    }
}
