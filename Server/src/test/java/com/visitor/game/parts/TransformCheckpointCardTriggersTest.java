package com.visitor.game.parts;

import com.visitor.game.events.TestFacts;

import com.visitor.game.PendingTransform;
import com.visitor.sets.base.CinderMilitant;
import org.junit.Test;
import static org.junit.Assert.*;

public class TransformCheckpointCardTriggersTest {
    @Test public void queuedTransformRunsBeforePhaseAdvances() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant card = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            PendingTransform request = new PendingTransform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
            assertTrue(f.game.enqueuePendingTransform(request));
            f.game.setTransformCheckpointExecutor(pending -> {
                assertSame(card, pending.card());
                card.getTransformProgress().markTransformedFrom(pending.sourceId());
            });
            f.game.changePhase();
            assertEquals(0, f.game.pendingTransformCount());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            assertEquals("base.PredictiveDrone", card.getTransformProgress().transformedDestination());
        }
    }

    @Test public void incubatorCheckpointInstallsProgenitorWithoutChangingIdentity() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator incubator = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            for (int turn = 0; turn < 3; turn++) {
                java.lang.reflect.Field field = Base.class.getDeclaredField("turnCount");
                field.setAccessible(true);
                field.setInt(f.game, turn);
                incubator.getTransformProgress().creditQualifiedTurn(f.game.currentGlobalTurn(), true);
            }
            incubator.dispatchFact(TestFacts.turnEnd(f.player.getId()));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.card.Card evolved = f.game.getCard(incubator.getId());
            assertNotNull(evolved);
            assertNotSame(incubator, evolved);
            assertTrue(evolved instanceof com.visitor.sets.base.TheProgenitor);
            assertEquals(incubator.getId(), evolved.getId());
            assertEquals("base.TheProgenitor", evolved.getTransformProgress().transformedDestination());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
        }
    }

    @Test public void altarCheckpointInstallsUnhallowedWithoutChangingIdentity() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension altar = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.lang.reflect.Field field = Base.class.getDeclaredField("turnCount");
            field.setAccessible(true);
            for (int turn = 0; turn < 3; turn++) {
                field.setInt(f.game, turn);
                altar.getTransformProgress().creditQualifiedTurn(f.game.currentGlobalTurn(), true);
            }
            altar.dispatchFact(TestFacts.turnEnd(f.player.getId()));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.card.Card evolved = f.game.getCard(altar.getId());
            assertNotNull(evolved);
            assertNotSame(altar, evolved);
            assertTrue(evolved instanceof com.visitor.sets.base.TheUnhallowed);
            assertEquals(altar.getId(), evolved.getId());
            assertEquals("base.TheUnhallowed", evolved.getTransformProgress().transformedDestination());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
        }
    }

    @Test public void weaponsFacilityCheckpointInstallsDoomsdayArsenal() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ClandestineOrdnanceShop facility = f.play(
                    new com.visitor.sets.base.ClandestineOrdnanceShop(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.lang.reflect.Field field = Base.class.getDeclaredField("turnCount");
            field.setAccessible(true);
            for (int turn = 0; turn < 3; turn++) {
                field.setInt(f.game, turn);
                facility.getTransformProgress().creditQualifiedTurn(f.game.currentGlobalTurn(), true);
            }
            facility.dispatchFact(TestFacts.turnEnd(f.player.getId()));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.card.Card evolved = f.game.getCard(facility.getId());
            assertNotNull(evolved);
            assertNotSame(facility, evolved);
            assertTrue(evolved instanceof com.visitor.sets.base.DoomsdayArsenal);
            assertEquals(facility.getId(), evolved.getId());
            assertEquals("base.DoomsdayArsenal", evolved.getTransformProgress().transformedDestination());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
        }
    }

    @Test public void citadelCheckpointInstallsIronCitadelWithSharedIdentity() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite site = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.lang.reflect.Field field = Base.class.getDeclaredField("turnCount");
            field.setAccessible(true);
            for (int turn = 0; turn <= 3; turn++) {
                field.setInt(f.game, turn);
                site.onPreRefreshTurnStart(f.game.currentGlobalTurn());
            }
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.card.Card evolved = f.game.getCard(site.getId());
            assertTrue(evolved instanceof com.visitor.sets.base.TheIronCitadel);
            assertNotSame(site, evolved);
            assertEquals(site.getId(), evolved.getId());
            assertEquals("base.TheIronCitadel", evolved.getTransformProgress().transformedDestination());
        }
    }

    @Test public void probabilityEngineCheckpointInstallsOracleOfSingularity() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine engine = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.lang.reflect.Field field = Base.class.getDeclaredField("turnCount");
            field.setAccessible(true);
            for (int turn = 0; turn < 3; turn++) {
                field.setInt(f.game, turn);
                engine.dispatchFact(
                        TestFacts.forecastCompleted(f.player.getId(), 1));
            }
            engine.dispatchFact(TestFacts.turnEnd(f.player.getId()));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.card.Card evolved = f.game.getCard(engine.getId());
            assertTrue(evolved instanceof com.visitor.sets.base.OracleofSingularity);
            assertNotSame(engine, evolved);
            assertEquals(engine.getId(), evolved.getId());
            assertEquals("base.OracleofSingularity", evolved.getTransformProgress().transformedDestination());
        }
    }

    @Test public void pactKeeperDebtRepaymentCheckpointInstallsPactAscendant() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.PactKeeper keeper = f.play(
                    new com.visitor.sets.base.PactKeeper(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            keeper.dispatchFact(TestFacts.debtRepaid(f.player.getId(), 2));
            assertEquals(0, f.game.pendingTransformCount());
            keeper.dispatchFact(TestFacts.debtRepaid(f.player.getId(), 4));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.card.Card evolved = f.game.getCard(keeper.getId());
            assertTrue(evolved instanceof com.visitor.sets.base.ExaltedPactkeeper);
            assertNotSame(keeper, evolved);
            assertEquals(keeper.getId(), evolved.getId());
            assertEquals("base.ExaltedPactkeeper", evolved.getTransformProgress().transformedDestination());
            com.visitor.card.Card copy = evolved.freshCopy(f.player.getId());
            assertTrue(copy instanceof com.visitor.sets.base.ExaltedPactkeeper);
            assertNotEquals(evolved.getId(), copy.getId());
            assertNotSame(evolved.getTransforming(), copy.getTransforming());
            assertEquals("base.ExaltedPactkeeper", copy.getTransformProgress().transformedDestination());
            assertEquals("base.PactKeeper", copy.getTransforming().sourceFormId());
        }
    }

    @Test public void aegisCommanderRequiresFourOtherReadyAlliesAndTransformsAtCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AegisCommander commander = f.play(
                    new com.visitor.sets.base.AegisCommander(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.CinderMilitant[] allies = new com.visitor.sets.base.CinderMilitant[4];
            for (int i = 0; i < allies.length; i++)
                allies[i] = f.play(new com.visitor.sets.base.CinderMilitant(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.CinderMilitant enemy = f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            assertTrue(commander.hasKeyword(com.visitor.card.Card.Keyword.Transform));
            allies[3].deplete();
            commander.dispatchFact(TestFacts.turnEnd(f.player.getId()));
            assertEquals(0, f.game.pendingTransformCount());
            allies[3].newTurn();
            commander.dispatchFact(TestFacts.turnEnd(f.opponent.getId()));
            assertEquals(0, f.game.pendingTransformCount());
            enemy.deplete();
            commander.dispatchFact(TestFacts.turnEnd(f.player.getId()));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.installSourceOwnedTransforms();
            f.game.changePhase();
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.card.Card transformed = f.game.getCard(commander.getId());
            assertTrue(transformed instanceof com.visitor.sets.base.AegisSectorDirector);
            assertNotSame(commander, transformed);
            assertEquals(commander.getId(), transformed.getId());
            assertEquals("base.AegisSectorDirector", transformed.getTransformProgress().transformedDestination());
        }
    }

    @Test public void hitTeamRequiresOpponentAttackDamageOnDistinctTurnsAndTransformsAtCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.BreachCell team = f.play(
                    new com.visitor.sets.base.BreachCell(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.CinderMilitant enemy = f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            f.game.installSourceOwnedTransforms();
            assertTrue(team.hasKeyword(com.visitor.card.Card.Keyword.Transform));
            com.visitor.card.containers.Damage combat = new com.visitor.card.containers.Damage(2, true, true);
            team.dispatchFact(TestFacts.damage(team, enemy.getId(), combat));
            team.dispatchFact(TestFacts.damage(team, f.opponent.getId(), new com.visitor.card.containers.Damage(2)));
            assertEquals(0, f.game.pendingTransformCount());
            team.dispatchFact(TestFacts.damage(team, f.opponent.getId(), combat));
            team.dispatchFact(TestFacts.damage(team, f.opponent.getId(), combat));
            assertEquals(1, team.getTransformProgress().total());
            assertEquals(0, f.game.pendingTransformCount());
            java.lang.reflect.Field turn = Base.class.getDeclaredField("turnCount");
            turn.setAccessible(true);
            turn.setInt(f.game, f.game.currentGlobalTurn() + 1);
            team.dispatchFact(TestFacts.damage(team, f.opponent.getId(), combat));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            com.visitor.card.Card transformed = f.game.getCard(team.getId());
            assertTrue(transformed instanceof com.visitor.sets.base.VeteranBreachCell);
            assertNotSame(team, transformed);
            assertEquals(team.getId(), transformed.getId());
            assertEquals("base.VeteranBreachCell", transformed.getTransformProgress().transformedDestination());
        }
    }

    @Test public void recklessMercenaryCountsOnlyOpponentCombatDamageAndTransformsAtCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.RecklessMercenary mercenary = f.play(
                    new com.visitor.sets.base.RecklessMercenary(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.CinderMilitant enemy = f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            f.game.installSourceOwnedTransforms();
            assertTrue(mercenary.hasKeyword(com.visitor.card.Card.Keyword.Transform));
            mercenary.dispatchFact(TestFacts.damage(
                    mercenary, enemy.getId(), new com.visitor.card.containers.Damage(5, true, true)));
            mercenary.dispatchFact(TestFacts.damage(
                    mercenary, f.opponent.getId(), new com.visitor.card.containers.Damage(5)));
            assertEquals(0, mercenary.getTransformProgress().total());
            mercenary.dispatchFact(TestFacts.damage(
                    mercenary, f.opponent.getId(), new com.visitor.card.containers.Damage(3, true, true)));
            assertEquals(3, mercenary.getTransformProgress().total());
            assertEquals(0, f.game.pendingTransformCount());
            mercenary.dispatchFact(TestFacts.damage(
                    mercenary, f.opponent.getId(), new com.visitor.card.containers.Damage(5, true, true)));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            com.visitor.card.Card transformed = f.game.getCard(mercenary.getId());
            assertTrue(transformed instanceof com.visitor.sets.base.InfamousMercenary);
            assertNotSame(mercenary, transformed);
            assertEquals(mercenary.getId(), transformed.getId());
            assertEquals("base.InfamousMercenary", transformed.getTransformProgress().transformedDestination());
        }
    }

    @Test public void blitzRobbersCountsOnlyOpponentAttackDamageAndTransformsAtCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ShockRaiders robbers = f.play(
                    new com.visitor.sets.base.ShockRaiders(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.CinderMilitant enemy = f.play(
                    new com.visitor.sets.base.CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            f.game.installSourceOwnedTransforms();
            assertTrue(robbers.hasKeyword(com.visitor.card.Card.Keyword.Transform));
            robbers.dispatchFact(TestFacts.damage(
                    robbers, enemy.getId(), new com.visitor.card.containers.Damage(4, true, true)));
            robbers.dispatchFact(TestFacts.damage(
                    robbers, f.opponent.getId(), new com.visitor.card.containers.Damage(4)));
            assertEquals(0, robbers.getTransformProgress().total());
            robbers.dispatchFact(TestFacts.damage(
                    robbers, f.opponent.getId(), new com.visitor.card.containers.Damage(1, true, true)));
            assertEquals(1, robbers.getTransformProgress().total());
            assertEquals(0, f.game.pendingTransformCount());
            robbers.dispatchFact(TestFacts.damage(
                    robbers, f.opponent.getId(), new com.visitor.card.containers.Damage(2, true, true)));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(robbers.getId());
            assertTrue(evolved instanceof com.visitor.sets.base.NotoriousRaiders);
            assertNotSame(robbers, evolved);
            assertEquals(robbers.getId(), evolved.getId());
            assertEquals("base.NotoriousRaiders", evolved.getTransformProgress().transformedDestination());
        }
    }

    @Test public void experimentalDroneForecastsOnThreeDistinctTurnsBeforeCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ExperimentalDrone drone = f.play(
                    new com.visitor.sets.base.ExperimentalDrone(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            assertTrue(drone.hasKeyword(com.visitor.card.Card.Keyword.Transform));
            drone.dispatchFact(TestFacts.forecastCompleted(f.opponent.getId(), 1));
            drone.dispatchFact(TestFacts.forecastCompleted(f.player.getId(), 1));
            drone.dispatchFact(TestFacts.forecastCompleted(f.player.getId(), 2));
            assertEquals(1, drone.getTransformProgress().total());
            assertEquals(0, f.game.pendingTransformCount());
            java.lang.reflect.Field turn = Base.class.getDeclaredField("turnCount");
            turn.setAccessible(true);
            turn.setInt(f.game, f.game.currentGlobalTurn() + 1);
            drone.dispatchFact(TestFacts.forecastCompleted(f.player.getId(), 1));
            assertEquals(0, f.game.pendingTransformCount());
            turn.setInt(f.game, f.game.currentGlobalTurn() + 1);
            drone.dispatchFact(TestFacts.forecastCompleted(f.player.getId(), 1));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(drone.getId());
            assertTrue(evolved instanceof com.visitor.sets.base.PredictiveDrone);
            assertNotSame(drone, evolved);
            assertEquals(drone.getId(), evolved.getId());
            assertEquals("base.PredictiveDrone", evolved.getTransformProgress().transformedDestination());
        }
    }

    @Test public void neuralAnalystRequiresThreeNonStudyBlueKnowledgeEvents() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.NeuralAnalyst analyst = f.play(new com.visitor.sets.base.NeuralAnalyst(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            assertTrue(analyst.hasKeyword(com.visitor.card.Card.Keyword.Transform));
            com.visitor.helpers.CounterMap<com.visitor.protocol.Types.Knowledge> blue = new com.visitor.helpers.CounterMap<>(com.visitor.protocol.Types.Knowledge.BLUE, 1);
            analyst.dispatchFact(TestFacts.knowledgeGained(f.player.getId(), blue, true));
            analyst.dispatchFact(TestFacts.knowledgeGained(f.opponent.getId(), blue, false));
            assertEquals(0, analyst.getTransformProgress().total());
            for (int i = 0; i < 3; i++) analyst.dispatchFact(TestFacts.knowledgeGained(f.player.getId(), blue, false));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(analyst.getId());
            assertTrue(evolved instanceof com.visitor.sets.base.NeuralSavant);
            assertNotSame(analyst, evolved);
            assertEquals(analyst.getId(), evolved.getId());
        }
    }

    @Test public void necropainterCountsAlliedSacrificesBeforeCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.MortuaryArtist painter = f.play(new com.visitor.sets.base.MortuaryArtist(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.CinderMilitant ally = f.play(new com.visitor.sets.base.CinderMilitant(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.CinderMilitant enemy = f.play(new com.visitor.sets.base.CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            f.game.installSourceOwnedTransforms();
            painter.dispatchFact(TestFacts.sacrifice(enemy));
            assertEquals(0, painter.getTransformProgress().total());
            for (int i = 0; i < 3; i++) painter.dispatchFact(TestFacts.sacrifice(ally));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(painter.getId());
            assertTrue(evolved instanceof com.visitor.sets.base.SoulSculptor);
            assertNotSame(painter, evolved);
            assertEquals(painter.getId(), evolved.getId());
        }
    }

    @Test public void assassinCountsEnemyCombatKillsByAlliedDeadlyUnits() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ThresholdAssassin assassin = f.play(new com.visitor.sets.base.ThresholdAssassin(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.ThresholdAssassin ally = f.play(new com.visitor.sets.base.ThresholdAssassin(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.ThresholdAssassin enemy = f.play(new com.visitor.sets.base.ThresholdAssassin(f.game, f.opponent.getId()), f.opponent);
            f.game.installSourceOwnedTransforms();
            assertTrue(assassin.hasKeyword(com.visitor.card.Card.Keyword.Transform));
            assassin.dispatchFact(TestFacts.death(enemy));
            assassin.dispatchFact(TestFacts.death(ally, enemy.getId()));
            assertEquals(0, assassin.getTransformProgress().total());
            assassin.dispatchFact(TestFacts.death(enemy, ally.getId()));
            assertEquals(1, assassin.getTransformProgress().total());
            assertEquals(0, f.game.pendingTransformCount());
            assassin.dispatchFact(TestFacts.death(enemy, ally.getId()));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(assassin.getId());
            assertTrue(evolved instanceof com.visitor.sets.base.SwornExecutioner);
            assertNotSame(assassin, evolved);
            assertEquals(assassin.getId(), evolved.getId());
        }
    }

    @Test public void alphaPredatorRequiresTwoDistinctEnemyCombatKills() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AlphaPredator predator = f.play(new com.visitor.sets.base.AlphaPredator(f.game, f.player.getId()), f.player);
            CinderMilitant first = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            CinderMilitant second = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            CinderMilitant ally = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            predator.dispatchFact(TestFacts.death(first));
            predator.dispatchFact(TestFacts.death(ally, predator.getId()));
            assertEquals(0, predator.getTransformProgress().total());
            predator.dispatchFact(TestFacts.death(first, predator.getId()));
            predator.dispatchFact(TestFacts.death(first, predator.getId()));
            assertEquals(1, predator.getTransformProgress().total());
            assertEquals(0, f.game.pendingTransformCount());
            predator.dispatchFact(TestFacts.death(second, predator.getId()));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(predator.getId());
            assertTrue(evolved instanceof com.visitor.sets.base.ApexPredator);
            assertNotSame(predator, evolved);
            assertEquals(predator.getId(), evolved.getId());
        }
    }

    @Test public void quantumTechnicianCreditsOnlySuccessfulActivationsAtCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.QuantumTechnician technician = f.play(new com.visitor.sets.base.QuantumTechnician(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            assertTrue(technician.hasKeyword(com.visitor.card.Card.Keyword.Transform));
            com.visitor.card.containers.ActivatedAbility ability = technician.activatableForTransform().snapshotIntrinsicAbilities().iterator().next();
            for (int i = 0; i < 3; i++) {
                ability.activate();
                assertEquals(i + 1, technician.getTransformProgress().total());
            }
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(technician.getId());
            assertTrue(evolved instanceof com.visitor.sets.base.QuantumEngineer);
            assertNotSame(technician, evolved);
            assertEquals(technician.getId(), evolved.getId());
        }
    }

    @Test public void permanentAttackThresholdsIgnoreTurnOnlyBonuses() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.DiscardedSpecimen specimen = f.play(new com.visitor.sets.base.DiscardedSpecimen(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.ThePrimeOrganism prime = f.play(new com.visitor.sets.base.ThePrimeOrganism(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            specimen.addAttackAndHealth(4, 0, true);
            prime.addAttackAndHealth(5, 0, true);
            specimen.dispatchFact(TestFacts.turnEnd(f.player.getId()));
            prime.dispatchFact(TestFacts.turnEnd(f.player.getId()));
            assertEquals(0, f.game.pendingTransformCount());
            specimen.addAttackAndHealth(2, 0, false);
            prime.addAttackAndHealth(4, 0, false);
            specimen.dispatchFact(TestFacts.turnEnd(f.player.getId()));
            prime.dispatchFact(TestFacts.turnEnd(f.player.getId()));
            assertEquals(2, f.game.pendingTransformCount());
            f.game.changePhase();
            assertTrue(f.game.getCard(specimen.getId()) instanceof com.visitor.sets.base.ReconstitutedSpecimen);
            assertTrue(f.game.getCard(prime.getId()) instanceof com.visitor.sets.base.ThePerfectOrganism);
        }
    }

    @Test public void tacticalGeniusNeedsThreeAlliedAttackersOnTwoTurns() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.FieldTactician genius = f.play(new com.visitor.sets.base.FieldTactician(f.game, f.player.getId()), f.player);
            com.visitor.helpers.Arraylist<com.visitor.card.Card> attackers = new com.visitor.helpers.Arraylist<>();
            for (int i = 0; i < 3; i++) attackers.add(f.play(new CinderMilitant(f.game, f.player.getId()), f.player));
            f.game.installSourceOwnedTransforms();
            genius.dispatchFact(TestFacts.attack(attackers));
            genius.dispatchFact(TestFacts.attack(attackers));
            assertEquals(1, genius.getTransformProgress().total());
            assertEquals(0, f.game.pendingTransformCount());
            java.lang.reflect.Field turn = Base.class.getDeclaredField("turnCount");
            turn.setAccessible(true);
            turn.setInt(f.game, f.game.currentGlobalTurn() + 1);
            genius.dispatchFact(TestFacts.attack(attackers));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertTrue(f.game.getCard(genius.getId()) instanceof com.visitor.sets.base.WarStrategist);
        }
    }

    @Test public void realityArchitectCountsOtherAlliedInsightCardsAtCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.RealityArchitect architect = f.play(new com.visitor.sets.base.RealityArchitect(f.game, f.player.getId()), f.player);
            CinderMilitant ally = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant enemy = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            ally.addKeyword(com.visitor.card.Card.Keyword.Insight, false);
            enemy.addKeyword(com.visitor.card.Card.Keyword.Insight, false);
            f.game.installSourceOwnedTransforms();
            architect.dispatchFact(TestFacts.playCard(enemy));
            architect.dispatchFact(TestFacts.playCard(architect));
            assertEquals(0, architect.getTransformProgress().total());
            for (int i = 0; i < 3; i++) architect.dispatchFact(TestFacts.playCard(ally));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertTrue(f.game.getCard(architect.getId()) instanceof com.visitor.sets.base.RealityShaper);
        }
    }

    @Test public void patientZeroNeedsActualHealthDamageOnDistinctTurns() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.PatientZero patient = f.play(new com.visitor.sets.base.PatientZero(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            patient.dispatchFact(TestFacts.healthDamageSurvived(patient, 1));
            patient.dispatchFact(TestFacts.healthDamageSurvived(patient, 1));
            assertEquals(1, patient.getTransformProgress().total());
            java.lang.reflect.Field turn = Base.class.getDeclaredField("turnCount");
            turn.setAccessible(true);
            turn.setInt(f.game, f.game.currentGlobalTurn() + 1);
            patient.dispatchFact(TestFacts.healthDamageSurvived(patient, 1));
            turn.setInt(f.game, f.game.currentGlobalTurn() + 1);
            patient.dispatchFact(TestFacts.healthDamageSurvived(patient, 1));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertTrue(f.game.getCard(patient.getId()) instanceof com.visitor.sets.base.PatientOmega);
        }
    }

    @Test public void rapidRegeneratorCountsOnlyActualHealing() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.RegenerativeMutant rapid = f.play(new com.visitor.sets.base.RegenerativeMutant(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            rapid.dispatchFact(TestFacts.healthHealed(rapid, 2));
            rapid.dispatchFact(TestFacts.healthHealed(rapid, 3));
            assertEquals(5, rapid.getTransformProgress().total());
            assertEquals(0, f.game.pendingTransformCount());
            rapid.dispatchFact(TestFacts.healthHealed(rapid, 1));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertTrue(f.game.getCard(rapid.getId()) instanceof com.visitor.sets.base.UndyingMutant);
        }
    }

    @Test public void securityOfficerShieldAbsorptionTriggersAtThree() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.SecurityOfficer officer = f.play(new com.visitor.sets.base.SecurityOfficer(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            officer.dispatchFact(TestFacts.shieldDamageAbsorbed(officer, 2));
            assertEquals(0, f.game.pendingTransformCount());
            officer.dispatchFact(TestFacts.shieldDamageAbsorbed(officer, 1));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertTrue(f.game.getCard(officer.getId()) instanceof com.visitor.sets.base.AegisMarshal);
        }
    }

    @Test public void soulSculptorForecastsOnlyWhenAlliedUnitIsSacrificed() throws Exception {
        class ForecastRecordingGame extends Game {
            int forecastCalls;
            java.util.UUID lastForecastPlayer;
            @Override public void forecast(java.util.UUID playerId, int count) {
                assertEquals(1, count);
                forecastCalls++;
                lastForecastPlayer = playerId;
            }
        }
        ForecastRecordingGame game = new ForecastRecordingGame();
        try (GameTestFixture f = new GameTestFixture(game)) {
            com.visitor.sets.base.SoulSculptor sculptor = f.play(
                    new com.visitor.sets.base.SoulSculptor(game, f.player.getId()), f.player);
            com.visitor.sets.base.CinderMilitant ally = f.play(
                    new com.visitor.sets.base.CinderMilitant(game, f.player.getId()), f.player);
            com.visitor.sets.base.CinderMilitant enemy = f.play(
                    new com.visitor.sets.base.CinderMilitant(game, f.opponent.getId()), f.opponent);
            com.visitor.sets.base.StrikeCellSafehouse alliedAsset = f.play(
                    new com.visitor.sets.base.StrikeCellSafehouse(game, f.player.getId()), f.player);
            assertTrue(alliedAsset.hasType(com.visitor.card.Card.CardType.Asset));
            assertFalse(alliedAsset.hasType(com.visitor.card.Card.CardType.Unit));
            sculptor.dispatchFact(TestFacts.sacrifice(alliedAsset));
            sculptor.dispatchFact(TestFacts.sacrifice(enemy));
            assertEquals("Neither an Asset nor an enemy Unit qualifies", 0, game.forecastCalls);
            sculptor.dispatchFact(TestFacts.sacrifice(ally));
            assertEquals("Exactly one Forecast for an allied sacrificed Unit", 1, game.forecastCalls);
            assertEquals(f.player.getId(), game.lastForecastPlayer);
            assertEquals(0, game.pendingTransformCount());
        }
    }

}
