package com.visitor.game;

import com.visitor.sets.base.CinderMilitant;
import org.junit.Test;
import java.util.UUID;
import static org.junit.Assert.*;

public class TransformProgressTest {
    @Test public void qualifiedProgressUsesAuthoritativeGlobalTurnOrdinal() {
        CardFixture fixture = new CardFixture();
        int turn = fixture.card.gameForTransform().currentGlobalTurn();
        assertTrue(turn >= 0);
        TransformProgress progress = fixture.card.getTransformProgress();
        assertFalse(progress.creditQualifiedTurn(turn, false));
        assertTrue(progress.creditQualifiedTurn(turn, true));
        assertFalse(progress.creditQualifiedTurn(turn, true));
        assertEquals(1, progress.total());
    }

    @Test public void distinctTurnProgressCreditsOnceAndPersistsWithCard() {
        CardFixture f = new CardFixture();
        TransformProgress progress = f.card.getTransformProgress();
        assertTrue(progress.creditTurn(3));
        assertFalse(progress.creditTurn(3));
        assertTrue(progress.creditTurn(5));
        assertEquals(2, progress.total());
        assertFalse(progress.reached(3));
        f.card.controller = UUID.randomUUID();
        f.card.zone = com.visitor.game.parts.Base.Zone.Hand;
        assertSame(progress, f.card.getTransformProgress());
        assertTrue(progress.creditTurn(8));
        assertTrue(progress.reached(3));
        progress.clearAfterTransform();
        assertEquals(0, progress.total());
        assertTrue(progress.creditTurn(3));
    }

    @Test public void qualifiedTurnCreditsOnlyMatchingEventsAndNeverDuplicates() {
        TransformProgress progress = new TransformProgress();
        assertFalse(progress.creditQualifiedTurn(2, false));
        assertEquals(0, progress.total());
        assertTrue(progress.creditQualifiedTurn(2, true));
        assertFalse(progress.creditQualifiedTurn(2, true));
        assertFalse(progress.creditQualifiedTurn(3, false));
        assertTrue(progress.creditQualifiedTurn(3, true));
        assertEquals(2, progress.total());
        assertThrows(IllegalArgumentException.class, () -> progress.creditQualifiedTurn(-1, false));
        assertEquals(2, progress.total());
        progress.markTransformedFrom("base.ExperimentalDrone");
        assertThrows(IllegalStateException.class, () -> progress.creditQualifiedTurn(4, false));
    }

    @Test public void completedFormPersistsAcrossZonesAndCannotTransformTwice() {
        CardFixture f = new CardFixture();
        TransformProgress progress = f.card.getTransformProgress();
        progress.creditTurn(1);
        progress.creditTurn(2);
        progress.markTransformed("base.PredictiveDrone");
        assertTrue(progress.isTransformed());
        assertEquals("base.PredictiveDrone", progress.transformedDestination());
        assertEquals(0, progress.total());
        f.card.zone = com.visitor.game.parts.Base.Zone.Discard_Pile;
        f.card.controller = UUID.randomUUID();
        assertEquals("base.PredictiveDrone", f.card.getTransformProgress().transformedDestination());
        assertThrows(IllegalStateException.class,
                () -> progress.markTransformed("base.NeuralSavant"));
        assertThrows(IllegalArgumentException.class,
                () -> new TransformProgress().markTransformed("base.CinderMilitant"));
    }

    @Test public void sourceMappingSelectsOnlyApprovedDestination() {
        TransformProgress progress = new TransformProgress();
        progress.creditEvent(3);
        progress.markTransformedFrom("base.ExperimentalDrone");
        assertEquals("base.PredictiveDrone", progress.transformedDestination());
        assertEquals(0, progress.total());
        assertThrows(IllegalStateException.class,
                () -> progress.markTransformedFrom("base.ExperimentalDrone"));
        TransformProgress unknown = new TransformProgress();
        assertThrows(IllegalArgumentException.class,
                () -> unknown.markTransformedFrom("base.CinderMilitant"));
        assertFalse(unknown.isTransformed());
    }

    @Test public void transformedInstanceCannotAccumulateNewProgress() {
        TransformProgress progress = new TransformProgress();
        progress.creditTurn(1);
        progress.markTransformedFrom("base.ExperimentalDrone");
        assertThrows(IllegalStateException.class, () -> progress.creditTurn(2));
        assertThrows(IllegalStateException.class, () -> progress.creditEvent(1));
        assertThrows(IllegalStateException.class, progress::clearAfterTransform);
        assertEquals("base.PredictiveDrone", progress.transformedDestination());
        assertEquals(0, progress.total());
    }

    @Test public void cumulativeProgressRejectsInvalidInput() {
        TransformProgress progress = new TransformProgress();
        progress.creditEvent(2);
        progress.creditEvent(4);
        assertEquals(6, progress.total());
        assertTrue(progress.reached(6));
        assertThrows(IllegalArgumentException.class, () -> progress.creditEvent(0));
        assertThrows(IllegalArgumentException.class, () -> progress.creditTurn(-1));
        assertThrows(IllegalArgumentException.class, () -> progress.reached(0));
        assertEquals(6, progress.total());
    }

    @Test public void overflowDoesNotRecordFailedTurnCredit() throws Exception {
        TransformProgress progress = new TransformProgress();
        progress.creditEvent(Integer.MAX_VALUE);
        assertThrows(ArithmeticException.class, () -> progress.creditTurn(42));
        assertEquals(Integer.MAX_VALUE, progress.total());
        java.lang.reflect.Field field = TransformProgress.class.getDeclaredField("creditedTurns");
        field.setAccessible(true);
        assertFalse(((java.util.Set<?>) field.get(progress)).contains(42));
        assertThrows(ArithmeticException.class, () -> progress.creditTurn(42));
        progress.clearAfterTransform();
        assertTrue(progress.creditTurn(42));
        assertEquals(1, progress.total());
    }

    @Test public void pendingTransformValidationIsNonMutatingAndCatalogueBound() {
        TransformProgress progress = new TransformProgress();
        progress.creditTurn(4);
        progress.validatePendingTransform("base.ExperimentalDrone", "base.PredictiveDrone");
        assertEquals(1, progress.total());
        assertFalse(progress.isTransformed());
        assertThrows(IllegalArgumentException.class, () ->
                progress.validatePendingTransform("base.ExperimentalDrone", "base.NeuralSavant"));
        assertThrows(IllegalArgumentException.class, () ->
                progress.validatePendingTransform("base.CinderMilitant", "base.PredictiveDrone"));
        assertEquals(1, progress.total());
        progress.markTransformedFrom("base.ExperimentalDrone");
        assertThrows(IllegalStateException.class, () ->
                progress.validatePendingTransform("base.ExperimentalDrone", "base.PredictiveDrone"));
    }

    private static final class CardFixture {
        final CinderMilitant card = new CinderMilitant(new com.visitor.game.parts.Game(), UUID.randomUUID());
    }
}
