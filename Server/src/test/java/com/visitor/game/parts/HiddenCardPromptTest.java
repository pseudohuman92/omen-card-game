package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.properties.Targetable;
import com.visitor.helpers.Arraylist;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types;
import org.junit.Test;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

public class HiddenCardPromptTest {
    @Test public void forecastPrivatelyReordersDeckAndResumesDecision() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            java.util.List<Card> original = new java.util.ArrayList<>(f.player.deck);
            ServerGameMessage opponentBefore = f.game.getLastMessage(f.opponent.getId());
            java.util.concurrent.CompletableFuture<Void> pending =
                    f.game.executeAction(() -> f.game.forecast(f.player.getId(), 3));
            ServerGameMessage prompt = null;
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
            while (System.nanoTime() < deadline) {
                prompt = f.game.getLastMessage(f.player.getId());
                if (prompt != null && prompt.hasOrderCards() && prompt.getOrderCards().getForecast()) break;
                Thread.sleep(10);
            }
            assertNotNull(prompt);
            assertTrue(prompt.hasOrderCards());
            assertTrue(prompt.getOrderCards().getForecast());
            assertEquals(3, prompt.getOrderCards().getCardsToOrderCount());
            assertEquals("Private Forecast must not send the opponent a card-identifying prompt",
                    opponentBefore, f.game.getLastMessage(f.opponent.getId()));
            assertFalse("Decision must remain suspended", pending.isDone());
            String decisionId = prompt.getOrderCards().getDecisionId();
            assertFalse(decisionId.isEmpty());
            assertEquals(original.get(0).getId().toString(), prompt.getOrderCards().getCardsToOrder(0).getId());
            assertFalse(f.game.acceptResponse(f.opponent.getId(),
                    ClientGameMessages.ClientGameMessage.newBuilder()
                            .setOrderCardsResponse(ClientGameMessages.OrderCardsResponse.newBuilder()
                                    .setDecisionId(decisionId)
                                    .addOrderedCards(original.get(2).getId().toString())
                                    .addOrderedCards(original.get(0).getId().toString())
                                    .addBottomCards(original.get(1).getId().toString())).build()));
            assertFalse("Duplicate Forecast IDs must not complete the decision",
                    f.game.acceptResponse(f.player.getId(),
                            ClientGameMessages.ClientGameMessage.newBuilder()
                                    .setOrderCardsResponse(ClientGameMessages.OrderCardsResponse.newBuilder()
                                            .setDecisionId(decisionId)
                                            .addOrderedCards(original.get(0).getId().toString())
                                            .addBottomCards(original.get(0).getId().toString())
                                            .addBottomCards(original.get(1).getId().toString())).build()));
            assertFalse("Uninspected cards must not be accepted",
                    f.game.acceptResponse(f.player.getId(),
                            ClientGameMessages.ClientGameMessage.newBuilder()
                                    .setOrderCardsResponse(ClientGameMessages.OrderCardsResponse.newBuilder()
                                            .setDecisionId(decisionId)
                                            .addOrderedCards(original.get(0).getId().toString())
                                            .addOrderedCards(original.get(1).getId().toString())
                                            .addBottomCards(original.get(3).getId().toString())).build()));
            assertFalse("Invalid choices must leave resolution suspended", pending.isDone());
            assertEquals("Invalid choices must leave deck unchanged", original, new java.util.ArrayList<>(f.player.deck));
            assertTrue(f.game.acceptResponse(f.player.getId(),
                    ClientGameMessages.ClientGameMessage.newBuilder()
                            .setOrderCardsResponse(ClientGameMessages.OrderCardsResponse.newBuilder()
                                    .setDecisionId(decisionId)
                                    .addOrderedCards(original.get(2).getId().toString())
                                    .addOrderedCards(original.get(0).getId().toString())
                                    .addBottomCards(original.get(1).getId().toString())).build()));
            pending.get(3, TimeUnit.SECONDS);
            assertEquals(original.get(2), f.player.deck.get(0));
            assertEquals(original.get(0), f.player.deck.get(1));
            assertEquals(original.get(3), f.player.deck.get(2));
            assertEquals(original.get(1), f.player.deck.get(f.player.deck.size()-1));
        }
    }

    @Test public void forecastLargerThanDeckAllowsAllCardsOnBottom() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            while (f.player.deck.size() > 2) f.player.deck.remove(f.player.deck.size() - 1);
            java.util.List<Card> original = new java.util.ArrayList<>(f.player.deck);
            java.util.concurrent.CompletableFuture<Void> pending =
                    f.game.executeAction(() -> f.game.forecast(f.player.getId(), 99));
            ServerGameMessage prompt = null;
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
            while (System.nanoTime() < deadline) {
                prompt = f.game.getLastMessage(f.player.getId());
                if (prompt != null && prompt.hasOrderCards() && prompt.getOrderCards().getForecast()) break;
                Thread.sleep(10);
            }
            assertNotNull(prompt);
            assertEquals(2, prompt.getOrderCards().getCardsToOrderCount());
            assertFalse(pending.isDone());
            assertTrue(f.game.acceptResponse(f.player.getId(),
                    ClientGameMessages.ClientGameMessage.newBuilder()
                            .setOrderCardsResponse(ClientGameMessages.OrderCardsResponse.newBuilder()
                                    .setDecisionId(prompt.getOrderCards().getDecisionId())
                                    .addBottomCards(original.get(1).getId().toString())
                                    .addBottomCards(original.get(0).getId().toString())).build()));
            pending.get(3, TimeUnit.SECONDS);
            assertEquals(original.get(1), f.player.deck.get(0));
            assertEquals(original.get(0), f.player.deck.get(1));
        }
    }

    @Test public void forecastDoesNotDrawOrRevealToOpponent() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            int deck = f.player.deck.size(), hand = f.player.hand.size();
            ServerGameMessage opponent = f.game.getLastMessage(f.opponent.getId());
            CompletableFuture<Void> pending = f.game.executeAction(() -> f.game.forecast(f.player.getId(), 2));
            ServerGameMessage prompt = null;
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
            while (System.nanoTime() < deadline) {
                prompt = f.game.getLastMessage(f.player.getId());
                if (prompt != null && prompt.hasOrderCards() && prompt.getOrderCards().getForecast()) break;
                Thread.sleep(10);
            }
            assertNotNull(prompt);
            assertEquals(opponent, f.game.getLastMessage(f.opponent.getId()));
            ClientGameMessages.OrderCardsResponse.Builder response =
                    ClientGameMessages.OrderCardsResponse.newBuilder()
                            .setDecisionId(prompt.getOrderCards().getDecisionId());
            for (Types.CardP card : prompt.getOrderCards().getCardsToOrderList())
                response.addOrderedCards(card.getId());
            assertTrue(f.game.acceptResponse(f.player.getId(),
                    ClientGameMessages.ClientGameMessage.newBuilder()
                            .setOrderCardsResponse(response).build()));
            pending.get(3, TimeUnit.SECONDS);
            assertEquals(deck, f.player.deck.size());
            assertEquals(hand, f.player.hand.size());
            assertEquals(opponent, f.game.getLastMessage(f.opponent.getId()));
        }
    }

    @Test public void negativeForecastDoesNotMutateDeck() {
        try (GameTestFixture f = new GameTestFixture()) {
            java.util.List<Card> before = new java.util.ArrayList<>(f.player.deck);
            ServerGameMessage last = f.game.getLastMessage(f.player.getId());
            try {
                f.game.forecast(f.player.getId(), -1);
                fail("Negative Forecast must be rejected");
            } catch (IllegalArgumentException expected) {
                assertEquals("Negative Forecast count", expected.getMessage());
            }
            assertEquals(before, new java.util.ArrayList<>(f.player.deck));
            assertEquals(last, f.game.getLastMessage(f.player.getId()));
        } catch (Exception ex) {
            throw new AssertionError(ex);
        }
    }

    @Test public void forecastZeroIsNoOpWithoutPromptOrDraw() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            java.util.List<Card> before = new java.util.ArrayList<>(f.player.deck);
            ServerGameMessage last = f.game.getLastMessage(f.player.getId());
            f.game.executeAction(() -> f.game.forecast(f.player.getId(), 0))
                    .get(3, TimeUnit.SECONDS);
            assertEquals(before, new java.util.ArrayList<>(f.player.deck));
            assertEquals(last, f.game.getLastMessage(f.player.getId()));
        }
    }

    @Test public void directCreationOfForecastAssetDoesNotIssueDecision() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            java.util.List<Card> before = new java.util.ArrayList<>(f.player.deck);
            ServerGameMessage last = f.game.getLastMessage(f.player.getId());
            f.game.executeAction(() -> {
                com.visitor.sets.base.PredictionTerminal terminal =
                        new com.visitor.sets.base.PredictionTerminal(f.game, f.player.getId());
                f.game.putTo(f.player.getId(), terminal, Base.Zone.Play);
                terminal.enterPlay();
            }).get(3, TimeUnit.SECONDS);
            assertEquals(before, new java.util.ArrayList<>(f.player.deck));
            assertEquals(last, f.game.getLastMessage(f.player.getId()));
        }
    }

    @Test public void forecastOnEmptyDeckRequiresNoPromptOrDraw() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            f.player.deck.clear();
            ServerGameMessage previous = f.game.getLastMessage(f.player.getId());
            f.game.executeAction(() -> f.game.forecast(f.player.getId(), 3))
                    .get(3, TimeUnit.SECONDS);
            assertEquals(0, f.player.deck.size());
            assertEquals(previous, f.game.getLastMessage(f.player.getId()));
        }
    }

    @Test public void hiddenChoicesAndRevealsCarryCardDetails() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card first = f.player.deck.get(0);
            Card second = f.player.deck.get(1);
            Card invalid = f.player.deck.get(2);
            Arraylist<Targetable> candidates = new Arraylist<>();
            candidates.add(first, second, invalid);
            AtomicReference<Arraylist<UUID>> chosen = new AtomicReference<>();
            CompletableFuture<Void> pending = f.game.executeAction(() -> chosen.set(
                    f.game.selectFromList(f.player.getId(), candidates,
                            candidate -> candidate != invalid, 1, 2, "Choose a card.")));

            ServerGameMessage prompt = null;
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
            while (System.nanoTime() < deadline) {
                prompt = f.game.getLastMessage(f.player.getId());
                if (prompt != null && prompt.hasSelectFrom()) break;
                Thread.sleep(10);
            }
            assertNotNull(prompt);
            assertTrue(prompt.hasSelectFrom());
            assertEquals(Types.SelectFromType.LIST, prompt.getSelectFrom().getTargets().getTargetingZone());
            assertEquals(3, prompt.getSelectFrom().getCandidatesCount());
            assertEquals(first.getId().toString(), prompt.getSelectFrom().getCandidates(0).getId());
            assertEquals("Choose a card.", prompt.getSelectFrom().getMessageP());
            assertFalse(prompt.getSelectFrom().getTargets().getPossibleTargetsList().contains(invalid.getId().toString()));

            assertTrue(f.game.acceptResponse(f.player.getId(), ClientGameMessages.ClientGameMessage.newBuilder()
                    .setSelectFromResponse(ClientGameMessages.SelectFromResponse.newBuilder()
                            .setDecisionId(prompt.getSelectFrom().getDecisionId())
                            .setMessageType(Types.SelectFromType.LIST)
                            .addSelected(second.getId().toString())).build()));
            pending.get(3, TimeUnit.SECONDS);
            assertEquals(second.getId(), chosen.get().get(0));

            f.game.executeAction(() -> f.game.revealCards(new Arraylist<>(second), "Revealed card.")).get(3, TimeUnit.SECONDS);
            for (UUID playerId : new UUID[]{f.player.getId(), f.opponent.getId()}) {
                ServerGameMessage reveal = f.game.getLastMessage(playerId);
                assertTrue(reveal.hasRevealCards());
                assertEquals(second.getId().toString(), reveal.getRevealCards().getCards(0).getId());
                assertEquals("Revealed card.", reveal.getRevealCards().getMessageP());
            }
        }
    }
}
