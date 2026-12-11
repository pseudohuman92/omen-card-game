package com.visitor.game;

import com.visitor.game.events.TestFacts;
import com.visitor.game.events.TypedFacts;

import com.visitor.card.Card;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import java.util.UUID;
import static org.junit.Assert.*;

public class TransformEventMappingTest {
    @Test public void transformEventAcceptsOnlyApprovedSourceDestinationLink() {
        Card card = new Stormtrooper(new com.visitor.game.parts.Game(), UUID.randomUUID());
        UUID id = card.getId();
        TypedFacts.CardTransformed event = TestFacts.transform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        assertEquals(id, event.cardId());
        assertEquals("base.ExperimentalDrone", event.sourceDefinitionId());
        assertEquals("base.PredictiveDrone", event.destinationDefinitionId());
        assertThrows(IllegalArgumentException.class, () ->
                TestFacts.transform(card, "base.ExperimentalDrone", "base.NeuralAscendant"));
        assertThrows(IllegalArgumentException.class, () ->
                TestFacts.transform(card, "base.Stormtrooper", "base.PredictiveDrone"));
    }
}
