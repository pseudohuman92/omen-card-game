package com.visitor.server;

import com.visitor.card.Card;
import com.visitor.game.Deck;
import com.visitor.game.Player;
import com.visitor.game.parts.Game;
import com.visitor.game.tutorial.ScriptedTutorialOpponent;
import com.visitor.game.tutorial.TutorialScenarioCatalog;
import com.visitor.game.tutorial.TutorialSession;
import com.visitor.game.tutorial.TutorialStep;
import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ClientGameMessages.TutorialControl;
import com.visitor.protocol.ClientGameMessages.TutorialControlAction;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.ServerGameMessages.TutorialStateUpdate;
import com.visitor.protocol.Types;
import com.visitor.protocol.Types.AttackerAssignment;
import com.visitor.protocol.Types.Phase;
import com.visitor.protocol.Types.TargetSelection;
import org.junit.After;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.Assert.*;

/**
 * Consolidated authoritative server tests for OMEN-TUTORIAL-002:
 * covers catalog integrity, all 7 deterministic tutorial chapters, Hybrid step guard,
 * scripted opponent & AI skirmish, restart/jump/skip/reconnect, and idle-TTL eviction.
 */
public class TutorialFlowTest {

    private final List<GameServer> servers = new ArrayList<>();

    private GameServer newServer() {
        GameServer server = new GameServer();
        servers.add(server);
        return server;
    }

    @After
    public void tearDown() {
        for (GameServer server : servers) {
            server.shutdown(2_000L);
        }
        servers.clear();
    }

    /** Capturing in-process endpoint that synchronously drives ScriptedTutorialOpponent. */
    private static final class RecordingTutorialEndpoint implements GameEndpointInterface {
        final GameServer server;
        final UUID gameId;
        final UUID playerId;
        final UUID opponentId;
        final List<ServerGameMessage> playerMessages = new ArrayList<>();
        final List<TutorialStateUpdate> tutorialUpdates = new ArrayList<>();
        boolean closed;

        RecordingTutorialEndpoint(GameServer server, TutorialSession session) {
            this.server = server;
            this.gameId = session.getGameId();
            this.playerId = session.getPlayerId();
            this.opponentId = session.getOpponentId();
        }

        @Override
        public synchronized void send(ServerGameMessage.Builder builder, UUID targetId) {
            ServerGameMessage msg = builder.build();
            if (msg.hasTutorialStateUpdate()) {
                tutorialUpdates.add(msg.getTutorialStateUpdate());
                return;
            }
            if (playerId.equals(targetId)) {
                playerMessages.add(msg);
                TutorialStateUpdate update = server.evaluateTutorialAfterState(gameId, msg);
                if (update != null) {
                    tutorialUpdates.add(update);
                }
            } else if (opponentId.equals(targetId)) {
                TutorialSession session = server.getTutorialSession(gameId);
                if (session != null) {
                    ClientGameMessage reply = ScriptedTutorialOpponent.getResponse(session, msg, opponentId);
                    if (reply != null) {
                        server.handleTutorialOpponentMessage(gameId, opponentId, reply);
                    }
                }
            }
        }

        @Override
        public void close() {
            if (!server.hasTutorialSession(gameId)) {
                closed = true;
            }
        }

        @Override
        public void closeImmediately() {
            closed = true;
        }

        @Override
        public void resendLastMessage(UUID targetId) {
            ServerGameMessage last = server.getLastMessage(gameId, targetId);
            if (last != null) {
                send(last.toBuilder(), targetId);
            }
        }

        synchronized TutorialStateUpdate latestTutorialUpdate() {
            return tutorialUpdates.isEmpty() ? null : tutorialUpdates.get(tutorialUpdates.size() - 1);
        }
    }

    private static void awaitIdle(GameServer server, UUID gameId) {
        Game game = server.games.get(gameId);
        if (game != null && !game.isEnded()) {
            game.executeAction(() -> {}).join();
        }
    }

