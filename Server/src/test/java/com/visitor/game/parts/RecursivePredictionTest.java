package com.visitor.game.parts;

import com.visitor.game.events.TestFacts;

import com.visitor.sets.base.RecursivePrediction;
import org.junit.Test;
import static org.junit.Assert.*;

/** Forecast completion records the actual bottom placement count. */
public class RecursivePredictionTest {
    @Test public void forecastEventRetainsBottomCountAndValidatesBounds() {
        com.visitor.game.events.TypedFacts.ForecastCompleted event = TestFacts.forecastCompleted(java.util.UUID.randomUUID(), 3, 2);
        assertEquals(3, event.inspectedCount());
        assertEquals(2, event.bottomCount());
        assertThrows(IllegalArgumentException.class,
                () -> TestFacts.forecastCompleted(java.util.UUID.randomUUID(), 2, 3));
    }

    @Test public void firstForecastPaysOnlyForBottomedCards() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            RecursivePrediction asset = f.play(new RecursivePrediction(f.game, f.player.getId()), f.player);
            asset.enterPlay();
            assertEquals(3, asset.getCost());
            int before = f.player.getEnergy();
            f.game.publishFact(TestFacts.forecastCompleted(f.opponent.getId(), 3, 3), true);
            assertEquals(before, f.player.getEnergy());
            f.game.publishFact(TestFacts.forecastCompleted(f.player.getId(), 3, 2), true);
            assertEquals(before + 2, f.player.getEnergy());
            f.game.publishFact(TestFacts.forecastCompleted(f.player.getId(), 3, 3), true);
            assertEquals(before + 2, f.player.getEnergy());
        }
    }
}
