package com.visitor.game.parts;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.visitor.card.Card;
import com.visitor.game.AiPlayer;
import com.visitor.game.AiStrategy;
import com.visitor.game.Player;
import com.visitor.game.events.EventAbilities;
import com.visitor.game.events.EventAttempt;
import com.visitor.game.events.PendingOptionalReplacement;
import com.visitor.game.events.TypedAttempts;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types;
import com.visitor.server.GameEndpointInterface;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static com.visitor.game.IllegalGameActionException.parseId;
import static com.visitor.protocol.Types.Knowledge.RED;
import static org.junit.Assert.*;

/**
 * Deterministic match RNG, MatchRecorder canonical recording, and MatchReplayVerifier regression suite.
 */
public class DeterministicMatchReplayTest {

    @Rule
    public final TemporaryFolder tempFolder = new TemporaryFolder();

    private static final String[] RED_MIX_DECK = {
            "8;base.CinderMilitant",
            "6;base.ShockRaiders",
            "6;base.ExplosiveShot"
    };

    private static final String[] FORECAST_DECK = {
            "10;base.UniversalCompendium",
            "10;base.CinderMilitant"
    };

    private static final String[] SHUFFLE_TUTOR_DECK = {
            "6;base.StrategicReinforcements",
            "14;base.CinderMilitant"
    };

    @Test
    public void sameSeedProducesIdenticalMatchIdPlayersDecksAndTurnPlayer() throws Exception {
        long seed = 42424242L;
        Game a = new Game(seed);
        Game b = new Game(seed);
        Game c = new Game(seed + 1);
        try {
            Player a1 = new Player(a, "Alpha", RED_MIX_DECK);
            Player a2 = new Player(a, "Omega", RED_MIX_DECK);
            a.addPlayers(a1, a2);

            Player b1 = new Player(b, "Alpha", RED_MIX_DECK);
            Player b2 = new Player(b, "Omega", RED_MIX_DECK);
            b.addPlayers(b1, b2);

            Player c1 = new Player(c, "Alpha", RED_MIX_DECK);
            Player c2 = new Player(c, "Omega", RED_MIX_DECK);
            c.addPlayers(c1, c2);

            assertEquals(a.getId(), b.getId());
            assertEquals(a1.getId(), b1.getId());
            assertEquals(a2.getId(), b2.getId());
            assertEquals(a.turnPlayer, b.turnPlayer);
            assertEquals(MatchReplayVerifier.normalizeState(a.toGameState(a1.getId(), false).build()),
                    MatchReplayVerifier.normalizeState(b.toGameState(b1.getId(), false).build()));

            assertEquals(a1.deck.size(), b1.deck.size());
            for (int i = 0; i < a1.deck.size(); i++) {
                assertEquals(a1.deck.get(i).getId(), b1.deck.get(i).getId());
                assertEquals(a1.deck.get(i).name, b1.deck.get(i).name);
            }

            assertNotEquals(a.getId(), c.getId());
            assertNotEquals(a1.getId(), c1.getId());
        } finally {
            a.close();
            b.close();
            c.close();
        }
    }

    @Test
    public void reseedRejectedAfterPlayersOrRecordingStart() throws Exception {
        Game afterRec = new Game(100L);
        Game afterPlayers = new Game(200L);
        try {
            afterRec.enableRecording(tempFolder.newFile("reseed-rec.jsonl").toPath());
            try {
                afterRec.reseed(101L);
                fail("Expected IllegalStateException after enableRecording");
            } catch (IllegalStateException expected) {
                assertTrue(expected.getMessage().contains("seed"));
            }

            Player p1 = new Player(afterPlayers, "Alpha", RED_MIX_DECK);
            Player p2 = new Player(afterPlayers, "Omega", RED_MIX_DECK);
            afterPlayers.addPlayers(p1, p2);
            try {
                afterPlayers.reseed(201L);
                fail("Expected IllegalStateException after addPlayers");
            } catch (IllegalStateException expected) {
                assertTrue(expected.getMessage().contains("seed"));
            }
        } finally {
            afterRec.close();
            afterPlayers.close();
        }
    }

