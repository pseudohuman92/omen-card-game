package com.visitor.game.parts;

import com.visitor.game.Event;
import com.visitor.sets.base.SingularityProtocol;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import static org.junit.Assert.*;

/** Accepted Action payment is preserved independently of mutable cost. */
public class SingularityProtocolTest {
    @Test public void acceptedPlayPaymentIsRecorded() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper card = new Stormtrooper(f.game, f.player.getId());
            Event free = Event.playCard(card, 0);
            Event paid = Event.playCard(card, 3);
            assertEquals(0, free.getEssencePaid());
            assertEquals(3, paid.getEssencePaid());
            assertSame(card, free.data.get(0));
            assertThrows(IllegalArgumentException.class, () -> Event.playCard(card, -1));
        }
    }
    @Test public void approvedPrintedCharacteristics() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            SingularityProtocol card = new SingularityProtocol(f.game, f.player.getId());
            assertEquals("Singularity Protocol", card.name);
            assertEquals(5, card.getCost());
            assertEquals("The first time each turn you gain {B}, Forecast 2.\n" +
                "Whenever you play an Action with a printed cost greater than the essence paid to play it, deal 1 damage to target enemy unit.", card.text);
        }
    }
}
