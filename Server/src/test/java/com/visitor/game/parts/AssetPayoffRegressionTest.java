package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.game.events.TestFacts;
import com.visitor.helpers.Arraylist;
import com.visitor.sets.base.*;
import org.junit.Test;

import static org.junit.Assert.*;

/** Consolidated Transform-observer, Sacrifice-counter, Forecast, Singularity, and alternate-victory Asset payoff regressions. */
public class AssetPayoffRegressionTest {

    // --- Consolidated from EvolutionObserverAssetsTest ---

    @Test public void printedStatsAndCosts() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            AscendantCultivator overseer = f.play(new AscendantCultivator(f.game, f.player.getId()), f.player);
            TheFinalEvolution evolution = f.play(new TheFinalEvolution(f.game, f.player.getId()), f.player);
            assertEquals(3, overseer.getCost());
            assertEquals(2, overseer.getAttack());
            assertEquals(4, overseer.getHealth());
            assertEquals(4, evolution.getCost());
            assertFalse(evolution.hasCounters("soul", 1));
        }
    }

    // --- Consolidated from SacrificeCounterAssetsTest ---

    @Test public void printedMetadataAndCounterIsolation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TheEndlessFuneral funeral = f.play(new TheEndlessFuneral(f.game, f.player.getId()), f.player);
            TheGreatOffering offering = f.play(new TheGreatOffering(f.game, f.player.getId()), f.player);
            assertEquals(4, funeral.getCost());
            assertEquals(4, offering.getCost());
            assertFalse(funeral.hasCounters("ritual", 1));
            assertFalse(offering.hasCounters("soul", 1));
            funeral.enterPlay();
            offering.enterPlay();
            CinderMilitant ally = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant enemy = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            f.game.publishFact(TestFacts.sacrifice(enemy), true);
            assertFalse(funeral.hasCounters("ritual", 1));
            assertFalse(offering.hasCounters("soul", 1));
            f.game.publishFact(TestFacts.sacrifice(ally), true);
            assertTrue(funeral.hasCounters("ritual", 1));
            assertTrue(offering.hasCounters("soul", 1));
            f.game.publishFact(TestFacts.death(ally), true);
            assertFalse(funeral.hasCounters("ritual", 2));
            assertFalse(offering.hasCounters("soul", 2));
        }
    }

    @Test public void namedCountersClearOnBattlefieldDeparture() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TheEndlessFuneral funeral = f.play(new TheEndlessFuneral(f.game, f.player.getId()), f.player);
            funeral.addCounters("ritual", 3);
            funeral.moveToZone(Base.Zone.Hand);
            assertFalse(funeral.hasCounters("ritual", 1));
        }
    }

    // --- Consolidated from RecursivePredictionTest ---

    @Test public void forecastEventRetainsBottomCountAndValidatesBounds() {
        com.visitor.game.events.TypedFacts.ForecastCompleted event = TestFacts.forecastCompleted(java.util.UUID.randomUUID(), 3, 2);
        assertEquals(3, event.inspectedCount());
        assertEquals(2, event.bottomCount());
        assertThrows(IllegalArgumentException.class,
                () -> TestFacts.forecastCompleted(java.util.UUID.randomUUID(), 2, 3));
    }

    @Test public void firstForecastPaysOnlyForBottomedCards() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            RecursivePrediction asset = f.play(new RecursivePrediction(f.game, f.player.getId()), f.player);
            asset.enterPlay();
            assertEquals(3, asset.getCost());
            int before = f.player.getEnergy();
            f.game.publishFact(TestFacts.forecastCompleted(f.opponent.getId(), 3, 3), true);
            assertEquals(before, f.player.getEnergy());
            f.game.publishFact(TestFacts.forecastCompleted(f.player.getId(), 3, 2), true);
            assertEquals(before + 2, f.player.getEnergy());
            f.game.publishFact(TestFacts.forecastCompleted(f.player.getId(), 3, 3), true);
            assertEquals(before + 2, f.player.getEnergy());
        }
    }

    // --- Consolidated from SingularityProtocolTest ---

    @Test public void acceptedPlayPaymentIsRecorded() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant card = new CinderMilitant(f.game, f.player.getId());
            com.visitor.game.events.TypedFacts.CardPlayed free = TestFacts.playCard(card, 0);
            com.visitor.game.events.TypedFacts.CardPlayed paid = TestFacts.playCard(card, 3);
            assertEquals(0, free.essencePaid());
            assertEquals(3, paid.essencePaid());
            assertEquals(card.getId(), free.cardId());
            assertThrows(IllegalArgumentException.class, () -> TestFacts.playCard(card, -1));
        }
    }
    @Test public void approvedPrintedCharacteristics() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            SingularityProtocol card = new SingularityProtocol(f.game, f.player.getId());
            assertEquals("Singularity Protocol", card.name);
            assertEquals(5, card.getCost());
            assertEquals("The first time each turn you gain {B}, Forecast 2.\n" +
                "The first time each turn you play a card for less than its printed cost, give target enemy unit -2{A}/-0{H} until end of turn and draw a card.", card.text);
        }
    }

    // --- Consolidated from AlternateVictoryAssetsTest ---

    @Test public void printedCostsAndControllerIsolation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TotalContainmentMandate dominion = f.play(new TotalContainmentMandate(f.game, f.player.getId()), f.player);
            TheUnifiedTheorem theory = f.play(new TheUnifiedTheorem(f.game, f.player.getId()), f.player);
            TotalInsurrection war = f.play(new TotalInsurrection(f.game, f.player.getId()), f.player);
            assertEquals(5, dominion.getCost());
            assertEquals(5, theory.getCost());
            assertEquals(4, war.getCost());
            assertTrue(dominion.hasKeyword(Card.Keyword.Command));
            assertFalse(theory.hasKeyword(Card.Keyword.Forecast));
            assertFalse(war.hasKeyword(Card.Keyword.Command));
            assertFalse(dominion.hasCounters("dominion", 1));
            assertFalse(war.hasCounters("assault", 1));
        }
    }

    @Test public void dominionCountsReadyAlliesAndDoesNotCountOpponent() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TotalContainmentMandate dominion = f.play(new TotalContainmentMandate(f.game, f.player.getId()), f.player);
            dominion.enterPlay();
            for (int i = 0; i < 4; i++) f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            f.game.publishFact(TestFacts.turnEnd(f.player.getId()), true);
            assertFalse(dominion.hasCounters("dominion", 1));
            f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            f.game.publishFact(TestFacts.turnEnd(f.player.getId()), true);
            assertTrue(dominion.hasCounters("dominion", 1));
            f.game.publishFact(TestFacts.turnEnd(f.opponent.getId()), true);
            assertFalse(dominion.hasCounters("dominion", 2));
        }
    }

    @Test public void assaultCountsAlliedAttackersOnlyAndClearsOnLeavingPlay() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TotalInsurrection war = f.play(new TotalInsurrection(f.game, f.player.getId()), f.player);
            war.enterPlay();
            CinderMilitant a = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant b = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant enemy = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            Arraylist<Card> attackers = new Arraylist<>();
            attackers.add(a);
            attackers.add(b);
            attackers.add(enemy);
            f.game.publishFact(TestFacts.attack(attackers), true);
            assertTrue(war.hasCounters("assault", 2));
            assertFalse(war.hasCounters("assault", 3));
            war.moveToZone(Base.Zone.Hand);
            assertFalse(war.hasCounters("assault", 1));
        }
    }
}
