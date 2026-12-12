package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.game.events.TestFacts;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;
import com.visitor.sets.base.*;
import org.junit.Test;

import static org.junit.Assert.*;

/** Consolidated combat keyword, wave-snapshot, fight, Mobilize, and Command aura regression suite. */
public class CombatKeywordRegressionTest {

    // --- Consolidated from FirstStrikeWaveSnapshotRegressionTest ---

    @Test public void losingFirstStrikeDuringFirstWaveDoesNotDealDamageTwice() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant attacker = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            attacker.addKeyword(Card.Keyword.FirstStrike, false);
            attacker.damagable.setAttacking(f.opponent.getId());
            f.game.attackers.add(attacker.getId());
            CinderMilitant observer = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            observer.addObserver(TypedObserver.onDamage(observer, fact -> f.game.getCard(fact.sourceCardId()) == attacker && fact.targetId().equals(f.opponent.getId())
                            && fact.combat() && fact.actualAmount() > 0, fact -> attacker.removeKeyword(Card.Keyword.FirstStrike)));
            observer.enterPlay();
            int before = f.opponent.damagable.getHealth();
            f.game.dealCombatDamage();
            assertFalse(attacker.hasKeyword(Card.Keyword.FirstStrike));
            assertEquals("First-wave attacker cannot deal ordinary-wave damage", before - 1,
                    f.opponent.damagable.getHealth());
        }
    }

    @Test public void gainingFirstStrikeDuringFirstWaveDoesNotSkipOrdinaryDamage() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant first = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            first.addKeyword(Card.Keyword.FirstStrike, false);
            first.damagable.setAttacking(f.opponent.getId());
            f.game.attackers.add(first.getId());
            CinderMilitant ordinary = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            ordinary.damagable.setAttacking(f.opponent.getId());
            f.game.attackers.add(ordinary.getId());
            CinderMilitant observer = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            observer.addObserver(TypedObserver.onDamage(observer, fact -> f.game.getCard(fact.sourceCardId()) == first && fact.targetId().equals(f.opponent.getId())
                            && fact.combat() && fact.actualAmount() > 0, fact -> ordinary.addKeyword(Card.Keyword.FirstStrike, false)));
            observer.enterPlay();
            int before = f.opponent.damagable.getHealth();
            f.game.dealCombatDamage();
            assertTrue(ordinary.hasKeyword(Card.Keyword.FirstStrike));
            assertEquals("Ordinary-wave attacker remains eligible after gaining First Strike",
                    before - 2, f.opponent.damagable.getHealth());
        }
    }

    // --- Consolidated from KillerAttackEntryRegressionTest ---

    @Test public void attackerLeavingAndReenteringDuringAttackTriggerCancelsDamage() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant attacker = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant defender = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            attacker.addAttackAndHealth(0, 3, false);
            defender.addAttackAndHealth(0, 3, false);
            CinderMilitant observer = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            observer.addObserver(TypedObserver.on(observer, TypedFacts.AttackersDeclared.class, event -> true, event -> {
                        attacker.moveToZone(Base.Zone.Hand);
                        f.game.possessTo(f.player.getId(), attacker.getId(), Base.Zone.Play);
                    }));
            observer.enterPlay();
            int before = defender.getHealth();
            f.game.killerAttack(attacker.getId(), defender.getId());
            assertEquals(before, defender.getHealth());
            assertEquals(Base.Zone.Play, attacker.zone);
        }
    }

    @Test public void defenderLeavingAndReenteringDuringAttackTriggerCancelsDamage() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant attacker = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant defender = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            attacker.addAttackAndHealth(0, 3, false);
            defender.addAttackAndHealth(0, 3, false);
            CinderMilitant observer = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            observer.addObserver(TypedObserver.on(observer, TypedFacts.AttackersDeclared.class, event -> true, event -> {
                        defender.moveToZone(Base.Zone.Hand);
                        f.game.possessTo(f.opponent.getId(), defender.getId(), Base.Zone.Play);
                    }));
            observer.enterPlay();
            int before = attacker.getHealth();
            f.game.killerAttack(attacker.getId(), defender.getId());
            assertEquals(before, attacker.getHealth());
            assertEquals(Base.Zone.Play, defender.zone);
        }
    }

    // --- Consolidated from KillerWaveEntryRegressionTest ---

    @Test public void firstStrikeAttackerReentryPreventsDefenderOrdinaryRetaliation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant attacker = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant defender = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            attacker.addKeyword(Card.Keyword.FirstStrike, false);
            defender.addAttackAndHealth(0, 3, false);
            CinderMilitant observer = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            observer.addObserver(TypedObserver.onDamage(observer, fact -> f.game.getCard(fact.sourceCardId()) == attacker && fact.targetId().equals(defender.getId())
                            && fact.combat() && fact.actualAmount() > 0, fact -> {
                        attacker.moveToZone(Base.Zone.Hand);
                        f.game.possessTo(f.player.getId(), attacker.getId(), Base.Zone.Play);
                    }));
            observer.enterPlay();
            f.game.killerAttack(attacker.getId(), defender.getId());
            assertEquals(Base.Zone.Play, attacker.zone);
            assertEquals(1, attacker.getHealth());
        }
    }

    @Test public void firstStrikeDefenderReentryPreventsAttackerOrdinaryDamage() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant attacker = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant defender = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            defender.addKeyword(Card.Keyword.FirstStrike, false);
            attacker.addAttackAndHealth(0, 3, false);
            CinderMilitant observer = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            observer.addObserver(TypedObserver.onDamage(observer, fact -> f.game.getCard(fact.sourceCardId()) == defender && fact.targetId().equals(attacker.getId())
                            && fact.combat() && fact.actualAmount() > 0, fact -> {
                        defender.moveToZone(Base.Zone.Hand);
                        f.game.possessTo(f.opponent.getId(), defender.getId(), Base.Zone.Play);
                    }));
            observer.enterPlay();
            f.game.killerAttack(attacker.getId(), defender.getId());
            assertEquals(Base.Zone.Play, defender.zone);
            assertEquals(1, defender.getHealth());
        }
    }

    // --- Consolidated from FightLethalOrderingRegressionTest ---

    @Test public void invalidOrDepartedFightParticipantsAreIgnored() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant first = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant second = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            GameTestFixture.StateSnapshot before = f.snapshot();
            f.game.fight(first.getId(), java.util.UUID.randomUUID());
            f.game.fight(java.util.UUID.randomUUID(), second.getId());
            f.game.fight(first.getId(), first.getId());
            assertEquals(before, f.snapshot());
        }
    }

    @Test public void zeroAttackDeadlyDoesNotKillUndamagedUnit() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant first = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant second = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            first.damagable.setAttack(0);
            first.addKeyword(Card.Keyword.Deadly, false);
            second.damagable.setAttack(0);
            f.game.fight(first.getId(), second.getId());
            assertEquals(Base.Zone.Play, first.zone);
            assertEquals(Base.Zone.Play, second.zone);
            assertEquals(1, second.getHealth());
        }
    }

    @Test public void fightExchangesPreHitDamageAndSettlesBothLethalUnits() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant first = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant second = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            f.game.fight(first.getId(), second.getId());
            assertEquals(Base.Zone.Discard_Pile, first.zone);
            assertEquals(Base.Zone.Discard_Pile, second.zone);
        }
    }

    // --- Consolidated from PermanentAttackLifecycleTest ---

    @Test public void permanentAttackHealsOnlyAnotherAlliedUnit() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            AscendantCultivator observer = f.play(new AscendantCultivator(f.game, f.player.getId()), f.player);
            observer.enterPlay();
            CinderMilitant ally = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant enemy = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            int originalAttack = ally.getAttack();
            ally.addAttackAndHealth(1, 0, false);
            assertEquals(originalAttack + 1, ally.getAttack());
            enemy.addAttackAndHealth(1, 0, false);
            assertEquals(originalAttack + 1, ally.getAttack());
        }
    }

    // --- Consolidated from MobilizeReadyRegressionTest ---

    @Test public void suppressionStacksAndConsumesOnePerReadyStep() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant unit = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            unit.deplete();
            unit.addCounters("suppression", 2);
            assertFalse(unit.readyIndependently());
            assertFalse(unit.readyByMobilize());
            assertTrue(unit.hasCounters("suppression", 1));
            assertTrue(unit.isDepleted());
            unit.newTurn();
            assertFalse(unit.hasCounters("suppression", 1));
            assertTrue(unit.isDepleted());
            assertTrue(unit.readyByMobilize());
            assertFalse(unit.isDepleted());
        }
    }

    @Test public void mobilizeDoesNotResetAttackHistory() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant unit = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            unit.markAttackedThisTurn();
            unit.deplete();
            assertTrue(unit.readyByMobilize());
            assertTrue(unit.attackedThisTurn());
            assertFalse(unit.readyByMobilize());
        }
    }

    // --- Consolidated from MobilizeCommandCardsTest ---

    @Test public void approvedCardMetadataAndStructuredKeywords() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            DirectorateHeadquarters headquarters = new DirectorateHeadquarters(f.game, f.player.getId());
            LogisticsCoordinator coordinator = new LogisticsCoordinator(f.game, f.player.getId());
            assertEquals(4, headquarters.getCost());
            assertEquals(3, coordinator.getCost());
            assertTrue(headquarters.hasKeyword(Card.Keyword.Command));
            assertTrue(coordinator.hasKeyword(Card.Keyword.Command));
            assertEquals(1, coordinator.getKeywordValue(Card.Keyword.Mobilize));
            assertTrue(coordinator.subtypes.contains(Card.CardSubtype.Officer));
        }
    }

    @Test public void headquartersCommandSixAuraRecalculates() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            DirectorateHeadquarters h = f.play(new DirectorateHeadquarters(f.game, f.player.getId()), f.player);
            CinderMilitant[] units = new CinderMilitant[6];
            for (int i = 0; i < units.length; i++) units[i] = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            assertEquals(2, h.getContinuousAttackBonusFor(units[0]));
            assertEquals(2, h.getContinuousHealthBonusFor(units[0]));
            units[5].deplete();
            assertEquals(0, h.getContinuousAttackBonusFor(units[0]));
            assertEquals(0, h.getContinuousHealthBonusFor(units[0]));
            CinderMilitant enemy = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            assertEquals(0, h.getContinuousAttackBonusFor(enemy));
        }
    }

    @Test public void coordinatorCommandThreeExcludesItself() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            LogisticsCoordinator coordinator = f.play(new LogisticsCoordinator(f.game, f.player.getId()), f.player);
            CinderMilitant a = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant b = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant c = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            assertEquals(1, coordinator.getContinuousHealthBonusFor(a));
            c.deplete();
            assertEquals(0, coordinator.getContinuousHealthBonusFor(a));
            assertEquals(0, coordinator.getContinuousHealthBonusFor(coordinator));
        }
    }

    @Test public void coordinatorObservesMobilizeOnlyOnAlliedUnits() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            LogisticsCoordinator coordinator = f.play(new LogisticsCoordinator(f.game, f.player.getId()), f.player);
            coordinator.enterPlay();
            CinderMilitant ally = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant enemy = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            int shield = ally.getShield();
            f.game.publishFact(TestFacts.mobilized(coordinator.getId(), ally), true);
            assertEquals(shield + 1, ally.getShield());
            int enemyShield = enemy.getShield();
            f.game.publishFact(TestFacts.mobilized(coordinator.getId(), enemy), true);
            assertEquals(enemyShield, enemy.getShield());
        }
    }

    // --- Consolidated from CommandAuraRegressionTest ---

    @Test public void commanderCommandAuraTracksReadyAllies() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            AegisCommander source = f.play(new AegisCommander(f.game, f.player.getId()), f.player);
            CinderMilitant first = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant second = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            assertEquals(1, source.getContinuousAttackBonusFor(first));
            second.deplete();
            assertEquals(0, source.getContinuousAttackBonusFor(first));
            assertEquals(0, source.getContinuousHealthBonusFor(first));
        }
    }

    @Test public void highCommanderThresholdsStackAndExcludeSource() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            AegisSectorDirector source = f.play(new AegisSectorDirector(f.game, f.player.getId()), f.player);
            CinderMilitant first = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant second = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant third = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            assertEquals(2, source.getContinuousAttackBonusFor(first));
            assertEquals(2, source.getContinuousHealthBonusFor(first));
            third.deplete();
            assertEquals(1, source.getContinuousAttackBonusFor(first));
            second.deplete();
            assertEquals(0, source.getContinuousHealthBonusFor(first));
            assertEquals(0, source.getContinuousAttackBonusFor(source));
            CinderMilitant enemy = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            assertEquals(0, source.getContinuousAttackBonusFor(enemy));
        }
    }
}
