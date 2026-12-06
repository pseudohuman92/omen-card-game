package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import java.util.UUID;
import static org.junit.Assert.*;

public class TransformEventMappingTest {
    @Test public void transformEventAcceptsOnlyApprovedSourceDestinationLink() {
        Card card = new Stormtrooper(new com.visitor.game.parts.Game(), UUID.randomUUID());
        UUID id = card.getId();
        Event event = Event.transform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        assertSame(card, event.getTransformedCard());
        assertEquals(id, event.getTransformedCard().getId());
        assertEquals("base.ExperimentalDrone", event.getTransformSourceId());
        assertEquals("base.PredictiveDrone", event.getTransformDestinationId());
        assertThrows(IllegalArgumentException.class, () ->
                Event.transform(card, "base.ExperimentalDrone", "base.NeuralAscendant"));
        assertThrows(IllegalArgumentException.class, () ->
                Event.transform(card, "base.Stormtrooper", "base.PredictiveDrone"));
    }
}
