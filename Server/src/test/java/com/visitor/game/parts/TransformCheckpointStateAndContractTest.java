package com.visitor.game.parts;

import com.visitor.game.PendingTransform;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import static org.junit.Assert.*;

public class TransformCheckpointStateAndContractTest {
    @Test public void registryFreeSourceOwnedCheckpointAndCopyPreserveFormIdentity() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ExperimentalDrone source = f.play(
                    new com.visitor.sets.base.ExperimentalDrone(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(source,
                    "base.ExperimentalDrone", "base.PredictiveDrone")));
            f.game.changePhase();
            com.visitor.card.Card transformed = f.game.getCard(source.getId());
            assertTrue(transformed instanceof com.visitor.sets.base.PredictiveDrone);
            assertEquals(source.getId(), transformed.getId());
            com.visitor.card.Card copy = new com.visitor.sets.base.ExperimentalDrone(f.game, f.player.getId());
            com.visitor.card.Card transformedCopy = f.game.copyTransformedCard(transformed, copy);
            assertTrue(transformedCopy instanceof com.visitor.sets.base.PredictiveDrone);
            assertNotSame(transformed, transformedCopy);
            assertEquals(copy.getId(), transformedCopy.getId());
        }
    }

    @Test public void sourceOwnedDefinitionRejectsUnapprovedDestinationWithoutMutatingSource() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ExperimentalDrone source = f.play(
                    new com.visitor.sets.base.ExperimentalDrone(f.game, f.player.getId()), f.player);
            assertThrows(IllegalArgumentException.class,
                    () -> com.visitor.game.TransformCheckpointTransaction.sourceOwnedDefinition(
                            source, "base.ApexPredator"));
            assertSame(source, f.game.getCard(source.getId()));
            assertFalse(source.getTransformProgress().isTransformed());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void registryFreeFailedCheckpointRetainsSourceAndQueuedRequest() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper source = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(source,
                    "base.ExperimentalDrone", "base.PredictiveDrone")));
            assertThrows(IllegalArgumentException.class, f.game::changePhase);
            assertSame(source, f.game.getCard(source.getId()));
            assertFalse(source.getTransformProgress().isTransformed());
            assertEquals(1, f.game.pendingTransformCount());
            assertEquals(com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
        }
    }

    @Test public void missingOrFailingTransformExecutorBlocksPhaseAndRetainsRequest() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper card = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            PendingTransform request = new PendingTransform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
            f.game.enqueuePendingTransform(request);
            // Production installs the source-owned executor by default; explicitly
            // remove it to exercise the missing-executor checkpoint contract.
            f.game.setTransformCheckpointExecutor(null);
            f.game.changePhase();
            assertEquals(com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
            assertEquals(1, f.game.pendingTransformCount());
            f.game.setTransformCheckpointExecutor(pending -> { throw new IllegalStateException("Transition incomplete"); });
            assertThrows(IllegalStateException.class, f.game::changePhase);
            assertEquals(com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
            assertEquals(1, f.game.pendingTransformCount());
        }
    }
    @Test public void gameExecutesInjectedFormDefinitionAtPhaseCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper card = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            f.game.setTransformCheckpointExecutor(new com.visitor.game.TransformCheckpointTransaction(
                    f.game, pending -> new com.visitor.game.TransformFormDefinition(
                            pending.destinationId(), new Stormtrooper(f.game, pending.card().controller),
                            java.util.Collections.emptyList(), java.util.Collections.emptyList()))::execute);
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


    @Test public void everyApprovedSourceBuildsItsDestinationThroughProductionOwnedConstructor() throws Exception {
        assertEquals(26, com.visitor.game.TransformCatalog.links().size());
        for (java.util.Map.Entry<String, String> pair :
                com.visitor.game.TransformCatalog.links().entrySet()) {
            try (GameTestFixture f = new GameTestFixture()) {
                String sourceId = pair.getKey();
                String destinationId = pair.getValue();
                Class<?> sourceType = Class.forName("com.visitor.sets.base."
                        + sourceId.substring("base.".length()));
                com.visitor.card.Card source = (com.visitor.card.Card) sourceType
                        .getConstructor(Game.class, java.util.UUID.class)
                        .newInstance(f.game, f.player.getId());
                com.visitor.game.TransformFormDefinition definition =
                        com.visitor.game.TransformCheckpointTransaction.sourceOwnedDefinition(
                                source, destinationId);
                assertEquals(sourceId, destinationId, definition.destinationId());
                assertNotNull(sourceId, definition);
                assertFalse(sourceId, source.getTransformProgress().isTransformed());
            }
        }
    }


    @Test public void allApprovedSourcesCompleteRegistryFreeProductionCheckpoints() throws Exception {
        assertEquals(26, com.visitor.game.TransformCatalog.links().size());
        for (java.util.Map.Entry<String, String> pair :
                com.visitor.game.TransformCatalog.links().entrySet()) {
            try (GameTestFixture f = new GameTestFixture()) {
                String sourceId = pair.getKey();
                String destinationId = pair.getValue();
                Class<?> sourceType = Class.forName("com.visitor.sets.base."
                        + sourceId.substring("base.".length()));
                com.visitor.card.Card source = (com.visitor.card.Card) sourceType
                        .getConstructor(Game.class, java.util.UUID.class)
                        .newInstance(f.game, f.player.getId());
                f.play(source, f.player);
                java.util.UUID identity = source.getId();
                assertTrue(sourceId, f.game.enqueuePendingTransform(
                        new PendingTransform(source, sourceId, destinationId)));
                f.game.changePhase();
                com.visitor.card.Card active = f.game.getCard(identity);
                assertNotNull(sourceId, active);
                assertNotSame(sourceId, source, active);
                assertEquals(sourceId, identity, active.getId());
                assertEquals(sourceId, destinationId,
                        "base." + active.getClass().getSimpleName());
                assertEquals(sourceId, destinationId,
                        active.getTransformProgress().transformedDestination());
                assertSame(sourceId, active, active.getTransforming().activeForm());
                assertEquals(sourceId, 0, f.game.pendingTransformCount());
            }
        }
    }


    @Test public void transformedProgenitorPreservesIdentityAndControllerAcrossCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator incubator = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            java.util.UUID identity = incubator.getId();
            java.util.UUID controller = incubator.controller;
            f.game.installSourceOwnedTransforms();
            java.lang.reflect.Field field = Base.class.getDeclaredField("turnCount");
            field.setAccessible(true);
            for (int turn = 0; turn < 3; turn++) {
                field.setInt(f.game, turn);
                incubator.getTransformProgress().creditQualifiedTurn(f.game.currentGlobalTurn(), true);
            }
            incubator.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(controller));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertNotNull(evolved);
            assertNotSame(incubator, evolved);
            assertEquals(identity, evolved.getId());
            assertEquals(controller, evolved.controller);
            assertEquals(Base.Zone.Play, evolved.zone);
            assertSame(incubator.getTransformProgress(), evolved.getTransformProgress());
            assertEquals("base.TheProgenitor", evolved.getTransformProgress().transformedDestination());
        }
    }

    @Test public void evolvedUnitRetainsPermanentTemporaryCombatStateAndDepletion() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator incubator = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            incubator.deplete();
            java.util.UUID id = incubator.getId();
            for (int turn = 0; turn < 3; turn++)
                incubator.getTransformProgress().creditEvent(1);
            assertTrue(f.game.enqueuePendingTransform(new com.visitor.game.PendingTransform(
                    incubator, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(id);
            assertNotNull(evolved);
            assertFalse(evolved.isDepleted()); // Approved Asset-to-Unit readying exception.
            assertEquals(id, evolved.getId());
            assertEquals(0, evolved.getShields()); // Asset has no Shield pool; do not invent Shield on Transform.
            int printedAttack = evolved.damagable.getPrintedAttack();
            evolved.addAttackAndHealth(2, 1, false);
            evolved.addAttackAndHealth(1, 1, true);
            assertEquals(printedAttack + 3, evolved.getAttack());
            com.visitor.card.properties.Damagable.TransformCombatSnapshot state =
                    evolved.damagable.transformCombatSnapshot();
            assertEquals(0, state.persistentAttackBonus()); // Ordinary non-turnly bonus is in attack, not the persistent-after-leaving-Play field.
            assertEquals(printedAttack + 2, state.attack());
            assertEquals(1, state.temporaryAttack());
            assertTrue(evolved.getTransformProgress().isTransformed());
        }
    }

    @Test public void predatorCheckpointRetainsPermanentTemporaryBonusesAndSpentShields() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AlphaPredator source = f.play(
                    new com.visitor.sets.base.AlphaPredator(f.game, f.player.getId()), f.player);
            source.addAttackAndHealth(2, 2, false);
            source.addAttackAndHealth(1, 1, true);
            source.addShield(3, false);
            source.damagable.removeShield(1);
            source.damagable.receiveDamage(new com.visitor.card.containers.Damage(1), null);
            source.deplete();
            java.util.UUID attackTarget = java.util.UUID.randomUUID();
            source.damagable.setAttacking(attackTarget);
            source.damagable.markAttackedThisTurn();
            java.util.UUID id = source.getId();
            com.visitor.card.properties.Damagable.TransformCombatSnapshot before =
                    source.damagable.transformCombatSnapshot();
            assertTrue(f.game.enqueuePendingTransform(new com.visitor.game.PendingTransform(
                    source, "base.AlphaPredator", "base.ApexPredator")));
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(id);
            assertTrue(evolved instanceof com.visitor.sets.base.ApexPredator);
            com.visitor.card.properties.Damagable.TransformCombatSnapshot after =
                    evolved.damagable.transformCombatSnapshot();
            assertEquals(id, evolved.getId());
            assertTrue(evolved.isDepleted());
            assertEquals(before.persistentAttackBonus(), after.persistentAttackBonus());
            assertEquals(before.persistentHealthBonus(), after.persistentHealthBonus());
            assertEquals(before.temporaryAttack(), after.temporaryAttack());
            assertEquals(before.temporaryHealth(), after.temporaryHealth());
            assertEquals(before.shield(), after.shield());
            assertEquals(before.maxHealth() - before.health(), after.maxHealth() - after.health());
            assertEquals(before.attackTarget(), after.attackTarget());
            assertEquals(attackTarget, after.attackTarget());
            assertEquals(before.attackedThisTurn(), after.attackedThisTurn());
            assertTrue(after.attackedThisTurn());
            assertEquals(6, after.printedAttack());
            assertEquals(6, after.printedHealth());
        }
    }

    @Test public void unitTransformReconcilesIllegalHostedAttachmentOnce() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AlphaPredator source = f.play(
                    new com.visitor.sets.base.AlphaPredator(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.Stormtrooper attachment = f.play(
                    new com.visitor.sets.base.Stormtrooper(f.game, f.player.getId()), f.player);
            java.util.concurrent.atomic.AtomicBoolean legal = new java.util.concurrent.atomic.AtomicBoolean(true);
            java.util.concurrent.atomic.AtomicInteger removed = new java.util.concurrent.atomic.AtomicInteger();
            attachment.setAttachable(target -> legal.get() && target.getId().equals(source.getId()),
                    ignored -> {}, ignored -> removed.incrementAndGet());
            attachment.setAttachmentTarget(source.getId());
            attachment.attachToSelectedTarget();
            assertEquals(1, source.attachments.size());
            legal.set(false);
            java.util.UUID id = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new com.visitor.game.PendingTransform(
                    source, "base.AlphaPredator", "base.ApexPredator")));
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(id);
            assertTrue(evolved instanceof com.visitor.sets.base.ApexPredator);
            assertTrue(evolved.attachments.isEmpty());
            assertNull(attachment.getAttachmentTarget());
            assertEquals(1, removed.get());
            evolved.reconcileHostedAttachmentsAfterTransform();
            assertEquals(1, removed.get());
        }
    }

    @Test public void transformedUnitLeavingPlayClearsCountersAndCannotRemainInPlay() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AlphaPredator source = f.play(
                    new com.visitor.sets.base.AlphaPredator(f.game, f.player.getId()), f.player);
            source.addCounters("suppression", 2);
            java.util.UUID id = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new com.visitor.game.PendingTransform(
                    source, "base.AlphaPredator", "base.ApexPredator")));
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(id);
            assertTrue(evolved.hasCounters("suppression", 2));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            assertFalse(evolved.hasCounters("suppression", 1));
            assertSame(evolved, f.game.getCard(id));
            com.visitor.protocol.Types.CardP handSnapshot = evolved.toCardMessage().build();
            assertEquals(id.toString(), handSnapshot.getId());
            assertEquals(Base.Zone.Hand.toString(), handSnapshot.getZone());
            assertTrue(handSnapshot.hasTransforming());
            assertTrue(handSnapshot.getTransforming().getTransformed());
            assertEquals("base.AlphaPredator", handSnapshot.getTransforming().getSourceFormId());
            assertEquals("base.ApexPredator", handSnapshot.getTransforming().getDestinationFormId());
            com.visitor.card.Card copy = evolved.freshCopy(f.player.getId());
            assertNotEquals(evolved.getId(), copy.getId());
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals("base.ApexPredator", copy.toCardMessage().build()
                    .getTransforming().getDestinationFormId());
        }
    }

    @Test public void transformedUnitRetainsExternalAndTurnScopedTriggerOwnership() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AlphaPredator source = f.play(
                    new com.visitor.sets.base.AlphaPredator(f.game, f.player.getId()), f.player);
            java.util.concurrent.atomic.AtomicInteger external = new java.util.concurrent.atomic.AtomicInteger();
            java.util.concurrent.atomic.AtomicInteger temporary = new java.util.concurrent.atomic.AtomicInteger();
            source.triggeringForTransform().addExternallyGrantedEventChecker(
                    com.visitor.card.containers.EventChecker.of(f.game, source,
                            com.visitor.game.Event.EventType.Turn_End, event -> true,
                            event -> external.incrementAndGet()));
            source.triggeringForTransform().addEventCheckerUntilTurnEnd(
                    com.visitor.card.containers.EventChecker.of(f.game, source,
                            com.visitor.game.Event.EventType.Turn_End, event -> true,
                            event -> temporary.incrementAndGet()));
            java.util.UUID id = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new com.visitor.game.PendingTransform(
                    source, "base.AlphaPredator", "base.ApexPredator")));
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(id);
            assertTrue(evolved instanceof com.visitor.sets.base.ApexPredator);
            evolved.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(f.player.getId()));
            assertEquals(1, external.get());
            assertEquals(1, temporary.get());
            evolved.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(f.player.getId()));
            assertEquals(2, external.get());
            assertEquals(1, temporary.get());
        }
    }
}