    @Test
    public void matchRecorderRecordsSeedTurnPlayerDecklistsAndSenderIds() throws Exception {
        Path logFile = tempFolder.newFile("recorder-schema.jsonl").toPath();
        long seed = 987654321L;
        Game game = new Game(seed);
        try {
            game.enableRecording(logFile);
            Player p1 = new Player(game, "Alpha", RED_MIX_DECK);
            Player p2 = new Player(game, "Omega", RED_MIX_DECK);
            game.addPlayers(p1, p2);

            UUID firstActor = game.activePlayer;
            dispatchAndRecord(game, firstActor, keepMsg());
            UUID secondActor = game.activePlayer;
            dispatchAndRecord(game, secondActor, keepMsg());
            dispatchAndRecord(game, firstActor, concedeMsg());
            game.close();

            List<String> lines = Files.readAllLines(logFile);
            assertTrue(lines.size() >= 5);
            JsonObject start = JsonParser.parseString(lines.get(0)).getAsJsonObject();
            assertEquals("start", start.get("type").getAsString());
            assertEquals(seed, start.get("seed").getAsLong());
            assertEquals(firstActor.toString(), start.get("turnPlayerId").getAsString());
            JsonArray players = start.getAsJsonArray("players");
            assertEquals(2, players.size());
            assertEquals(3, players.get(0).getAsJsonObject().getAsJsonArray("decklist").size());
            assertEquals(20, players.get(0).getAsJsonObject().getAsJsonArray("startingDeck").size());

            int senderTaggedActions = 0;
            for (String line : lines) {
                JsonObject obj = JsonParser.parseString(line).getAsJsonObject();
                if ("action".equals(obj.get("type").getAsString()) && obj.has("sender")) {
                    senderTaggedActions++;
                }
            }
            assertEquals(3, senderTaggedActions);

            MatchReplayVerifier.ReplayResult replay = MatchReplayVerifier.verify(logFile);
            assertEquals(seed, replay.seed);
            assertEquals(3, replay.commandsReplayed);
            assertEquals(secondActor, replay.winnerId);
        } finally {
            game.close();
        }
    }

    @Test
    public void openingRedrawAndDeckShufflesAreDeterministicAndReplayIdentically() throws Exception {
        Path logFile = tempFolder.newFile("redraw-shuffle.jsonl").toPath();
        long seed = 135792468L;
        Game game = new Game(seed);
        try {
            game.enableRecording(logFile);
            Player p1 = new Player(game, "Alpha", SHUFFLE_TUTOR_DECK);
            Player p2 = new Player(game, "Omega", SHUFFLE_TUTOR_DECK);
            game.addPlayers(p1, p2);

            UUID first = game.activePlayer;
            UUID second = game.getOpponentId(first);

            // Both players redraw once (shuffling opening hands back into decks), then keep.
            dispatchAndRecord(game, first, redrawMsg());
            dispatchAndRecord(game, first, keepMsg());
            dispatchAndRecord(game, second, redrawMsg());
            dispatchAndRecord(game, second, keepMsg());

            // Advance a couple of turns with studies and passes.
            Card study1 = game.getPlayer(first).hand.stream()
                    .filter(c -> "Cinder Militant".equals(c.name))
                    .findFirst().orElse(game.getPlayer(first).hand.get(0));
            Types.Knowledge studyColor = "Cinder Militant".equals(study1.name) ? RED : Types.Knowledge.YELLOW;
            dispatchAndRecord(game, first, studyMsg(study1.getId(), studyColor));
            advanceToNextTurn(game, first, second);
            game.close();

            MatchReplayVerifier.ReplayResult replay = MatchReplayVerifier.verify(logFile);
            assertTrue(replay.commandsReplayed >= 7);
            assertEquals(seed, replay.seed);
            assertNull(replay.winnerId);
        } finally {
            game.close();
        }
    }

    @Test
    public void randomDiscardAndExtractAtRandomAreSeedDeterministic() throws Exception {
        long seed = 555777999L;
        List<UUID> discardedA = runRandomDiscardSequence(seed);
        List<UUID> discardedB = runRandomDiscardSequence(seed);
        List<UUID> discardedC = runRandomDiscardSequence(seed + 99);

        assertEquals(4, discardedA.size());
        assertEquals(discardedA, discardedB);
        assertNotEquals(discardedA, discardedC);
    }

    private List<UUID> runRandomDiscardSequence(long seed) throws Exception {
        Game game = new Game(seed);
        try {
            Player p1 = new Player(game, "Alpha", RED_MIX_DECK);
            Player p2 = new Player(game, "Omega", RED_MIX_DECK);
            game.addPlayers(p1, p2);
            List<UUID> removed = new ArrayList<>();
            game.executeAction(() -> {
                removed.add(game.discardAtRandom(p1.getId()).getId());
                removed.add(game.discardAtRandom(p1.getId()).getId());
                removed.add(p2.extractAtRandom(p2.hand).getId());
                removed.add(p2.extractAtRandom(p2.hand).getId());
            }).get(5, TimeUnit.SECONDS);
            return removed;
        } finally {
            game.close();
        }
    }

