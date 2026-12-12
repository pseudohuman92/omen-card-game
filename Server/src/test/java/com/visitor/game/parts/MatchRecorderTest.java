package com.visitor.game.parts;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.visitor.game.Player;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

public class MatchRecorderTest {
    @Test public void replayLogIncludesStartingDecksAndBothHiddenHands() throws Exception {
        Path directory = Files.createTempDirectory("omen-replay-test");
        String original = System.getProperty("visitor.match.log.dir");
        System.setProperty("visitor.match.log.dir", directory.toString());
        Game game = new Game();
        Player first = new Player(game, "Alpha", new String[]{"20;base.CinderMilitant"});
        Player second = new Player(game, "Omega", new String[]{"20;base.CinderMilitant"});
        try {
            game.enableRecording();
            game.addPlayers(first, second);
            game.executeAction(() -> {
                game.addToHistory("test action");
                game.updatePlayers();
            }).join();
            game.executeAction(() -> {
                game.close();
                assertNull(game.matchRecorder);
                // An in-flight action can unwind after terminal cleanup.
                game.updatePlayers();
                game.addToHistory("late action");
            }).join();
            List<Path> files;
            try (java.util.stream.Stream<Path> entries = Files.list(directory)) {
                files = entries.collect(Collectors.toList());
            }
            assertEquals(1, files.size());
            List<String> lines = Files.readAllLines(files.get(0));
            assertTrue(lines.size() >= 4);
            assertFalse(String.join("\n", lines).contains("late action"));
            JsonObject start = JsonParser.parseString(lines.get(0)).getAsJsonObject();
            assertEquals("start", start.get("type").getAsString());
            assertEquals(20, start.getAsJsonArray("players").get(0).getAsJsonObject()
                    .getAsJsonArray("startingDeck").size());
            assertEquals(20, start.getAsJsonArray("players").get(1).getAsJsonObject()
                    .getAsJsonArray("startingDeck").size());
            JsonObject snapshot = null;
            for (String line : lines) {
                JsonObject entry = JsonParser.parseString(line).getAsJsonObject();
                if (entry.get("type").getAsString().equals("snapshot")) snapshot = entry;
            }
            assertNotNull(snapshot);
            JsonObject state = snapshot.getAsJsonObject("state");
            assertEquals(5, state.getAsJsonObject("player").getAsJsonArray("hand").size());
            assertEquals(5, state.getAsJsonObject("opponent").getAsJsonArray("hand").size());
            assertEquals(15, snapshot.getAsJsonObject("decks").getAsJsonArray(first.getId().toString()).size());
        } finally {
            game.close();
            if (original == null) System.clearProperty("visitor.match.log.dir");
            else System.setProperty("visitor.match.log.dir", original);
        }
    }
}
