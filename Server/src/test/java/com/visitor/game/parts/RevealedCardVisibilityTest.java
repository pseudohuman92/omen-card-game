package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.card.types.Tome;
import com.visitor.game.CardVisibilityState;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types;
import com.visitor.sets.base.GeneticReconstruction;
import com.visitor.sets.base.StrategicReinforcements;
import com.visitor.sets.base.SurvivaloftheFittest;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static com.visitor.protocol.Types.Knowledge.GREEN;
import static com.visitor.protocol.Types.Knowledge.YELLOW;
import static org.junit.Assert.*;

/**
 * Consolidated regressions for OMEN-REVEAL-001:
 * authoritative per-player revealed-card visibility state, clearing on
 * zone exit / shuffle / Forecast / indistinguishable-copy ambiguity,
 * perspective privacy invariants, and real reveal/bounce card flows.
 */
public class RevealedCardVisibilityTest {

    private static class TestUnit extends com.visitor.card.types.Unit {
        TestUnit(Game game, String name, int cost, int attack, int health, UUID owner) {
            super(game, name, cost, new CounterMap<>(), "", attack, health, owner);
        }
    }

    private static ServerGameMessage waitForPrompt(Game game, UUID playerId,
            java.util.function.Predicate<ServerGameMessage> predicate) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            ServerGameMessage msg = game.getLastMessage(playerId);
            if (msg != null && predicate.test(msg)) {
                return msg;
            }
            Thread.sleep(10);
        }
        fail("Timed out waiting for prompt for " + playerId);
        return null;
    }

    @Test
    public void cardVisibilityStateTracksPerPlayerIsolationAndSnapshots() {
        CardVisibilityState state = new CardVisibilityState();
        UUID cardA = UUID.randomUUID();
        UUID cardB = UUID.randomUUID();
        UUID viewer1 = UUID.randomUUID();
        UUID viewer2 = UUID.randomUUID();

        state.revealTo(cardA, viewer1);
        assertTrue(state.isRevealedTo(cardA, viewer1));
        assertFalse(state.isRevealedTo(cardA, viewer2));
        assertEquals(Collections.singleton(cardA), state.getRevealedCardsFor(viewer1));
        assertTrue(state.getRevealedCardsFor(viewer2).isEmpty());

        state.revealToAll(cardB, Arrays.asList(viewer1, viewer2));
        assertTrue(state.isRevealedTo(cardB, viewer1));
        assertTrue(state.isRevealedTo(cardB, viewer2));

        Map<UUID, Set<UUID>> snap = state.snapshot();
        state.clearCardForViewer(cardB, viewer1);
        assertFalse(state.isRevealedTo(cardB, viewer1));
        assertTrue(state.isRevealedTo(cardB, viewer2));

        state.clearCard(cardA);
        assertFalse(state.isRevealedTo(cardA, viewer1));

        state.restore(snap);
        assertTrue(state.isRevealedTo(cardA, viewer1));
        assertTrue(state.isRevealedTo(cardB, viewer1));
        assertTrue(state.isRevealedTo(cardB, viewer2));
    }

    @Test
    public void perspectiveSerializationExposesOnlyAuthorizedRevealedOpponentHandCards() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card revealed = f.player.hand.get(0);
            Card hidden = f.player.hand.get(1);

            // Before reveal: opponent sees 0 hand cards, full handSize.
            Types.GameStateP before = f.game.toGameState(f.opponent.getId(), false).build();
            assertEquals(0, before.getOpponent().getHandCount());
            assertEquals(f.player.hand.size(), before.getOpponent().getHandSize());
            f.game.validatePerspectivePrivacyInvariants();

            // Reveal only one card to opponent.
            f.game.executeAction(() -> f.game.revealCardTo(f.opponent.getId(), revealed)).get(3, TimeUnit.SECONDS);

            Types.GameStateP opponentView = f.game.toGameState(f.opponent.getId(), false).build();
            assertEquals(1, opponentView.getOpponent().getHandCount());
            assertEquals(f.player.hand.size(), opponentView.getOpponent().getHandSize());
            Types.CardP serialized = opponentView.getOpponent().getHand(0);
            assertEquals(revealed.getId().toString(), serialized.getId());
            assertEquals(revealed.name, serialized.getName());
            assertNotEquals(hidden.getId().toString(), serialized.getId());
            if (serialized.hasPlayable()) {
                assertFalse(serialized.getPlayable().getCanPlay());
                assertEquals(0, serialized.getPlayable().getPlayTargetsCount());
            }
            if (serialized.hasStudiable()) {
                assertFalse(serialized.getStudiable().getCanStudy());
            }
            if (serialized.hasActivatable()) {
                assertFalse(serialized.getActivatable().getCanActivate());
                assertEquals(0, serialized.getActivatable().getActivateTargetsCount());
            }

            // Player's view of opponent's hand remains hidden.
            Types.GameStateP playerView = f.game.toGameState(f.player.getId(), false).build();
            assertEquals(0, playerView.getOpponent().getHandCount());
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void playingRevealedCardFromHandClearsVisibility() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card unit = f.hand(new TestUnit(f.game, "Scout", 0, 2, 2, f.player.getId()), f.player);
            f.game.executeAction(() -> {
                f.game.revealCardTo(f.opponent.getId(), unit);
                assertTrue(f.game.isCardRevealedTo(f.opponent.getId(), unit.getId()));
                f.game.playCard(f.player.getId(), unit.getId(), new Arraylist<>());
            }).get(3, TimeUnit.SECONDS);

            assertFalse(f.game.isCardRevealedTo(f.opponent.getId(), unit.getId()));
            assertEquals(0, f.game.toGameState(f.opponent.getId(), false).getOpponent().getHandCount());
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void discardingRevealedCardFromHandClearsVisibility() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card card = f.hand(new TestUnit(f.game, "DiscardedScout", 1, 1, 1, f.player.getId()), f.player);
            f.game.executeAction(() -> {
                f.game.revealCardTo(f.opponent.getId(), card);
                assertTrue(f.game.isCardRevealedTo(f.opponent.getId(), card.getId()));
                f.game.discard(f.player.getId(), card.getId());
            }).get(3, TimeUnit.SECONDS);

            assertFalse(f.game.isCardRevealedTo(f.opponent.getId(), card.getId()));
            assertEquals(0, f.game.toGameState(f.opponent.getId(), false).getOpponent().getHandCount());
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void studyingPurgingTomeClearsVisibility() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card tome = f.hand(new Tome(f.game, "RevealedTome", "Study: Gain {G}.",
                    f.player.getId(), new CounterMap<>(GREEN, 1)) {}, f.player);
            f.game.executeAction(() -> {
                f.game.revealCardTo(f.opponent.getId(), tome);
                assertTrue(f.game.isCardRevealedTo(f.opponent.getId(), tome.getId()));
                f.game.studyCard(f.player.getId(), tome.getId(), true, new CounterMap<>());
            }).get(3, TimeUnit.SECONDS);

            assertFalse(f.game.isCardRevealedTo(f.opponent.getId(), tome.getId()));
            assertEquals(0, f.game.toGameState(f.opponent.getId(), false).getOpponent().getHandCount());
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void shuffleClearsDeckVisibilityWithoutClearingRevealedHandCards() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card deckCard = f.player.deck.get(0);
            Card handCard = f.player.hand.get(0);

            f.game.executeAction(() -> {
                f.game.revealCardTo(f.opponent.getId(), deckCard);
                f.game.revealCardTo(f.opponent.getId(), handCard);
                assertTrue(f.game.isCardRevealedTo(f.opponent.getId(), deckCard.getId()));
                assertTrue(f.game.isCardRevealedTo(f.opponent.getId(), handCard.getId()));
                f.game.shuffleDeck(f.player.getId());
            }).get(3, TimeUnit.SECONDS);

            assertFalse("Shuffling deck must clear revealed deck card",
                    f.game.isCardRevealedTo(f.opponent.getId(), deckCard.getId()));
            assertTrue("Shuffling deck must not clear already-revealed hand card",
                    f.game.isCardRevealedTo(f.opponent.getId(), handCard.getId()));
            assertEquals(1, f.game.toGameState(f.opponent.getId(), false).getOpponent().getHandCount());
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void redrawOpeningHandClearsVisibilityOfReturnedAndShuffledCards() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card handCard = f.player.hand.get(0);
            f.game.executeAction(() -> {
                f.game.revealCardTo(f.opponent.getId(), handCard);
                assertTrue(f.game.isCardRevealedTo(f.opponent.getId(), handCard.getId()));
                f.game.redrawOpeningHand(f.player.getId());
            }).get(3, TimeUnit.SECONDS);

            assertFalse(f.game.isCardRevealedTo(f.opponent.getId(), handCard.getId()));
            assertEquals(0, f.game.toGameState(f.opponent.getId(), false).getOpponent().getHandCount());
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void forecastReorderClearsOpponentVisibilityOnInspectedDeckCards() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card top0 = f.player.deck.get(0);
            Card top1 = f.player.deck.get(1);
            f.game.executeAction(() -> {
                f.game.revealCardTo(f.opponent.getId(), top0);
                f.game.revealCardTo(f.opponent.getId(), top1);
            }).get(3, TimeUnit.SECONDS);

            CompletableFuture<Void> forecast = f.game.executeAction(() -> f.game.forecast(f.player.getId(), 2));
            ServerGameMessage prompt = waitForPrompt(f.game, f.player.getId(),
                    m -> m.hasOrderCards() && m.getOrderCards().getForecast());
            assertTrue(f.game.acceptResponse(f.player.getId(), ClientGameMessages.ClientGameMessage.newBuilder()
                    .setOrderCardsResponse(ClientGameMessages.OrderCardsResponse.newBuilder()
                            .setDecisionId(prompt.getOrderCards().getDecisionId())
                            .addOrderedCards(top1.getId().toString())
                            .addBottomCards(top0.getId().toString()))
                    .build()));
            forecast.get(3, TimeUnit.SECONDS);

            assertFalse(f.game.isCardRevealedTo(f.opponent.getId(), top0.getId()));
            assertFalse(f.game.isCardRevealedTo(f.opponent.getId(), top1.getId()));
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void playingUnrevealedIndistinguishableCopyClearsRevealedSiblingInHand() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card revealedCopy = f.hand(new TestUnit(f.game, "TwinGuard", 0, 2, 2, f.player.getId()), f.player);
            Card hiddenCopy = f.hand(new TestUnit(f.game, "TwinGuard", 0, 2, 2, f.player.getId()), f.player);

            f.game.executeAction(() -> {
                f.game.revealCardTo(f.opponent.getId(), revealedCopy);
                assertTrue(f.game.isCardRevealedTo(f.opponent.getId(), revealedCopy.getId()));
                assertFalse(f.game.isCardRevealedTo(f.opponent.getId(), hiddenCopy.getId()));
                // Play the HIDDEN copy; opponent cannot distinguish which copy was played.
                f.game.playCard(f.player.getId(), hiddenCopy.getId(), new Arraylist<>());
            }).get(3, TimeUnit.SECONDS);

            assertFalse("Playing an indistinguishable hidden copy must clear visibility on the revealed copy",
                    f.game.isCardRevealedTo(f.opponent.getId(), revealedCopy.getId()));
            assertEquals(0, f.game.toGameState(f.opponent.getId(), false).getOpponent().getHandCount());
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void discardingUnrevealedIndistinguishableCopyClearsOnlyOneRevealedSibling() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card revealed1 = f.hand(new TestUnit(f.game, "TripletGuard", 0, 1, 1, f.player.getId()), f.player);
            Card revealed2 = f.hand(new TestUnit(f.game, "TripletGuard", 0, 1, 1, f.player.getId()), f.player);
            Card hidden3 = f.hand(new TestUnit(f.game, "TripletGuard", 0, 1, 1, f.player.getId()), f.player);

            f.game.executeAction(() -> {
                f.game.revealCardTo(f.opponent.getId(), revealed1);
                f.game.revealCardTo(f.opponent.getId(), revealed2);
                f.game.discard(f.player.getId(), hidden3.getId());
            }).get(3, TimeUnit.SECONDS);

            int remainingRevealed = (f.game.isCardRevealedTo(f.opponent.getId(), revealed1.getId()) ? 1 : 0)
                    + (f.game.isCardRevealedTo(f.opponent.getId(), revealed2.getId()) ? 1 : 0);
            assertEquals("Discarding 1 hidden copy when 2 identical copies were revealed leaves exactly 1 revealed",
                    1, remainingRevealed);
            assertEquals(1, f.game.toGameState(f.opponent.getId(), false).getOpponent().getHandCount());
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void playingDistinctHiddenCardDoesNotClearRevealedOtherCard() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card revealedA = f.hand(new TestUnit(f.game, "AlphaUnit", 0, 2, 2, f.player.getId()), f.player);
            Card hiddenB = f.hand(new TestUnit(f.game, "BetaUnit", 0, 1, 3, f.player.getId()), f.player);

            f.game.executeAction(() -> {
                f.game.revealCardTo(f.opponent.getId(), revealedA);
                f.game.playCard(f.player.getId(), hiddenB.getId(), new Arraylist<>());
            }).get(3, TimeUnit.SECONDS);

            assertTrue("Playing a distinct hidden card must not clear an unrelated revealed card",
                    f.game.isCardRevealedTo(f.opponent.getId(), revealedA.getId()));
            assertEquals(1, f.game.toGameState(f.opponent.getId(), false).getOpponent().getHandCount());
            assertEquals(revealedA.getId().toString(),
                    f.game.toGameState(f.opponent.getId(), false).getOpponent().getHand(0).getId());
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void hiddenHandToDeckTransferClearsRemainingRevealedHandCards() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card revealed = f.hand(new TestUnit(f.game, "KnownCard", 0, 2, 2, f.player.getId()), f.player);
            Card hidden = f.hand(new TestUnit(f.game, "SecretCard", 0, 1, 1, f.player.getId()), f.player);

            f.game.executeAction(() -> {
                f.game.revealCardTo(f.opponent.getId(), revealed);
                f.game.putToBottomOfDeck(hidden.getId());
            }).get(3, TimeUnit.SECONDS);

            assertFalse("Hidden Hand->Deck exit must clear opponent visibility on remaining hand cards",
                    f.game.isCardRevealedTo(f.opponent.getId(), revealed.getId()));
            assertEquals(0, f.game.toGameState(f.opponent.getId(), false).getOpponent().getHandCount());
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void bounceFromPlayToHandRevealsCardToOpponentAndPassesPrivacy() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TestUnit unit = f.play(new TestUnit(f.game, "BouncedUnit", 2, 3, 3, f.player.getId()), f.player);
            f.game.executeAction(() -> f.game.returnToHand(unit.getId())).get(3, TimeUnit.SECONDS);

            assertEquals(Base.Zone.Hand, unit.zone);
            assertTrue(f.game.isCardRevealedTo(f.opponent.getId(), unit.getId()));
            Types.GameStateP oppView = f.game.toGameState(f.opponent.getId(), false).build();
            assertEquals(1, oppView.getOpponent().getHandCount());
            assertEquals(unit.getId().toString(), oppView.getOpponent().getHand(0).getId());
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void strategicReinforcementsKeepsSearchedUnitRevealedInHandAfterShuffle() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            f.player.addMaxEnergy(10);
            f.player.addEnergy(10, false);
            f.player.addKnowledge(new CounterMap<>(YELLOW, 2));
            TestUnit searched = new TestUnit(f.game, "AegisRecruit", 2, 2, 2, f.player.getId());
            searched.zone = Base.Zone.Deck;
            f.player.deck.add(0, searched);
            Card spell = f.hand(new StrategicReinforcements(f.game, f.player.getId()), f.player);

            CompletableFuture<Void> play = f.game.executeAction(() -> {
                f.game.playCard(f.player.getId(), spell.getId(), new Arraylist<>());
                f.game.pass(f.opponent.getId());
                f.game.pass(f.player.getId());
            });
            ServerGameMessage prompt = waitForPrompt(f.game, f.player.getId(), ServerGameMessage::hasSelectFrom);
            assertTrue(f.game.acceptResponse(f.player.getId(), ClientGameMessages.ClientGameMessage.newBuilder()
                    .setSelectFromResponse(ClientGameMessages.SelectFromResponse.newBuilder()
                            .setDecisionId(prompt.getSelectFrom().getDecisionId())
                            .setMessageType(prompt.getSelectFrom().getMessageType())
                            .addSelected(searched.getId().toString()))
                    .build()));
            play.get(5, TimeUnit.SECONDS);

            assertEquals(Base.Zone.Hand, searched.zone);
            assertTrue("Searched & revealed unit must remain revealed in hand after deck shuffle",
                    f.game.isCardRevealedTo(f.opponent.getId(), searched.getId()));
            Types.GameStateP oppView = f.game.toGameState(f.opponent.getId(), false).build();
            assertEquals(1, oppView.getOpponent().getHandCount());
            assertEquals(searched.getId().toString(), oppView.getOpponent().getHand(0).getId());
            for (Card remainingDeckCard : f.player.deck) {
                assertFalse("Shuffled deck cards must not remain revealed",
                        f.game.isCardRevealedTo(f.opponent.getId(), remainingDeckCard.getId()));
            }
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void geneticMemoryKeepsPickedUnitRevealedInHand() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            f.player.addMaxEnergy(10);
            f.player.addEnergy(10, false);
            f.player.addKnowledge(new CounterMap<>(GREEN, 2));
            TestUnit topUnit = new TestUnit(f.game, "StrainSprout", 1, 2, 2, f.player.getId());
            topUnit.zone = Base.Zone.Deck;
            f.player.deck.add(0, topUnit);
            Card spell = f.hand(new GeneticReconstruction(f.game, f.player.getId()), f.player);

            CompletableFuture<Void> play = f.game.executeAction(() -> {
                f.game.playCard(f.player.getId(), spell.getId(), new Arraylist<>());
                f.game.pass(f.opponent.getId());
                f.game.pass(f.player.getId());
            });
            // Select the revealed unit for hand.
            ServerGameMessage pickPrompt = waitForPrompt(f.game, f.player.getId(), ServerGameMessage::hasSelectFrom);
            assertTrue(f.game.acceptResponse(f.player.getId(), ClientGameMessages.ClientGameMessage.newBuilder()
                    .setSelectFromResponse(ClientGameMessages.SelectFromResponse.newBuilder()
                            .setDecisionId(pickPrompt.getSelectFrom().getDecisionId())
                            .setMessageType(pickPrompt.getSelectFrom().getMessageType())
                            .addSelected(topUnit.getId().toString()))
                    .build()));
            // Order remaining revealed card to bottom if prompted.
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            String lastDecisionId = pickPrompt.getSelectFrom().getDecisionId();
            while (!play.isDone() && System.nanoTime() < deadline) {
                ServerGameMessage next = f.game.getLastMessage(f.player.getId());
                if (next != null && next.hasSelectFrom()
                        && !next.getSelectFrom().getDecisionId().equals(lastDecisionId)) {
                    lastDecisionId = next.getSelectFrom().getDecisionId();
                    String firstTarget = next.getSelectFrom().getTargets().getPossibleTargets(0);
                    f.game.acceptResponse(f.player.getId(), ClientGameMessages.ClientGameMessage.newBuilder()
                            .setSelectFromResponse(ClientGameMessages.SelectFromResponse.newBuilder()
                                    .setDecisionId(lastDecisionId)
                                    .setMessageType(next.getSelectFrom().getMessageType())
                                    .addSelected(firstTarget))
                            .build());
                }
                Thread.sleep(10);
            }
            play.get(5, TimeUnit.SECONDS);

            assertEquals(Base.Zone.Hand, topUnit.zone);
            assertTrue(f.game.isCardRevealedTo(f.opponent.getId(), topUnit.getId()));
            Types.GameStateP oppView = f.game.toGameState(f.opponent.getId(), false).build();
            assertTrue(oppView.getOpponent().getHandList().stream()
                    .anyMatch(c -> c.getId().equals(topUnit.getId().toString())));
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void survivalOfTheFittestKeepsPickedUnitsRevealedInHand() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            f.player.addMaxEnergy(10);
            f.player.addEnergy(10, false);
            f.player.addKnowledge(new CounterMap<>(GREEN, 2));
            TestUnit topUnit = new TestUnit(f.game, "ApexPredator", 2, 3, 3, f.player.getId());
            topUnit.zone = Base.Zone.Deck;
            f.player.deck.add(0, topUnit);
            Card spell = f.hand(new SurvivaloftheFittest(f.game, f.player.getId()), f.player);

            CompletableFuture<Void> play = f.game.executeAction(() -> {
                f.game.playCard(f.player.getId(), spell.getId(), new Arraylist<>());
                f.game.pass(f.opponent.getId());
                f.game.pass(f.player.getId());
            });
            ServerGameMessage pickPrompt = waitForPrompt(f.game, f.player.getId(), ServerGameMessage::hasSelectFrom);
            assertTrue(f.game.acceptResponse(f.player.getId(), ClientGameMessages.ClientGameMessage.newBuilder()
                    .setSelectFromResponse(ClientGameMessages.SelectFromResponse.newBuilder()
                            .setDecisionId(pickPrompt.getSelectFrom().getDecisionId())
                            .setMessageType(pickPrompt.getSelectFrom().getMessageType())
                            .addSelected(topUnit.getId().toString()))
                    .build()));
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            String lastDecisionId = pickPrompt.getSelectFrom().getDecisionId();
            while (!play.isDone() && System.nanoTime() < deadline) {
                ServerGameMessage next = f.game.getLastMessage(f.player.getId());
                if (next != null && next.hasSelectFrom()
                        && !next.getSelectFrom().getDecisionId().equals(lastDecisionId)) {
                    lastDecisionId = next.getSelectFrom().getDecisionId();
                    String firstTarget = next.getSelectFrom().getTargets().getPossibleTargets(0);
                    f.game.acceptResponse(f.player.getId(), ClientGameMessages.ClientGameMessage.newBuilder()
                            .setSelectFromResponse(ClientGameMessages.SelectFromResponse.newBuilder()
                                    .setDecisionId(lastDecisionId)
                                    .setMessageType(next.getSelectFrom().getMessageType())
                                    .addSelected(firstTarget))
                            .build());
                }
                Thread.sleep(10);
            }
            play.get(5, TimeUnit.SECONDS);

            assertEquals(Base.Zone.Hand, topUnit.zone);
            assertTrue(f.game.isCardRevealedTo(f.opponent.getId(), topUnit.getId()));
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void playCardRollbackRestoresRevealedVisibility() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TestUnit dummy = f.play(new TestUnit(f.game, "DummyTarget", 0, 1, 1, f.player.getId()), f.player);
            Card failingSpell = f.hand(new Cantrip(f.game, "FailingSpell", 0, new CounterMap<>(), "", f.player.getId()) {{
                playable.addTargetSingleCard(Base.Zone.Both_Play, target -> target == dummy, "cost",
                        id -> { throw new IllegalStateException("Injected cost failure"); }, true);
            }}, f.player);
            Types.TargetSelection sel = Types.TargetSelection.newBuilder()
                    .setId(failingSpell.toCardMessage().getPlayable().getPlayTargets(0).getId())
                    .addTargets(dummy.getId().toString())
                    .build();
            f.game.executeAction(() -> {
                f.game.revealCardTo(f.opponent.getId(), failingSpell);
                assertThrows(IllegalStateException.class,
                        () -> f.game.playCard(f.player.getId(), failingSpell.getId(), new Arraylist<>(sel)));
            }).get(3, TimeUnit.SECONDS);

            assertEquals(Base.Zone.Hand, failingSpell.zone);
            assertTrue("Failed playCard rollback must restore revealed visibility",
                    f.game.isCardRevealedTo(f.opponent.getId(), failingSpell.getId()));
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void matchRecorderSnapshotDoesNotDuplicateRevealedOpponentHandCards() throws Exception {
        java.nio.file.Path logPath = java.nio.file.Files.createTempFile("omen-reveal-record-", ".jsonl");
        try (GameTestFixture f = new GameTestFixture()) {
            f.game.enableRecording(logPath);
            Card revealed = f.opponent.hand.get(0);
            f.game.executeAction(() -> {
                f.game.revealCardTo(f.player.getId(), revealed);
                f.game.updatePlayers();
            }).get(3, TimeUnit.SECONDS);

            Types.GameStateP.Builder full = f.game.toGameState(f.player.getId(), false);
            assertEquals(1, full.getOpponent().getHandCount());
            full.getOpponentBuilder().clearHand().addAllHand(f.opponent.toPlayerMessage(true).getHandList());
            assertEquals(f.opponent.hand.size(), full.getOpponent().getHandCount());
            f.game.validatePerspectivePrivacyInvariants();
        } finally {
            java.nio.file.Files.deleteIfExists(logPath);
        }
    }
}
