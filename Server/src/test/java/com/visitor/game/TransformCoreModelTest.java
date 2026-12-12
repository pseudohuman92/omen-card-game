package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.properties.Activatable;
import com.visitor.game.events.EventFact;
import com.visitor.game.events.TestFacts;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.sets.base.CinderMilitant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;

import static org.junit.Assert.*;

/** Consolidated core Transform model, PendingTransformQueue, event mapping, ability/trigger ownership, metadata, transaction, and source-owned definition unit tests. */
public class TransformCoreModelTest {

    // --- Consolidated from PendingTransformTest ---

    @Test public void requestRetainsLiveIdentityAndRechecksStaleCompletion() {
        CinderMilitant card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        card.getTransformProgress().creditTurn(7);
        PendingTransform pending = new PendingTransform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        assertSame(card, pending.card());
        assertEquals(card.getId(), pending.cardId());
        assertEquals("base.ExperimentalDrone", pending.sourceId());
        assertEquals("base.PredictiveDrone", pending.destinationId());
        assertEquals(1, card.getTransformProgress().total());
        assertFalse(card.getTransformProgress().isTransformed());
        pending.validateStillPending();
        assertThrows(IllegalArgumentException.class, () ->
                new PendingTransform(card, "base.ExperimentalDrone", "base.NeuralSavant"));
        assertThrows(IllegalArgumentException.class, () ->
                new PendingTransform(null, "base.ExperimentalDrone", "base.PredictiveDrone"));
        card.getTransformProgress().markTransformedFrom("base.ExperimentalDrone");
        assertThrows(IllegalStateException.class, pending::validateStillPending);
    }

    // --- Consolidated from PendingTransformQueueTest ---

    @Test public void queueIsFifoAndDeduplicatesByCardIdentity() {
        CinderMilitant first = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        CinderMilitant second = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        PendingTransform one = new PendingTransform(first, "base.ExperimentalDrone", "base.PredictiveDrone");
        PendingTransform two = new PendingTransform(second, "base.ExperimentalDrone", "base.PredictiveDrone");
        PendingTransformQueue queue = new PendingTransformQueue();
        assertTrue(queue.enqueue(one));
        assertFalse(queue.enqueue(one));
        assertTrue(queue.enqueue(two));
        assertEquals(2, queue.size());
        assertSame(one, queue.peek());
        assertSame(one, queue.poll());
        assertSame(two, queue.peek());
        assertTrue(queue.remove(second.getId()));
        assertFalse(queue.remove(second.getId()));
        assertTrue(queue.isEmpty());
        assertNull(queue.poll());
    }

    @Test public void checkpointRetainsFailedHeadAndAcknowledgesOnlySuccessfulTransition() {
        CinderMilitant first = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        CinderMilitant second = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        PendingTransform one = new PendingTransform(first, "base.ExperimentalDrone", "base.PredictiveDrone");
        PendingTransform two = new PendingTransform(second, "base.ExperimentalDrone", "base.PredictiveDrone");
        PendingTransformQueue queue = new PendingTransformQueue();
        queue.enqueue(one);
        queue.enqueue(two);
        assertThrows(IllegalStateException.class, () -> queue.processNextAtCheckpoint(request -> {
            assertSame(one, request);
            assertThrows(IllegalStateException.class, queue::poll);
            assertThrows(IllegalStateException.class, () -> queue.remove(first.getId()));
            throw new IllegalStateException("Transition incomplete");
        }));
        assertEquals(2, queue.size());
        assertSame(one, queue.peek());
        assertThrows(IllegalStateException.class, () -> queue.processNextAtCheckpoint(request -> {
            assertSame(one, request);
            // Returning normally without committing a form must not acknowledge the queue.
        }));
        assertEquals(2, queue.size());
        assertSame(one, queue.peek());
        assertTrue(queue.processNextAtCheckpoint(request -> {
            assertSame(one, request);
            first.getTransformProgress().markTransformedFrom(request.sourceId());
        }));
        assertSame(two, queue.peek());
        assertTrue(first.getTransformProgress().isTransformed());
        assertTrue(queue.processNextAtCheckpoint(request -> {
            assertSame(two, request);
            second.getTransformProgress().markTransformedFrom(request.sourceId());
        }));
        assertTrue(queue.isEmpty());
        assertFalse(queue.processNextAtCheckpoint(request -> fail("No pending request")));
    }

    @Test public void queueRejectsStaleRequestBeforeEnqueue() {
        CinderMilitant card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        PendingTransform request = new PendingTransform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        card.getTransformProgress().markTransformedFrom("base.ExperimentalDrone");
        PendingTransformQueue queue = new PendingTransformQueue();
        assertThrows(IllegalStateException.class, () -> queue.enqueue(request));
        assertTrue(queue.isEmpty());
    }

