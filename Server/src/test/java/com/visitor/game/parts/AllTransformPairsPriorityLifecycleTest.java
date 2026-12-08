package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.game.PendingTransform;
import com.visitor.game.TransformCatalog;
import com.visitor.helpers.HelperFunctions;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import static org.junit.Assert.*;

/**
 * Isolated, production priority-pass and post-zone lifecycle acceptance for
 * each approved Transform pair. JUnit executes one case per catalogue link.
 */
@RunWith(Parameterized.class)
public class AllTransformPairsPriorityLifecycleTest {
    @Parameterized.Parameters(name = "{0} -> {1}")
    public static Collection<Object[]> approvedPairs() {
        Collection<Object[]> cases = new ArrayList<>();
        for (Map.Entry<String, String> pair : TransformCatalog.links().entrySet())
            cases.add(new Object[]{pair.getKey(), pair.getValue()});
        assertEquals(26, cases.size());
        return cases;
    }

    private static final class DeterministicGame extends Game {
        @Override public com.visitor.helpers.Arraylist<UUID> selectFromZone(
                UUID player, Base.Zone zone,
                java.util.function.Predicate<com.visitor.card.properties.Targetable> valid,
                int min, int max, String message) {
            com.visitor.helpers.Arraylist<UUID> selected = new com.visitor.helpers.Arraylist<>();
            for (com.visitor.card.properties.Targetable target : getAllFrom(player, zone, valid)) {
                if (selected.size() >= max) break;
                selected.add(target.getId());
            }
            if (selected.size() < min)
                throw new AssertionError("Insufficient legal targets: " + message);
            return selected;
        }
    }

    private final String sourceId;
    private final String destinationId;

    public AllTransformPairsPriorityLifecycleTest(String sourceId, String destinationId) {
        this.sourceId = sourceId;
        this.destinationId = destinationId;
    }

