package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.game.events.TestFacts;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types.Knowledge;
import com.visitor.sets.base.*;
import com.visitor.sets.set2.*;
import java.util.UUID;
import org.junit.Test;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.protocol.Types.Knowledge.BLUE;
import static org.junit.Assert.*;

/** Consolidated creation-tome, engine-support, Purple utility, Shield recycling, and Blue collective card-batch regressions. */
public class CardBatchMechanicsRegressionTest {

    // --- Consolidated from AcquisitionTomeBatchTest ---

    @Test public void forbiddenTestamentCreatesUnplayedContract() throws Exception {
        verify(PURPLE, 0, 0, InfernalContract.class);
    }
    @Test public void ballisticTheoryCreatesDetonationForBothChoices() throws Exception {
        verify(BLUE, 1, 0, PrecisionDetonation.class);
        verify(RED, 1, 0, PrecisionDetonation.class);
    }
    @Test public void ritesOfRuinCreatesUnplayedBargainForBothChoices() throws Exception {
        verify(PURPLE, 2, 0, DesperateBargain.class);
        verify(RED, 2, 0, DesperateBargain.class);
    }
    private void verify(Knowledge choice, int tomeKind, int expectedDebt,
                        Class<? extends Card> expectedClass) throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            UUID owner = f.player.getId();
            Card tome = tomeKind == 0 ? new TheForbiddenTestament(f.game, owner)
                    : tomeKind == 1 ? new BallisticTheory(f.game, owner)
                    : new RitesofRuin(f.game, owner);
            f.hand(tome, f.player);
            int handSize = f.player.hand.size();
            int deckSize = f.player.deck.size();
            int energy = f.player.getEnergy();
            int maximum = f.player.getMaxEnergy();
            int knowledge = f.player.getKnowledgeCount(choice);
            int opponentDebt = f.game.getDebtDue(f.opponent.getId());
            assertTrue(tome.canStudy());
            tome.study(f.player, true, new CounterMap<>(choice, 1));
            assertEquals(handSize, f.player.hand.size());
            assertFalse(f.player.hand.contains(tome));
            Card created = null;
            for (Card card : f.player.hand)
                if (expectedClass.isInstance(card)) created = card;
            assertNotNull(created);
            assertEquals(owner, created.controller);
            assertEquals(Base.Zone.Hand, created.zone);
            assertNotEquals(tome.getId(), created.getId());
            assertEquals(deckSize, f.player.deck.size());
            assertEquals(energy + 1, f.player.getEnergy());
            assertEquals(maximum + 1, f.player.getMaxEnergy());
            assertEquals(knowledge + 1, f.player.getKnowledgeCount(choice));
            assertEquals(expectedDebt, f.game.getDebtDue(owner));
            assertEquals(opponentDebt, f.game.getDebtDue(f.opponent.getId()));
        }
    }

    // --- Consolidated from EngineSupportCardBatchTest ---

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
            CinderMilitant ally = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            ally.addKeyword(Card.Keyword.Blitz, false);
            int before = f.opponent.damagable.getHealth();
            f.game.publishFact(TestFacts.enterPlay(ally), true);
            assertEquals(before - 1, f.opponent.damagable.getHealth());
            f.game.publishFact(TestFacts.enterPlay(new CinderMilitant(f.game, f.opponent.getId())), true);
            assertEquals(before - 1, f.opponent.damagable.getHealth());
        }
    }

    // --- Consolidated from PurpleUtilityCardBatchTest ---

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
            CinderMilitant allied = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant enemy = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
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

    // --- Consolidated from BarrierRecyclingSystemTest ---

    @Test public void printedCharacteristicsMatchCatalogue() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            BarrierRecyclingSystem asset = new BarrierRecyclingSystem(f.game, f.player.getId());
            assertEquals(3, asset.getCost());
            assertEquals("Barrier Recycling System", asset.name);
            assertEquals("The first time each turn an allied unit's Shield absorbs damage, gain {1} this turn.\n{Y}{Y}{Y} - Also draw a card.", asset.text);
        }
    }

    @Test public void firstAlliedShieldAbsorptionGrantsEssenceAndDrawOnlyOnce() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            f.player.addKnowledge(new com.visitor.helpers.CounterMap<>(com.visitor.protocol.Types.Knowledge.YELLOW, 3));
            BarrierRecyclingSystem asset = f.play(new BarrierRecyclingSystem(f.game, f.player.getId()), f.player);
            asset.enterPlay();
            CinderMilitant ally = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant enemy = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            int energy = f.player.getEnergy();
            int hand = f.player.hand.size();
            f.game.publishFact(TestFacts.shieldDamageAbsorbed(enemy, 1), true);
            assertEquals(energy, f.player.getEnergy());
            assertEquals(hand, f.player.hand.size());
            f.game.publishFact(TestFacts.shieldDamageAbsorbed(ally, 1), true);
            assertEquals(energy + 1, f.player.getEnergy());
            assertEquals(hand + 1, f.player.hand.size());
            f.game.publishFact(TestFacts.shieldDamageAbsorbed(ally, 1), true);
            assertEquals(energy + 1, f.player.getEnergy());
            assertEquals(hand + 1, f.player.hand.size());
        }
    }

    // --- Consolidated from NeuralCollectiveTest ---

    @Test public void insightPlayBuffsOnlyTheControllerCollective() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            NeuralCollective collective = f.play(new NeuralCollective(f.game, f.player.getId()), f.player);
            collective.enterPlay();
            assertEquals(3, collective.getCost());
            assertEquals(2, collective.getAttack());
            Card insight = f.hand(new CinderMilitant(f.game, f.player.getId()), f.player);
            insight.addKeyword(Card.Keyword.Insight, false);
            f.game.publishFact(TestFacts.playCard(insight), true);
            assertEquals(3, collective.getAttack());
            f.game.publishFact(TestFacts.playCard(f.hand(new CinderMilitant(f.game, f.player.getId()), f.player)), true);
            assertEquals(3, collective.getAttack());
            Card opponent = f.hand(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            opponent.addKeyword(Card.Keyword.Insight, false);
            f.game.publishFact(TestFacts.playCard(opponent), true);
            assertEquals(3, collective.getAttack());
        }
    }

    @Test public void auraIsLiveAtFiveBlueAndNeverBuffsItself() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            NeuralCollective collective = f.play(new NeuralCollective(f.game, f.player.getId()), f.player);
            collective.enterPlay();
            CinderMilitant ally = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            ally.addKeyword(Card.Keyword.Insight, false);
            CinderMilitant opponent = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            opponent.addKeyword(Card.Keyword.Insight, false);
            assertEquals(0, collective.getContinuousAttackBonusFor(ally));
            f.game.addKnowledge(f.player.getId(), new CounterMap<>(BLUE, 5));
            assertEquals(1, collective.getContinuousAttackBonusFor(ally));
            assertEquals(1, collective.getContinuousHealthBonusFor(ally));
            assertEquals(0, collective.getContinuousAttackBonusFor(collective));
            assertEquals(0, collective.getContinuousAttackBonusFor(opponent));
        }
    }
}