    // --- Consolidated from TransformEventMappingTest ---

    @Test public void transformEventAcceptsOnlyApprovedSourceDestinationLink() {
        Card card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
        UUID id = card.getId();
        TypedFacts.CardTransformed event = TestFacts.transform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        assertEquals(id, event.cardId());
        assertEquals("base.ExperimentalDrone", event.sourceDefinitionId());
        assertEquals("base.PredictiveDrone", event.destinationDefinitionId());
        assertThrows(IllegalArgumentException.class, () ->
                TestFacts.transform(card, "base.ExperimentalDrone", "base.NeuralSavant"));
        assertThrows(IllegalArgumentException.class, () ->
                TestFacts.transform(card, "base.CinderMilitant", "base.PredictiveDrone"));
    }

    // --- Consolidated from TransformActivatedAbilityOwnershipTest ---

    @Test public void intrinsicReplacementRetainsExternalAndTurnOnlyAbilityIds() {
        Game game = new Game();
        CinderMilitant card = new CinderMilitant(game, UUID.randomUUID());
        Activatable activatable = new Activatable(game, card);
        ActivatedAbility source = new ActivatedAbility(game, card, 0, "Source");
        ActivatedAbility evolved = new ActivatedAbility(game, card, 0, "Evolved");
        ActivatedAbility external = new ActivatedAbility(game, card, 0, "External");
        ActivatedAbility temporary = new ActivatedAbility(game, card, 0, "Temporary");
        activatable.addActivatedAbility(source);
        activatable.addExternallyGrantedAbility(external);
        activatable.addActivatedAbility(temporary, true);
        activatable.replaceIntrinsicAbilities(Arrays.asList(evolved));
        assertNull(activatable.getActivatableAbility(source.id));
        assertSame(evolved, activatable.getActivatableAbility(evolved.id));
        assertSame(external, activatable.getActivatableAbility(external.id));
        assertSame(temporary, activatable.getActivatableAbility(temporary.id));
        assertThrows(IllegalArgumentException.class,
                () -> activatable.replaceIntrinsicAbilities(Collections.singletonList(null)));
        assertSame(evolved, activatable.getActivatableAbility(evolved.id));
        activatable.endTurn();
        assertNull(activatable.getActivatableAbility(temporary.id));
        assertSame(external, activatable.getActivatableAbility(external.id));
    }

    // --- Consolidated from TransformTriggerOwnershipTest ---

    @Test public void intrinsicSwapPreservesExternalAndTurnScopedCheckers() {
        Game game = new Game();
        CinderMilitant card = new CinderMilitant(game, java.util.UUID.randomUUID());
        card.zone = Base.Zone.Play;
        card.resetIntrinsicObservers();
        AtomicInteger oldIntrinsic = new AtomicInteger(), newIntrinsic = new AtomicInteger();
        AtomicInteger external = new AtomicInteger(), temporary = new AtomicInteger();
        card.addObserver(TypedObserver.on(card, TypedFacts.CardTransformed.class, e -> true,
                e -> oldIntrinsic.incrementAndGet()));
        card.addExternallyGrantedObserver(TypedObserver.on(card, TypedFacts.CardTransformed.class,
                e -> true, e -> external.incrementAndGet()));
        card.watchUntilTurnEnd(TypedObserver.on(card, TypedFacts.CardTransformed.class,
                e -> true, e -> temporary.incrementAndGet()));
        EventFact event = TestFacts.transform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        card.dispatchFact(event);
        card.replaceIntrinsicObservers(Arrays.asList(TypedObserver.on(card,
                TypedFacts.CardTransformed.class, e -> true, e -> newIntrinsic.incrementAndGet())));
        card.dispatchFact(event);
        assertEquals(1, oldIntrinsic.get());
        assertEquals(1, newIntrinsic.get());
        assertEquals(2, external.get());
        assertEquals(2, temporary.get());
        assertThrows(IllegalArgumentException.class,
                () -> card.replaceIntrinsicObservers(Collections.singletonList(null)));
        card.dispatchFact(event);
        assertEquals(2, newIntrinsic.get());
        assertEquals(3, external.get());
    }

    // --- Consolidated from TransformFormMetadataTest ---

