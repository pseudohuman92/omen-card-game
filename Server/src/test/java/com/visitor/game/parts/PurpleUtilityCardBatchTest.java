package com.visitor.game.parts;

import com.visitor.game.events.TestFacts;

import com.visitor.card.Card;
import com.visitor.sets.base.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Approved Purple utility cards: intrinsic Debt and uncapped sacrifice payoff. */
public class PurpleUtilityCardBatchTest {
    @Test public void deathWarrantHasPrintedDebtAndFastRemovalText() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            DeathWarrant warrant = new DeathWarrant(f.game, f.player.getId());
            assertEquals("Death Warrant", warrant.name);
            assertEquals(1, warrant.getCost());
            assertEquals(4, warrant.getKeywordValue(Card.Keyword.Debt));
            assertEquals("Destroy target enemy unit.", warrant.text);
            assertEquals(0, f.game.getDebtDue(f.player.getId()));
        }
    }

    @Test public void economyOfSoulsOnlyRewardsAlliedUnitSacrificesRepeatedly() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            EconomyofSouls economy = f.play(new EconomyofSouls(f.game, f.player.getId()), f.player);
            economy.enterPlay();
            assertEquals(2, economy.getCost());
            assertEquals("Whenever you sacrifice an allied unit, gain {1} this turn. This ability triggers at most three times each turn.", economy.text);
            Stormtrooper allied = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            int before = f.player.getEnergy();
            f.game.publishFact(TestFacts.sacrifice(enemy), true);
            assertEquals(before, f.player.getEnergy());
            f.game.publishFact(TestFacts.sacrifice(allied), true);
            assertEquals(before + 1, f.player.getEnergy());
            f.game.publishFact(TestFacts.sacrifice(allied), true);
            assertEquals(before + 2, f.player.getEnergy());
            assertEquals(0, f.opponent.getEnergy());
        }
    }
}