    private static void sendAndWait(GameServer server, TutorialSession session, ClientGameMessage msg) {
        server.handleTutorialMessage(session.getGameId(), session.getPlayerId(), msg).join();
        awaitIdle(server, session.getGameId());
        // Allow one follow-up cycle for any scripted opponent response queued on MatchExecutor.
        awaitIdle(server, session.getGameId());
    }

    private static ClientGameMessage ack() {
        return ClientGameMessage.newBuilder()
                .setTutorialControl(TutorialControl.newBuilder().setAction(TutorialControlAction.TUTORIAL_ACK_STEP))
                .build();
    }

    private static ClientGameMessage pass() {
        return ClientGameMessage.newBuilder().setPass(ClientGameMessages.Pass.newBuilder()).build();
    }

    private static ClientGameMessage keep() {
        return ClientGameMessage.newBuilder().setKeep(ClientGameMessages.Keep.newBuilder()).build();
    }

    private static Card findHandCard(Game game, UUID playerId, String canonicalId) {
        Player p = game.getPlayerView(playerId);
        Card c = TutorialStep.findByCanonicalId(p.hand, canonicalId);
        assertNotNull("Expected " + canonicalId + " in hand", c);
        return c;
    }

    private static Card findPlayCard(Game game, UUID playerId, String canonicalId) {
        Player p = game.getPlayerView(playerId);
        Card c = TutorialStep.findByCanonicalId(p.playArea, canonicalId);
        assertNotNull("Expected " + canonicalId + " in play", c);
        return c;
    }

    private static ClientGameMessage playCard(Card card) {
        return ClientGameMessage.newBuilder()
                .setPlayCard(ClientGameMessages.PlayCard.newBuilder().setCardId(card.getId().toString()))
                .build();
    }

    private static ClientGameMessage playCardWithSingleTarget(Card card, UUID targetId) {
        String selectionId = card.toCardMessage().getPlayable().getPlayTargets(0).getId();
        return ClientGameMessage.newBuilder()
                .setPlayCard(ClientGameMessages.PlayCard.newBuilder()
                        .setCardId(card.getId().toString())
                        .addTargets(TargetSelection.newBuilder()
                                .setId(selectionId)
                                .addTargets(targetId.toString())))
                .build();
    }

    @Test
    public void catalogIntegrityMatchesCardCatalogAndOrderedDeckRules() {
        assertEquals(7, TutorialScenarioCatalog.chapterCount());
        assertEquals(31, TutorialScenarioCatalog.CURRICULUM_CARD_IDS.size());
        Game probe = new Game();
        try {
            UUID owner = UUID.randomUUID();
            for (String cardId : TutorialScenarioCatalog.CURRICULUM_CARD_IDS) {
                Card c = HelperFunctions.createCard(probe, owner, cardId);
                assertNotNull("Curriculum card must instantiate: " + cardId, c);
            }
            for (TutorialScenarioCatalog.ScenarioDefinition def : TutorialScenarioCatalog.allScenarios()) {
                Deck pDeck = Deck.createOrdered(probe, owner, def.playerDeck);
                assertEquals(def.playerDeck.size(), pDeck.size());
                Deck oDeck = Deck.createOrdered(probe, owner, def.opponentDeck);
                assertEquals(def.opponentDeck.size(), oDeck.size());
            }
            // Generated-only transform destination must be rejected by Deck.createOrdered.
            try {
                Deck.createOrdered(probe, owner, java.util.Collections.singletonList("base.ReconstitutedSpecimen"));
                fail("Expected IllegalArgumentException for generated-only card in ordered deck");
            } catch (IllegalArgumentException expected) {
                assertTrue(expected.getMessage().contains("Generated-only"));
            }
        } finally {
            probe.close();
        }
    }