    @Test
    public void multiTurnScriptedCombatWithStudiesUnitsAttackersBlockersAndConcedeReplaysIdentically() throws Exception {
        Path logFile = tempFolder.newFile("scripted-combat.jsonl").toPath();
        long seed = 20261211L;
        Game game = new Game(seed);
        try {
            game.enableRecording(logFile);
            Player p1 = new Player(game, "Alpha", new String[]{"20;base.CinderMilitant"});
            Player p2 = new Player(game, "Omega", new String[]{"20;base.CinderMilitant"});
            game.addPlayers(p1, p2);

            UUID first = game.activePlayer;
            UUID second = game.getOpponentId(first);

            dispatchAndRecord(game, first, keepMsg());
            dispatchAndRecord(game, second, keepMsg());

            // Turn 1 (first): study Red, play another Stormtrooper (1 cost, 1R), pass to end turn.
            Card s1 = game.getPlayer(first).hand.get(0);
            dispatchAndRecord(game, first, studyMsg(s1.getId(), RED));
            Card u1 = game.getPlayer(first).hand.get(1);
            dispatchAndRecord(game, first, playCardMsg(u1.getId()));
            // Resolve stack (second passes, first passes)
            dispatchAndRecord(game, second, passMsg());
            dispatchAndRecord(game, first, passMsg());
            // Pass Main Before -> Attack (no attack declared) -> Main After -> End Turn
            advanceToNextTurn(game, first, second);

            // Turn 2 (second): study Red, play another Stormtrooper, advance to first's Turn 3
            Card s2 = game.getPlayer(second).hand.get(0);
            dispatchAndRecord(game, second, studyMsg(s2.getId(), RED));
            Card u2 = game.getPlayer(second).hand.get(1);
            dispatchAndRecord(game, second, playCardMsg(u2.getId()));
            dispatchAndRecord(game, first, passMsg());
            dispatchAndRecord(game, second, passMsg());
            advanceToNextTurn(game, second, first);

            // Turn 3 (first): u1 is ready; enter Attack phase, declare u1 attacking second, second blocks with u2!
            dispatchAndRecord(game, first, passMsg());
            dispatchAndRecord(game, second, passMsg());
            assertEquals(Types.Phase.ATTACK, game.phase);
            Types.AttackerAssignment atk = Types.AttackerAssignment.newBuilder()
                    .setAttackerId(u1.getId().toString())
                    .setAttacksTo(second.toString())
                    .build();
            dispatchAndRecord(game, first, ClientGameMessage.newBuilder()
                    .setSelectAttackers(ClientGameMessages.SelectAttackers.newBuilder().addAttackers(atk))
                    .build());
            assertEquals(Types.Phase.ATTACK_PLAY, game.phase);
            dispatchAndRecord(game, game.activePlayer, passMsg());
            dispatchAndRecord(game, game.activePlayer, passMsg());
            assertEquals(Types.Phase.BLOCK, game.phase);
            Types.BlockerAssignment validBlk = Types.BlockerAssignment.newBuilder()
                    .setBlockerId(u2.getId().toString())
                    .setBlockedBy(u1.getId().toString())
                    .build();
            dispatchAndRecord(game, second, ClientGameMessage.newBuilder()
                    .setSelectBlockers(ClientGameMessages.SelectBlockers.newBuilder().addBlockers(validBlk))
                    .build());
            // Resolve Block Play window and any death triggers on the stack -> both 1/1 Stormtroopers die!
            int combatGuard = 0;
            while (!game.isEnded() && (game.phase == Types.Phase.BLOCK_PLAY || !game.stack.isEmpty()) && combatGuard++ < 10) {
                dispatchAndRecord(game, game.activePlayer, passMsg());
            }

            assertEquals(0, game.getPlayer(second).playArea.size());
            assertEquals(1, game.getPlayer(second).discardPile.size());
            assertEquals(29, game.getPlayer(first).damagable.getHealth());

            // Second concedes to produce a recorded terminal winner.
            dispatchAndRecord(game, second, concedeMsg());
            game.close();

            MatchReplayVerifier.ReplayResult replay = MatchReplayVerifier.verify(logFile);
            assertEquals(first, replay.winnerId);
            assertTrue(replay.commandsReplayed >= 14);
        } finally {
            game.close();
        }
    }

