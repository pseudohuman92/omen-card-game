package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.game.parts.Game;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import java.util.UUID;
import static org.junit.Assert.*;

public class TransformFormMetadataTest {
    @Test public void destinationPrintedMetadataMigratesWithoutReplacingLiveIdentityOrExternalGrants() {
        Game game = new Game();
        Stormtrooper live = new Stormtrooper(game, UUID.randomUUID());
        Stormtrooper destination = new Stormtrooper(game, UUID.randomUUID());
        UUID identity = live.getId();
        UUID controller = live.controller;
        live.zone = Game.Zone.Play;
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

    @Test public void destinationPrototypeMustBelongToSameGame() {
        Stormtrooper live = new Stormtrooper(new Game(), UUID.randomUUID());
        Stormtrooper other = new Stormtrooper(new Game(), UUID.randomUUID());
        assertThrows(IllegalArgumentException.class, () -> live.replaceIntrinsicFormMetadata(other));
        assertThrows(IllegalArgumentException.class, () -> live.replaceIntrinsicFormMetadata(live));
    }
}