    @Test
    public void chapter1BasicsRedrawTurn1NoDrawAndPhaseAdvance() {
        GameServer server = newServer();
        TutorialSession session = server.startTutorialGame("tut-ch1", TutorialScenarioCatalog.CH1_BASICS);
        RecordingTutorialEndpoint ep = new RecordingTutorialEndpoint(server, session);
        server.addTutorialConnection(session.getGameId(), ep, session.getPlayerId(), session.getOpponentId()).join();

        Game game = server.games.get(session.getGameId());
        assertTrue(game.areClocksDisabled());
        assertEquals(Phase.REDRAW, game.getPhase());
        assertEquals(5, game.getPlayerView(session.getPlayerId()).hand.size());

        sendAndWait(server, session, ack()); // opponent_info
        sendAndWait(server, session, ack()); // player_info
        sendAndWait(server, session, keep()); // KEEP opening hand; opponent auto-keeps

        assertEquals(Phase.MAIN_BEFORE, game.getPhase());
        // Turn-1 no-draw exception: player still holds exactly 5 cards.
        assertEquals(5, game.getPlayerView(session.getPlayerId()).hand.size());

        sendAndWait(server, session, ack()); // phase_bar
        sendAndWait(server, session, pass()); // pass MAIN_BEFORE -> ATTACK

        assertTrue("Chapter 1 should complete after advancing past MAIN_BEFORE", session.isChapterComplete());
        assertFalse(session.isTutorialComplete());
    }

    @Test
    public void chapter2StudyingEssenceAndPersistentKnowledge() {
        GameServer server = newServer();
        TutorialSession session = server.startTutorialGame("tut-ch2", TutorialScenarioCatalog.CH2_RESOURCES);
        RecordingTutorialEndpoint ep = new RecordingTutorialEndpoint(server, session);
        server.addTutorialConnection(session.getGameId(), ep, session.getPlayerId(), session.getOpponentId()).join();
        Game game = server.games.get(session.getGameId());

        // Step 0: Study Tactical Briefing -> {R}{R} and 2/2 Essence
        Card tome = findHandCard(game, session.getPlayerId(), "base.TacticalBriefing");
        sendAndWait(server, session, ClientGameMessage.newBuilder()
                .setStudyCard(ClientGameMessages.StudyCard.newBuilder()
                        .setCardId(tome.getId().toString())
                        .setSelectedKnowledge(Types.Knowledge.NONE))
                .build());
        assertEquals(2, game.getKnowledgeCount(session.getPlayerId(), Types.Knowledge.RED));
        assertEquals(2, game.getPlayerView(session.getPlayerId()).getEnergy());

        // Step 1-2: Play Stormtrooper -> spends 1 Essence, Knowledge stays {R}{R}
        Card storm = findHandCard(game, session.getPlayerId(), "base.CinderMilitant");
        sendAndWait(server, session, playCard(storm));
        sendAndWait(server, session, pass());
        assertNotNull(findPlayCard(game, session.getPlayerId(), "base.CinderMilitant"));
        assertEquals(2, game.getKnowledgeCount(session.getPlayerId(), Types.Knowledge.RED));
        assertEquals(1, game.getPlayerView(session.getPlayerId()).getEnergy());

        // Step 3: ACK persistent knowledge check
        sendAndWait(server, session, ack());

        // Step 4-5: Cast Explosive Shot targeting opponent -> Knowledge STILL {R}{R}
        Card shot = findHandCard(game, session.getPlayerId(), "base.ExplosiveShot");
        sendAndWait(server, session, playCardWithSingleTarget(shot, session.getOpponentId()));
        sendAndWait(server, session, pass());

        assertEquals(18, game.getPlayerHealth(session.getOpponentId()));
        assertEquals(2, game.getKnowledgeCount(session.getPlayerId(), Types.Knowledge.RED));
        assertTrue("Chapter 2 should complete after resolving Explosive Shot", session.isChapterComplete());
    }