    @Test
    public void transformCheckpointMatchReplaysIdentically() throws Exception {
        Path logFile = tempFolder.newFile("transform-replay.jsonl").toPath();
        long seed = 777111333L;
        Game game = new Game(seed);
        try {
            game.enableRecording(logFile);
            Player p1 = new Player(game, "Alpha", new String[]{"20;base.ShockRaiders"});
            Player p2 = new Player(game, "Omega", new String[]{"20;base.CinderMilitant"});
            game.addPlayers(p1, p2);

            UUID first = game.activePlayer;
            UUID second = game.getOpponentId(first);
            UUID blitzPlayer = p1.getId();
            UUID otherPlayer = p2.getId();

            if (first.equals(blitzPlayer)) {
                dispatchAndRecord(game, first, redrawMsg());
                dispatchAndRecord(game, first, redrawMsg());
                dispatchAndRecord(game, first, keepMsg());
                dispatchAndRecord(game, second, redrawMsg());
                dispatchAndRecord(game, second, keepMsg());
            } else {
                dispatchAndRecord(game, first, redrawMsg());
                dispatchAndRecord(game, first, keepMsg());
                dispatchAndRecord(game, second, redrawMsg());
                dispatchAndRecord(game, second, redrawMsg());
                dispatchAndRecord(game, second, keepMsg());
            }

            // Advance until blitzPlayer's turn if needed.
            if (!game.turnPlayer.equals(blitzPlayer)) {
                advanceToNextTurn(game, game.turnPlayer, game.getOpponentId(game.turnPlayer));
            }

            // Study Red twice across two turns to satisfy BlitzRobbers' 2R knowledge requirement.
            dispatchAndRecord(game, blitzPlayer, studyMsg(game.getPlayer(blitzPlayer).hand.get(0).getId(), RED));
            advanceToNextTurn(game, blitzPlayer, otherPlayer);
            advanceToNextTurn(game, otherPlayer, blitzPlayer);

            dispatchAndRecord(game, blitzPlayer, studyMsg(game.getPlayer(blitzPlayer).hand.get(1).getId(), RED));
            Card raiders = game.getPlayer(blitzPlayer).hand.get(2);
            dispatchAndRecord(game, blitzPlayer, playCardMsg(raiders.getId()));
            dispatchAndRecord(game, otherPlayer, passMsg());
            dispatchAndRecord(game, blitzPlayer, passMsg());

            // Attack unblocked 3 times across 3 turns so Shock Raiders (1/1 Blitz) deals 3 combat damage and transforms!
            for (int hit = 0; hit < 3; hit++) {
                dispatchAndRecord(game, blitzPlayer, passMsg());
                dispatchAndRecord(game, otherPlayer, passMsg());
                assertEquals(Types.Phase.ATTACK, game.phase);
                Types.AttackerAssignment atk = Types.AttackerAssignment.newBuilder()
                        .setAttackerId(raiders.getId().toString())
                        .setAttacksTo(otherPlayer.toString())
                        .build();
                dispatchAndRecord(game, blitzPlayer, ClientGameMessage.newBuilder()
                        .setSelectAttackers(ClientGameMessages.SelectAttackers.newBuilder().addAttackers(atk))
                        .build());
                // Pass ATTACK_PLAY -> BLOCK
                dispatchAndRecord(game, game.activePlayer, passMsg());
                dispatchAndRecord(game, game.activePlayer, passMsg());
                dispatchAndRecord(game, otherPlayer, ClientGameMessage.newBuilder()
                        .setSelectBlockers(ClientGameMessages.SelectBlockers.newBuilder())
                        .build());
                // Pass BLOCK_PLAY -> combat resolves
                dispatchAndRecord(game, game.activePlayer, passMsg());
                dispatchAndRecord(game, game.activePlayer, passMsg());
                // Resolve the triggered draw ability on the stack if present.
                while (!game.stack.isEmpty()) {
                    UUID ap = game.activePlayer;
                    dispatchAndRecord(game, ap, passMsg());
                }
                if (hit < 2) {
                    // Play an extra 1-cost Shock Raiders from hand so extra combat draws stay <= 7 hand size.
                    Card extra = game.getPlayer(blitzPlayer).hand.stream()
                            .filter(c -> c.canPlay(true)).findFirst().orElse(null);
                    if (extra != null) {
                        dispatchAndRecord(game, blitzPlayer, playCardMsg(extra.getId()));
                        dispatchAndRecord(game, game.activePlayer, passMsg());
                        dispatchAndRecord(game, game.activePlayer, passMsg());
                    }
                    advanceToNextTurn(game, blitzPlayer, otherPlayer);
                    advanceToNextTurn(game, otherPlayer, blitzPlayer);
                } else {
                    // Advance MAIN_AFTER -> END to fire the phase-boundary Transform checkpoint.
                    advanceToNextTurn(game, blitzPlayer, otherPlayer);
                }
            }

            // Confirm Shock Raiders transformed into Notorious Raiders!
            Card transformed = game.getCard(raiders.getId());
            assertNotNull(transformed);
            assertEquals("Notorious Raiders", transformed.name);
            assertTrue(transformed.getTransformProgress().isTransformed());
            game.close();

            MatchReplayVerifier.ReplayResult replay = MatchReplayVerifier.verify(logFile);
            assertTrue(replay.finalState.getPlayer().getPlayList().stream()
                    .anyMatch(c -> "Notorious Raiders".equals(c.getName()) && c.getId().equals(raiders.getId().toString())));
        } finally {
            game.close();
        }
    }

