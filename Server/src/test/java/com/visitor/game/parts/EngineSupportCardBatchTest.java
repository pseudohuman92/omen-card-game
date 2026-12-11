package com.visitor.game.parts;

import com.visitor.game.events.TestFacts;

import com.visitor.card.Card;
import com.visitor.sets.base.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Canonical metadata and controller isolation for three engine-support cards. */
public class EngineSupportCardBatchTest {
    @Test public void metadataMatchesApprovedCatalogue() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            SymbioticColony colony = new SymbioticColony(f.game, f.player.getId());
            WarEconomy economy = new WarEconomy(f.game, f.player.getId());
            InsurgentCommander commander = new InsurgentCommander(f.game, f.player.getId());
            assertEquals("Symbiotic Colony", colony.name);
            assertEquals(2, colony.getCost());
            assertEquals("War Economy", economy.name);
            assertEquals(2, economy.getCost());
            assertEquals("Insurgent Commander", commander.name);
            assertEquals(3, commander.getCost());
            assertEquals(2, commander.getAttack());
            assertEquals(3, commander.getHealth());
        }
    }

    @Test public void commanderTriggersOnlyForAnotherAlliedBlitzEntry() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            InsurgentCommander commander = f.play(new InsurgentCommander(f.game, f.player.getId()), f.player);
            commander.enterPlay();
            Stormtrooper ally = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            ally.addKeyword(Card.Keyword.Blitz, false);
            int before = f.opponent.damagable.getHealth();
            f.game.publishFact(TestFacts.enterPlay(ally), true);
            assertEquals(before - 1, f.opponent.damagable.getHealth());
            f.game.publishFact(TestFacts.enterPlay(new Stormtrooper(f.game, f.opponent.getId())), true);
            assertEquals(before - 1, f.opponent.damagable.getHealth());
        }
    }
}