    @Test public void productionPriorityPassesPreserveFormAcrossDiscardHandAndCopy() throws Exception {
        try (GameTestFixture f = new GameTestFixture(new DeterministicGame())) {
            Card source = HelperFunctions.createCard(f.game, f.player.getId(), sourceId);
            assertNotNull(sourceId, source);
            f.play(source, f.player);
            f.game.installSourceOwnedTransforms();
            UUID identity = source.getId();
            assertTrue(sourceId, f.game.enqueuePendingTransform(
                    new PendingTransform(source, sourceId, destinationId)));
            f.game.pass(f.player.getId());
            assertSame(sourceId, source, f.game.getCard(identity));
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            assertEquals(sourceId, f.opponent.getId(), f.game.activePlayer);
            f.game.pass(f.opponent.getId());
            Card evolved = f.game.getCard(identity);
            assertNotNull(sourceId, evolved);
            assertNotSame(sourceId, source, evolved);
            assertEquals(sourceId, identity, evolved.getId());
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertEquals(sourceId, Base.Zone.Play, evolved.zone);
            assertTrue(sourceId, evolved.getTransformProgress().isTransformed());
            assertEquals(sourceId, destinationId,
                    evolved.getTransformProgress().transformedDestination());
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
            assertEquals(sourceId, com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            assertTrue(sourceId, com.visitor.game.Deck.isGeneratedOnly(destinationId));

            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(sourceId, evolved, f.game.getCard(identity));
            assertEquals(sourceId, Base.Zone.Discard_Pile, evolved.zone);
            com.visitor.protocol.Types.CardP discarded = evolved.toCardMessage().build();
            assertEquals(sourceId, identity.toString(), discarded.getId());
            assertEquals(sourceId, Base.Zone.Discard_Pile.toString(), discarded.getZone());
            assertTrue(sourceId, discarded.getTransforming().getTransformed());
            assertEquals(sourceId, sourceId, discarded.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, discarded.getTransforming().getDestinationFormId());

            evolved.moveToZone(Base.Zone.Hand);
            assertSame(sourceId, evolved, f.game.getCard(identity));
            assertEquals(sourceId, Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP hand = evolved.toCardMessage().build();
            assertEquals(sourceId, identity.toString(), hand.getId());
            assertEquals(sourceId, Base.Zone.Hand.toString(), hand.getZone());
            assertTrue(sourceId, hand.getTransforming().getTransformed());
            assertEquals(sourceId, destinationId, hand.getTransforming().getDestinationFormId());

            Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(sourceId, evolved, copy);
            assertNotEquals(sourceId, identity, copy.getId());
            assertEquals(sourceId, f.opponent.getId(), copy.controller);
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertTrue(sourceId, copy.getTransformProgress().isTransformed());
            assertEquals(sourceId, evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(sourceId, evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP copied = copy.toCardMessage().build();
            assertEquals(sourceId, copy.getId().toString(), copied.getId());
            assertTrue(sourceId, copied.getTransforming().getTransformed());
            assertEquals(sourceId, sourceId, copied.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, copied.getTransforming().getDestinationFormId());
            assertSame(sourceId, evolved, f.game.getCard(identity));
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
        }
    }

    @Test public void productionPriorityPassesPreserveFormAcrossDeckHandAndOpponentCopy() throws Exception {
        try (GameTestFixture f = new GameTestFixture(new DeterministicGame())) {
            Card source = HelperFunctions.createCard(f.game, f.player.getId(), sourceId);
            assertNotNull(sourceId, source);
            f.play(source, f.player);
            f.game.installSourceOwnedTransforms();
            UUID identity = source.getId();
            assertTrue(sourceId, f.game.enqueuePendingTransform(
                    new PendingTransform(source, sourceId, destinationId)));
            f.game.pass(f.player.getId());
            assertSame(sourceId, source, f.game.getCard(identity));
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            f.game.pass(f.opponent.getId());
            Card evolved = f.game.getCard(identity);
            assertNotNull(sourceId, evolved);
            assertNotSame(sourceId, source, evolved);
            assertEquals(sourceId, identity, evolved.getId());
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertEquals(sourceId, Base.Zone.Play, evolved.zone);
            assertTrue(sourceId, evolved.getTransformProgress().isTransformed());
            assertEquals(sourceId, destinationId,
                    evolved.getTransformProgress().transformedDestination());
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
            assertEquals(sourceId, com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);

            evolved.moveToZone(Base.Zone.Deck);
            assertSame(sourceId, evolved, f.game.getCard(identity));
            assertEquals(sourceId, Base.Zone.Deck, evolved.zone);
            com.visitor.protocol.Types.CardP deck = evolved.toCardMessage().build();
            assertEquals(sourceId, identity.toString(), deck.getId());
            assertEquals(sourceId, Base.Zone.Deck.toString(), deck.getZone());
            assertTrue(sourceId, deck.hasTransforming());
            assertTrue(sourceId, deck.getTransforming().getTransformed());
            assertEquals(sourceId, sourceId, deck.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, deck.getTransforming().getDestinationFormId());

            evolved.moveToZone(Base.Zone.Hand);
            assertSame(sourceId, evolved, f.game.getCard(identity));
            assertEquals(sourceId, Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP hand = evolved.toCardMessage().build();
            assertEquals(sourceId, identity.toString(), hand.getId());
            assertEquals(sourceId, Base.Zone.Hand.toString(), hand.getZone());
            assertTrue(sourceId, hand.getTransforming().getTransformed());
            assertEquals(sourceId, sourceId, hand.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, hand.getTransforming().getDestinationFormId());

            Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(sourceId, evolved, copy);
            assertNotEquals(sourceId, identity, copy.getId());
            assertEquals(sourceId, f.opponent.getId(), copy.controller);
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertTrue(sourceId, copy.getTransformProgress().isTransformed());
            assertEquals(sourceId, evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(sourceId, evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP copied = copy.toCardMessage().build();
            assertEquals(sourceId, copy.getId().toString(), copied.getId());
            assertTrue(sourceId, copied.hasTransforming());
            assertTrue(sourceId, copied.getTransforming().getTransformed());
            assertEquals(sourceId, sourceId, copied.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, copied.getTransforming().getDestinationFormId());
            assertSame(sourceId, evolved, f.game.getCard(identity));
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
        }
    }


    @Test public void productionPriorityTransformCopyDirectlyFromDeckPreservesOriginalAndProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture(new DeterministicGame())) {
            Card source = HelperFunctions.createCard(f.game, f.player.getId(), sourceId);
            assertNotNull(sourceId, source);
            f.play(source, f.player);
            f.game.installSourceOwnedTransforms();
            UUID originalId = source.getId();
            assertTrue(sourceId, f.game.enqueuePendingTransform(
                    new PendingTransform(source, sourceId, destinationId)));
            f.game.pass(f.player.getId());
            assertSame(sourceId, source, f.game.getCard(originalId));
            f.game.pass(f.opponent.getId());
            Card evolved = f.game.getCard(originalId);
            assertNotNull(sourceId, evolved);
            assertNotSame(sourceId, source, evolved);
            assertEquals(sourceId, originalId, evolved.getId());
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertTrue(sourceId, evolved.getTransformProgress().isTransformed());
            assertEquals(sourceId, destinationId,
                    evolved.getTransformProgress().transformedDestination());
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(sourceId, evolved, f.game.getCard(originalId));
            assertEquals(sourceId, Base.Zone.Deck, evolved.zone);
            com.visitor.protocol.Types.CardP originalSnapshot = evolved.toCardMessage().build();
            assertEquals(sourceId, originalId.toString(), originalSnapshot.getId());
            assertEquals(sourceId, Base.Zone.Deck.toString(), originalSnapshot.getZone());
            assertTrue(sourceId, originalSnapshot.hasTransforming());
            assertTrue(sourceId, originalSnapshot.getTransforming().getTransformed());
            assertEquals(sourceId, sourceId, originalSnapshot.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, originalSnapshot.getTransforming().getDestinationFormId());

            Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(sourceId, evolved, copy);
            assertNotEquals(sourceId, originalId, copy.getId());
            assertEquals(sourceId, f.opponent.getId(), copy.controller);
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertTrue(sourceId, copy.getTransformProgress().isTransformed());
            assertEquals(sourceId, evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(sourceId, evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP copySnapshot = copy.toCardMessage().build();
            assertEquals(sourceId, copy.getId().toString(), copySnapshot.getId());
            assertTrue(sourceId, copySnapshot.hasTransforming());
            assertTrue(sourceId, copySnapshot.getTransforming().getTransformed());
            assertEquals(sourceId, sourceId, copySnapshot.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, copySnapshot.getTransforming().getDestinationFormId());
            assertSame(sourceId, evolved, f.game.getCard(originalId));
            assertEquals(sourceId, Base.Zone.Deck, evolved.zone);
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
        }
    }

    @Test public void productionPriorityTransformCopyDirectlyFromDiscard_PilePreservesOriginalAndProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture(new DeterministicGame())) {
            Card source = HelperFunctions.createCard(f.game, f.player.getId(), sourceId);
            assertNotNull(sourceId, source);
            f.play(source, f.player);
            f.game.installSourceOwnedTransforms();
            UUID originalId = source.getId();
            assertTrue(sourceId, f.game.enqueuePendingTransform(
                    new PendingTransform(source, sourceId, destinationId)));
            f.game.pass(f.player.getId());
            assertSame(sourceId, source, f.game.getCard(originalId));
            f.game.pass(f.opponent.getId());
            Card evolved = f.game.getCard(originalId);
            assertNotNull(sourceId, evolved);
            assertNotSame(sourceId, source, evolved);
            assertEquals(sourceId, originalId, evolved.getId());
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertTrue(sourceId, evolved.getTransformProgress().isTransformed());
            assertEquals(sourceId, destinationId,
                    evolved.getTransformProgress().transformedDestination());
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(sourceId, evolved, f.game.getCard(originalId));
            assertEquals(sourceId, Base.Zone.Discard_Pile, evolved.zone);
            com.visitor.protocol.Types.CardP originalSnapshot = evolved.toCardMessage().build();
            assertEquals(sourceId, originalId.toString(), originalSnapshot.getId());
            assertEquals(sourceId, Base.Zone.Discard_Pile.toString(), originalSnapshot.getZone());
            assertTrue(sourceId, originalSnapshot.hasTransforming());
            assertTrue(sourceId, originalSnapshot.getTransforming().getTransformed());
            assertEquals(sourceId, sourceId, originalSnapshot.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, originalSnapshot.getTransforming().getDestinationFormId());

            Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(sourceId, evolved, copy);
            assertNotEquals(sourceId, originalId, copy.getId());
            assertEquals(sourceId, f.opponent.getId(), copy.controller);
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertTrue(sourceId, copy.getTransformProgress().isTransformed());
            assertEquals(sourceId, evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(sourceId, evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP copySnapshot = copy.toCardMessage().build();
            assertEquals(sourceId, copy.getId().toString(), copySnapshot.getId());
            assertTrue(sourceId, copySnapshot.hasTransforming());
            assertTrue(sourceId, copySnapshot.getTransforming().getTransformed());
            assertEquals(sourceId, sourceId, copySnapshot.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, copySnapshot.getTransforming().getDestinationFormId());
            assertSame(sourceId, evolved, f.game.getCard(originalId));
            assertEquals(sourceId, Base.Zone.Discard_Pile, evolved.zone);
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
        }
    }


    @Test public void wrongPriorityPassCannotConsumeApprovedTransformOrChangeSource() throws Exception {
        try (GameTestFixture f = new GameTestFixture(new DeterministicGame())) {
            Card source = HelperFunctions.createCard(f.game, f.player.getId(), sourceId);
            assertNotNull(sourceId, source);
            f.play(source, f.player);
            f.game.installSourceOwnedTransforms();
            UUID identity = source.getId();
            assertTrue(sourceId, f.game.enqueuePendingTransform(
                    new PendingTransform(source, sourceId, destinationId)));
            assertThrows(sourceId, com.visitor.game.IllegalGameActionException.class,
                    () -> f.game.pass(f.opponent.getId()));
            assertSame(sourceId, source, f.game.getCard(identity));
            assertEquals(sourceId, Base.Zone.Play, source.zone);
            assertEquals(sourceId, f.player.getId(), source.controller);
            assertEquals(sourceId, f.player.getId(), f.game.activePlayer);
            assertEquals(sourceId, 0, f.game.passCount);
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            assertFalse(sourceId, source.getTransformProgress().isTransformed());
            assertEquals(sourceId, com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);

            f.game.pass(f.player.getId());
            assertSame(sourceId, source, f.game.getCard(identity));
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            assertEquals(sourceId, f.opponent.getId(), f.game.activePlayer);
            f.game.pass(f.opponent.getId());
            Card evolved = f.game.getCard(identity);
            assertNotNull(sourceId, evolved);
            assertNotSame(sourceId, source, evolved);
            assertEquals(sourceId, identity, evolved.getId());
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertEquals(sourceId, Base.Zone.Play, evolved.zone);
            assertTrue(sourceId, evolved.getTransformProgress().isTransformed());
            assertEquals(sourceId, destinationId,
                    evolved.getTransformProgress().transformedDestination());
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
            assertEquals(sourceId, com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            com.visitor.protocol.Types.CardP snapshot = evolved.toCardMessage().build();
            assertEquals(sourceId, identity.toString(), snapshot.getId());
            assertTrue(sourceId, snapshot.hasTransforming());
            assertEquals(sourceId, sourceId, snapshot.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, snapshot.getTransforming().getDestinationFormId());
        }
    }


    @Test public void missingExecutorBlocksAllApprovedTransformsUntilRestored() throws Exception {
        try (GameTestFixture f = new GameTestFixture(new DeterministicGame())) {
            Card source = HelperFunctions.createCard(f.game, f.player.getId(), sourceId);
            assertNotNull(sourceId, source);
            f.play(source, f.player);
            f.game.installSourceOwnedTransforms();
            UUID identity = source.getId();
            assertTrue(sourceId, f.game.enqueuePendingTransform(
                    new PendingTransform(source, sourceId, destinationId)));
            f.game.setTransformCheckpointExecutor(null);
            f.game.pass(f.player.getId());
            assertSame(sourceId, source, f.game.getCard(identity));
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            f.game.pass(f.opponent.getId());
            assertSame(sourceId, source, f.game.getCard(identity));
            assertEquals(sourceId, Base.Zone.Play, source.zone);
            assertFalse(sourceId, source.getTransformProgress().isTransformed());
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            assertEquals(sourceId, com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
            f.game.installSourceOwnedTransforms();
            f.game.changePhase();
            Card evolved = f.game.getCard(identity);
            assertNotNull(sourceId, evolved);
            assertNotSame(sourceId, source, evolved);
            assertEquals(sourceId, identity, evolved.getId());
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertTrue(sourceId, evolved.getTransformProgress().isTransformed());
            assertEquals(sourceId, destinationId,
                    evolved.getTransformProgress().transformedDestination());
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
            assertEquals(sourceId, com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            com.visitor.protocol.Types.CardP snapshot = evolved.toCardMessage().build();
            assertTrue(sourceId, snapshot.hasTransforming());
            assertEquals(sourceId, sourceId, snapshot.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, snapshot.getTransforming().getDestinationFormId());
        }
    }


    @Test public void failingExecutorRetainsAllApprovedTransformsForProductionRetry() throws Exception {
        try (GameTestFixture f = new GameTestFixture(new DeterministicGame())) {
            Card source = HelperFunctions.createCard(f.game, f.player.getId(), sourceId);
            assertNotNull(sourceId, source);
            f.play(source, f.player);
            f.game.installSourceOwnedTransforms();
            UUID identity = source.getId();
            assertTrue(sourceId, f.game.enqueuePendingTransform(
                    new PendingTransform(source, sourceId, destinationId)));
            f.game.setTransformCheckpointExecutor(pending -> {
                assertSame(sourceId, source, pending.card());
                throw new IllegalStateException("Injected checkpoint failure");
            });
            f.game.pass(f.player.getId());
            assertSame(sourceId, source, f.game.getCard(identity));
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            assertThrows(sourceId, IllegalStateException.class,
                    () -> f.game.pass(f.opponent.getId()));
            assertSame(sourceId, source, f.game.getCard(identity));
            assertEquals(sourceId, Base.Zone.Play, source.zone);
            assertEquals(sourceId, f.player.getId(), source.controller);
            assertFalse(sourceId, source.getTransformProgress().isTransformed());
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            assertEquals(sourceId, com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
            f.game.installSourceOwnedTransforms();
            f.game.changePhase();
            Card evolved = f.game.getCard(identity);
            assertNotNull(sourceId, evolved);
            assertNotSame(sourceId, source, evolved);
            assertEquals(sourceId, identity, evolved.getId());
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertEquals(sourceId, Base.Zone.Play, evolved.zone);
            assertTrue(sourceId, evolved.getTransformProgress().isTransformed());
            assertEquals(sourceId, destinationId,
                    evolved.getTransformProgress().transformedDestination());
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
            assertEquals(sourceId, com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            com.visitor.protocol.Types.CardP snapshot = evolved.toCardMessage().build();
            assertEquals(sourceId, identity.toString(), snapshot.getId());
            assertTrue(sourceId, snapshot.hasTransforming());
            assertEquals(sourceId, sourceId, snapshot.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, snapshot.getTransforming().getDestinationFormId());
        }
    }


    @Test public void noOpExecutorCannotAcknowledgeApprovedTransformAndCanRecover() throws Exception {
        try (GameTestFixture f = new GameTestFixture(new DeterministicGame())) {
            Card source = HelperFunctions.createCard(f.game, f.player.getId(), sourceId);
            assertNotNull(sourceId, source);
            f.play(source, f.player);
            f.game.installSourceOwnedTransforms();
            UUID identity = source.getId();
            assertTrue(sourceId, f.game.enqueuePendingTransform(
                    new PendingTransform(source, sourceId, destinationId)));
            f.game.setTransformCheckpointExecutor(pending -> {
                assertSame(sourceId, source, pending.card());
                assertEquals(sourceId, sourceId, pending.sourceId());
                assertEquals(sourceId, destinationId, pending.destinationId());
            });
            f.game.pass(f.player.getId());
            assertSame(sourceId, source, f.game.getCard(identity));
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            assertThrows(sourceId, IllegalStateException.class,
                    () -> f.game.pass(f.opponent.getId()));
            assertSame(sourceId, source, f.game.getCard(identity));
            assertEquals(sourceId, Base.Zone.Play, source.zone);
            assertEquals(sourceId, f.player.getId(), source.controller);
            assertFalse(sourceId, source.getTransformProgress().isTransformed());
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            assertEquals(sourceId, com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
            f.game.installSourceOwnedTransforms();
            f.game.changePhase();
            Card evolved = f.game.getCard(identity);
            assertNotNull(sourceId, evolved);
            assertNotSame(sourceId, source, evolved);
            assertEquals(sourceId, identity, evolved.getId());
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertTrue(sourceId, evolved.getTransformProgress().isTransformed());
            assertEquals(sourceId, destinationId,
                    evolved.getTransformProgress().transformedDestination());
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
            assertEquals(sourceId, com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            com.visitor.protocol.Types.CardP snapshot = evolved.toCardMessage().build();
            assertTrue(sourceId, snapshot.hasTransforming());
            assertEquals(sourceId, sourceId, snapshot.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, snapshot.getTransforming().getDestinationFormId());
        }
    }


    @Test public void duplicatePendingTransformCannotReplaceOriginalAcrossPriorityPasses() throws Exception {
        try (GameTestFixture f = new GameTestFixture(new DeterministicGame())) {
            Card source = HelperFunctions.createCard(f.game, f.player.getId(), sourceId);
            assertNotNull(sourceId, source);
            f.play(source, f.player);
            f.game.installSourceOwnedTransforms();
            UUID identity = source.getId();
            PendingTransform first = new PendingTransform(source, sourceId, destinationId);
            assertTrue(sourceId, f.game.enqueuePendingTransform(first));
            assertFalse(sourceId, f.game.enqueuePendingTransform(
                    new PendingTransform(source, sourceId, destinationId)));
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            f.game.pass(f.player.getId());
            assertSame(sourceId, source, f.game.getCard(identity));
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            assertFalse(sourceId, f.game.enqueuePendingTransform(
                    new PendingTransform(source, sourceId, destinationId)));
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            f.game.pass(f.opponent.getId());
            Card evolved = f.game.getCard(identity);
            assertNotNull(sourceId, evolved);
            assertNotSame(sourceId, source, evolved);
            assertEquals(sourceId, identity, evolved.getId());
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertEquals(sourceId, Base.Zone.Play, evolved.zone);
            assertTrue(sourceId, evolved.getTransformProgress().isTransformed());
            assertEquals(sourceId, destinationId,
                    evolved.getTransformProgress().transformedDestination());
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
            assertEquals(sourceId, com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            com.visitor.protocol.Types.CardP snapshot = evolved.toCardMessage().build();
            assertEquals(sourceId, identity.toString(), snapshot.getId());
            assertTrue(sourceId, snapshot.hasTransforming());
            assertTrue(sourceId, snapshot.getTransforming().getTransformed());
            assertEquals(sourceId, sourceId, snapshot.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, snapshot.getTransforming().getDestinationFormId());
        }
    }


    @Test public void firstPriorityPassKeepsSourceProtocolFormUntilSecondPass() throws Exception {
        try (GameTestFixture f = new GameTestFixture(new DeterministicGame())) {
            Card source = HelperFunctions.createCard(f.game, f.player.getId(), sourceId);
            assertNotNull(sourceId, source);
            f.play(source, f.player);
            f.game.installSourceOwnedTransforms();
            UUID identity = source.getId();
            assertTrue(sourceId, f.game.enqueuePendingTransform(
                    new PendingTransform(source, sourceId, destinationId)));
            com.visitor.protocol.Types.CardP before = source.toCardMessage().build();
            assertEquals(sourceId, identity.toString(), before.getId());
            assertEquals(sourceId, Base.Zone.Play.toString(), before.getZone());
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            f.game.pass(f.player.getId());
            assertSame(sourceId, source, f.game.getCard(identity));
            assertEquals(sourceId, com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
            assertEquals(sourceId, f.opponent.getId(), f.game.activePlayer);
            assertFalse(sourceId, source.getTransformProgress().isTransformed());
            com.visitor.protocol.Types.CardP pendingSnapshot = source.toCardMessage().build();
            assertEquals(sourceId, before.getId(), pendingSnapshot.getId());
            assertEquals(sourceId, before.getController(), pendingSnapshot.getController());
            assertEquals(sourceId, before.getZone(), pendingSnapshot.getZone());
            assertEquals(sourceId, before.getTransforming().getTransformed(),
                    pendingSnapshot.getTransforming().getTransformed());
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            f.game.pass(f.opponent.getId());
            Card evolved = f.game.getCard(identity);
            assertNotNull(sourceId, evolved);
            assertNotSame(sourceId, source, evolved);
            assertEquals(sourceId, identity, evolved.getId());
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
            assertEquals(sourceId, com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            com.visitor.protocol.Types.CardP transformed = evolved.toCardMessage().build();
            assertEquals(sourceId, before.getId(), transformed.getId());
            assertTrue(sourceId, transformed.hasTransforming());
            assertTrue(sourceId, transformed.getTransforming().getTransformed());
            assertEquals(sourceId, sourceId, transformed.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, transformed.getTransforming().getDestinationFormId());
        }
    }


    @Test public void repeatedFirstPassPlayerCannotStealSecondPriorityTransformWindow() throws Exception {
        try (GameTestFixture f = new GameTestFixture(new DeterministicGame())) {
            Card source = HelperFunctions.createCard(f.game, f.player.getId(), sourceId);
            assertNotNull(sourceId, source);
            f.play(source, f.player);
            f.game.installSourceOwnedTransforms();
            UUID identity = source.getId();
            assertTrue(sourceId, f.game.enqueuePendingTransform(
                    new PendingTransform(source, sourceId, destinationId)));
            f.game.pass(f.player.getId());
            assertEquals(sourceId, f.opponent.getId(), f.game.activePlayer);
            assertSame(sourceId, source, f.game.getCard(identity));
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            assertThrows(sourceId, com.visitor.game.IllegalGameActionException.class,
                    () -> f.game.pass(f.player.getId()));
            assertSame(sourceId, source, f.game.getCard(identity));
            assertEquals(sourceId, f.opponent.getId(), f.game.activePlayer);
            assertEquals(sourceId, 1, f.game.pendingTransformCount());
            assertEquals(sourceId, com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
            assertFalse(sourceId, source.getTransformProgress().isTransformed());
            com.visitor.protocol.Types.CardP pending = source.toCardMessage().build();
            assertEquals(sourceId, identity.toString(), pending.getId());
            assertEquals(sourceId, Base.Zone.Play.toString(), pending.getZone());
            f.game.pass(f.opponent.getId());
            Card evolved = f.game.getCard(identity);
            assertNotNull(sourceId, evolved);
            assertNotSame(sourceId, source, evolved);
            assertEquals(sourceId, identity, evolved.getId());
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertEquals(sourceId, Base.Zone.Play, evolved.zone);
            assertTrue(sourceId, evolved.getTransformProgress().isTransformed());
            assertEquals(sourceId, destinationId,
                    evolved.getTransformProgress().transformedDestination());
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
            assertEquals(sourceId, com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            com.visitor.protocol.Types.CardP snapshot = evolved.toCardMessage().build();
            assertEquals(sourceId, identity.toString(), snapshot.getId());
            assertTrue(sourceId, snapshot.hasTransforming());
            assertTrue(sourceId, snapshot.getTransforming().getTransformed());
            assertEquals(sourceId, sourceId, snapshot.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, snapshot.getTransforming().getDestinationFormId());
        }
    }


    @Test public void completedTransformCannotBeQueuedAgainAcrossAllApprovedPairs() throws Exception {
        try (GameTestFixture f = new GameTestFixture(new DeterministicGame())) {
            Card source = HelperFunctions.createCard(f.game, f.player.getId(), sourceId);
            assertNotNull(sourceId, source);
            f.play(source, f.player);
            f.game.installSourceOwnedTransforms();
            UUID identity = source.getId();
            assertTrue(sourceId, f.game.enqueuePendingTransform(
                    new PendingTransform(source, sourceId, destinationId)));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            Card evolved = f.game.getCard(identity);
            assertNotNull(sourceId, evolved);
            assertNotSame(sourceId, source, evolved);
            assertEquals(sourceId, identity, evolved.getId());
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertTrue(sourceId, evolved.getTransformProgress().isTransformed());
            assertEquals(sourceId, destinationId,
                    evolved.getTransformProgress().transformedDestination());
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
            assertThrows(sourceId, IllegalStateException.class,
                    () -> new PendingTransform(evolved, sourceId, destinationId));
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
            assertSame(sourceId, evolved, f.game.getCard(identity));
            assertEquals(sourceId, Base.Zone.Play, evolved.zone);
            com.visitor.protocol.Types.CardP snapshot = evolved.toCardMessage().build();
            assertEquals(sourceId, identity.toString(), snapshot.getId());
            assertTrue(sourceId, snapshot.hasTransforming());
            assertTrue(sourceId, snapshot.getTransforming().getTransformed());
            assertEquals(sourceId, sourceId, snapshot.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, snapshot.getTransforming().getDestinationFormId());
        }
    }


    @Test public void transformedInstanceRejectsFurtherProgressCreditsAfterPriorityResolution() throws Exception {
        try (GameTestFixture f = new GameTestFixture(new DeterministicGame())) {
            Card source = HelperFunctions.createCard(f.game, f.player.getId(), sourceId);
            assertNotNull(sourceId, source);
            f.play(source, f.player);
            f.game.installSourceOwnedTransforms();
            UUID identity = source.getId();
            assertTrue(sourceId, f.game.enqueuePendingTransform(
                    new PendingTransform(source, sourceId, destinationId)));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            Card evolved = f.game.getCard(identity);
            assertNotNull(sourceId, evolved);
            assertTrue(sourceId, evolved.getTransformProgress().isTransformed());
            assertEquals(sourceId, 0, evolved.getTransformProgress().total());
            assertThrows(sourceId, IllegalStateException.class,
                    () -> evolved.getTransformProgress().creditEvent(1));
            assertThrows(sourceId, IllegalStateException.class,
                    () -> evolved.getTransformProgress().creditTurn(1));
            assertThrows(sourceId, IllegalStateException.class,
                    () -> evolved.getTransformProgress().creditQualifiedTurn(2, true));
            assertThrows(sourceId, IllegalStateException.class,
                    () -> evolved.getTransformProgress().clearAfterTransform());
            assertEquals(sourceId, 0, evolved.getTransformProgress().total());
            assertEquals(sourceId, destinationId,
                    evolved.getTransformProgress().transformedDestination());
            assertSame(sourceId, evolved, f.game.getCard(identity));
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
        }
    }

    @Test public void transformedOpponentCopyRejectsProgressMutationWithoutAffectingOriginal() throws Exception {
        try (GameTestFixture f = new GameTestFixture(new DeterministicGame())) {
            Card source = HelperFunctions.createCard(f.game, f.player.getId(), sourceId);
            assertNotNull(sourceId, source);
            f.play(source, f.player);
            f.game.installSourceOwnedTransforms();
            UUID identity = source.getId();
            assertTrue(sourceId, f.game.enqueuePendingTransform(
                    new PendingTransform(source, sourceId, destinationId)));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            Card evolved = f.game.getCard(identity);
            assertNotNull(sourceId, evolved);
            Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(sourceId, evolved, copy);
            assertNotEquals(sourceId, identity, copy.getId());
            assertEquals(sourceId, f.opponent.getId(), copy.controller);
            assertTrue(sourceId, copy.getTransformProgress().isTransformed());
            assertEquals(sourceId, 0, copy.getTransformProgress().total());
            assertThrows(sourceId, IllegalStateException.class,
                    () -> copy.getTransformProgress().creditEvent(1));
            assertThrows(sourceId, IllegalStateException.class,
                    () -> copy.getTransformProgress().creditTurn(1));
            assertThrows(sourceId, IllegalStateException.class,
                    () -> copy.getTransformProgress().markTransformedFrom(sourceId));
            assertEquals(sourceId, 0, copy.getTransformProgress().total());
            assertEquals(sourceId, destinationId,
                    copy.getTransformProgress().transformedDestination());
            assertEquals(sourceId, destinationId,
                    evolved.getTransformProgress().transformedDestination());
            assertSame(sourceId, evolved, f.game.getCard(identity));
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
        }
    }


    @Test public void allApprovedSourcesConstructConcreteDestinationWithPrintedCostAndKnowledgeParity() throws Exception {
        try (GameTestFixture f = new GameTestFixture(new DeterministicGame())) {
            Card source = HelperFunctions.createCard(f.game, f.player.getId(), sourceId);
            Card expected = HelperFunctions.createCard(f.game, f.player.getId(), destinationId);
            assertNotNull(sourceId, source);
            assertNotNull(destinationId, expected);
            assertEquals(sourceId, destinationId, TransformCatalog.destinationFor(sourceId));
            assertTrue(destinationId, com.visitor.game.Deck.isGeneratedOnly(destinationId));
            assertFalse(sourceId, com.visitor.game.Deck.isGeneratedOnly(sourceId));
            assertEquals(sourceId, source.getPrintedCost(), expected.getPrintedCost());
            assertEquals(sourceId, source.knowledge, expected.knowledge);
            f.play(source, f.player);
            f.game.installSourceOwnedTransforms();
            UUID identity = source.getId();
            assertTrue(sourceId, f.game.enqueuePendingTransform(
                    new PendingTransform(source, sourceId, destinationId)));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            Card evolved = f.game.getCard(identity);
            assertNotNull(sourceId, evolved);
            assertEquals(sourceId, expected.getClass(), evolved.getClass());
            assertEquals(sourceId, identity, evolved.getId());
            assertEquals(sourceId, f.player.getId(), evolved.controller);
            assertEquals(sourceId, expected.getPrintedCost(), evolved.getPrintedCost());
            assertEquals(sourceId, expected.knowledge, evolved.knowledge);
            assertEquals(sourceId, expected.name, evolved.name);
            assertEquals(sourceId, expected.text, evolved.text);
            assertEquals(sourceId, expected.subtypes, evolved.subtypes);
            assertEquals(sourceId, destinationId,
                    evolved.getTransformProgress().transformedDestination());
            com.visitor.protocol.Types.CardP snapshot = evolved.toCardMessage().build();
            assertEquals(sourceId, identity.toString(), snapshot.getId());
            assertEquals(sourceId, sourceId, snapshot.getTransforming().getSourceFormId());
            assertEquals(sourceId, destinationId, snapshot.getTransforming().getDestinationFormId());
            assertEquals(sourceId, 0, f.game.pendingTransformCount());
        }
    }

}