    @Test
    public void interactivePromptDecisionReplayIdentically() throws Exception {
        Path logFile = tempFolder.newFile("forecast-prompt.jsonl").toPath();
        long seed = 314159265L;
        Game game = new Game(seed);
        BlockingQueue<ServerGameMessage> prompts = new LinkedBlockingQueue<>();
        GameEndpointInterface capture = new GameEndpointInterface() {
            @Override public void send(ServerGameMessage.Builder builder, UUID target) {
                ServerGameMessage msg = builder.build();
                if (msg.hasOrderCards()) prompts.add(msg);
            }
            @Override public void close() {}
            @Override public void resendLastMessage(UUID target) {}
        };
        try {
            game.enableRecording(logFile);
            Player p1 = new Player(game, "Alpha", FORECAST_DECK);
            Player p2 = new Player(game, "Omega", FORECAST_DECK);
            game.addPlayers(p1, p2);
            game.executeControl(() -> {
                game.addConnection(p1.getId(), capture);
                game.addConnection(p2.getId(), capture);
            }).get(5, TimeUnit.SECONDS);

            UUID first = game.activePlayer;
            UUID second = game.getOpponentId(first);
            dispatchAndRecord(game, first, keepMsg());
            dispatchAndRecord(game, second, keepMsg());

            // Find UniversalCompendium in first's hand; studying it triggers Forecast 1 (OrderCards prompt).
            Card compendium = game.getPlayer(first).hand.stream()
                    .filter(c -> "Universal Compendium".equals(c.name))
                    .findFirst().orElse(null);
            assertNotNull("Expected Universal Compendium in opening hand for seed " + seed, compendium);

            ClientGameMessage study = studyMsg(compendium.getId(), RED);
            CompletableFuture<Void> studyAction = game.executeAction(() -> {
                game.addToHistory(first, study);
                game.studyCard(first, compendium.getId(), true, new CounterMap<>(RED, 1));
                if (!game.isEnded() && game.pendingRegisteredOptionalDecision() == null) {
                    game.placeCompletedTriggersAtCheckpoint();
                    game.updatePlayers();
                }
            });

            ServerGameMessage orderPrompt = prompts.poll(5, TimeUnit.SECONDS);
            assertNotNull("Expected Forecast OrderCards prompt", orderPrompt);
            String topCardId = orderPrompt.getOrderCards().getCardsToOrder(0).getId();
            // Put the forecasted card on the bottom of the deck!
            ClientGameMessage orderResponse = ClientGameMessage.newBuilder()
                    .setOrderCardsResponse(ClientGameMessages.OrderCardsResponse.newBuilder()
                            .setDecisionId(orderPrompt.getOrderCards().getDecisionId())
                            .addBottomCards(topCardId))
                    .build();
            game.executeControl(() -> {
                if (game.acceptResponse(first, orderResponse)) {
                    game.addToHistory(first, orderResponse);
                }
            }).get(5, TimeUnit.SECONDS);
            studyAction.get(5, TimeUnit.SECONDS);

            // Verify card moved to bottom of deck.
            List<Card> deck = game.getPlayer(first).deck;
            assertEquals(topCardId, deck.get(deck.size() - 1).getId().toString());
            game.close();

            MatchReplayVerifier.ReplayResult replay = MatchReplayVerifier.verify(logFile);
            assertEquals(4, replay.commandsReplayed);
            List<Types.CardP> replayedDeck = first.equals(p1.getId()) ? replay.firstDeck : replay.secondDeck;
            assertEquals(topCardId, replayedDeck.get(replayedDeck.size() - 1).getId());
        } finally {
            game.close();
        }
    }