    @Test
    public void chapter3UnitsAssetsActionsAndFastLifoStack() {
        GameServer server = newServer();
        TutorialSession session = server.startTutorialGame("tut-ch3", TutorialScenarioCatalog.CH3_CARD_TYPES);
        RecordingTutorialEndpoint ep = new RecordingTutorialEndpoint(server, session);
        server.addTutorialConnection(session.getGameId(), ep, session.getPlayerId(), session.getOpponentId()).join();
        Game game = server.games.get(session.getGameId());

        // Deploy & resolve Incendiary Doctrine (Asset)
        Card prefire = findHandCard(game, session.getPlayerId(), "base.IncendiaryDoctrine");
        sendAndWait(server, session, playCard(prefire));
        sendAndWait(server, session, pass());
        assertNotNull(findPlayCard(game, session.getPlayerId(), "base.IncendiaryDoctrine"));

        // Cast Slow Action Firing Line, then respond with Fast Action Explosive Shot on top
        Card firingLine = findHandCard(game, session.getPlayerId(), "base.BarricadeVolley");
        sendAndWait(server, session, playCard(firingLine));
        assertEquals(1, game.getStackSize());

        Card shot = findHandCard(game, session.getPlayerId(), "base.ExplosiveShot");
        sendAndWait(server, session, playCardWithSingleTarget(shot, session.getOpponentId()));
        assertEquals(2, game.getStackSize());

        // LIFO: Explosive Shot resolves first (20 -> 18), then Firing Line (18 -> 17)
        sendAndWait(server, session, pass());
        assertEquals(18, game.getPlayerHealth(session.getOpponentId()));
        assertEquals(1, game.getStackSize());

        sendAndWait(server, session, pass());
        assertEquals(17, game.getPlayerHealth(session.getOpponentId()));
        assertEquals(0, game.getStackSize());

        sendAndWait(server, session, ack());
        assertTrue("Chapter 3 should complete", session.isChapterComplete());
    }

    @Test
    public void chapter4CombatShieldsAndBlockPlayTrick() {
        GameServer server = newServer();
        TutorialSession session = server.startTutorialGame("tut-ch4", TutorialScenarioCatalog.CH4_COMBAT);
        RecordingTutorialEndpoint ep = new RecordingTutorialEndpoint(server, session);
        server.addTutorialConnection(session.getGameId(), ep, session.getPlayerId(), session.getOpponentId()).join();
        Game game = server.games.get(session.getGameId());

        // Pass MAIN_BEFORE -> ATTACK
        sendAndWait(server, session, pass());
        assertEquals(Phase.ATTACK, game.getPhase());

        // Declare Sentry as attacker
        Card sentry = findPlayCard(game, session.getPlayerId(), "base.Sentry");
        sendAndWait(server, session, ClientGameMessage.newBuilder()
                .setSelectAttackers(ClientGameMessages.SelectAttackers.newBuilder()
                        .addAttackers(AttackerAssignment.newBuilder()
                                .setAttackerId(sentry.getId().toString())
                                .setAttacksTo(session.getOpponentId().toString())))
                .build());
        assertEquals(Phase.ATTACK_PLAY, game.getPhase());

        // Pass ATTACK_PLAY -> opponent blocks Sentry with Stormtrooper -> BLOCK_PLAY
        sendAndWait(server, session, pass());
        assertEquals(Phase.BLOCK_PLAY, game.getPhase());

        // Cast Fast Action Protective Field targeting Sentry in BLOCK_PLAY
        Card field = findHandCard(game, session.getPlayerId(), "base.ProtectiveField");
        sendAndWait(server, session, playCardWithSingleTarget(field, sentry.getId()));
        sendAndWait(server, session, pass()); // resolve Protective Field
        sendAndWait(server, session, pass()); // resolve combat

        assertEquals(Phase.MAIN_AFTER, game.getPhase());
        assertNotNull("Sentry should survive combat via Shield", findPlayCard(game, session.getPlayerId(), "base.Sentry"));
        assertNull("Opponent Stormtrooper should die in combat",
                TutorialStep.findByCanonicalId(game.getPlayerView(session.getOpponentId()).playArea, "base.CinderMilitant"));

        sendAndWait(server, session, ack());
        assertTrue("Chapter 4 should complete", session.isChapterComplete());
    }

