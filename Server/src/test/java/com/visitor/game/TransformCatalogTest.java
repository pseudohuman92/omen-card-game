package com.visitor.game;

import com.visitor.game.events.TestFacts;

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
        com.visitor.sets.base.CinderMilitant card = new com.visitor.sets.base.CinderMilitant(
                new com.visitor.game.parts.Game(), java.util.UUID.randomUUID());
        java.util.UUID id = card.getId();
        com.visitor.game.events.TypedFacts.CardTransformed event = TestFacts.transform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        assertEquals(id, event.cardId());
        assertEquals(id, event.before().cardId());
        assertEquals("base.ExperimentalDrone", event.sourceDefinitionId());
        assertEquals("base.PredictiveDrone", event.destinationDefinitionId());
    }

    @Test public void transformEventRejectsInvalidFormIdentifiers() {
        com.visitor.sets.base.CinderMilitant card = new com.visitor.sets.base.CinderMilitant(
                new com.visitor.game.parts.Game(), java.util.UUID.randomUUID());
        assertThrows(IllegalArgumentException.class, () -> TestFacts.transform(card, "Stormtrooper", "base.PredictiveDrone"));
        assertThrows(IllegalArgumentException.class, () -> TestFacts.transform(card, "base.ExperimentalDrone", "base.ExperimentalDrone"));
        assertThrows(IllegalArgumentException.class, () -> TestFacts.transform(card, "base.ExperimentalDrone", null));
    }

    @Test public void transformApiDoesNotExposeLegacyThreeCardReplacement() {
        for (java.lang.reflect.Constructor<?> ctor : com.visitor.game.events.TypedFacts.CardTransformed.class.getDeclaredConstructors()) {
            for (Class<?> param : ctor.getParameterTypes()) {
                assertNotEquals(com.visitor.card.Card.class, param);
            }
        }
    }

    @Test public void linksAreImmutableAndUnknownSourcesCannotTransform() {
        assertNull(TransformCatalog.destinationFor("base.CinderMilitant"));
        assertNull(TransformCatalog.destinationFor("base.PredictiveDrone"));
        assertFalse(TransformCatalog.isTransformDestination("base.ExperimentalDrone"));
        assertThrows(UnsupportedOperationException.class,
                () -> TransformCatalog.links().put("base.CinderMilitant", "base.PredictiveDrone"));
    }
}