    @Test
    public void optionalReplacementApplyAndDeclineReplayIdentically() throws Exception {
        Path logFile = tempFolder.newFile("optional-replacement.jsonl").toPath();
        long seed = 8675309L;

        // Deterministic hook installed on both live and replayed Game after addPlayers:
        // Places first player's opening card in play and opens an interactive optional damage replacement
        // whose decisionId and abilityId are deterministically derived from MatchRng.
        Consumer<Game> openOptionalDamageReplacement = g -> {
            g.executeAction(() -> {
                UUID ownerId = g.turnPlayer;
                UUID opponentId = g.getOpponentId(ownerId);
                Card source = g.getPlayer(ownerId).hand.get(0);
                g.getPlayer(ownerId).hand.remove(source);
                source.zone = Base.Zone.Play;
                g.getPlayer(ownerId).playArea.add(source);

                Card target = g.getPlayer(opponentId).hand.get(0);
                g.getPlayer(opponentId).hand.remove(target);
                target.zone = Base.Zone.Play;
                target.damagable.addAttackAndHealth(0, 2, false);
                g.getPlayer(opponentId).playArea.add(target);

                UUID abilityId = g.nextUuid();
                com.visitor.game.events.SourceSnapshot snap = new com.visitor.game.events.SourceSnapshot(
                        source.getId(), ownerId, Base.Zone.Play.name(), source.getBattlefieldGeneration());
                com.visitor.game.events.EventFoundation.Registry registry = new com.visitor.game.events.EventFoundation.Registry();
                registry.register(abilityId, snap, true);
                com.visitor.game.events.OptionalReplacementPreferences prefs =
                        new com.visitor.game.events.OptionalReplacementPreferences(registry);
                EventAbilities.Replacement<TypedAttempts.DealDamage> optReplacement =
                        new EventAbilities.Replacement<TypedAttempts.DealDamage>() {
                            @Override public UUID id() { return abilityId; }
                            @Override public UUID sourceCardId() { return source.getId(); }
                            @Override public com.visitor.game.events.EventAbility.SourcePolicy sourcePolicy() {
                                return com.visitor.game.events.EventAbility.SourcePolicy.WHILE_IN_PLAY;
                            }
                            @Override public Class<TypedAttempts.DealDamage> attemptType() {
                                return TypedAttempts.DealDamage.class;
                            }
                            @Override public boolean applies(TypedAttempts.DealDamage attempt, EventAbilities.RulesView view) {
                                return true;
                            }
                            @Override public com.visitor.game.events.ReplacementResult propose(
                                    TypedAttempts.DealDamage attempt, EventAbilities.RulesView view) {
                                return com.visitor.game.events.ReplacementResult.prevent();
                            }
                        };
                List<com.visitor.game.events.MixedReplacementResolver.Binding> bindings =
                        java.util.Collections.singletonList(new com.visitor.game.events.MixedReplacementResolver.Binding(
                                optReplacement, true, "If damage would be dealt, you may prevent it."));

                PendingOptionalReplacement pending = g.beginRegisteredDamageParent(
                        source.getId(), java.util.Collections.singletonList(target.getId()), 1,
                        registry, bindings, prefs, id -> source.getId().equals(id) ? snap : null);
                assertNotNull("Expected suspended optional replacement", pending);
            }).join();
        };

        // Run 1: APPLY (prevent the 1 damage -> target unit stays alive in play at 1 health) and verify replay!
        Game gameApply = new Game(seed);
        try {
            gameApply.enableRecording(logFile);
            Player p1 = new Player(gameApply, "Alpha", new String[]{"20;base.CinderMilitant"});
            Player p2 = new Player(gameApply, "Omega", new String[]{"20;base.CinderMilitant"});
            gameApply.addPlayers(p1, p2);
            openOptionalDamageReplacement.accept(gameApply);

            UUID first = gameApply.turnPlayer;
            UUID second = gameApply.getOpponentId(first);
            PendingOptionalReplacement pending = pendingOptional(gameApply);
            assertNotNull(pending);
            dispatchOptionalReplacement(gameApply, first, pending,
                    ClientGameMessages.OptionalReplacementAnswer.OPTIONAL_REPLACEMENT_APPLY);
            assertNull(pendingOptional(gameApply));
            assertEquals(1, gameApply.getPlayer(second).playArea.size());
            assertEquals(3, gameApply.getPlayer(second).playArea.get(0).getHealth());
            gameApply.close();

            MatchReplayVerifier.ReplayResult replayApply =
                    MatchReplayVerifier.verify(logFile, null, openOptionalDamageReplacement);
            assertEquals(1, replayApply.commandsReplayed);
        } finally {
            gameApply.close();
        }

        // Run 2: DECLINE (allow the 1 damage -> target unit drops from 3 to 2 health) and verify replay!
        Path logDecline = tempFolder.newFile("optional-replacement-decline.jsonl").toPath();
        Game gameDecline = new Game(seed);
        try {
            gameDecline.enableRecording(logDecline);
            Player p1 = new Player(gameDecline, "Alpha", new String[]{"20;base.CinderMilitant"});
            Player p2 = new Player(gameDecline, "Omega", new String[]{"20;base.CinderMilitant"});
            gameDecline.addPlayers(p1, p2);
            openOptionalDamageReplacement.accept(gameDecline);

            UUID first = gameDecline.turnPlayer;
            UUID second = gameDecline.getOpponentId(first);
            PendingOptionalReplacement pending = pendingOptional(gameDecline);
            assertNotNull(pending);
            dispatchOptionalReplacement(gameDecline, first, pending,
                    ClientGameMessages.OptionalReplacementAnswer.OPTIONAL_REPLACEMENT_DECLINE);
            assertNull(pendingOptional(gameDecline));
            assertEquals(2, gameDecline.getPlayer(second).playArea.get(0).getHealth());
            gameDecline.close();

            MatchReplayVerifier.ReplayResult replayDecline =
                    MatchReplayVerifier.verify(logDecline, null, openOptionalDamageReplacement);
            assertEquals(1, replayDecline.commandsReplayed);
        } finally {
            gameDecline.close();
        }
    }

    @Test
    public void fullAiVsAiMatchReplaysToIdenticalFinalStateAndWinner() throws Exception {
        long seed = 20260401L;
        Path log1 = tempFolder.newFile("ai-vs-ai-1.jsonl").toPath();
        Path log2 = tempFolder.newFile("ai-vs-ai-2.jsonl").toPath();

        int commands1 = runRecordedAiVsAiMatch(seed, log1, 200);
        int commands2 = runRecordedAiVsAiMatch(seed, log2, 200);

        assertTrue("AI match should execute multiple turns/commands", commands1 >= 20);
        assertEquals("Two AI-vs-AI runs with the same seed must execute the exact same command count",
                commands1, commands2);
        // Two independent 200-command runs from the same seed must produce byte-identical JSONL logs.
        assertArrayEquals("Two seeded AI-vs-AI runs must produce byte-identical recorded logs",
                Files.readAllBytes(log1), Files.readAllBytes(log2));

        // Replaying log1 once verifies the deterministic verifier matches the recorded live final state
        // and winner (replaying byte-identical log2 through a deterministic verifier is provably identical).
        MatchReplayVerifier.ReplayResult replay1 = MatchReplayVerifier.verify(log1);
        assertEquals(seed, replay1.seed);
        assertEquals(commands1, replay1.commandsReplayed);
        assertNotNull(replay1.finalState);
        assertTrue(replay1.finalTurnCount >= 1);
    }

