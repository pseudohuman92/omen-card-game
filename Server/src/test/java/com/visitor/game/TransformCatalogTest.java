package com.visitor.game;

import org.junit.Test;
import java.util.HashSet;
import java.util.Map;
import static org.junit.Assert.*;

public class TransformCatalogTest {
    @Test public void allApprovedLinksAreUniqueAndGeneratedOnly() {
        Map<String, String> links = TransformCatalog.links();
        assertEquals(26, links.size());
        assertEquals(26, new HashSet<>(links.values()).size());
        for (Map.Entry<String, String> entry : links.entrySet()) {
            assertTrue(entry.getKey(), entry.getKey().startsWith("base."));
            assertTrue(entry.getValue(), entry.getValue().startsWith("base."));
            assertNotEquals(entry.getKey(), entry.getValue());
            assertEquals(entry.getValue(), TransformCatalog.destinationFor(entry.getKey()));
            assertTrue(entry.getValue(), TransformCatalog.isTransformDestination(entry.getValue()));
            assertTrue(entry.getValue(), Deck.isGeneratedOnly(entry.getValue()));
            assertFalse(entry.getKey(), Deck.isGeneratedOnly(entry.getKey()));
        }
    }

    @Test public void transformEventDescribesOneIdentityPreservingFormChange() {
        com.visitor.sets.base.Stormtrooper card = new com.visitor.sets.base.Stormtrooper(
                new com.visitor.game.parts.Game(), java.util.UUID.randomUUID());
        java.util.UUID id = card.getId();
        Event event = Event.transform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        assertEquals(Event.EventType.Transform, event.type);
        assertSame(card, event.getTransformedCard());
        assertEquals(id, event.getTransformedCard().getId());
        assertEquals("base.ExperimentalDrone", event.getTransformSourceId());
        assertEquals("base.PredictiveDrone", event.getTransformDestinationId());
        assertEquals(3, event.data.size());
        assertSame(card, event.data.get(0));
        assertEquals("base.ExperimentalDrone", event.data.get(1));
        assertEquals("base.PredictiveDrone", event.data.get(2));
    }

    @Test public void transformEventRejectsInvalidFormIdentifiers() {
        com.visitor.sets.base.Stormtrooper card = new com.visitor.sets.base.Stormtrooper(
                new com.visitor.game.parts.Game(), java.util.UUID.randomUUID());
        assertThrows(IllegalArgumentException.class, () -> Event.transform(card, "Stormtrooper", "base.PredictiveDrone"));
        assertThrows(IllegalArgumentException.class, () -> Event.transform(card, "base.ExperimentalDrone", "base.ExperimentalDrone"));
        assertThrows(IllegalArgumentException.class, () -> Event.transform(card, "base.ExperimentalDrone", null));
    }

    @Test public void transformApiDoesNotExposeLegacyThreeCardReplacement() {
        for (java.lang.reflect.Method method : Event.class.getDeclaredMethods()) {
            if (!method.getName().equals("transform")) continue;
            assertArrayEquals(new Class<?>[]{com.visitor.card.Card.class, String.class, String.class},
                    method.getParameterTypes());
        }
    }

    @Test public void linksAreImmutableAndUnknownSourcesCannotTransform() {
        assertNull(TransformCatalog.destinationFor("base.Stormtrooper"));
        assertNull(TransformCatalog.destinationFor("base.PredictiveDrone"));
        assertFalse(TransformCatalog.isTransformDestination("base.ExperimentalDrone"));
        assertThrows(UnsupportedOperationException.class,
                () -> TransformCatalog.links().put("base.Stormtrooper", "base.PredictiveDrone"));
    }
}
