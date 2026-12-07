package com.visitor.game.parts;

import com.visitor.game.Event;
import com.visitor.sets.base.RecursivePrediction;
import org.junit.Test;
import static org.junit.Assert.*;

/** Forecast completion records the actual bottom placement count. */
public class RecursivePredictionTest {
    @Test public void forecastEventRetainsBottomCountAndValidatesBounds() {
        Event event = Event.forecastCompleted(java.util.UUID.randomUUID(), 3, 2);
        assertEquals(Event.EventType.Forecast_Completed, event.type);
        assertEquals(3, event.data.get(1));
        assertEquals(2, event.data.get(2));
        assertThrows(IllegalArgumentException.class,
                () -> Event.forecastCompleted(java.util.UUID.randomUUID(), 2, 3));
    }

    @Test public void firstForecastPaysOnlyForBottomedCards() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            RecursivePrediction asset = f.play(new RecursivePrediction(f.game, f.player.getId()), f.player);
            asset.enterPlay();
            assertEquals(3, asset.getCost());
            int before = f.player.getEnergy();
            f.game.addEvent(Event.forecastCompleted(f.opponent.getId(), 3, 3), true);
            assertEquals(before, f.player.getEnergy());
            f.game.addEvent(Event.forecastCompleted(f.player.getId(), 3, 2), true);
            assertEquals(before + 2, f.player.getEnergy());
            f.game.addEvent(Event.forecastCompleted(f.player.getId(), 3, 3), true);
            assertEquals(before + 2, f.player.getEnergy());
        }
    }
}
