package com.visitor.game.parts;

import com.visitor.game.events.TestFacts;

import com.visitor.sets.base.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Real damage, permanent growth and threshold checks on authoritative engine objects. */
public class CardLifecycleThresholdRegressionTest {
    @Test public void overseerHealsOnlyOtherAlliedPermanentAttackGains() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            AscendantCultivator observer = f.play(new AscendantCultivator(f.game, f.player.getId()), f.player);
            observer.enterPlay();
            CinderMilitant ally = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant enemy = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            ally.addAttackAndHealth(0, 2, false);
            f.game.dealDamage(enemy.getId(), ally.getId(), 1);
            f.game.flushFacts();
            int wounded = ally.getHealth();
            assertTrue(wounded < ally.getMaxHealth());
            ally.addAttackAndHealth(1, 0, true);
            f.game.flushFacts();
            assertEquals(wounded, ally.getHealth());
            enemy.addAttackAndHealth(1, 0, false);
            f.game.flushFacts();
            assertEquals(wounded, ally.getHealth());
            ally.addAttackAndHealth(1, 0, false);
            f.game.flushFacts();
            assertEquals(wounded + 1, ally.getHealth());
        }
    }

    @Test public void dominionAndTotalWarThresholdsRequireControllerTurnAndEnoughCounters() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TotalContainmentMandate dominion = f.play(new TotalContainmentMandate(f.game, f.player.getId()), f.player);
            TotalInsurrection war = f.play(new TotalInsurrection(f.game, f.player.getId()), f.player);
            dominion.enterPlay();
            war.enterPlay();
            dominion.addCounters("dominion", 4);
            war.addCounters("assault", 24);
            f.game.publishFact(TestFacts.turnEnd(f.opponent.getId()), true);
            assertFalse(f.game.isEnded());
            f.game.publishFact(TestFacts.turnEnd(f.player.getId()), true);
            assertFalse(f.game.isEnded());
            assertTrue(dominion.hasCounters("dominion", 4));
            assertTrue(war.hasCounters("assault", 24));
        }
    }

    @Test public void finalEvolutionRejectsOrdinaryUntransformedUnits() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TheFinalEvolution evolution = f.play(new TheFinalEvolution(f.game, f.player.getId()), f.player);
            evolution.enterPlay();
            for (int i = 0; i < 3; i++) {
                CinderMilitant unit = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
                unit.addAttackAndHealth(10, 10, false);
            }
            f.game.flushFacts();
            f.game.publishFact(TestFacts.turnEnd(f.player.getId()), true);
            assertFalse(f.game.isEnded());
        }
    }
    @Test public void overseerDrawsOnlyForOtherAlliedUnitTransformOncePerGlobalTurn() throws Exception {
        final int[] draws = {0};
        Game recording = new Game() {
            @Override public com.visitor.helpers.Arraylist<java.util.UUID> draw(java.util.UUID playerId, int count) {
                draws[0] += count;
                return new com.visitor.helpers.Arraylist<>();
            }
        };
        try (GameTestFixture f = new GameTestFixture(recording)) {
            AscendantCultivator observer = f.play(new AscendantCultivator(f.game, f.player.getId()), f.player);
            observer.enterPlay();
            TheIronCitadel asset = f.play(new TheIronCitadel(f.game, f.player.getId()), f.player);
            ApexPredator ally = f.play(new ApexPredator(f.game, f.player.getId()), f.player);
            ApexPredator enemy = f.play(new ApexPredator(f.game, f.opponent.getId()), f.opponent);
            f.game.publishFact(TestFacts.transform(asset, "base.CitadelConstructionSite", "base.TheIronCitadel"), true);
            f.game.publishFact(TestFacts.transform(enemy, "base.AlphaPredator", "base.ApexPredator"), true);
            assertEquals("Asset and enemy Transform must not consume the draw", 0, draws[0]);
            com.visitor.game.events.EventFact alliedTransform = TestFacts.transform(ally, "base.AlphaPredator", "base.ApexPredator");
            f.game.publishFact(alliedTransform, true);
            f.game.publishFact(alliedTransform, true);
            assertEquals("Only the first allied unit Transform draws", 1, draws[0]);
            java.lang.reflect.Field turnCount = Base.class.getDeclaredField("turnCount");
            turnCount.setAccessible(true);
            turnCount.setInt(f.game, f.game.currentGlobalTurn() + 1);
            f.game.publishFact(alliedTransform, true);
            assertEquals("Next global turn permits a new draw", 2, draws[0]);
        }
    }

    @Test public void barrierRecyclingRewardsFirstAlliedUnitShieldAbsorptionPerGlobalTurn() throws Exception {
        final int[] draws = {0};
        Game recording = new Game() {
            @Override public com.visitor.helpers.Arraylist<java.util.UUID> draw(java.util.UUID playerId, int count) {
                draws[0] += count;
                return new com.visitor.helpers.Arraylist<>();
            }
        };
        try (GameTestFixture f = new GameTestFixture(recording)) {
            f.player.addKnowledge(new com.visitor.helpers.CounterMap<>(com.visitor.protocol.Types.Knowledge.YELLOW, 3));
            BarrierRecyclingSystem system = f.play(new BarrierRecyclingSystem(f.game, f.player.getId()), f.player);
            system.enterPlay();
            CinderMilitant ally = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant enemy = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            f.game.publishFact(TestFacts.shieldDamageAbsorbed(enemy, 1), true);
            assertEquals(0, draws[0]);
            f.game.publishFact(TestFacts.shieldDamageAbsorbed(ally, 1), true);
            f.game.publishFact(TestFacts.shieldDamageAbsorbed(ally, 1), true);
            assertEquals(1, draws[0]);
            // The opponent's turn is still a new global turn, even without a controller Turn_Start event.
            java.lang.reflect.Field turnCount = Base.class.getDeclaredField("turnCount");
            turnCount.setAccessible(true);
            turnCount.setInt(f.game, f.game.currentGlobalTurn() + 1);
            f.game.publishFact(TestFacts.shieldDamageAbsorbed(ally, 1), true);
            assertEquals(2, draws[0]);
        }
    }

    @Test public void sharedFirstTimeEachTurnGateDoesNotResetAtControllerTurnStartOrReentry() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            WarEconomy economy = f.play(new WarEconomy(f.game, f.player.getId()), f.player);
            economy.enterPlay();
            CinderMilitant ally = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            com.visitor.game.events.EventFact hit = TestFacts.damage(ally, f.opponent.getId(), new com.visitor.card.containers.Damage(1, false, true));
            int initial = f.player.getEnergy();
            f.game.publishFact(hit, true);
            int rewarded = f.player.getEnergy();
            assertEquals(initial + 2, rewarded);
            f.game.publishFact(TestFacts.turnStart(f.player.getId()), true);
            f.game.publishFact(hit, true);
            assertEquals("Same global turn must not reward twice", rewarded, f.player.getEnergy());
            java.lang.reflect.Field turnCount = Base.class.getDeclaredField("turnCount");
            turnCount.setAccessible(true);
            turnCount.setInt(f.game, f.game.currentGlobalTurn() + 1);
            f.game.publishFact(hit, true);
            assertEquals(rewarded + 2, f.player.getEnergy());
        }
    }

}