    @Test
    public void chapter5LiveUnitTransformToReconstitutedSpecimen() {
        GameServer server = newServer();
        TutorialSession session = server.startTutorialGame("tut-ch5", TutorialScenarioCatalog.CH5_TRANSFORM);
        RecordingTutorialEndpoint ep = new RecordingTutorialEndpoint(server, session);
        server.addTutorialConnection(session.getGameId(), ep, session.getPlayerId(), session.getOpponentId()).join();
        Game game = server.games.get(session.getGameId());

        Card specimen = findPlayCard(game, session.getPlayerId(), "base.DiscardedSpecimen");
        Card serum = findHandCard(game, session.getPlayerId(), "base.MutagenicSerum");
        sendAndWait(server, session, playCardWithSingleTarget(serum, specimen.getId()));
        sendAndWait(server, session, pass()); // resolve Mutagenic Serum (Attack reaches 5)
        sendAndWait(server, session, pass()); // reach Transform checkpoint -> Reconstituted Specimen

        Card transformed = findPlayCard(game, session.getPlayerId(), "base.ReconstitutedSpecimen");
        assertNotNull("Discarded Specimen should transform live into Reconstituted Specimen", transformed);

        sendAndWait(server, session, ack()); // inspect transformed
        sendAndWait(server, session, ack()); // five-faction tour
        assertTrue("Chapter 5 should complete", session.isChapterComplete());
    }

    @Test
    public void chapter6LethalCombatAndSessionSurvivesForNextChapter() {
        GameServer server = newServer();
        TutorialSession session = server.startTutorialGame("tut-ch6", TutorialScenarioCatalog.CH6_VICTORY);
        RecordingTutorialEndpoint ep = new RecordingTutorialEndpoint(server, session);
        server.addTutorialConnection(session.getGameId(), ep, session.getPlayerId(), session.getOpponentId()).join();
        Game game = server.games.get(session.getGameId());

        Card bloodrunner = findHandCard(game, session.getPlayerId(), "set2.Bloodrunner");
        sendAndWait(server, session, playCard(bloodrunner));
        sendAndWait(server, session, pass()); // resolve Bloodrunner
        sendAndWait(server, session, pass()); // enter ATTACK

        Card attacker = findPlayCard(game, session.getPlayerId(), "set2.Bloodrunner");
        sendAndWait(server, session, ClientGameMessage.newBuilder()
                .setSelectAttackers(ClientGameMessages.SelectAttackers.newBuilder()
                        .addAttackers(AttackerAssignment.newBuilder()
                                .setAttackerId(attacker.getId().toString())
                                .setAttacksTo(session.getOpponentId().toString())))
                .build());
        sendAndWait(server, session, pass()); // ATTACK_PLAY -> BLOCK -> BLOCK_PLAY
        sendAndWait(server, session, pass()); // BLOCK_PLAY -> lethal combat damage

        assertTrue("Chapter 6 underlying game should end on lethal", game.isEnded());
        assertEquals(session.getPlayerId(), game.getWinnerId());
        assertTrue("Chapter 6 should be marked complete", session.isChapterComplete());
        assertTrue("TutorialSession must stay alive for Next Chapter", server.hasTutorialSession(session.getGameId()));
        assertFalse("Tutorial socket must stay open across chapter completion", ep.closed);

        // Advance seamlessly into Chapter 7 on the same gameID & socket.
        sendAndWait(server, session, ClientGameMessage.newBuilder()
                .setTutorialControl(TutorialControl.newBuilder().setAction(TutorialControlAction.TUTORIAL_NEXT_CHAPTER))
                .build());
        assertEquals(TutorialScenarioCatalog.CH7_SKIRMISH, session.getScenario().scenarioId);
        assertFalse(session.isChapterComplete());
        Game ch7Game = server.games.get(session.getGameId());
        assertNotNull(ch7Game);
        assertFalse(ch7Game.isEnded());
        assertEquals(12, ch7Game.getPlayerHealth(session.getOpponentId()));
    }