    @Test
    public void replayVerifierDetectsTamperedSnapshotMismatch() throws Exception {
        Path logFile = tempFolder.newFile("tamper-check.jsonl").toPath();
        long seed = 11223344L;
        Game game = new Game(seed);
        try {
            game.enableRecording(logFile);
            Player p1 = new Player(game, "Alpha", RED_MIX_DECK);
            Player p2 = new Player(game, "Omega", RED_MIX_DECK);
            game.addPlayers(p1, p2);
            UUID first = game.activePlayer;
            UUID second = game.getOpponentId(first);
            dispatchAndRecord(game, first, keepMsg());
            dispatchAndRecord(game, second, keepMsg());
            game.close();

            MatchReplayVerifier.ReplayResult replay = MatchReplayVerifier.verify(logFile);
            Types.GameStateP tampered = replay.finalState.toBuilder()
                    .setPlayer(replay.finalState.getPlayer().toBuilder().setHealth(1))
                    .build();
            try {
                MatchReplayVerifier.assertSnapshotsEqual(
                        tampered, replay.finalState,
                        replay.firstDeck, replay.firstDeck,
                        replay.secondDeck, replay.secondDeck);
                fail("Expected AssertionError on tampered snapshot health");
            } catch (AssertionError expected) {
                assertTrue(expected.getMessage().contains("GameStateP mismatch"));
            }
        } finally {
            game.close();
        }
    }

    private int runRecordedAiVsAiMatch(long seed, Path logFile, int maxCommands) throws Exception {
        Game game = new Game(seed);
        BlockingQueue<ServerGameMessage> p1Inbox = new LinkedBlockingQueue<>();
        BlockingQueue<ServerGameMessage> p2Inbox = new LinkedBlockingQueue<>();
        Player p1 = null;
        Player p2 = null;
        try {
            game.enableRecording(logFile);
            p1 = new Player(game, "Mirror AI Alpha", AiPlayer.defaultDecklist());
            p2 = new Player(game, "Mirror AI Omega", AiPlayer.defaultDecklist());

            Player fp1 = p1;
            Player fp2 = p2;
            game.executeControl(() -> {
                game.addConnection(fp1.getId(), captureEndpoint(p1Inbox));
                game.addConnection(fp2.getId(), captureEndpoint(p2Inbox));
            }).get(5, TimeUnit.SECONDS);

            game.addPlayers(p1, p2);
            p1.clock.pause();
            p2.clock.pause();

            int executed = 0;
            while (!game.isEnded() && executed < maxCommands) {
                UUID actor = game.activePlayer;
                ServerGameMessage stateMsg = ServerGameMessage.newBuilder()
                        .setUpdateGameStateP(com.visitor.protocol.ServerGameMessages.UpdateGameStateP.newBuilder()
                                .setGame(game.toGameState(actor, false)))
                        .build();
                ClientGameMessage decision = AiStrategy.respond(stateMsg, actor);
                if (decision == null) {
                    decision = passMsg();
                }
                dispatchAndRecord(game, actor, decision);
                executed++;
            }
            game.close();
            return executed;
        } finally {
            game.close();
            if (p1 != null) p1.clock.interrupt();
            if (p2 != null) p2.clock.interrupt();
        }
    }

    private static GameEndpointInterface captureEndpoint(BlockingQueue<ServerGameMessage> inbox) {
        return new GameEndpointInterface() {
            @Override public void send(ServerGameMessage.Builder builder, UUID target) {
                inbox.add(builder.build());
            }
            @Override public void close() {}
            @Override public void resendLastMessage(UUID target) {}
        };
    }

    private static PendingOptionalReplacement pendingOptional(Game game) throws Exception {
        AtomicReference<PendingOptionalReplacement> ref = new AtomicReference<>();
        game.executeControl(() -> ref.set(game.pendingRegisteredOptionalDecision())).get(5, TimeUnit.SECONDS);
        return ref.get();
    }

    private static void advanceToNextTurn(Game game, UUID currentTurnPlayer, UUID otherPlayer) throws Exception {
        int startTurn = game.currentGlobalTurn();
        int guard = 0;
        while (!game.isEnded() && game.currentGlobalTurn() == startTurn
                && pendingOptional(game) == null && guard++ < 16) {
            UUID ap = game.activePlayer;
            if (game.phase == Types.Phase.ATTACK && ap.equals(currentTurnPlayer)) {
                dispatchAndRecord(game, ap, ClientGameMessage.newBuilder()
                        .setSelectAttackers(ClientGameMessages.SelectAttackers.newBuilder())
                        .build());
            } else if (game.phase == Types.Phase.BLOCK && ap.equals(otherPlayer)) {
                dispatchAndRecord(game, ap, ClientGameMessage.newBuilder()
                        .setSelectBlockers(ClientGameMessages.SelectBlockers.newBuilder())
                        .build());
            } else {
                dispatchAndRecord(game, ap, passMsg());
            }
        }
    }

