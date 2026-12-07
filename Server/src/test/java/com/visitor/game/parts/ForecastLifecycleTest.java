package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.game.PendingDecision;
import org.junit.Test;
import java.util.UUID;
import static org.junit.Assert.*;

/** Forecast completion is emitted only after an inspected, committed ordering. */
public class ForecastLifecycleTest {
    private static final class RecordingGame extends Game {
        int completions;
        int lastInspected;
        int lastBottom;
        boolean failDecision;

        @Override protected Object awaitDecision(PendingDecision decision) {
            if (failDecision) throw new IllegalStateException("Forecast was not committed");
            UUID player = activePlayer;
            com.visitor.game.Deck deck = getPlayer(player).deck;
            return new String[][] {{deck.get(0).getId().toString()}, {}};
        }

        @Override protected void onForecastCompleted(UUID player, int inspected, int bottom) {
            completions++;
            lastInspected = inspected;
            lastBottom = bottom;
            super.onForecastCompleted(player, inspected, bottom);
        }
    }

    @Test public void emptyDeckDoesNotCompleteForecast() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture fixture = new GameTestFixture(game)) {
            fixture.player.deck.clear();
            game.forecast(fixture.player.getId(), 1);
            assertEquals(0, game.completions);
        }
    }

    @Test public void successfulOrderingCompletesExactlyOnceAfterCommit() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture fixture = new GameTestFixture(game)) {
            Card top = fixture.player.deck.get(0);
            game.forecast(fixture.player.getId(), 1);
            assertEquals(1, game.completions);
            assertEquals(1, game.lastInspected);
            assertEquals(0, game.lastBottom);
            assertSame(top, fixture.player.deck.get(0));
            game.failDecision = true;
            assertThrows(IllegalStateException.class, () -> game.forecast(fixture.player.getId(), 1));
            assertEquals(1, game.completions);
        }
    }
}
