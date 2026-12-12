package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.game.parts.Game;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types;
import com.visitor.server.DraftEndpoint;
import com.visitor.sets.base.BreachCell;
import com.visitor.sets.base.NeuralAnalyst;
import com.visitor.sets.set2.CrimsonWarmonger;
import com.visitor.sets.base.PatientZero;
import com.visitor.sets.base.ArtofWar;
import com.visitor.sets.base.BiologicalEngineering;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.Assert.*;

public class DraftAiTest {
    @Test public void observesFivePacksBeforeChoosingTwoOrThreeColors() {
        DraftAi ai = new DraftAi();
        Game game = new Game();
        Player player = new Player(game, "drafter", new String[0]);
        Player opponent = new Player(game, "other", new String[0]);
        game.addPlayers(player, opponent);
        game.stopActiveClock();
        player.clock.interrupt();
        opponent.clock.interrupt();
        UUID owner = player.getId();
        try {
            List<Card> drafted = new ArrayList<>();
            for (int round = 0; round < 5; round++) {
                List<Card> pack = Arrays.asList(new BreachCell(game, owner),
                        new NeuralAnalyst(game, owner), new CrimsonWarmonger(game, owner));
                drafted.add(ai.choose(pack, drafted, round));
                drafted.add(ai.choose(Arrays.asList(new BreachCell(game, owner),
                        new NeuralAnalyst(game, owner)), drafted, round));
                assertEquals(round + 1, ai.getPacksSeen());
                assertTrue(ai.getCommittedColors().isEmpty());
            }
            Card inColor = new BreachCell(game, owner);
            Card outOfColor = new PatientZero(game, owner);
            Card choice = ai.choose(Arrays.asList(inColor, outOfColor), drafted, 5);
            Set<Types.Knowledge> palette = ai.getCommittedColors();
            assertTrue(palette.size() == 2 || palette.size() == 3);
            assertTrue(palette.contains(Types.Knowledge.RED));
            assertTrue(palette.contains(Types.Knowledge.BLUE));
            assertSame(inColor, choice);
            Card matchingTome = new ArtofWar(game, owner);
            Card otherTome = new BiologicalEngineering(game, owner);
            assertSame(matchingTome, ai.choose(Arrays.asList(matchingTome, otherTome), drafted, 5));
            assertEquals(6, ai.getPacksSeen());
        } finally {
            game.close();
            player.clock.interrupt();
            opponent.clock.interrupt();
        }
    }

    @Test(timeout=30000) public void aiCompletesFortyCardDraftWithOneHumanConnection() throws Exception {
        Draft draft = new Draft("human", "Draft AI", true);
        try {
            UUID human = draft.players.values().stream()
                    .filter(p -> p.username.equals("human")).findFirst().get().getId();
            com.visitor.server.TestEndpoints.RecordingDraftEndpoint endpoint =
                    new com.visitor.server.TestEndpoints.RecordingDraftEndpoint();
            draft.addConnection(human, endpoint);
            for (int pick = 0; pick < Draft.TOTAL_ROUNDS * 2; pick++) {
                assertFalse(endpoint.latest.getPickCard().getDraft().getCompleted());
                assertEquals(pick % 2 == 0 ? 3 : 2,
                        endpoint.latest.getPickCard().getCandidatesCount());
                UUID selected = UUID.fromString(endpoint.latest.getPickCard()
                        .getCandidates(0).getId());
                UUID decisionId = UUID.fromString(endpoint.latest.getPickCard().getDecisionId());
                draft.draftPick(human, selected, decisionId);
            }
            assertTrue(endpoint.latest.getPickCard().getDraft().getCompleted());
            assertEquals(40, draft.players.get(human).deck.size());
            assertTrue(draft.getDecklist("human").length > 0);
            assertEquals(40, draft.players.get(draft.getOpponentId(human)).deck.size());
            assertTrue(draft.isCompleted());
            String[] pool = draft.getDecklist("human");
            List<String> built = new ArrayList<>();
            int remaining = 30;
            for (String line : pool) {
                if (remaining == 0) break;
                String[] parts = line.split(";", 2);
                int count = Math.min(remaining, Integer.parseInt(parts[0]));
                built.add(count + ";" + parts[1]);
                remaining -= count;
            }
            assertEquals(0, remaining);
            assertEquals(30, Arrays.stream(draft.buildDecklist("human", built.toArray(new String[0])))
                    .mapToInt(line -> Integer.parseInt(line.split(";", 2)[0])).sum());
            boolean rejected = false;
            try { draft.buildDecklist("human", new String[] {"30;base.CinderMilitant"}); }
            catch (IllegalArgumentException expected) { rejected = true; }
            assertTrue("A draft deck cannot add unpicked cards", rejected);
            rejected = false;
            try { draft.buildDecklist("human", new String[] {"1;" + pool[0].split(";", 2)[1]}); }
            catch (IllegalArgumentException expected) { rejected = true; }
            assertTrue("A draft deck needs at least 30 cards", rejected);
            assertEquals(20, draft.getDraftAi().getPacksSeen());
            assertTrue(draft.getDraftAi().getCommittedColors().size() >= 2);
            assertTrue(draft.getDraftAi().getCommittedColors().size() <= 3);
        } finally {
            for (Player player : draft.players.values()) player.clock.interrupt();
            for (Player player : draft.players.values()) player.clock.join(1000);
        }
    }
    @Test public void oversizedDraftPackFailsBeforeRandomSelectionInsteadOfLoopingForever() throws Exception {
        Draft draft = new Draft("first", "second");
        try {
            java.lang.reflect.Method randomCards = Draft.class.getDeclaredMethod(
                    "getRandomCards", UUID.class, int.class);
            randomCards.setAccessible(true);
            for (int invalid : new int[]{-1, draft.getDraftPool().size() + 1}) {
                java.lang.reflect.InvocationTargetException error = assertThrows(
                        java.lang.reflect.InvocationTargetException.class,
                        () -> randomCards.invoke(draft, UUID.randomUUID(), invalid));
                assertTrue(error.getCause() instanceof IllegalArgumentException);
            }
        } finally {
            for (Player player : draft.players.values()) player.clock.interrupt();
            for (Player player : draft.players.values()) player.clock.join(1000);
        }
    }

}
