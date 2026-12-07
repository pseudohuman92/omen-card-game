package com.visitor.game.parts;

import com.visitor.sets.base.Stormtrooper;
import com.visitor.protocol.Types.CounterGroup;
import org.junit.Test;
import static org.junit.Assert.*;

/** Counter names are open-ended strings in server state and on the wire. */
public class NamedCounterProtocolTest {
    @Test public void distinctNamesRoundTripWithoutAnEnum() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper card = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            card.addCounters("suppression", 2);
            card.addCounters("dominion", 5);
            assertTrue(card.hasCounters("suppression", 2));
            assertTrue(card.hasCounters("dominion", 5));
            assertFalse(card.hasCounters("ritual", 1));
            card.removeCounters("suppression", 1);
            assertTrue(card.hasCounters("suppression", 1));
            CounterGroup group = CounterGroup.newBuilder().setName("soul").setCount(20).build();
            assertEquals("soul", CounterGroup.parseFrom(group.toByteArray()).getName());
            assertEquals(20, CounterGroup.parseFrom(group.toByteArray()).getCount());
        }
    }
}
