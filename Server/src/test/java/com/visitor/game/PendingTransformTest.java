package com.visitor.game;

import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import java.util.UUID;
import static org.junit.Assert.*;

public class PendingTransformTest {
    @Test public void requestRetainsLiveIdentityAndRechecksStaleCompletion() {
        Stormtrooper card = new Stormtrooper(new com.visitor.game.parts.Game(), UUID.randomUUID());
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
                new PendingTransform(card, "base.ExperimentalDrone", "base.NeuralAscendant"));
        assertThrows(IllegalArgumentException.class, () ->
                new PendingTransform(null, "base.ExperimentalDrone", "base.PredictiveDrone"));
        card.getTransformProgress().markTransformedFrom("base.ExperimentalDrone");
        assertThrows(IllegalStateException.class, pending::validateStillPending);
    }
}
