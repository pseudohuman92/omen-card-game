package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import java.util.Collections;
import java.util.UUID;
import static org.junit.Assert.*;

public class TransformFormRegistryTest {
    @Test public void registryRequiresEveryApprovedCatalogueSourceAndValidatesDestination() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            TransformFormRegistry registry = new TransformFormRegistry();
            assertEquals(TransformCatalog.links().size(), registry.missingSources().size());
            for (String source : TransformCatalog.links().keySet()) {
                String destination = TransformCatalog.destinationFor(source);
                registry.register(source, live -> new TransformFormDefinition(destination,
                        new Stormtrooper(fixture.game, live.controller), Collections.emptyList(), Collections.emptyList()));
            }
            assertTrue(registry.isComplete());
            registry.requireComplete();
            assertThrows(IllegalStateException.class, () -> registry.register(
                    TransformCatalog.links().keySet().iterator().next(), live -> null));
            assertThrows(IllegalArgumentException.class, () -> registry.register("base.Unknown", live -> null));
        }
    }

    @Test public void sourceOwnedRegistrationUsesApprovedDestinationAndIntrinsicHandlers() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            TransformFormRegistry registry = new TransformFormRegistry();
            registry.registerSourceOwned("base.CitadelConstructionSite");
            assertThrows(IllegalStateException.class,
                    () -> registry.registerSourceOwned("base.CitadelConstructionSite"));
            assertThrows(IllegalArgumentException.class,
                    () -> registry.registerSourceOwned("base.Unknown"));
            com.visitor.sets.base.CitadelConstructionSite source =
                    new com.visitor.sets.base.CitadelConstructionSite(fixture.game, fixture.player.getId());
            TransformFormDefinition definition = registry.create(
                    new PendingTransform(source, "base.CitadelConstructionSite", "base.TheIronCitadel"));
            assertEquals("base.TheIronCitadel", definition.destinationId());
        }
    }

    @Test public void everyApprovedTransformUsesSourceOwnedRegistration() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            TransformFormRegistry registry = new TransformFormRegistry();
            TransformDestinationFactories.registerImplemented(registry);
            assertTrue(registry.missingSources().toString(), registry.isComplete());
            for (String sourceId : TransformCatalog.links().keySet()) {
                String className = "com.visitor.sets.base." + sourceId.substring("base.".length());
                Class<?> type = Class.forName(className);
                Card source = (Card) type.getConstructor(com.visitor.game.parts.Game.class, UUID.class)
                        .newInstance(fixture.game, fixture.player.getId());
                PendingTransform pending = new PendingTransform(source, sourceId,
                        TransformCatalog.destinationFor(sourceId));
                TransformFormDefinition definition = registry.create(pending);
                assertEquals(TransformCatalog.destinationFor(sourceId),
                        definition.destinationId());
            }
        }
    }

    @Test public void incompleteRegistryCannotConstructLiveCheckpointExecutor() {
        assertThrows(IllegalStateException.class, () -> new TransformCheckpointTransaction(
                new com.visitor.game.parts.Game(), new TransformFormRegistry()));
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
            assertEquals("Stormtrooper", live.name);
            assertFalse(live.getTransformProgress().isTransformed());
        }
    }
}