    @Test public void destinationPrintedMetadataMigratesWithoutReplacingLiveIdentityOrExternalGrants() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Game game = fixture.game;
            CinderMilitant live = new CinderMilitant(game, fixture.player.getId());
            CinderMilitant destination = new CinderMilitant(game, fixture.player.getId());
            UUID identity = live.getId();
            UUID controller = live.controller;
            fixture.play(live, fixture.player);
            live.addKeyword(Card.Keyword.Deadly, false);
            destination.name = "Evolved Stormtrooper";
            destination.text = "Evolved printed rules";
            destination.subtypes.clear();
            destination.subtypes.add(Card.CardSubtype.Machine);
            destination.replaceIntrinsicKeywords(java.util.EnumSet.of(Card.Keyword.Killer));
            live.replaceIntrinsicFormMetadata(destination);
            assertEquals(identity, live.getId());
            assertEquals(controller, live.controller);
            assertEquals(Game.Zone.Play, live.zone);
            assertEquals("Evolved Stormtrooper", live.name);
            assertEquals("Evolved printed rules", live.text);
            assertTrue(live.subtypes.contains(Card.CardSubtype.Machine));
            assertTrue(live.hasKeyword(Card.Keyword.Killer));
            assertTrue(live.hasKeyword(Card.Keyword.Deadly));
        }
    }

    @Test public void destinationPrototypeMustBelongToSameGame() {
        CinderMilitant live = new CinderMilitant(new Game(), UUID.randomUUID());
        CinderMilitant other = new CinderMilitant(new Game(), UUID.randomUUID());
        assertThrows(IllegalArgumentException.class, () -> live.replaceIntrinsicFormMetadata(other));
        assertThrows(IllegalArgumentException.class, () -> live.replaceIntrinsicFormMetadata(live));
    }

    // --- Consolidated from TransformCheckpointTransactionTest ---

    @Test public void transactionOrdersFormAttachmentsEventAndLethalCheck() {
        Game game = new Game();
        CinderMilitant card = new CinderMilitant(game, UUID.randomUUID());
        card.zone = Base.Zone.Play;
        PendingTransform request = new PendingTransform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        ArrayList<String> order = new ArrayList<>();
        Card[] replacement = new Card[1];
        TransformCheckpointTransaction transaction = new TransformCheckpointTransaction(game,
                live -> { assertNotSame(card, live); assertEquals(card.getId(), live.getId()); replacement[0] = live; order.add("form-and-intrinsic"); },
                live -> { assertSame(replacement[0], live); order.add("attachments"); },
                fact -> {
                    assertTrue(fact instanceof TypedFacts.CardTransformed);
                    TypedFacts.CardTransformed tf = (TypedFacts.CardTransformed) fact;
                    assertEquals(replacement[0].getId(), tf.cardId());
                    assertEquals("base.PredictiveDrone", replacement[0].getTransformProgress().transformedDestination());
                    order.add("transform-event");
                }, () -> order.add("lethal"));
        transaction.execute(request);
        assertEquals(Arrays.asList("form-and-intrinsic", "attachments", "transform-event", "lethal"), order);
        assertEquals(card.getId(), request.cardId());
        assertEquals("base.PredictiveDrone", card.getTransformProgress().transformedDestination());
        assertNotSame(card, replacement[0]);
        assertEquals(card.getId(), replacement[0].getId());
        assertSame(replacement[0], card.getTransforming().activeForm());
    }

    @Test public void transactionRejectsCardThatLeftPlayBeforeCheckpoint() {
        Game game = new Game();
        CinderMilitant card = new CinderMilitant(game, UUID.randomUUID());
        PendingTransform request = new PendingTransform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        TransformCheckpointTransaction transaction = new TransformCheckpointTransaction(game,
                (java.util.function.Consumer<Card>) live -> fail("Must not replace form"),
                (java.util.function.Consumer<Card>) live -> fail("Must not reconcile attachments"),
                (java.util.function.Consumer<EventFact>) fact -> fail("Must not emit Transform"),
                (Runnable) () -> fail("Must not run lethal checkpoint"));
        assertThrows(IllegalStateException.class, () -> transaction.execute(request));
        assertFalse(card.getTransformProgress().isTransformed());
    }

    @Test public void transactionRejectsStageThatMovesCardOutOfPlay() {
        Game game = new Game();
        CinderMilitant card = new CinderMilitant(game, UUID.randomUUID());
        card.zone = Base.Zone.Play;
        PendingTransform request = new PendingTransform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        TransformCheckpointTransaction transaction = new TransformCheckpointTransaction(game,
                (java.util.function.Consumer<Card>) live -> { live.zone = Base.Zone.Hand; },
                (java.util.function.Consumer<Card>) live -> fail("Attachment stage must not run"),
                (java.util.function.Consumer<EventFact>) fact -> fail("Event must not emit"),
                (Runnable) () -> fail("Lethal check must not run"));
        assertThrows(IllegalStateException.class, () -> transaction.execute(request));
        assertFalse(card.getTransformProgress().isTransformed());
    }

    // --- Consolidated from TransformSourceOwnedDefinitionTest ---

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
            CinderMilitant unknown = new CinderMilitant(fixture.game, fixture.player.getId());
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
            CinderMilitant live = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            UUID identity = live.getId();
            CinderMilitant prototype = new CinderMilitant(fixture.game, fixture.player.getId());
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
