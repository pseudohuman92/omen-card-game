package com.visitor.game.parts;

import com.visitor.game.PendingTransform;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import static org.junit.Assert.*;

public class TransformCheckpointPriorityLifecycleTest {
    @Test public void firstPriorityPassDefersQueuedTransformUntilCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper source = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(source,
                    "base.ExperimentalDrone", "base.PredictiveDrone")));
            java.util.concurrent.atomic.AtomicInteger executed = new java.util.concurrent.atomic.AtomicInteger();
            f.game.setTransformCheckpointExecutor(pending -> executed.incrementAndGet());
            f.game.pass(f.player.getId());
            assertEquals(1, f.game.passCount);
            assertEquals(f.opponent.getId(), f.game.activePlayer);
            assertEquals(1, f.game.pendingTransformCount());
            assertEquals(0, executed.get());
            assertEquals(com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
        }
    }

    @Test public void secondPriorityPassExecutesTransformBeforeAdvancingPhase() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper source = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(source,
                    "base.ExperimentalDrone", "base.PredictiveDrone")));
            java.util.concurrent.atomic.AtomicInteger executed = new java.util.concurrent.atomic.AtomicInteger();
            f.game.setTransformCheckpointExecutor(pending -> {
                assertSame(source, pending.card());
                assertEquals(com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
                pending.card().getTransformProgress().markTransformedFrom(pending.sourceId());
                executed.incrementAndGet();
            });
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            assertEquals(1, executed.get());
            assertEquals(0, f.game.pendingTransformCount());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
        }
    }

    @Test public void wrongPriorityPassCannotAdvancePendingTransform() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper source = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(source,
                    "base.ExperimentalDrone", "base.PredictiveDrone")));
            java.util.concurrent.atomic.AtomicInteger executed = new java.util.concurrent.atomic.AtomicInteger();
            f.game.setTransformCheckpointExecutor(pending -> executed.incrementAndGet());
            assertThrows(com.visitor.game.IllegalGameActionException.class,
                    () -> f.game.pass(f.opponent.getId()));
            assertEquals(0, f.game.passCount);
            assertEquals(1, f.game.pendingTransformCount());
            assertEquals(0, executed.get());
            assertEquals(f.player.getId(), f.game.activePlayer);
        }
    }

    @Test public void missingTransformExecutorBlocksSecondPriorityPassPhaseAdvance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper source = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(source,
                    "base.ExperimentalDrone", "base.PredictiveDrone")));
            f.game.setTransformCheckpointExecutor(null);
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            assertEquals(com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
            assertEquals(1, f.game.pendingTransformCount());
            assertSame(source, f.game.getCard(source.getId()));
        }
    }

    @Test public void failingTransformExecutorOnSecondPriorityPassRetainsSourceAndRequest() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper source = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(source,
                    "base.ExperimentalDrone", "base.PredictiveDrone")));
            f.game.setTransformCheckpointExecutor(pending -> {
                throw new IllegalStateException("Transform resolution failed");
            });
            f.game.pass(f.player.getId());
            assertThrows(IllegalStateException.class, () -> f.game.pass(f.opponent.getId()));
            assertEquals(com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
            assertEquals(1, f.game.pendingTransformCount());
            assertSame(source, f.game.getCard(source.getId()));
            assertFalse(source.getTransformProgress().isTransformed());
        }
    }
    @Test public void evolutionaryIncubatorProductionTransformResolvesAfterBothPriorityPasses() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            assertSame("First pass cannot transform the source", source, f.game.getCard(identity));
            assertEquals(1, f.game.pendingTransformCount());
            assertEquals(f.opponent.getId(), f.game.activePlayer);
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheProgenitor);
            assertNotSame(source, evolved);
            assertEquals(identity, evolved.getId());
            assertEquals(f.player.getId(), evolved.controller);
            assertEquals(0, f.game.pendingTransformCount());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            assertTrue(evolved.getTransformProgress().isTransformed());
        }
    }

    @Test public void altarofAscensionProductionTransformResolvesAfterBothPriorityPasses() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            assertSame("First pass cannot transform the source", source, f.game.getCard(identity));
            assertEquals(1, f.game.pendingTransformCount());
            assertEquals(f.opponent.getId(), f.game.activePlayer);
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheUnhallowed);
            assertNotSame(source, evolved);
            assertEquals(identity, evolved.getId());
            assertEquals(f.player.getId(), evolved.controller);
            assertEquals(0, f.game.pendingTransformCount());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            assertTrue(evolved.getTransformProgress().isTransformed());
        }
    }

    @Test public void weaponsDevelopmentFacilityProductionTransformResolvesAfterBothPriorityPasses() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            assertSame("First pass cannot transform the source", source, f.game.getCard(identity));
            assertEquals(1, f.game.pendingTransformCount());
            assertEquals(f.opponent.getId(), f.game.activePlayer);
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.DoomsdayArsenal);
            assertNotSame(source, evolved);
            assertEquals(identity, evolved.getId());
            assertEquals(f.player.getId(), evolved.controller);
            assertEquals(0, f.game.pendingTransformCount());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            assertTrue(evolved.getTransformProgress().isTransformed());
        }
    }

    @Test public void citadelConstructionSiteProductionTransformResolvesAfterBothPriorityPasses() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            assertSame("First pass cannot transform the source", source, f.game.getCard(identity));
            assertEquals(1, f.game.pendingTransformCount());
            assertEquals(f.opponent.getId(), f.game.activePlayer);
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheIronCitadel);
            assertNotSame(source, evolved);
            assertEquals(identity, evolved.getId());
            assertEquals(f.player.getId(), evolved.controller);
            assertEquals(0, f.game.pendingTransformCount());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            assertTrue(evolved.getTransformProgress().isTransformed());
        }
    }

    @Test public void probabilityEngineProductionTransformResolvesAfterBothPriorityPasses() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            assertSame("First pass cannot transform the source", source, f.game.getCard(identity));
            assertEquals(1, f.game.pendingTransformCount());
            assertEquals(f.opponent.getId(), f.game.activePlayer);
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.OracleofSingularity);
            assertNotSame(source, evolved);
            assertEquals(identity, evolved.getId());
            assertEquals(f.player.getId(), evolved.controller);
            assertEquals(0, f.game.pendingTransformCount());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            assertTrue(evolved.getTransformProgress().isTransformed());
        }
    }

    @Test public void evolutionaryIncubatorPriorityTransformSerializesAndPersistsAfterHandMove() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(identity));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card transformed = f.game.getCard(identity);
            assertTrue(transformed instanceof com.visitor.sets.base.TheProgenitor);
            assertEquals(identity, transformed.getId());
            assertEquals(f.player.getId(), transformed.controller);
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.protocol.Types.CardP snapshot = transformed.toCardMessage().build();
            assertEquals(identity.toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.EvolutionaryIncubator", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheProgenitor", snapshot.getTransforming().getDestinationFormId());
            transformed.moveToZone(Base.Zone.Hand);
            assertSame(transformed, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, transformed.zone);
            com.visitor.protocol.Types.CardP hand = transformed.toCardMessage().build();
            assertEquals(Base.Zone.Hand.toString(), hand.getZone());
            assertTrue(hand.getTransforming().getTransformed());
            assertEquals("base.TheProgenitor", hand.getTransforming().getDestinationFormId());
        }
    }

    @Test public void altarofAscensionPriorityTransformSerializesAndPersistsAfterHandMove() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(identity));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card transformed = f.game.getCard(identity);
            assertTrue(transformed instanceof com.visitor.sets.base.TheUnhallowed);
            assertEquals(identity, transformed.getId());
            assertEquals(f.player.getId(), transformed.controller);
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.protocol.Types.CardP snapshot = transformed.toCardMessage().build();
            assertEquals(identity.toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.AltarofAscension", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheUnhallowed", snapshot.getTransforming().getDestinationFormId());
            transformed.moveToZone(Base.Zone.Hand);
            assertSame(transformed, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, transformed.zone);
            com.visitor.protocol.Types.CardP hand = transformed.toCardMessage().build();
            assertEquals(Base.Zone.Hand.toString(), hand.getZone());
            assertTrue(hand.getTransforming().getTransformed());
            assertEquals("base.TheUnhallowed", hand.getTransforming().getDestinationFormId());
        }
    }

    @Test public void weaponsDevelopmentFacilityPriorityTransformSerializesAndPersistsAfterHandMove() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(identity));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card transformed = f.game.getCard(identity);
            assertTrue(transformed instanceof com.visitor.sets.base.DoomsdayArsenal);
            assertEquals(identity, transformed.getId());
            assertEquals(f.player.getId(), transformed.controller);
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.protocol.Types.CardP snapshot = transformed.toCardMessage().build();
            assertEquals(identity.toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.WeaponsDevelopmentFacility", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.DoomsdayArsenal", snapshot.getTransforming().getDestinationFormId());
            transformed.moveToZone(Base.Zone.Hand);
            assertSame(transformed, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, transformed.zone);
            com.visitor.protocol.Types.CardP hand = transformed.toCardMessage().build();
            assertEquals(Base.Zone.Hand.toString(), hand.getZone());
            assertTrue(hand.getTransforming().getTransformed());
            assertEquals("base.DoomsdayArsenal", hand.getTransforming().getDestinationFormId());
        }
    }

    @Test public void citadelConstructionSitePriorityTransformSerializesAndPersistsAfterHandMove() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(identity));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card transformed = f.game.getCard(identity);
            assertTrue(transformed instanceof com.visitor.sets.base.TheIronCitadel);
            assertEquals(identity, transformed.getId());
            assertEquals(f.player.getId(), transformed.controller);
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.protocol.Types.CardP snapshot = transformed.toCardMessage().build();
            assertEquals(identity.toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.CitadelConstructionSite", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheIronCitadel", snapshot.getTransforming().getDestinationFormId());
            transformed.moveToZone(Base.Zone.Hand);
            assertSame(transformed, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, transformed.zone);
            com.visitor.protocol.Types.CardP hand = transformed.toCardMessage().build();
            assertEquals(Base.Zone.Hand.toString(), hand.getZone());
            assertTrue(hand.getTransforming().getTransformed());
            assertEquals("base.TheIronCitadel", hand.getTransforming().getDestinationFormId());
        }
    }

    @Test public void probabilityEnginePriorityTransformSerializesAndPersistsAfterHandMove() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(identity));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card transformed = f.game.getCard(identity);
            assertTrue(transformed instanceof com.visitor.sets.base.OracleofSingularity);
            assertEquals(identity, transformed.getId());
            assertEquals(f.player.getId(), transformed.controller);
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.protocol.Types.CardP snapshot = transformed.toCardMessage().build();
            assertEquals(identity.toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.ProbabilityEngine", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.OracleofSingularity", snapshot.getTransforming().getDestinationFormId());
            transformed.moveToZone(Base.Zone.Hand);
            assertSame(transformed, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, transformed.zone);
            com.visitor.protocol.Types.CardP hand = transformed.toCardMessage().build();
            assertEquals(Base.Zone.Hand.toString(), hand.getZone());
            assertTrue(hand.getTransforming().getTransformed());
            assertEquals("base.OracleofSingularity", hand.getTransforming().getDestinationFormId());
        }
    }


    @Test public void evolutionaryIncubatorPriorityTransformCopyRetainsFormWithoutIdentityAliasing() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(originalId));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheProgenitor);
            assertTrue(evolved.getTransformProgress().isTransformed());
            com.visitor.card.Card copy = evolved.freshCopy(f.player.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.player.getId(), copy.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            com.visitor.protocol.Types.CardP copySnapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), copySnapshot.getId());
            assertTrue(copySnapshot.hasTransforming());
            assertTrue(copySnapshot.getTransforming().getTransformed());
            assertEquals("base.EvolutionaryIncubator", copySnapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheProgenitor", copySnapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void altarofAscensionPriorityTransformCopyRetainsFormWithoutIdentityAliasing() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(originalId));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheUnhallowed);
            assertTrue(evolved.getTransformProgress().isTransformed());
            com.visitor.card.Card copy = evolved.freshCopy(f.player.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.player.getId(), copy.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            com.visitor.protocol.Types.CardP copySnapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), copySnapshot.getId());
            assertTrue(copySnapshot.hasTransforming());
            assertTrue(copySnapshot.getTransforming().getTransformed());
            assertEquals("base.AltarofAscension", copySnapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheUnhallowed", copySnapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void weaponsDevelopmentFacilityPriorityTransformCopyRetainsFormWithoutIdentityAliasing() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(originalId));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.DoomsdayArsenal);
            assertTrue(evolved.getTransformProgress().isTransformed());
            com.visitor.card.Card copy = evolved.freshCopy(f.player.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.player.getId(), copy.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            com.visitor.protocol.Types.CardP copySnapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), copySnapshot.getId());
            assertTrue(copySnapshot.hasTransforming());
            assertTrue(copySnapshot.getTransforming().getTransformed());
            assertEquals("base.WeaponsDevelopmentFacility", copySnapshot.getTransforming().getSourceFormId());
            assertEquals("base.DoomsdayArsenal", copySnapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void citadelConstructionSitePriorityTransformCopyRetainsFormWithoutIdentityAliasing() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(originalId));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheIronCitadel);
            assertTrue(evolved.getTransformProgress().isTransformed());
            com.visitor.card.Card copy = evolved.freshCopy(f.player.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.player.getId(), copy.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            com.visitor.protocol.Types.CardP copySnapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), copySnapshot.getId());
            assertTrue(copySnapshot.hasTransforming());
            assertTrue(copySnapshot.getTransforming().getTransformed());
            assertEquals("base.CitadelConstructionSite", copySnapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheIronCitadel", copySnapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void probabilityEnginePriorityTransformCopyRetainsFormWithoutIdentityAliasing() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(originalId));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.OracleofSingularity);
            assertTrue(evolved.getTransformProgress().isTransformed());
            com.visitor.card.Card copy = evolved.freshCopy(f.player.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.player.getId(), copy.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            com.visitor.protocol.Types.CardP copySnapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), copySnapshot.getId());
            assertTrue(copySnapshot.hasTransforming());
            assertTrue(copySnapshot.getTransforming().getTransformed());
            assertEquals("base.ProbabilityEngine", copySnapshot.getTransforming().getSourceFormId());
            assertEquals("base.OracleofSingularity", copySnapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }


    @Test public void evolutionaryIncubatorPriorityTransformCopyToOpponentPreservesFormAndControllerIsolation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(originalId);
            assertTrue(original instanceof com.visitor.sets.base.TheProgenitor);
            com.visitor.card.Card opponentCopy = original.freshCopy(f.opponent.getId());
            assertNotEquals(originalId, opponentCopy.getId());
            assertEquals(f.opponent.getId(), opponentCopy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(opponentCopy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), opponentCopy.getPrintedCost());
            assertEquals(original.knowledge, opponentCopy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = opponentCopy.toCardMessage().build();
            assertEquals(opponentCopy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.EvolutionaryIncubator", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheProgenitor", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void altarofAscensionPriorityTransformCopyToOpponentPreservesFormAndControllerIsolation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(originalId);
            assertTrue(original instanceof com.visitor.sets.base.TheUnhallowed);
            com.visitor.card.Card opponentCopy = original.freshCopy(f.opponent.getId());
            assertNotEquals(originalId, opponentCopy.getId());
            assertEquals(f.opponent.getId(), opponentCopy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(opponentCopy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), opponentCopy.getPrintedCost());
            assertEquals(original.knowledge, opponentCopy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = opponentCopy.toCardMessage().build();
            assertEquals(opponentCopy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.AltarofAscension", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheUnhallowed", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void weaponsDevelopmentFacilityPriorityTransformCopyToOpponentPreservesFormAndControllerIsolation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(originalId);
            assertTrue(original instanceof com.visitor.sets.base.DoomsdayArsenal);
            com.visitor.card.Card opponentCopy = original.freshCopy(f.opponent.getId());
            assertNotEquals(originalId, opponentCopy.getId());
            assertEquals(f.opponent.getId(), opponentCopy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(opponentCopy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), opponentCopy.getPrintedCost());
            assertEquals(original.knowledge, opponentCopy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = opponentCopy.toCardMessage().build();
            assertEquals(opponentCopy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.WeaponsDevelopmentFacility", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.DoomsdayArsenal", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void citadelConstructionSitePriorityTransformCopyToOpponentPreservesFormAndControllerIsolation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(originalId);
            assertTrue(original instanceof com.visitor.sets.base.TheIronCitadel);
            com.visitor.card.Card opponentCopy = original.freshCopy(f.opponent.getId());
            assertNotEquals(originalId, opponentCopy.getId());
            assertEquals(f.opponent.getId(), opponentCopy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(opponentCopy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), opponentCopy.getPrintedCost());
            assertEquals(original.knowledge, opponentCopy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = opponentCopy.toCardMessage().build();
            assertEquals(opponentCopy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.CitadelConstructionSite", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheIronCitadel", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void probabilityEnginePriorityTransformCopyToOpponentPreservesFormAndControllerIsolation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(originalId);
            assertTrue(original instanceof com.visitor.sets.base.OracleofSingularity);
            com.visitor.card.Card opponentCopy = original.freshCopy(f.opponent.getId());
            assertNotEquals(originalId, opponentCopy.getId());
            assertEquals(f.opponent.getId(), opponentCopy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(opponentCopy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), opponentCopy.getPrintedCost());
            assertEquals(original.knowledge, opponentCopy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = opponentCopy.toCardMessage().build();
            assertEquals(opponentCopy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.ProbabilityEngine", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.OracleofSingularity", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }


    @Test public void evolutionaryIncubatorPriorityTransformDiscardAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheProgenitor);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, evolved.zone);
            com.visitor.protocol.Types.CardP discarded = evolved.toCardMessage().build();
            assertEquals(Base.Zone.Discard_Pile.toString(), discarded.getZone());
            assertTrue(discarded.getTransforming().getTransformed());
            assertEquals("base.EvolutionaryIncubator", discarded.getTransforming().getSourceFormId());
            assertEquals("base.TheProgenitor", discarded.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP returned = evolved.toCardMessage().build();
            assertEquals(identity.toString(), returned.getId());
            assertEquals(Base.Zone.Hand.toString(), returned.getZone());
            assertTrue(returned.getTransforming().getTransformed());
            assertEquals("base.TheProgenitor", returned.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void altarofAscensionPriorityTransformDiscardAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheUnhallowed);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, evolved.zone);
            com.visitor.protocol.Types.CardP discarded = evolved.toCardMessage().build();
            assertEquals(Base.Zone.Discard_Pile.toString(), discarded.getZone());
            assertTrue(discarded.getTransforming().getTransformed());
            assertEquals("base.AltarofAscension", discarded.getTransforming().getSourceFormId());
            assertEquals("base.TheUnhallowed", discarded.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP returned = evolved.toCardMessage().build();
            assertEquals(identity.toString(), returned.getId());
            assertEquals(Base.Zone.Hand.toString(), returned.getZone());
            assertTrue(returned.getTransforming().getTransformed());
            assertEquals("base.TheUnhallowed", returned.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void weaponsDevelopmentFacilityPriorityTransformDiscardAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.DoomsdayArsenal);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, evolved.zone);
            com.visitor.protocol.Types.CardP discarded = evolved.toCardMessage().build();
            assertEquals(Base.Zone.Discard_Pile.toString(), discarded.getZone());
            assertTrue(discarded.getTransforming().getTransformed());
            assertEquals("base.WeaponsDevelopmentFacility", discarded.getTransforming().getSourceFormId());
            assertEquals("base.DoomsdayArsenal", discarded.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP returned = evolved.toCardMessage().build();
            assertEquals(identity.toString(), returned.getId());
            assertEquals(Base.Zone.Hand.toString(), returned.getZone());
            assertTrue(returned.getTransforming().getTransformed());
            assertEquals("base.DoomsdayArsenal", returned.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void citadelConstructionSitePriorityTransformDiscardAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheIronCitadel);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, evolved.zone);
            com.visitor.protocol.Types.CardP discarded = evolved.toCardMessage().build();
            assertEquals(Base.Zone.Discard_Pile.toString(), discarded.getZone());
            assertTrue(discarded.getTransforming().getTransformed());
            assertEquals("base.CitadelConstructionSite", discarded.getTransforming().getSourceFormId());
            assertEquals("base.TheIronCitadel", discarded.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP returned = evolved.toCardMessage().build();
            assertEquals(identity.toString(), returned.getId());
            assertEquals(Base.Zone.Hand.toString(), returned.getZone());
            assertTrue(returned.getTransforming().getTransformed());
            assertEquals("base.TheIronCitadel", returned.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void probabilityEnginePriorityTransformDiscardAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.OracleofSingularity);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, evolved.zone);
            com.visitor.protocol.Types.CardP discarded = evolved.toCardMessage().build();
            assertEquals(Base.Zone.Discard_Pile.toString(), discarded.getZone());
            assertTrue(discarded.getTransforming().getTransformed());
            assertEquals("base.ProbabilityEngine", discarded.getTransforming().getSourceFormId());
            assertEquals("base.OracleofSingularity", discarded.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP returned = evolved.toCardMessage().build();
            assertEquals(identity.toString(), returned.getId());
            assertEquals(Base.Zone.Hand.toString(), returned.getZone());
            assertTrue(returned.getTransforming().getTransformed());
            assertEquals("base.OracleofSingularity", returned.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }


    @Test public void evolutionaryIncubatorPriorityTransformDeckAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheProgenitor);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Deck, evolved.zone);
            com.visitor.protocol.Types.CardP deckSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), deckSnapshot.getId());
            assertEquals(Base.Zone.Deck.toString(), deckSnapshot.getZone());
            assertTrue(deckSnapshot.getTransforming().getTransformed());
            assertEquals("base.EvolutionaryIncubator", deckSnapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheProgenitor", deckSnapshot.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP handSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), handSnapshot.getId());
            assertTrue(handSnapshot.getTransforming().getTransformed());
            assertEquals("base.TheProgenitor", handSnapshot.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void altarofAscensionPriorityTransformDeckAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheUnhallowed);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Deck, evolved.zone);
            com.visitor.protocol.Types.CardP deckSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), deckSnapshot.getId());
            assertEquals(Base.Zone.Deck.toString(), deckSnapshot.getZone());
            assertTrue(deckSnapshot.getTransforming().getTransformed());
            assertEquals("base.AltarofAscension", deckSnapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheUnhallowed", deckSnapshot.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP handSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), handSnapshot.getId());
            assertTrue(handSnapshot.getTransforming().getTransformed());
            assertEquals("base.TheUnhallowed", handSnapshot.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void weaponsDevelopmentFacilityPriorityTransformDeckAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.DoomsdayArsenal);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Deck, evolved.zone);
            com.visitor.protocol.Types.CardP deckSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), deckSnapshot.getId());
            assertEquals(Base.Zone.Deck.toString(), deckSnapshot.getZone());
            assertTrue(deckSnapshot.getTransforming().getTransformed());
            assertEquals("base.WeaponsDevelopmentFacility", deckSnapshot.getTransforming().getSourceFormId());
            assertEquals("base.DoomsdayArsenal", deckSnapshot.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP handSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), handSnapshot.getId());
            assertTrue(handSnapshot.getTransforming().getTransformed());
            assertEquals("base.DoomsdayArsenal", handSnapshot.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void citadelConstructionSitePriorityTransformDeckAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheIronCitadel);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Deck, evolved.zone);
            com.visitor.protocol.Types.CardP deckSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), deckSnapshot.getId());
            assertEquals(Base.Zone.Deck.toString(), deckSnapshot.getZone());
            assertTrue(deckSnapshot.getTransforming().getTransformed());
            assertEquals("base.CitadelConstructionSite", deckSnapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheIronCitadel", deckSnapshot.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP handSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), handSnapshot.getId());
            assertTrue(handSnapshot.getTransforming().getTransformed());
            assertEquals("base.TheIronCitadel", handSnapshot.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void probabilityEnginePriorityTransformDeckAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.OracleofSingularity);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Deck, evolved.zone);
            com.visitor.protocol.Types.CardP deckSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), deckSnapshot.getId());
            assertEquals(Base.Zone.Deck.toString(), deckSnapshot.getZone());
            assertTrue(deckSnapshot.getTransforming().getTransformed());
            assertEquals("base.ProbabilityEngine", deckSnapshot.getTransforming().getSourceFormId());
            assertEquals("base.OracleofSingularity", deckSnapshot.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP handSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), handSnapshot.getId());
            assertTrue(handSnapshot.getTransforming().getTransformed());
            assertEquals("base.OracleofSingularity", handSnapshot.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }


    @Test public void evolutionaryIncubatorPriorityTransformCopyAfterDeckRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheProgenitor);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.EvolutionaryIncubator", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheProgenitor", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void altarofAscensionPriorityTransformCopyAfterDeckRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheUnhallowed);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.AltarofAscension", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheUnhallowed", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void weaponsDevelopmentFacilityPriorityTransformCopyAfterDeckRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.DoomsdayArsenal);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.WeaponsDevelopmentFacility", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.DoomsdayArsenal", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void citadelConstructionSitePriorityTransformCopyAfterDeckRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheIronCitadel);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.CitadelConstructionSite", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheIronCitadel", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void probabilityEnginePriorityTransformCopyAfterDeckRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.OracleofSingularity);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.ProbabilityEngine", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.OracleofSingularity", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }


    @Test public void evolutionaryIncubatorPriorityTransformCopyAfterDiscardRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheProgenitor);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.EvolutionaryIncubator", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheProgenitor", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void altarofAscensionPriorityTransformCopyAfterDiscardRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheUnhallowed);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.AltarofAscension", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheUnhallowed", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void weaponsDevelopmentFacilityPriorityTransformCopyAfterDiscardRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.DoomsdayArsenal);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.WeaponsDevelopmentFacility", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.DoomsdayArsenal", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void citadelConstructionSitePriorityTransformCopyAfterDiscardRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheIronCitadel);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.CitadelConstructionSite", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheIronCitadel", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void probabilityEnginePriorityTransformCopyAfterDiscardRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.OracleofSingularity);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.ProbabilityEngine", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.OracleofSingularity", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }


    @Test public void evolutionaryIncubatorPriorityTransformDiscardCopyDoesNotRequeueOrMutateOriginal() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(identity);
            assertTrue(original instanceof com.visitor.sets.base.TheProgenitor);
            original.moveToZone(Base.Zone.Discard_Pile);
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            com.visitor.card.Card copy = original.freshCopy(f.opponent.getId());
            assertNotSame(original, copy);
            assertNotEquals(identity, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), copy.getPrintedCost());
            assertEquals(original.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.EvolutionaryIncubator", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheProgenitor", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void altarofAscensionPriorityTransformDiscardCopyDoesNotRequeueOrMutateOriginal() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(identity);
            assertTrue(original instanceof com.visitor.sets.base.TheUnhallowed);
            original.moveToZone(Base.Zone.Discard_Pile);
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            com.visitor.card.Card copy = original.freshCopy(f.opponent.getId());
            assertNotSame(original, copy);
            assertNotEquals(identity, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), copy.getPrintedCost());
            assertEquals(original.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.AltarofAscension", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheUnhallowed", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void weaponsDevelopmentFacilityPriorityTransformDiscardCopyDoesNotRequeueOrMutateOriginal() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(identity);
            assertTrue(original instanceof com.visitor.sets.base.DoomsdayArsenal);
            original.moveToZone(Base.Zone.Discard_Pile);
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            com.visitor.card.Card copy = original.freshCopy(f.opponent.getId());
            assertNotSame(original, copy);
            assertNotEquals(identity, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), copy.getPrintedCost());
            assertEquals(original.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.WeaponsDevelopmentFacility", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.DoomsdayArsenal", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void citadelConstructionSitePriorityTransformDiscardCopyDoesNotRequeueOrMutateOriginal() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(identity);
            assertTrue(original instanceof com.visitor.sets.base.TheIronCitadel);
            original.moveToZone(Base.Zone.Discard_Pile);
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            com.visitor.card.Card copy = original.freshCopy(f.opponent.getId());
            assertNotSame(original, copy);
            assertNotEquals(identity, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), copy.getPrintedCost());
            assertEquals(original.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.CitadelConstructionSite", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheIronCitadel", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void probabilityEnginePriorityTransformDiscardCopyDoesNotRequeueOrMutateOriginal() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(identity);
            assertTrue(original instanceof com.visitor.sets.base.OracleofSingularity);
            original.moveToZone(Base.Zone.Discard_Pile);
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            com.visitor.card.Card copy = original.freshCopy(f.opponent.getId());
            assertNotSame(original, copy);
            assertNotEquals(identity, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), copy.getPrintedCost());
            assertEquals(original.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.ProbabilityEngine", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.OracleofSingularity", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            assertEquals(0, f.game.pendingTransformCount());
        }
    }


}
