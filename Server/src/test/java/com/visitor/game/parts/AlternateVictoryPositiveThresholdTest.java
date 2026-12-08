package com.visitor.game.parts;

import com.visitor.game.Event;
import com.visitor.sets.base.*;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

/** Observe actual alternate-win callbacks without closing the test match. */
public class AlternateVictoryPositiveThresholdTest {
    private static final class RecordingGame extends Game {
        UUID losingPlayer;
        Boolean winningFlag;
        @Override public void gameEnd(UUID playerId, boolean win) {
            losingPlayer = playerId;
            winningFlag = win;
        }
    }

    @Test public void dominionWinsAtFiveCountersOnlyOnOwnersEnd() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            AbsoluteDominion dominion = f.play(new AbsoluteDominion(game, f.player.getId()), f.player);
            dominion.enterPlay();
            dominion.addCounters("dominion", 5);
            game.addEvent(Event.turnEnd(f.opponent.getId()), true);
            assertNull(game.losingPlayer);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(f.opponent.getId(), game.losingPlayer);
            assertEquals(Boolean.FALSE, game.winningFlag);
        }
    }

    @Test public void assaultVictoryRequiresTwentyFiveCounters() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 24);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull(game.losingPlayer);
            war.addCounters("assault", 1);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(f.opponent.getId(), game.losingPlayer);
        }
    }

    @Test public void soulVictoryRequiresTwentyCounters() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheGreatOffering offering = f.play(new TheGreatOffering(game, f.player.getId()), f.player);
            offering.enterPlay();
            offering.addCounters("soul", 19);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull(game.losingPlayer);
            offering.addCounters("soul", 1);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(f.opponent.getId(), game.losingPlayer);
        }
    }

    @Test public void blueKnowledgeVictoryRequiresFifteenAndOwnersTurn() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheTheoryofEverything theory = f.play(new TheTheoryofEverything(game, f.player.getId()), f.player);
            theory.enterPlay();
            game.addKnowledge(f.player.getId(), new com.visitor.helpers.CounterMap<>(
                    com.visitor.protocol.Types.Knowledge.BLUE, 14));
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull(game.losingPlayer);
            game.addKnowledge(f.player.getId(), new com.visitor.helpers.CounterMap<>(
                    com.visitor.protocol.Types.Knowledge.BLUE, 1));
            game.addEvent(Event.turnEnd(f.opponent.getId()), true);
            assertNull(game.losingPlayer);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(f.opponent.getId(), game.losingPlayer);
        }
    }
}
