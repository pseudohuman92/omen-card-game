package com.visitor.game.parts;

import com.visitor.game.events.TestFacts;

import com.visitor.sets.base.SingularityProtocol;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import static org.junit.Assert.*;

/** Accepted Action payment is preserved independently of mutable cost. */
public class SingularityProtocolTest {
    @Test public void acceptedPlayPaymentIsRecorded() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper card = new Stormtrooper(f.game, f.player.getId());
            com.visitor.game.events.TypedFacts.CardPlayed free = TestFacts.playCard(card, 0);
            com.visitor.game.events.TypedFacts.CardPlayed paid = TestFacts.playCard(card, 3);
            assertEquals(0, free.essencePaid());
            assertEquals(3, paid.essencePaid());
            assertEquals(card.getId(), free.cardId());
            assertThrows(IllegalArgumentException.class, () -> TestFacts.playCard(card, -1));
        }
    }
    @Test public void approvedPrintedCharacteristics() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            SingularityProtocol card = new SingularityProtocol(f.game, f.player.getId());
            assertEquals("Singularity Protocol", card.name);
            assertEquals(5, card.getCost());
            assertEquals("The first time each turn you gain {B}, Forecast 2.\n" +
                "The first time each turn you play a card for less than its printed cost, give target enemy unit -2{A}/-0{H} until end of turn and draw a card.", card.text);
        }
    }
}
