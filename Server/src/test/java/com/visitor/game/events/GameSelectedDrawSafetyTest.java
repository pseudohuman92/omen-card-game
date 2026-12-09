package com.visitor.game.events;

import com.visitor.game.parts.Game;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

/** Real match-worker regression for malformed selected-card draw requests. */
public class GameSelectedDrawSafetyTest {
    @Test public void missingPlayerAndCardAreNoOps() {
        try (Game game=new Game()) {
            game.executeAction(() -> {
                game.draw(null, UUID.randomUUID());
                game.draw(UUID.randomUUID(), (UUID) null);
                game.draw(UUID.randomUUID(), UUID.randomUUID());
                assertFalse(game.isEnded());
            }).join();
        }
    }
}