    @Test
    public void stepGuardRejectsOffScriptActionWithoutMutatingGame() {
        GameServer server = newServer();
        TutorialSession session = server.startTutorialGame("tut-guard", TutorialScenarioCatalog.CH2_RESOURCES);
        RecordingTutorialEndpoint ep = new RecordingTutorialEndpoint(server, session);
        server.addTutorialConnection(session.getGameId(), ep, session.getPlayerId(), session.getOpponentId()).join();
        Game game = server.games.get(session.getGameId());

        int energyBefore = game.getPlayerView(session.getPlayerId()).getEnergy();
        int handBefore = game.getPlayerView(session.getPlayerId()).hand.size();
        Phase phaseBefore = game.getPhase();

        // Attempt to Pass before studying Tactical Briefing
        sendAndWait(server, session, pass());

        assertEquals(phaseBefore, game.getPhase());
        assertEquals(energyBefore, game.getPlayerView(session.getPlayerId()).getEnergy());
        assertEquals(handBefore, game.getPlayerView(session.getPlayerId()).hand.size());
        TutorialStateUpdate latest = ep.latestTutorialUpdate();
        assertNotNull(latest);
        assertFalse("Guard rejection must emit a helpful nudge", latest.getNudgeText().isEmpty());
        assertEquals(0, session.getStepIndex());
    }

    @Test
    public void restartJumpReconnectSkipAndIdleTtlEviction() {
        GameServer server = newServer();
        TutorialSession session = server.startTutorialGame("tut-ctrl", TutorialScenarioCatalog.CH1_BASICS);
        RecordingTutorialEndpoint ep = new RecordingTutorialEndpoint(server, session);
        server.addTutorialConnection(session.getGameId(), ep, session.getPlayerId(), session.getOpponentId()).join();

        sendAndWait(server, session, ack());
        assertEquals(1, session.getStepIndex());

        // Restart chapter preserves gameID & resets stepIndex to 0
        sendAndWait(server, session, ClientGameMessage.newBuilder()
                .setTutorialControl(TutorialControl.newBuilder().setAction(TutorialControlAction.TUTORIAL_RESTART_CHAPTER))
                .build());
        assertEquals(0, session.getStepIndex());
        assertEquals(TutorialScenarioCatalog.CH1_BASICS, session.getScenario().scenarioId);

        // Jump directly to Chapter 5
        sendAndWait(server, session, ClientGameMessage.newBuilder()
                .setTutorialControl(TutorialControl.newBuilder()
                        .setAction(TutorialControlAction.TUTORIAL_JUMP_CHAPTER)
                        .setTargetScenarioId(TutorialScenarioCatalog.CH5_TRANSFORM))
                .build());
        assertEquals(TutorialScenarioCatalog.CH5_TRANSFORM, session.getScenario().scenarioId);
        assertEquals(0, session.getStepIndex());

        // Reconnect with a fresh endpoint replays cached state + TutorialStateUpdate
        RecordingTutorialEndpoint reconnected = new RecordingTutorialEndpoint(server, session);
        server.addTutorialConnection(session.getGameId(), reconnected, session.getPlayerId(), session.getOpponentId()).join();
        assertFalse(reconnected.playerMessages.isEmpty());
        assertNotNull(reconnected.latestTutorialUpdate());
        assertEquals(TutorialScenarioCatalog.CH5_TRANSFORM, reconnected.latestTutorialUpdate().getScenarioId());

        // Idle TTL eviction
        server.setTutorialTtlMillis(50L);
        int evicted = server.evictAbandonedTutorials(System.currentTimeMillis() + 500L);
        assertEquals(1, evicted);
        assertFalse(server.hasTutorialSession(session.getGameId()));
        assertTrue(reconnected.closed);

        // Skip tutorial cleans up immediately
        TutorialSession session2 = server.startTutorialGame("tut-skip", TutorialScenarioCatalog.CH2_RESOURCES);
        RecordingTutorialEndpoint ep2 = new RecordingTutorialEndpoint(server, session2);
        server.addTutorialConnection(session2.getGameId(), ep2, session2.getPlayerId(), session2.getOpponentId()).join();
        sendAndWait(server, session2, ClientGameMessage.newBuilder()
                .setTutorialControl(TutorialControl.newBuilder().setAction(TutorialControlAction.TUTORIAL_SKIP))
                .build());
        assertFalse(server.hasTutorialSession(session2.getGameId()));
        assertTrue(ep2.closed);
    }
}
