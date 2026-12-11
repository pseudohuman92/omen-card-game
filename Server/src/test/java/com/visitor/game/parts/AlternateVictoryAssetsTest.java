package com.visitor.game.parts;

import com.visitor.game.events.TestFacts;

import com.visitor.card.Card;
import com.visitor.helpers.Arraylist;
import com.visitor.sets.base.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Regression boundaries for the first three approved alternate-victory Assets. */
public class AlternateVictoryAssetsTest {
    @Test public void printedCostsAndControllerIsolation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            AbsoluteDominion dominion = f.play(new AbsoluteDominion(f.game, f.player.getId()), f.player);
            TheTheoryofEverything theory = f.play(new TheTheoryofEverything(f.game, f.player.getId()), f.player);
            TotalWar war = f.play(new TotalWar(f.game, f.player.getId()), f.player);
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
            AbsoluteDominion dominion = f.play(new AbsoluteDominion(f.game, f.player.getId()), f.player);
            dominion.enterPlay();
            for (int i = 0; i < 4; i++) f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            f.game.publishFact(TestFacts.turnEnd(f.player.getId()), true);
            assertFalse(dominion.hasCounters("dominion", 1));
            f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            f.game.publishFact(TestFacts.turnEnd(f.player.getId()), true);
            assertTrue(dominion.hasCounters("dominion", 1));
            f.game.publishFact(TestFacts.turnEnd(f.opponent.getId()), true);
            assertFalse(dominion.hasCounters("dominion", 2));
        }
    }

    @Test public void assaultCountsAlliedAttackersOnlyAndClearsOnLeavingPlay() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TotalWar war = f.play(new TotalWar(f.game, f.player.getId()), f.player);
            war.enterPlay();
            Stormtrooper a = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper b = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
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
