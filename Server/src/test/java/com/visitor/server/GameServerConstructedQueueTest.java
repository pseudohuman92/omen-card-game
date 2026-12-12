package com.visitor.server;

import com.visitor.game.parts.Game;
import com.visitor.protocol.ServerMessages.ServerMessage;
import com.visitor.protocol.Types.GameType;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Verifies authoritative Constructed deck legality enforcement at matchmaking queue entry
 * (OMEN rule §1302.3) for both {@code BO1_CONSTRUCTED} and {@code AI_BO1_CONSTRUCTED}.
 */
public class GameServerConstructedQueueTest {

    private GameServer server;

    private static class RecordingGeneralEndpoint extends GeneralEndpoint {
        final List<ServerMessage> sent = new ArrayList<>();

        @Override
        public void send(ServerMessage.Builder builder) {
            sent.add(builder.build());
        }

        @Override
        public void send(ServerMessage message) {
            sent.add(message);
        }
    }

    private static String[] legal45CardDeck() {
        return new String[]{
                "3;base.TacticalBriefing", "3;base.ShockRaiders", "3;base.ExplosiveShot",
                "3;base.PuncturingRounds", "3;base.CinderMilitant", "3;base.BarricadeVolley",
                "3;base.IncendiaryStrike", "3;base.BreachCell", "3;base.RecklessMercenary",
                "3;base.FieldTactician", "3;base.StrikeCellSafehouse", "3;base.TroopCarrier",
                "3;base.ScorchedEarth", "3;base.InsurgentCommander", "3;base.IncendiaryDoctrine"
        };
    }

    @Before
    public void setUp() {
        server = new GameServer();
    }

    @After
    public void tearDown() {
        server.games.values().forEach(Game::close);
        server.drafts.values().forEach(com.visitor.game.Draft::close);
    }

    @Test
    public void bo1ConstructedRejectsIllegalDecksBeforeEnqueueWithoutDisruptingOtherPlayers() {
        RecordingGeneralEndpoint alice = new RecordingGeneralEndpoint();
        RecordingGeneralEndpoint bob = new RecordingGeneralEndpoint();
        RecordingGeneralEndpoint charlie = new RecordingGeneralEndpoint();
        server.playerConnections.put("alice", alice);
        server.playerConnections.put("bob", bob);
        server.playerConnections.put("charlie", charlie);

        // 1. Undersized deck rejected before enqueueing.
        assertThrows(IllegalArgumentException.class, () -> server.joinQueue(
                "bob", GameType.BO1_CONSTRUCTED, new String[]{"3;base.CinderMilitant"}, new String[0], null));
        assertTrue(server.Bo1ConstructedQueue.isEmpty());

        // 2. Legal player Alice enters queue cleanly.
        server.joinQueue("alice", GameType.BO1_CONSTRUCTED, legal45CardDeck(), new String[0], null);
        assertEquals(1, server.Bo1ConstructedQueue.size());
        assertEquals("alice", server.Bo1ConstructedQueue.get(0).username);

        // 3. Bob submits illegal decks (>3 copies, unknown ID, generated-only, token) while Alice is waiting;
        //    each must fail cleanly BEFORE popping Alice from the queue.
        String[] excessCopies = legal45CardDeck();
        excessCopies[4] = "4;base.CinderMilitant";
        assertThrows(IllegalArgumentException.class, () -> server.joinQueue(
                "bob", GameType.BO1_CONSTRUCTED, excessCopies, new String[0], null));

        String[] unknownCard = legal45CardDeck();
        unknownCard[0] = "3;base.UnknownCardId";
        assertThrows(IllegalArgumentException.class, () -> server.joinQueue(
                "bob", GameType.BO1_CONSTRUCTED, unknownCard, new String[0], null));

        String[] generatedOnly = legal45CardDeck();
        generatedOnly[0] = "3;base.BoneAltar";
        assertThrows(IllegalArgumentException.class, () -> server.joinQueue(
                "bob", GameType.BO1_CONSTRUCTED, generatedOnly, new String[0], null));

        String[] tokenDeck = legal45CardDeck();
        tokenDeck[0] = "3;token.UnitToken";
        assertThrows(IllegalArgumentException.class, () -> server.joinQueue(
                "bob", GameType.BO1_CONSTRUCTED, tokenDeck, new String[0], null));

        assertEquals("Alice must remain safely queued after Bob's rejected requests",
                1, server.Bo1ConstructedQueue.size());
        assertEquals("alice", server.Bo1ConstructedQueue.get(0).username);
        assertTrue(server.games.isEmpty());

        // 4. Legal player Charlie joins and pairs cleanly with Alice.
        server.joinQueue("charlie", GameType.BO1_CONSTRUCTED, legal45CardDeck(), new String[0], null);
        assertTrue(server.Bo1ConstructedQueue.isEmpty());
        assertEquals(1, server.games.size());
    }

    @Test
    public void aiBo1ConstructedRejectsIllegalPlayerDeckAndIllegalAiDecklist() {
        RecordingGeneralEndpoint alice = new RecordingGeneralEndpoint();
        server.playerConnections.put("alice", alice);

        // Illegal player decklists rejected before creating a Game.
        String[] under45 = legal45CardDeck();
        under45[0] = "2;base.TacticalBriefing";
        assertThrows(IllegalArgumentException.class, () -> server.joinQueue(
                "alice", GameType.AI_BO1_CONSTRUCTED, under45, new String[0], null));

        assertThrows(IllegalArgumentException.class, () -> server.joinQueue(
                "alice", GameType.AI_BO1_CONSTRUCTED, new String[]{"48;base.CinderMilitant"}, new String[0], null));

        String[] withTransformDest = legal45CardDeck();
        withTransformDest[0] = "3;base.NeuralSavant";
        assertThrows(IllegalArgumentException.class, () -> server.joinQueue(
                "alice", GameType.AI_BO1_CONSTRUCTED, withTransformDest, new String[0], null));

        // Legal player deck + illegal non-empty aiDecklist must also be rejected.
        assertThrows(IllegalArgumentException.class, () -> server.joinQueue(
                "alice", GameType.AI_BO1_CONSTRUCTED, legal45CardDeck(), new String[]{"45;base.CinderMilitant"}, null));

        String[] aiWithToken = legal45CardDeck();
        aiWithToken[0] = "3;token.UnitToken";
        assertThrows(IllegalArgumentException.class, () -> server.joinQueue(
                "alice", GameType.AI_BO1_CONSTRUCTED, legal45CardDeck(), aiWithToken, null));

        assertTrue("No game may be created for rejected AI_BO1_CONSTRUCTED requests", server.games.isEmpty());

        // Legal player deck + empty aiDecklist uses default AI deck and creates match.
        server.joinQueue("alice", GameType.AI_BO1_CONSTRUCTED, legal45CardDeck(), new String[0], null);
        assertEquals(1, server.games.size());

        // Legal player deck + legal 48-card aiDecklist creates second match cleanly.
        String[] legal48 = Arrays.copyOf(legal45CardDeck(), 16);
        legal48[15] = "3;base.SalvageOrdnanceShop";
        server.joinQueue("alice", GameType.AI_BO1_CONSTRUCTED, legal45CardDeck(), legal48, null);
        assertEquals(2, server.games.size());
    }
}
