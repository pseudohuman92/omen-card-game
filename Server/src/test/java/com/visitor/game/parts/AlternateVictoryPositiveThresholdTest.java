package com.visitor.game.parts;

import com.visitor.game.Event;
import com.visitor.sets.base.*;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

/** Observe actual alternate-win callbacks without closing the test match. */
public class AlternateVictoryPositiveThresholdTest {
    private static class RecordingGame extends Game {
        UUID losingPlayer;
        Boolean winningFlag;
        @Override public void gameEnd(UUID playerId, boolean win) {
            losingPlayer = playerId;
            winningFlag = win;
        }
    }

    @Test public void dominionWinsAtFiveCountersOnlyOnOwnersEnd() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            AbsoluteDominion dominion = f.play(new AbsoluteDominion(game, f.player.getId()), f.player);
            dominion.enterPlay();
            dominion.addCounters("dominion", 5);
            game.addEvent(Event.turnEnd(f.opponent.getId()), true);
            assertNull(game.losingPlayer);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(f.player.getId(), game.losingPlayer);
            assertEquals(Boolean.TRUE, game.winningFlag);
        }
    }

    @Test public void assaultVictoryRequiresTwentyFiveCounters() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 24);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull(game.losingPlayer);
            war.addCounters("assault", 1);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(f.player.getId(), game.losingPlayer);
        }
    }

    @Test public void soulVictoryRequiresTwentyCounters() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheGreatOffering offering = f.play(new TheGreatOffering(game, f.player.getId()), f.player);
            offering.enterPlay();
            offering.addCounters("soul", 19);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull(game.losingPlayer);
            offering.addCounters("soul", 1);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(f.player.getId(), game.losingPlayer);
        }
    }

    @Test public void blueKnowledgeVictoryRequiresFifteenAndOwnersTurn() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheTheoryofEverything theory = f.play(new TheTheoryofEverything(game, f.player.getId()), f.player);
            theory.enterPlay();
            game.addKnowledge(f.player.getId(), new com.visitor.helpers.CounterMap<>(
                    com.visitor.protocol.Types.Knowledge.BLUE, 14));
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull(game.losingPlayer);
            game.addKnowledge(f.player.getId(), new com.visitor.helpers.CounterMap<>(
                    com.visitor.protocol.Types.Knowledge.BLUE, 1));
            game.addEvent(Event.turnEnd(f.opponent.getId()), true);
            assertNull(game.losingPlayer);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(f.player.getId(), game.losingPlayer);
        }
    }

    @Test public void finalEvolutionWinsWithThreeActualTransformedSevenSevenUnits() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheFinalEvolution evolution = f.play(new TheFinalEvolution(game, f.player.getId()), f.player);
            evolution.enterPlay();
            java.util.ArrayList<com.visitor.card.Card> evolvedUnits = new java.util.ArrayList<>();
            for (int i = 0; i < 3; i++) {
                com.visitor.sets.base.EvolutionaryIncubator incubator = f.play(
                        new com.visitor.sets.base.EvolutionaryIncubator(game, f.player.getId()), f.player);
                for (int turn = 0; turn < 3; turn++)
                    incubator.getTransformProgress().creditEvent(1);
                assertTrue(game.enqueuePendingTransform(new com.visitor.game.PendingTransform(
                        incubator, "base.EvolutionaryIncubator", "base.TheProgenitor")));
                game.changePhase();
                com.visitor.card.Card evolved = game.getCard(incubator.getId());
                assertTrue(evolved instanceof com.visitor.sets.base.TheProgenitor);
                assertTrue(evolved.getTransformProgress().isTransformed());
                evolved.addAttackAndHealth(2, 1, false);
                evolvedUnits.add(evolved);
            }
            assertEquals(3, evolvedUnits.size());
            game.addEvent(Event.turnEnd(f.opponent.getId()), true);
            assertNull(game.losingPlayer);
            com.visitor.card.Card wounded = evolvedUnits.get(2);
            assertTrue(wounded.getHealth() >= 8);
            int maxHealth = wounded.getMaxHealth();
            int lostHealth = wounded.getHealth() - 6;
            wounded.loseHealth(lostHealth);
            assertEquals(maxHealth, wounded.getMaxHealth());
            assertEquals(6, wounded.getHealth());
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("Current Health 6 must not satisfy the 7-Health threshold", game.losingPlayer);
            wounded.heal(lostHealth);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(f.player.getId(), game.losingPlayer);
        }
    }

    @Test public void copiedTransformedFormsCountAsDistinctEligibleUnits() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheFinalEvolution evolution = f.play(new TheFinalEvolution(game, f.player.getId()), f.player);
            evolution.enterPlay();
            EvolutionaryIncubator incubator = f.play(new EvolutionaryIncubator(game, f.player.getId()), f.player);
            assertTrue(game.enqueuePendingTransform(new com.visitor.game.PendingTransform(
                    incubator, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            game.changePhase();
            com.visitor.card.Card evolved = game.getCard(incubator.getId());
            assertTrue(evolved.getTransformProgress().isTransformed());
            evolved.addAttackAndHealth(2, 1, false);
            com.visitor.card.Card copyOne = f.play(evolved.freshCopy(f.player.getId()), f.player);
            com.visitor.card.Card copyTwo = f.play(evolved.freshCopy(f.player.getId()), f.player);
            assertNotEquals(evolved.getId(), copyOne.getId());
            assertNotEquals(copyOne.getId(), copyTwo.getId());
            assertTrue(copyOne.getTransformProgress().isTransformed());
            assertTrue(copyTwo.getTransformProgress().isTransformed());
            copyOne.addAttackAndHealth(2, 1, false);
            copyTwo.addAttackAndHealth(2, 1, false);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("Copies of evolved forms count without transforming themselves",
                    f.player.getId(), game.losingPlayer);
        }
    }
    @Test public void generatedOnlyUnitsWithoutTransformHistoryDoNotQualify() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheFinalEvolution evolution = f.play(new TheFinalEvolution(game, f.player.getId()), f.player);
            evolution.enterPlay();
            for (int i = 0; i < 3; i++) {
                TheProgenitor generated = f.play(new TheProgenitor(game, f.player.getId()), f.player);
                generated.addAttackAndHealth(2, 1, false);
                assertFalse(generated.getTransformProgress().isTransformed());
                assertTrue(generated.getAttack() >= 7 && generated.getHealth() >= 7);
            }
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("Generated-only form without transformed provenance is ineligible", game.losingPlayer);
        }
    }

    @Test public void transformedOpponentCopyDoesNotCountForAlliedVictory() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheFinalEvolution evolution = f.play(new TheFinalEvolution(game, f.player.getId()), f.player);
            evolution.enterPlay();
            EvolutionaryIncubator incubator = f.play(new EvolutionaryIncubator(game, f.player.getId()), f.player);
            assertTrue(game.enqueuePendingTransform(new com.visitor.game.PendingTransform(
                    incubator, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            game.changePhase();
            com.visitor.card.Card evolved = game.getCard(incubator.getId());
            assertTrue(evolved.getTransformProgress().isTransformed());
            evolved.addAttackAndHealth(2, 1, false);
            com.visitor.card.Card ally = f.play(evolved.freshCopy(f.player.getId()), f.player);
            com.visitor.card.Card enemy = f.play(evolved.freshCopy(f.opponent.getId()), f.opponent);
            ally.addAttackAndHealth(2, 1, false);
            enemy.addAttackAndHealth(2, 1, false);
            assertTrue(enemy.getTransformProgress().isTransformed());
            assertTrue(enemy.getAttack() >= 7 && enemy.getHealth() >= 7);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("Opponent transformed copies must not complete allied victory", game.losingPlayer);
        }
    }
    @Test public void destroyedSoulAssetCannotWinWithStoredThreshold() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheGreatOffering offering = f.play(new TheGreatOffering(game, f.player.getId()), f.player);
            offering.enterPlay();
            offering.addCounters("soul", 20);
            game.destroy(offering.getId());
            game.processEvents();
            assertNotEquals(Base.Zone.Play, offering.zone);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("Destroyed victory source cannot win", game.losingPlayer);
        }
    }

    @Test public void destroyedKnowledgeAssetCannotWinWithSufficientKnowledge() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheTheoryofEverything theory = f.play(new TheTheoryofEverything(game, f.player.getId()), f.player);
            theory.enterPlay();
            game.addKnowledge(f.player.getId(), new com.visitor.helpers.CounterMap<>(
                    com.visitor.protocol.Types.Knowledge.BLUE, 15));
            game.destroy(theory.getId());
            game.processEvents();
            assertNotEquals(Base.Zone.Play, theory.zone);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("Knowledge alone cannot win without its source Asset", game.losingPlayer);
        }
    }
    @Test public void totalWarCountsOnlyAlliedAttackersAndRequiresTwentyFive() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 23);
            Stormtrooper ally = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            Stormtrooper enemy = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            com.visitor.helpers.Arraylist<com.visitor.card.Card> attackers = new com.visitor.helpers.Arraylist<>();
            attackers.add(ally);
            attackers.add(enemy);
            game.addEvent(Event.attack(attackers), true);
            assertTrue("Only allied attacker earns an assault counter", war.hasCounters("assault", 24));
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull(game.losingPlayer);
            com.visitor.helpers.Arraylist<com.visitor.card.Card> alliedAttack = new com.visitor.helpers.Arraylist<>();
            alliedAttack.add(ally);
            game.addEvent(Event.attack(alliedAttack), true);
            assertTrue(war.hasCounters("assault", 25));
            game.addEvent(Event.turnEnd(f.opponent.getId()), true);
            assertNull(game.losingPlayer);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(f.player.getId(), game.losingPlayer);
        }
    }
    @Test public void destroyedDominionCannotWinWithFiveCounters() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            AbsoluteDominion dominion = f.play(new AbsoluteDominion(game, f.player.getId()), f.player);
            dominion.enterPlay();
            dominion.addCounters("dominion", 5);
            game.destroy(dominion.getId());
            game.processEvents();
            assertNotEquals(Base.Zone.Play, dominion.zone);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("Removed dominion source cannot claim victory", game.losingPlayer);
        }
    }

    @Test public void destroyedTotalWarCannotWinWithTwentyFiveCounters() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            game.destroy(war.getId());
            game.processEvents();
            assertNotEquals(Base.Zone.Play, war.zone);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("Removed assault source cannot claim victory", game.losingPlayer);
        }
    }
    @Test public void acceptedKillerAttackCountsOnceAndRejectedTargetsDoNotCount() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 23);
            Stormtrooper attacker = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            Stormtrooper defender = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            defender.addAttackAndHealth(0, 20, false);
            game.killerAttack(attacker.getId(), attacker.getId());
            assertTrue("Same-controller target rejected", war.hasCounters("assault", 23));
            game.killerAttack(attacker.getId(), defender.getId());
            assertTrue("Accepted Killer attack counts once, not once per damage wave",
                    war.hasCounters("assault", 24));
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull(game.losingPlayer);
        }
    }
    @Test public void killerRejectsOffPlayAndNonUnitTargetsWithoutAssault() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 23);
            Stormtrooper attacker = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            Stormtrooper offPlay = f.hand(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            TheGreatOffering enemyAsset = f.play(new TheGreatOffering(game, f.opponent.getId()), f.opponent);
            enemyAsset.enterPlay();
            game.killerAttack(attacker.getId(), offPlay.getId());
            game.killerAttack(attacker.getId(), enemyAsset.getId());
            assertTrue("Neither an off-Play unit nor an enemy Asset is a legal Killer target",
                    war.hasCounters("assault", 23));
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull(game.losingPlayer);
        }
    }

    @Test public void removedFinalEvolutionCannotWinWithThreeQualifiedUnits() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheFinalEvolution evolution = f.play(new TheFinalEvolution(game, f.player.getId()), f.player);
            evolution.enterPlay();
            for (int i = 0; i < 3; i++) {
                EvolutionaryIncubator incubator = f.play(new EvolutionaryIncubator(game, f.player.getId()), f.player);
                assertTrue(game.enqueuePendingTransform(new com.visitor.game.PendingTransform(
                        incubator, "base.EvolutionaryIncubator", "base.TheProgenitor")));
                game.changePhase();
                com.visitor.card.Card evolved = game.getCard(incubator.getId());
                assertTrue(evolved.getTransformProgress().isTransformed());
                evolved.addAttackAndHealth(2, 1, false);
                assertTrue(evolved.getAttack() >= 7 && evolved.getHealth() >= 7);
            }
            game.destroy(evolution.getId());
            game.processEvents();
            assertNotEquals(Base.Zone.Play, evolution.zone);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("Qualifying evolved units cannot win after source Asset leaves Play", game.losingPlayer);
        }
    }
    @Test public void terminalKillerAttackDoesNotAwardAssaultOrDealDamage() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TotalWar war = f.play(new TotalWar(f.game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 23);
            Stormtrooper attacker = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper defender = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            int beforeHealth = defender.getHealth();
            java.lang.reflect.Field ended = Base.class.getDeclaredField("ended");
            ended.setAccessible(true);
            ended.setBoolean(f.game, true);
            f.game.killerAttack(attacker.getId(), defender.getId());
            assertTrue("Terminal match cannot earn an assault counter", war.hasCounters("assault", 23));
            assertEquals("Terminal match cannot deal Killer damage", beforeHealth, defender.getHealth());
        }
    }
    @Test public void simultaneousAlternateClaimsAwardCurrentTurnPlayer() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            Stormtrooper first = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            Stormtrooper second = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            first.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, first, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.player.getId())));
            second.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, second, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.opponent.getId())));
            first.enterPlay();
            second.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(f.player.getId(), game.losingPlayer);
            assertEquals(Boolean.TRUE, game.winningFlag);
            game.losingPlayer = null;
            f.setPhase(com.visitor.protocol.Types.Phase.MAIN_BEFORE,
                    f.opponent.getId(), f.opponent.getId());
            game.addEvent(Event.turnEnd(f.opponent.getId()), true);
            assertEquals(f.opponent.getId(), game.losingPlayer);
        }
    }

    @Test public void singleAlternateClaimRetainsItsWinner() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            Stormtrooper claimant = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            claimant.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, claimant, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.opponent.getId())));
            claimant.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("A sole claim wins even on the other player's turn",
                    f.opponent.getId(), game.losingPlayer);
        }
    }
    @Test public void nestedEventClaimsResolveInIndependentCheckpoints() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            java.util.ArrayList<UUID> winners = new java.util.ArrayList<>();
            Stormtrooper outer = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            Stormtrooper inner = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            outer.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, outer, Event.EventType.Turn_End, e -> true, e -> {
                        game.claimAlternateVictory(f.player.getId());
                        game.addEvent(Event.turnStart(f.opponent.getId()), true);
                        winners.add(game.losingPlayer);
                    }));
            inner.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, inner, Event.EventType.Turn_Start, e -> true,
                    e -> game.claimAlternateVictory(f.opponent.getId())));
            outer.enterPlay();
            inner.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("Nested event resolves its sole claim independently",
                    f.opponent.getId(), winners.get(0));
            assertEquals("Outer event then resolves its original claim",
                    f.player.getId(), game.losingPlayer);
        }
    }

    @Test public void separateQueuedEventsDoNotCombineOpposingVictoryClaims() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            Stormtrooper first = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            Stormtrooper second = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            first.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, first, Event.EventType.Turn_Start, e -> true,
                    e -> game.claimAlternateVictory(f.player.getId())));
            second.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, second, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.opponent.getId())));
            first.enterPlay();
            second.enterPlay();
            game.addEvent(Event.turnStart(f.player.getId()), true);
            assertEquals(f.player.getId(), game.losingPlayer);
            game.losingPlayer = null;
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("A later separate event retains its sole opposing claimant",
                    f.opponent.getId(), game.losingPlayer);
        }
    }
    @Test public void duplicateSamePlayerClaimsDoNotCreateFalseSimultaneousVictory() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            Stormtrooper first = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            Stormtrooper second = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            first.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, first, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.opponent.getId())));
            second.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, second, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.opponent.getId())));
            first.enterPlay();
            second.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("Repeated claims from one player remain a sole claimant",
                    f.opponent.getId(), game.losingPlayer);
            assertEquals(Boolean.TRUE, game.winningFlag);
        }
    }
    @Test public void ordinaryDefeatPreemptsLaterAlternateVictoryClaim() throws Exception {
        RecordingGame game = new RecordingGame() {
            @Override public void gameEnd(UUID playerId, boolean win) {
                super.gameEnd(playerId, win);
                try {
                    java.lang.reflect.Field ended = Base.class.getDeclaredField("ended");
                    ended.setAccessible(true);
                    ended.setBoolean(this, true);
                } catch (ReflectiveOperationException failure) {
                    throw new AssertionError(failure);
                }
            }
        };
        try (GameTestFixture f = new GameTestFixture(game)) {
            Stormtrooper first = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            Stormtrooper later = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            first.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, first, Event.EventType.Turn_End, e -> true,
                    e -> game.gameEnd(f.player.getId(), false)));
            later.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, later, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.opponent.getId())));
            first.enterPlay();
            later.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("Ordinary defeat resolves without becoming an alternate-win claim",
                    f.player.getId(), game.losingPlayer);
            assertEquals(Boolean.FALSE, game.winningFlag);
        }
    }
    @Test public void ordinaryDefeatPreemptsEarlierPendingAlternateClaim() throws Exception {
        RecordingGame game = new RecordingGame() {
            @Override public void gameEnd(UUID playerId, boolean win) {
                super.gameEnd(playerId, win);
                try {
                    java.lang.reflect.Field ended = Base.class.getDeclaredField("ended");
                    ended.setAccessible(true);
                    ended.setBoolean(this, true);
                } catch (ReflectiveOperationException failure) {
                    throw new AssertionError(failure);
                }
            }
        };
        try (GameTestFixture f = new GameTestFixture(game)) {
            Stormtrooper claimant = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            Stormtrooper defeat = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            claimant.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, claimant, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.player.getId())));
            defeat.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, defeat, Event.EventType.Turn_End, e -> true,
                    e -> game.gameEnd(f.player.getId(), false)));
            claimant.enterPlay();
            defeat.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("Immediate ordinary defeat overrides an unresolved alternate claim",
                    f.player.getId(), game.losingPlayer);
            assertEquals(Boolean.FALSE, game.winningFlag);
        }
    }
    @Test public void removedSourceInvalidatesPendingAssaultVictoryAtCheckpoint() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            Stormtrooper remover = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            remover.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, remover, Event.EventType.Turn_End, e -> true,
                    e -> game.destroy(war.getId())));
            remover.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNotEquals(Base.Zone.Play, war.zone);
            assertNull("Source removed after claim cannot win at resolution", game.losingPlayer);
        }
    }

    @Test public void invalidatedOpponentClaimDoesNotStealTurnPlayerTiebreak() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            java.util.concurrent.atomic.AtomicBoolean valid = new java.util.concurrent.atomic.AtomicBoolean(true);
            Stormtrooper first = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            Stormtrooper second = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            first.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, first, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.player.getId(), () -> false)));
            second.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, second, Event.EventType.Turn_End, e -> true, e -> {
                        game.claimAlternateVictory(f.opponent.getId(), valid::get);
                        valid.set(false);
                    }));
            first.enterPlay();
            second.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("No qualifying claimant survives checkpoint revalidation", game.losingPlayer);
        }
    }
    @Test public void nestedRemovalInvalidatesPendingAlternateVictoryClaim() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true, e -> {
                        game.destroy(war.getId());
                        game.processEvents();
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNotEquals(Base.Zone.Play, war.zone);
            assertNull("A pending claim cannot survive nested source removal", game.losingPlayer);
        }
    }
    @Test public void restoredConditionBeforeCheckpointAllowsOriginalClaim() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            java.util.concurrent.atomic.AtomicBoolean valid = new java.util.concurrent.atomic.AtomicBoolean(true);
            Stormtrooper claimant = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            claimant.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, claimant, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.player.getId(), valid::get)));
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true, e -> {
                        valid.set(false);
                        valid.set(true);
                    }));
            claimant.enterPlay();
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("Condition restored before resolution remains eligible",
                    f.player.getId(), game.losingPlayer);
            assertEquals(Boolean.TRUE, game.winningFlag);
        }
    }
    @Test public void oneValidClaimSurvivesAnotherInvalidClaimFromSamePlayer() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            Stormtrooper first = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            Stormtrooper second = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            first.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, first, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.opponent.getId(), () -> false)));
            second.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, second, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.opponent.getId(), () -> true)));
            first.enterPlay();
            second.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("A valid independent claim survives another invalid claim from its owner",
                    f.opponent.getId(), game.losingPlayer);
            assertEquals(Boolean.TRUE, game.winningFlag);
        }
    }
    @Test public void invalidTurnPlayerClaimDoesNotOverrideValidOpponentClaim() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            Stormtrooper turnClaimant = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            Stormtrooper opponentClaimant = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            turnClaimant.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, turnClaimant, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.player.getId(), () -> false)));
            opponentClaimant.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, opponentClaimant, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.opponent.getId(), () -> true)));
            turnClaimant.enterPlay();
            opponentClaimant.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("Tiebreaker applies only to still-valid competing claimants",
                    f.opponent.getId(), game.losingPlayer);
            assertEquals(Boolean.TRUE, game.winningFlag);
        }
    }
    @Test public void twoInvalidClaimsCannotProduceVictory() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            Stormtrooper a = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            Stormtrooper b = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            a.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, a, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.player.getId(), () -> false)));
            b.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, b, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.opponent.getId(), () -> false)));
            a.enterPlay();
            b.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("Neither invalid claimant can win", game.losingPlayer);
        }
    }

    @Test public void restoredTurnPlayerClaimWinsSimultaneousCheckpoint() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            java.util.concurrent.atomic.AtomicBoolean valid = new java.util.concurrent.atomic.AtomicBoolean(true);
            Stormtrooper a = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            Stormtrooper b = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            a.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, a, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.player.getId(), valid::get)));
            b.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, b, Event.EventType.Turn_End, e -> true, e -> {
                        valid.set(false);
                        game.claimAlternateVictory(f.opponent.getId(), () -> true);
                        valid.set(true);
                    }));
            a.enterPlay();
            b.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(f.player.getId(), game.losingPlayer);
        }
    }

    @Test public void opponentWinsIfTurnPlayerClaimBecomesInvalid() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            java.util.concurrent.atomic.AtomicBoolean valid = new java.util.concurrent.atomic.AtomicBoolean(true);
            Stormtrooper a = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            Stormtrooper b = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            a.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, a, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.player.getId(), valid::get)));
            b.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, b, Event.EventType.Turn_End, e -> true, e -> {
                        game.claimAlternateVictory(f.opponent.getId(), () -> true);
                        valid.set(false);
                    }));
            a.enterPlay();
            b.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(f.opponent.getId(), game.losingPlayer);
        }
    }

    @Test public void duplicateInvalidClaimsDoNotDisplaceValidOpponent() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            Stormtrooper a = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            Stormtrooper b = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            a.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, a, Event.EventType.Turn_End, e -> true, e -> {
                        game.claimAlternateVictory(f.player.getId(), () -> false);
                        game.claimAlternateVictory(f.player.getId(), () -> false);
                    }));
            b.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, b, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.opponent.getId(), () -> true)));
            a.enterPlay();
            b.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(f.opponent.getId(), game.losingPlayer);
        }
    }

    @Test public void claimsOnDifferentEventsDoNotShareInvalidation() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            java.util.concurrent.atomic.AtomicBoolean valid = new java.util.concurrent.atomic.AtomicBoolean(false);
            Stormtrooper a = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            a.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, a, Event.EventType.Turn_Start, e -> true,
                    e -> game.claimAlternateVictory(f.player.getId(), valid::get)));
            a.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, a, Event.EventType.Turn_End, e -> true,
                    e -> game.claimAlternateVictory(f.player.getId(), valid::get)));
            a.enterPlay();
            game.addEvent(Event.turnStart(f.player.getId()), true);
            assertNull(game.losingPlayer);
            valid.set(true);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(f.player.getId(), game.losingPlayer);
        }
    }
    @Test public void warThresholdRemovedDuringCheckpointPreventsVictory() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> war.removeCounters("assault", 1)));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertTrue(war.hasCounters("assault", 24));
            assertFalse(war.hasCounters("assault", 25));
            assertNull("Threshold reduced after claim prevents victory", game.losingPlayer);
        }
    }

    @Test public void offeringThresholdRemovedDuringCheckpointPreventsVictory() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheGreatOffering offering = f.play(new TheGreatOffering(game, f.player.getId()), f.player);
            offering.enterPlay();
            offering.addCounters("soul", 20);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> offering.removeCounters("soul", 1)));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertTrue(offering.hasCounters("soul", 19));
            assertFalse(offering.hasCounters("soul", 20));
            assertNull("Threshold reduced after claim prevents victory", game.losingPlayer);
        }
    }

    @Test public void dominionThresholdRemovedDuringCheckpointPreventsVictory() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            AbsoluteDominion dominion = f.play(new AbsoluteDominion(game, f.player.getId()), f.player);
            dominion.enterPlay();
            dominion.addCounters("dominion", 5);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> dominion.removeCounters("dominion", 1)));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertTrue(dominion.hasCounters("dominion", 4));
            assertFalse(dominion.hasCounters("dominion", 5));
            assertNull("Threshold reduced after claim prevents victory", game.losingPlayer);
        }
    }

    @Test public void pendingClaimSurvivesUnrelatedSourceRemoval() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            Stormtrooper unrelated = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> game.destroy(unrelated.getId())));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(f.player.getId(), game.losingPlayer);
        }
    }

    @Test public void sourceRemovedAfterClaimDoesNotTransferToReplacement() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar original = f.play(new TotalWar(game, f.player.getId()), f.player);
            original.enterPlay();
            original.addCounters("assault", 25);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true, e -> {
                        game.destroy(original.getId());
                        TotalWar replacement = f.play(new TotalWar(game, f.player.getId()), f.player);
                        replacement.enterPlay();
                        replacement.addCounters("assault", 25);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("Replacement cannot inherit removed source's pending claim", game.losingPlayer);
        }
    }
    @Test public void warPendingClaimHandExitDoesNotSurvive() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true, e -> {
                        war.moveToZone(Base.Zone.Hand);

                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(Base.Zone.Hand, war.zone);
            assertNull("Leaving Play invalidates an earlier claim even if source returns", game.losingPlayer);
        }
    }

    @Test public void offeringPendingClaimDiscard_PileExitDoesNotSurvive() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheGreatOffering offering = f.play(new TheGreatOffering(game, f.player.getId()), f.player);
            offering.enterPlay();
            offering.addCounters("soul", 20);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true, e -> {
                        offering.moveToZone(Base.Zone.Discard_Pile);

                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(Base.Zone.Discard_Pile, offering.zone);
            assertNull("Leaving Play invalidates an earlier claim even if source returns", game.losingPlayer);
        }
    }

    @Test public void dominionPendingClaimHandReentryDoesNotSurvive() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            AbsoluteDominion dominion = f.play(new AbsoluteDominion(game, f.player.getId()), f.player);
            dominion.enterPlay();
            dominion.addCounters("dominion", 5);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true, e -> {
                        dominion.moveToZone(Base.Zone.Hand);
                        dominion.moveToZone(Base.Zone.Play);
                        dominion.enterPlay();
                        dominion.addCounters("dominion", 5);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(Base.Zone.Play, dominion.zone);
            assertNull("Leaving Play invalidates an earlier claim even if source returns", game.losingPlayer);
        }
    }

    @Test public void warPendingClaimDiscard_PileReentryDoesNotSurvive() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true, e -> {
                        war.moveToZone(Base.Zone.Discard_Pile);
                        war.moveToZone(Base.Zone.Play);
                        war.enterPlay();
                        war.addCounters("assault", 25);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(Base.Zone.Play, war.zone);
            assertNull("Leaving Play invalidates an earlier claim even if source returns", game.losingPlayer);
        }
    }

    @Test public void offeringPendingClaimHandReentryDoesNotSurvive() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheGreatOffering offering = f.play(new TheGreatOffering(game, f.player.getId()), f.player);
            offering.enterPlay();
            offering.addCounters("soul", 20);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true, e -> {
                        offering.moveToZone(Base.Zone.Hand);
                        offering.moveToZone(Base.Zone.Play);
                        offering.enterPlay();
                        offering.addCounters("soul", 20);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(Base.Zone.Play, offering.zone);
            assertNull("Leaving Play invalidates an earlier claim even if source returns", game.losingPlayer);
        }
    }
    @Test public void dominionHandReentryRequiresFreshCheckpoint() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            AbsoluteDominion dominion = f.play(new AbsoluteDominion(game, f.player.getId()), f.player);
            dominion.enterPlay();
            dominion.addCounters("dominion", 5);
            java.util.concurrent.atomic.AtomicBoolean once = new java.util.concurrent.atomic.AtomicBoolean();
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> once.compareAndSet(false, true), e -> {
                        dominion.moveToZone(Base.Zone.Hand);
                        dominion.moveToZone(Base.Zone.Play);
                        dominion.enterPlay();
                        dominion.addCounters("dominion", 5);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("Old presence cannot win after reentry", game.losingPlayer);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("New presence can claim at a later checkpoint", f.player.getId(), game.losingPlayer);
        }
    }

    @Test public void warHandReentryRequiresFreshCheckpoint() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            java.util.concurrent.atomic.AtomicBoolean once = new java.util.concurrent.atomic.AtomicBoolean();
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> once.compareAndSet(false, true), e -> {
                        war.moveToZone(Base.Zone.Hand);
                        war.moveToZone(Base.Zone.Play);
                        war.enterPlay();
                        war.addCounters("assault", 25);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("Old presence cannot win after reentry", game.losingPlayer);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("New presence can claim at a later checkpoint", f.player.getId(), game.losingPlayer);
        }
    }

    @Test public void offeringHandReentryRequiresFreshCheckpoint() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheGreatOffering offering = f.play(new TheGreatOffering(game, f.player.getId()), f.player);
            offering.enterPlay();
            offering.addCounters("soul", 20);
            java.util.concurrent.atomic.AtomicBoolean once = new java.util.concurrent.atomic.AtomicBoolean();
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> once.compareAndSet(false, true), e -> {
                        offering.moveToZone(Base.Zone.Hand);
                        offering.moveToZone(Base.Zone.Play);
                        offering.enterPlay();
                        offering.addCounters("soul", 20);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("Old presence cannot win after reentry", game.losingPlayer);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("New presence can claim at a later checkpoint", f.player.getId(), game.losingPlayer);
        }
    }

    @Test public void warDiscard_PileReentryRequiresFreshCheckpoint() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            java.util.concurrent.atomic.AtomicBoolean once = new java.util.concurrent.atomic.AtomicBoolean();
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> once.compareAndSet(false, true), e -> {
                        war.moveToZone(Base.Zone.Discard_Pile);
                        war.moveToZone(Base.Zone.Play);
                        war.enterPlay();
                        war.addCounters("assault", 25);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("Old presence cannot win after reentry", game.losingPlayer);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("New presence can claim at a later checkpoint", f.player.getId(), game.losingPlayer);
        }
    }

    @Test public void offeringDiscard_PileReentryRequiresFreshCheckpoint() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheGreatOffering offering = f.play(new TheGreatOffering(game, f.player.getId()), f.player);
            offering.enterPlay();
            offering.addCounters("soul", 20);
            java.util.concurrent.atomic.AtomicBoolean once = new java.util.concurrent.atomic.AtomicBoolean();
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> once.compareAndSet(false, true), e -> {
                        offering.moveToZone(Base.Zone.Discard_Pile);
                        offering.moveToZone(Base.Zone.Play);
                        offering.enterPlay();
                        offering.addCounters("soul", 20);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("Old presence cannot win after reentry", game.losingPlayer);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("New presence can claim at a later checkpoint", f.player.getId(), game.losingPlayer);
        }
    }
    @Test public void warNestedResponseRemovesCounterBeforeVictorySettlement() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> game.addEvent(Event.turnStart(f.opponent.getId()), true)));
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_Start, e -> true,
                    e -> war.removeCounters("assault", 1)));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertFalse(war.hasCounters("assault", 25));
            assertNull("Nested response invalidates a pending threshold claim", game.losingPlayer);
        }
    }

    @Test public void offeringNestedResponseRemovesCounterBeforeVictorySettlement() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheGreatOffering offering = f.play(new TheGreatOffering(game, f.player.getId()), f.player);
            offering.enterPlay();
            offering.addCounters("soul", 20);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> game.addEvent(Event.turnStart(f.opponent.getId()), true)));
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_Start, e -> true,
                    e -> offering.removeCounters("soul", 1)));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertFalse(offering.hasCounters("soul", 20));
            assertNull("Nested response invalidates a pending threshold claim", game.losingPlayer);
        }
    }

    @Test public void dominionNestedResponseRemovesCounterBeforeVictorySettlement() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            AbsoluteDominion dominion = f.play(new AbsoluteDominion(game, f.player.getId()), f.player);
            dominion.enterPlay();
            dominion.addCounters("dominion", 5);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> game.addEvent(Event.turnStart(f.opponent.getId()), true)));
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_Start, e -> true,
                    e -> dominion.removeCounters("dominion", 1)));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertFalse(dominion.hasCounters("dominion", 5));
            assertNull("Nested response invalidates a pending threshold claim", game.losingPlayer);
        }
    }

    @Test public void warNestedResponseRestoresThresholdBeforeSettlement() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> game.addEvent(Event.turnStart(f.opponent.getId()), true)));
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_Start, e -> true, e -> {
                        war.removeCounters("assault", 1);
                        war.addCounters("assault", 1);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertTrue(war.hasCounters("assault", 25));
            assertEquals("Restored threshold at shared checkpoint still wins", f.player.getId(), game.losingPlayer);
        }
    }

    @Test public void offeringNestedResponseRestoresThresholdBeforeSettlement() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheGreatOffering offering = f.play(new TheGreatOffering(game, f.player.getId()), f.player);
            offering.enterPlay();
            offering.addCounters("soul", 20);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> game.addEvent(Event.turnStart(f.opponent.getId()), true)));
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_Start, e -> true, e -> {
                        offering.removeCounters("soul", 1);
                        offering.addCounters("soul", 1);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertTrue(offering.hasCounters("soul", 20));
            assertEquals("Restored threshold at shared checkpoint still wins", f.player.getId(), game.losingPlayer);
        }
    }
    @Test public void dominionNestedResponseReentryInvalidatesPriorClaim() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            AbsoluteDominion dominion = f.play(new AbsoluteDominion(game, f.player.getId()), f.player);
            dominion.enterPlay();
            dominion.addCounters("dominion", 5);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> game.addEvent(Event.turnStart(f.opponent.getId()), true)));
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_Start, e -> true, e -> {
                        dominion.moveToZone(Base.Zone.Hand);
                        dominion.moveToZone(Base.Zone.Play);
                        dominion.enterPlay();
                        dominion.addCounters("dominion", 5);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(Base.Zone.Play, dominion.zone);
            assertTrue(dominion.hasCounters("dominion", 5));
            assertNull("Nested response reentry invalidates original battlefield claim", game.losingPlayer);
        }
    }

    @Test public void warNestedResponseReentryInvalidatesPriorClaim() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> game.addEvent(Event.turnStart(f.opponent.getId()), true)));
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_Start, e -> true, e -> {
                        war.moveToZone(Base.Zone.Hand);
                        war.moveToZone(Base.Zone.Play);
                        war.enterPlay();
                        war.addCounters("assault", 25);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(Base.Zone.Play, war.zone);
            assertTrue(war.hasCounters("assault", 25));
            assertNull("Nested response reentry invalidates original battlefield claim", game.losingPlayer);
        }
    }

    @Test public void offeringNestedResponseReentryInvalidatesPriorClaim() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheGreatOffering offering = f.play(new TheGreatOffering(game, f.player.getId()), f.player);
            offering.enterPlay();
            offering.addCounters("soul", 20);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> game.addEvent(Event.turnStart(f.opponent.getId()), true)));
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_Start, e -> true, e -> {
                        offering.moveToZone(Base.Zone.Hand);
                        offering.moveToZone(Base.Zone.Play);
                        offering.enterPlay();
                        offering.addCounters("soul", 20);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(Base.Zone.Play, offering.zone);
            assertTrue(offering.hasCounters("soul", 20));
            assertNull("Nested response reentry invalidates original battlefield claim", game.losingPlayer);
        }
    }

    @Test public void dominionNestedResponseUnrelatedReentryPreservesClaim() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            AbsoluteDominion dominion = f.play(new AbsoluteDominion(game, f.player.getId()), f.player);
            dominion.enterPlay();
            dominion.addCounters("dominion", 5);
            Stormtrooper unrelated = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> game.addEvent(Event.turnStart(f.opponent.getId()), true)));
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_Start, e -> true, e -> {
                        unrelated.moveToZone(Base.Zone.Hand);
                        unrelated.moveToZone(Base.Zone.Play);
                        unrelated.enterPlay();
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("Unrelated nested reentry cannot invalidate a winning source",
                    f.player.getId(), game.losingPlayer);
        }
    }

    @Test public void warNestedResponseUnrelatedReentryPreservesClaim() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            Stormtrooper unrelated = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> game.addEvent(Event.turnStart(f.opponent.getId()), true)));
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_Start, e -> true, e -> {
                        unrelated.moveToZone(Base.Zone.Hand);
                        unrelated.moveToZone(Base.Zone.Play);
                        unrelated.enterPlay();
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("Unrelated nested reentry cannot invalidate a winning source",
                    f.player.getId(), game.losingPlayer);
        }
    }
    @Test public void dominionNestedResponseDiscardReentryCannotReviveClaim() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            AbsoluteDominion dominion = f.play(new AbsoluteDominion(game, f.player.getId()), f.player);
            dominion.enterPlay();
            dominion.addCounters("dominion", 5);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> game.addEvent(Event.turnStart(f.opponent.getId()), true)));
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_Start, e -> true, e -> {
                        dominion.moveToZone(Base.Zone.Discard_Pile);
                        dominion.moveToZone(Base.Zone.Play);
                        dominion.enterPlay();
                        dominion.addCounters("dominion", 5);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(Base.Zone.Play, dominion.zone);
            assertNull("Discard reentry during nested response cannot revive stale claim", game.losingPlayer);
        }
    }

    @Test public void warNestedResponseDiscardReentryCannotReviveClaim() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> game.addEvent(Event.turnStart(f.opponent.getId()), true)));
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_Start, e -> true, e -> {
                        war.moveToZone(Base.Zone.Discard_Pile);
                        war.moveToZone(Base.Zone.Play);
                        war.enterPlay();
                        war.addCounters("assault", 25);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(Base.Zone.Play, war.zone);
            assertNull("Discard reentry during nested response cannot revive stale claim", game.losingPlayer);
        }
    }

    @Test public void offeringNestedResponseDiscardReentryCannotReviveClaim() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheGreatOffering offering = f.play(new TheGreatOffering(game, f.player.getId()), f.player);
            offering.enterPlay();
            offering.addCounters("soul", 20);
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> true,
                    e -> game.addEvent(Event.turnStart(f.opponent.getId()), true)));
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_Start, e -> true, e -> {
                        offering.moveToZone(Base.Zone.Discard_Pile);
                        offering.moveToZone(Base.Zone.Play);
                        offering.enterPlay();
                        offering.addCounters("soul", 20);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals(Base.Zone.Play, offering.zone);
            assertNull("Discard reentry during nested response cannot revive stale claim", game.losingPlayer);
        }
    }

    @Test public void dominionNestedResponseDiscardReentryCanWinAtNextCheckpoint() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            AbsoluteDominion dominion = f.play(new AbsoluteDominion(game, f.player.getId()), f.player);
            dominion.enterPlay();
            dominion.addCounters("dominion", 5);
            java.util.concurrent.atomic.AtomicBoolean once = new java.util.concurrent.atomic.AtomicBoolean();
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> once.compareAndSet(false, true),
                    e -> game.addEvent(Event.turnStart(f.opponent.getId()), true)));
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_Start, e -> true, e -> {
                        dominion.moveToZone(Base.Zone.Discard_Pile);
                        dominion.moveToZone(Base.Zone.Play);
                        dominion.enterPlay();
                        dominion.addCounters("dominion", 5);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull(game.losingPlayer);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("Fresh claim from returned Asset wins at next checkpoint", f.player.getId(), game.losingPlayer);
        }
    }

    @Test public void warNestedResponseDiscardReentryCanWinAtNextCheckpoint() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            java.util.concurrent.atomic.AtomicBoolean once = new java.util.concurrent.atomic.AtomicBoolean();
            Stormtrooper responder = f.play(new Stormtrooper(game, f.opponent.getId()), f.opponent);
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_End, e -> once.compareAndSet(false, true),
                    e -> game.addEvent(Event.turnStart(f.opponent.getId()), true)));
            responder.triggeringForTransform().addEventChecker(com.visitor.card.containers.EventChecker.of(
                    game, responder, Event.EventType.Turn_Start, e -> true, e -> {
                        war.moveToZone(Base.Zone.Discard_Pile);
                        war.moveToZone(Base.Zone.Play);
                        war.enterPlay();
                        war.addCounters("assault", 25);
                    }));
            responder.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull(game.losingPlayer);
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertEquals("Fresh claim from returned Asset wins at next checkpoint", f.player.getId(), game.losingPlayer);
        }
    }
    @Test public void warPriorityPasscounterDropResolvesCorrectly() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            f.setPhase(com.visitor.protocol.Types.Phase.MAIN_AFTER,
                    f.player.getId(), f.player.getId());
            game.pass(f.player.getId());
            assertEquals("First pass transfers initiative", f.opponent.getId(), game.activePlayer);
            assertEquals(1, game.passCount);
            assertNull(game.losingPlayer);
            war.removeCounters("assault", 1);
            game.pass(f.opponent.getId());
            assertNull(game.losingPlayer);
        }
    }

    @Test public void offeringPriorityPasscounterDropResolvesCorrectly() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheGreatOffering offering = f.play(new TheGreatOffering(game, f.player.getId()), f.player);
            offering.enterPlay();
            offering.addCounters("soul", 20);
            f.setPhase(com.visitor.protocol.Types.Phase.MAIN_AFTER,
                    f.player.getId(), f.player.getId());
            game.pass(f.player.getId());
            assertEquals("First pass transfers initiative", f.opponent.getId(), game.activePlayer);
            assertEquals(1, game.passCount);
            assertNull(game.losingPlayer);
            offering.removeCounters("soul", 1);
            game.pass(f.opponent.getId());
            assertNull(game.losingPlayer);
        }
    }

    @Test public void dominionPriorityPasscounterRestoreResolvesCorrectly() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            AbsoluteDominion dominion = f.play(new AbsoluteDominion(game, f.player.getId()), f.player);
            dominion.enterPlay();
            dominion.addCounters("dominion", 5);
            f.setPhase(com.visitor.protocol.Types.Phase.MAIN_AFTER,
                    f.player.getId(), f.player.getId());
            game.pass(f.player.getId());
            assertEquals("First pass transfers initiative", f.opponent.getId(), game.activePlayer);
            assertEquals(1, game.passCount);
            assertNull(game.losingPlayer);
            dominion.removeCounters("dominion", 1);
            dominion.addCounters("dominion", 1);
            game.pass(f.opponent.getId());
            assertEquals(f.player.getId(), game.losingPlayer);
        }
    }

    @Test public void warPriorityPasssourceLeaveResolvesCorrectly() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TotalWar war = f.play(new TotalWar(game, f.player.getId()), f.player);
            war.enterPlay();
            war.addCounters("assault", 25);
            f.setPhase(com.visitor.protocol.Types.Phase.MAIN_AFTER,
                    f.player.getId(), f.player.getId());
            game.pass(f.player.getId());
            assertEquals("First pass transfers initiative", f.opponent.getId(), game.activePlayer);
            assertEquals(1, game.passCount);
            assertNull(game.losingPlayer);
            war.moveToZone(Base.Zone.Hand);
            game.pass(f.opponent.getId());
            assertNull(game.losingPlayer);
        }
    }

    @Test public void offeringPriorityPasssourceReenterResolvesCorrectly() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheGreatOffering offering = f.play(new TheGreatOffering(game, f.player.getId()), f.player);
            offering.enterPlay();
            offering.addCounters("soul", 20);
            f.setPhase(com.visitor.protocol.Types.Phase.MAIN_AFTER,
                    f.player.getId(), f.player.getId());
            game.pass(f.player.getId());
            assertEquals("First pass transfers initiative", f.opponent.getId(), game.activePlayer);
            assertEquals(1, game.passCount);
            assertNull(game.losingPlayer);
            offering.moveToZone(Base.Zone.Hand);
            offering.moveToZone(Base.Zone.Play);
            offering.enterPlay();
            offering.addCounters("soul", 20);
            game.pass(f.opponent.getId());
            assertEquals(f.player.getId(), game.losingPlayer);
        }
    }
    @Test public void alternateVictoryClaimInvalidatesOnControllerChangeDuringCheckpoint() throws Exception {
        RecordingGame game = new RecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            TheGreatOffering offering = f.play(new TheGreatOffering(game, f.player.getId()), f.player);
            offering.enterPlay();
            offering.addCounters("soul", 20);
            Stormtrooper controllerChanger = f.play(new Stormtrooper(game, f.player.getId()), f.player);
            controllerChanger.triggeringForTransform().addEventChecker(
                    com.visitor.card.containers.EventChecker.of(game, controllerChanger,
                            Event.EventType.Turn_End, event -> true,
                            event -> offering.controller = f.opponent.getId()));
            controllerChanger.enterPlay();
            game.addEvent(Event.turnEnd(f.player.getId()), true);
            assertNull("A claim from the previous controller cannot win after control changes",
                    game.losingPlayer);
            assertEquals(f.opponent.getId(), offering.controller);
        }
    }

}