    private static void dispatchOptionalReplacement(Game game, UUID sender,
                                                    PendingOptionalReplacement pending,
                                                    ClientGameMessages.OptionalReplacementAnswer answerEnum) throws Exception {
        ClientGameMessage message = ClientGameMessage.newBuilder()
                .setOptionalReplacementChoiceResponse(
                        ClientGameMessages.OptionalReplacementChoiceResponse.newBuilder()
                                .setDecisionId(pending.decisionId().toString())
                                .setAbilityId(pending.abilityId().toString())
                                .setAnswer(answerEnum))
                .build();
        game.executeControl(() -> {
            PendingOptionalReplacement.Answer ans = answerEnum == ClientGameMessages.OptionalReplacementAnswer.OPTIONAL_REPLACEMENT_APPLY
                    ? PendingOptionalReplacement.Answer.APPLY : PendingOptionalReplacement.Answer.DECLINE;
            PendingOptionalReplacement next = game.answerRegisteredOptionalReplacement(
                    sender, pending.decisionId(), pending.abilityId(), ans);
            game.addToHistory(sender, message);
            if (next != null) {
                game.publishOptionalReplacementChoice(next);
            } else if (!game.isEnded() && !game.hasEnclosingActionInProgress()) {
                game.placeCompletedTriggersAtCheckpoint();
                game.updatePlayers();
            }
        }).get(5, TimeUnit.SECONDS);
    }

    private static void dispatchAndRecord(Game game, UUID sender, ClientGameMessage message) throws Exception {
        if (message.hasConcede()) {
            game.executeControl(() -> {
                if (!game.isEnded() && game.isPlayer(sender)) {
                    game.addToHistory(sender, message);
                    game.gameEnd(sender, false);
                }
            }).get(5, TimeUnit.SECONDS);
            return;
        }
        game.executeAction(() -> {
            if (game.isEnded()) return;
            game.addToHistory(sender, message);
            switch (message.getPayloadCase()) {
                case PLAYCARD:
                    game.playCard(sender, parseId(message.getPlayCard().getCardId()),
                            message.getPlayCard().getUseFreePlay(),
                            new Arraylist<>(message.getPlayCard().getTargetsList()));
                    break;
                case ACTIVATECARD:
                    game.activateCard(sender, parseId(message.getActivateCard().getCardId()),
                            parseId(message.getActivateCard().getAbilityId()),
                            new Arraylist<>(message.getActivateCard().getTargetsList()));
                    break;
                case STUDYCARD:
                    Types.Knowledge k = message.getStudyCard().getSelectedKnowledge();
                    CounterMap<Types.Knowledge> gain = new CounterMap<>();
                    if (k != Types.Knowledge.NONE) gain.add(k, 1);
                    game.studyCard(sender, parseId(message.getStudyCard().getCardId()), true, gain);
                    break;
                case PASS:
                    game.pass(sender);
                    break;
                case KEEP:
                    game.keep(sender);
                    break;
                case REDRAW:
                    game.redraw(sender);
                    break;
                case SELECTATTACKERS:
                    game.selectAttackers(sender,
                            message.getSelectAttackers().getAttackersList().toArray(new Types.AttackerAssignment[0]));
                    break;
                case SELECTBLOCKERS:
                    game.selectBlockers(sender,
                            message.getSelectBlockers().getBlockersList().toArray(new Types.BlockerAssignment[0]));
                    break;
                default:
                    throw new IllegalArgumentException("Unsupported message: " + message.getPayloadCase());
            }
            if (!game.isEnded() && game.pendingRegisteredOptionalDecision() == null) {
                game.placeCompletedTriggersAtCheckpoint();
                game.updatePlayers();
            }
        }).get(5, TimeUnit.SECONDS);
    }

    private static ClientGameMessage keepMsg() {
        return ClientGameMessage.newBuilder().setKeep(ClientGameMessages.Keep.newBuilder()).build();
    }

    private static ClientGameMessage redrawMsg() {
        return ClientGameMessage.newBuilder().setRedraw(ClientGameMessages.Redraw.newBuilder()).build();
    }

    private static ClientGameMessage passMsg() {
        return ClientGameMessage.newBuilder().setPass(ClientGameMessages.Pass.newBuilder()).build();
    }

    private static ClientGameMessage concedeMsg() {
        return ClientGameMessage.newBuilder().setConcede(ClientGameMessages.Concede.newBuilder()).build();
    }

    private static ClientGameMessage studyMsg(UUID cardId, Types.Knowledge knowledge) {
        return ClientGameMessage.newBuilder()
                .setStudyCard(ClientGameMessages.StudyCard.newBuilder()
                        .setCardId(cardId.toString())
                        .setSelectedKnowledge(knowledge))
                .build();
    }

    private static ClientGameMessage playCardMsg(UUID cardId) {
        return ClientGameMessage.newBuilder()
                .setPlayCard(ClientGameMessages.PlayCard.newBuilder()
                        .setCardId(cardId.toString()))
                .build();
    }
}
