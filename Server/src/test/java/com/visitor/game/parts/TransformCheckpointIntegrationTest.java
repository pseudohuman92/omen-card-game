package com.visitor.game.parts;

import com.visitor.game.PendingTransform;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import static org.junit.Assert.*;

public class TransformCheckpointIntegrationTest {
    @Test public void queuedTransformRunsBeforePhaseAdvances() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper card = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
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
            incubator.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(f.player.getId()));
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
            altar.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(f.player.getId()));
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
            com.visitor.sets.base.WeaponsDevelopmentFacility facility = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.lang.reflect.Field field = Base.class.getDeclaredField("turnCount");
            field.setAccessible(true);
            for (int turn = 0; turn < 3; turn++) {
                field.setInt(f.game, turn);
                facility.getTransformProgress().creditQualifiedTurn(f.game.currentGlobalTurn(), true);
            }
            facility.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(f.player.getId()));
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
                site.triggeringForTransform().checkEvent(com.visitor.game.Event.turnStart(f.player.getId()));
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
                engine.triggeringForTransform().checkEvent(
                        com.visitor.game.Event.forecastCompleted(f.player.getId(), 1));
            }
            engine.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(f.player.getId()));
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
            keeper.triggeringForTransform().checkEvent(com.visitor.game.Event.debtRepaid(f.player.getId(), 2));
            assertEquals(0, f.game.pendingTransformCount());
            keeper.triggeringForTransform().checkEvent(com.visitor.game.Event.debtRepaid(f.player.getId(), 4));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.card.Card evolved = f.game.getCard(keeper.getId());
            assertTrue(evolved instanceof com.visitor.sets.base.PactAscendant);
            assertNotSame(keeper, evolved);
            assertEquals(keeper.getId(), evolved.getId());
            assertEquals("base.PactAscendant", evolved.getTransformProgress().transformedDestination());
            com.visitor.card.Card copy = evolved.freshCopy(f.player.getId());
            assertTrue(copy instanceof com.visitor.sets.base.PactAscendant);
            assertNotEquals(evolved.getId(), copy.getId());
            assertNotSame(evolved.getTransforming(), copy.getTransforming());
            assertEquals("base.PactAscendant", copy.getTransformProgress().transformedDestination());
            assertEquals("base.PactKeeper", copy.getTransforming().sourceFormId());
        }
    }

    @Test public void aegisCommanderRequiresFourOtherReadyAlliesAndTransformsAtCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AegisCommander commander = f.play(
                    new com.visitor.sets.base.AegisCommander(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.Stormtrooper[] allies = new com.visitor.sets.base.Stormtrooper[4];
            for (int i = 0; i < allies.length; i++)
                allies[i] = f.play(new com.visitor.sets.base.Stormtrooper(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.Stormtrooper enemy = f.play(
                    new com.visitor.sets.base.Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            assertTrue(commander.hasKeyword(com.visitor.card.Card.Keyword.Transform));
            allies[3].deplete();
            commander.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(f.player.getId()));
            assertEquals(0, f.game.pendingTransformCount());
            allies[3].newTurn();
            commander.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(f.opponent.getId()));
            assertEquals(0, f.game.pendingTransformCount());
            enemy.deplete();
            commander.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(f.player.getId()));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.installSourceOwnedTransforms();
            f.game.changePhase();
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.card.Card transformed = f.game.getCard(commander.getId());
            assertTrue(transformed instanceof com.visitor.sets.base.AegisHighCommander);
            assertNotSame(commander, transformed);
            assertEquals(commander.getId(), transformed.getId());
            assertEquals("base.AegisHighCommander", transformed.getTransformProgress().transformedDestination());
        }
    }

    @Test public void hitTeamRequiresOpponentAttackDamageOnDistinctTurnsAndTransformsAtCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.HitTeam team = f.play(
                    new com.visitor.sets.base.HitTeam(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.Stormtrooper enemy = f.play(
                    new com.visitor.sets.base.Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            f.game.installSourceOwnedTransforms();
            assertTrue(team.hasKeyword(com.visitor.card.Card.Keyword.Transform));
            com.visitor.card.containers.Damage combat = new com.visitor.card.containers.Damage(2, true, true);
            team.triggeringForTransform().checkEvent(com.visitor.game.Event.damage(team, enemy.getId(), combat));
            team.triggeringForTransform().checkEvent(com.visitor.game.Event.damage(team, f.opponent.getId(), new com.visitor.card.containers.Damage(2)));
            assertEquals(0, f.game.pendingTransformCount());
            team.triggeringForTransform().checkEvent(com.visitor.game.Event.damage(team, f.opponent.getId(), combat));
            team.triggeringForTransform().checkEvent(com.visitor.game.Event.damage(team, f.opponent.getId(), combat));
            assertEquals(1, team.getTransformProgress().total());
            assertEquals(0, f.game.pendingTransformCount());
            java.lang.reflect.Field turn = Base.class.getDeclaredField("turnCount");
            turn.setAccessible(true);
            turn.setInt(f.game, f.game.currentGlobalTurn() + 1);
            team.triggeringForTransform().checkEvent(com.visitor.game.Event.damage(team, f.opponent.getId(), combat));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            com.visitor.card.Card transformed = f.game.getCard(team.getId());
            assertTrue(transformed instanceof com.visitor.sets.base.VeteranHitTeam);
            assertNotSame(team, transformed);
            assertEquals(team.getId(), transformed.getId());
            assertEquals("base.VeteranHitTeam", transformed.getTransformProgress().transformedDestination());
        }
    }

    @Test public void recklessMercenaryCountsOnlyOpponentCombatDamageAndTransformsAtCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.RecklessMercenary mercenary = f.play(
                    new com.visitor.sets.base.RecklessMercenary(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.Stormtrooper enemy = f.play(
                    new com.visitor.sets.base.Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            f.game.installSourceOwnedTransforms();
            assertTrue(mercenary.hasKeyword(com.visitor.card.Card.Keyword.Transform));
            mercenary.triggeringForTransform().checkEvent(com.visitor.game.Event.damage(
                    mercenary, enemy.getId(), new com.visitor.card.containers.Damage(5, true, true)));
            mercenary.triggeringForTransform().checkEvent(com.visitor.game.Event.damage(
                    mercenary, f.opponent.getId(), new com.visitor.card.containers.Damage(5)));
            assertEquals(0, mercenary.getTransformProgress().total());
            mercenary.triggeringForTransform().checkEvent(com.visitor.game.Event.damage(
                    mercenary, f.opponent.getId(), new com.visitor.card.containers.Damage(3, true, true)));
            assertEquals(3, mercenary.getTransformProgress().total());
            assertEquals(0, f.game.pendingTransformCount());
            mercenary.triggeringForTransform().checkEvent(com.visitor.game.Event.damage(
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
            com.visitor.sets.base.BlitzRobbers robbers = f.play(
                    new com.visitor.sets.base.BlitzRobbers(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.Stormtrooper enemy = f.play(
                    new com.visitor.sets.base.Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            f.game.installSourceOwnedTransforms();
            assertTrue(robbers.hasKeyword(com.visitor.card.Card.Keyword.Transform));
            robbers.triggeringForTransform().checkEvent(com.visitor.game.Event.damage(
                    robbers, enemy.getId(), new com.visitor.card.containers.Damage(4, true, true)));
            robbers.triggeringForTransform().checkEvent(com.visitor.game.Event.damage(
                    robbers, f.opponent.getId(), new com.visitor.card.containers.Damage(4)));
            assertEquals(0, robbers.getTransformProgress().total());
            robbers.triggeringForTransform().checkEvent(com.visitor.game.Event.damage(
                    robbers, f.opponent.getId(), new com.visitor.card.containers.Damage(1, true, true)));
            assertEquals(1, robbers.getTransformProgress().total());
            assertEquals(0, f.game.pendingTransformCount());
            robbers.triggeringForTransform().checkEvent(com.visitor.game.Event.damage(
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
            drone.triggeringForTransform().checkEvent(com.visitor.game.Event.forecastCompleted(f.opponent.getId(), 1));
            drone.triggeringForTransform().checkEvent(com.visitor.game.Event.forecastCompleted(f.player.getId(), 1));
            drone.triggeringForTransform().checkEvent(com.visitor.game.Event.forecastCompleted(f.player.getId(), 2));
            assertEquals(1, drone.getTransformProgress().total());
            assertEquals(0, f.game.pendingTransformCount());
            java.lang.reflect.Field turn = Base.class.getDeclaredField("turnCount");
            turn.setAccessible(true);
            turn.setInt(f.game, f.game.currentGlobalTurn() + 1);
            drone.triggeringForTransform().checkEvent(com.visitor.game.Event.forecastCompleted(f.player.getId(), 1));
            assertEquals(0, f.game.pendingTransformCount());
            turn.setInt(f.game, f.game.currentGlobalTurn() + 1);
            drone.triggeringForTransform().checkEvent(com.visitor.game.Event.forecastCompleted(f.player.getId(), 1));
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
            analyst.triggeringForTransform().checkEvent(com.visitor.game.Event.knowledgeGained(f.player.getId(), blue, true));
            analyst.triggeringForTransform().checkEvent(com.visitor.game.Event.knowledgeGained(f.opponent.getId(), blue, false));
            assertEquals(0, analyst.getTransformProgress().total());
            for (int i = 0; i < 3; i++) analyst.triggeringForTransform().checkEvent(com.visitor.game.Event.knowledgeGained(f.player.getId(), blue, false));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(analyst.getId());
            assertTrue(evolved instanceof com.visitor.sets.base.NeuralAscendant);
            assertNotSame(analyst, evolved);
            assertEquals(analyst.getId(), evolved.getId());
        }
    }

    @Test public void necropainterCountsAlliedSacrificesBeforeCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.Necropainter painter = f.play(new com.visitor.sets.base.Necropainter(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.Stormtrooper ally = f.play(new com.visitor.sets.base.Stormtrooper(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.Stormtrooper enemy = f.play(new com.visitor.sets.base.Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            f.game.installSourceOwnedTransforms();
            painter.triggeringForTransform().checkEvent(com.visitor.game.Event.sacrifice(enemy));
            assertEquals(0, painter.getTransformProgress().total());
            for (int i = 0; i < 3; i++) painter.triggeringForTransform().checkEvent(com.visitor.game.Event.sacrifice(ally));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(painter.getId());
            assertTrue(evolved instanceof com.visitor.sets.base.SoulPainter);
            assertNotSame(painter, evolved);
            assertEquals(painter.getId(), evolved.getId());
        }
    }

    @Test public void assassinCountsEnemyCombatKillsByAlliedDeadlyUnits() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.Assassin assassin = f.play(new com.visitor.sets.base.Assassin(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.Assassin ally = f.play(new com.visitor.sets.base.Assassin(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.Assassin enemy = f.play(new com.visitor.sets.base.Assassin(f.game, f.opponent.getId()), f.opponent);
            f.game.installSourceOwnedTransforms();
            assertTrue(assassin.hasKeyword(com.visitor.card.Card.Keyword.Transform));
            assassin.triggeringForTransform().checkEvent(com.visitor.game.Event.death(enemy));
            assassin.triggeringForTransform().checkEvent(com.visitor.game.Event.death(ally, enemy.getId()));
            assertEquals(0, assassin.getTransformProgress().total());
            assassin.triggeringForTransform().checkEvent(com.visitor.game.Event.death(enemy, ally.getId()));
            assertEquals(1, assassin.getTransformProgress().total());
            assertEquals(0, f.game.pendingTransformCount());
            assassin.triggeringForTransform().checkEvent(com.visitor.game.Event.death(enemy, ally.getId()));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(assassin.getId());
            assertTrue(evolved instanceof com.visitor.sets.base.Deathbringer);
            assertNotSame(assassin, evolved);
            assertEquals(assassin.getId(), evolved.getId());
        }
    }

    @Test public void alphaPredatorRequiresTwoDistinctEnemyCombatKills() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AlphaPredator predator = f.play(new com.visitor.sets.base.AlphaPredator(f.game, f.player.getId()), f.player);
            Stormtrooper first = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            Stormtrooper second = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            Stormtrooper ally = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            predator.triggeringForTransform().checkEvent(com.visitor.game.Event.death(first));
            predator.triggeringForTransform().checkEvent(com.visitor.game.Event.death(ally, predator.getId()));
            assertEquals(0, predator.getTransformProgress().total());
            predator.triggeringForTransform().checkEvent(com.visitor.game.Event.death(first, predator.getId()));
            predator.triggeringForTransform().checkEvent(com.visitor.game.Event.death(first, predator.getId()));
            assertEquals(1, predator.getTransformProgress().total());
            assertEquals(0, f.game.pendingTransformCount());
            predator.triggeringForTransform().checkEvent(com.visitor.game.Event.death(second, predator.getId()));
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
            specimen.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(f.player.getId()));
            prime.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(f.player.getId()));
            assertEquals(0, f.game.pendingTransformCount());
            specimen.addAttackAndHealth(2, 0, false);
            prime.addAttackAndHealth(4, 0, false);
            specimen.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(f.player.getId()));
            prime.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(f.player.getId()));
            assertEquals(2, f.game.pendingTransformCount());
            f.game.changePhase();
            assertTrue(f.game.getCard(specimen.getId()) instanceof com.visitor.sets.base.RecoveredAberration);
            assertTrue(f.game.getCard(prime.getId()) instanceof com.visitor.sets.base.ThePerfectOrganism);
        }
    }

    @Test public void tacticalGeniusNeedsThreeAlliedAttackersOnTwoTurns() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.TacticalGenius genius = f.play(new com.visitor.sets.base.TacticalGenius(f.game, f.player.getId()), f.player);
            com.visitor.helpers.Arraylist<com.visitor.card.Card> attackers = new com.visitor.helpers.Arraylist<>();
            for (int i = 0; i < 3; i++) attackers.add(f.play(new Stormtrooper(f.game, f.player.getId()), f.player));
            f.game.installSourceOwnedTransforms();
            genius.triggeringForTransform().checkEvent(com.visitor.game.Event.attack(attackers));
            genius.triggeringForTransform().checkEvent(com.visitor.game.Event.attack(attackers));
            assertEquals(1, genius.getTransformProgress().total());
            assertEquals(0, f.game.pendingTransformCount());
            java.lang.reflect.Field turn = Base.class.getDeclaredField("turnCount");
            turn.setAccessible(true);
            turn.setInt(f.game, f.game.currentGlobalTurn() + 1);
            genius.triggeringForTransform().checkEvent(com.visitor.game.Event.attack(attackers));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertTrue(f.game.getCard(genius.getId()) instanceof com.visitor.sets.base.WarStrategist);
        }
    }

    @Test public void realityArchitectCountsOtherAlliedInsightCardsAtCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.RealityArchitect architect = f.play(new com.visitor.sets.base.RealityArchitect(f.game, f.player.getId()), f.player);
            Stormtrooper ally = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            ally.addKeyword(com.visitor.card.Card.Keyword.Insight, false);
            enemy.addKeyword(com.visitor.card.Card.Keyword.Insight, false);
            f.game.installSourceOwnedTransforms();
            architect.triggeringForTransform().checkEvent(com.visitor.game.Event.playCard(enemy));
            architect.triggeringForTransform().checkEvent(com.visitor.game.Event.playCard(architect));
            assertEquals(0, architect.getTransformProgress().total());
            for (int i = 0; i < 3; i++) architect.triggeringForTransform().checkEvent(com.visitor.game.Event.playCard(ally));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertTrue(f.game.getCard(architect.getId()) instanceof com.visitor.sets.base.RealityShaper);
        }
    }

    @Test public void patientZeroNeedsActualHealthDamageOnDistinctTurns() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.PatientZero patient = f.play(new com.visitor.sets.base.PatientZero(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            patient.triggeringForTransform().checkEvent(com.visitor.game.Event.healthDamageSurvived(patient, 1));
            patient.triggeringForTransform().checkEvent(com.visitor.game.Event.healthDamageSurvived(patient, 1));
            assertEquals(1, patient.getTransformProgress().total());
            java.lang.reflect.Field turn = Base.class.getDeclaredField("turnCount");
            turn.setAccessible(true);
            turn.setInt(f.game, f.game.currentGlobalTurn() + 1);
            patient.triggeringForTransform().checkEvent(com.visitor.game.Event.healthDamageSurvived(patient, 1));
            turn.setInt(f.game, f.game.currentGlobalTurn() + 1);
            patient.triggeringForTransform().checkEvent(com.visitor.game.Event.healthDamageSurvived(patient, 1));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertTrue(f.game.getCard(patient.getId()) instanceof com.visitor.sets.base.PatientOmega);
        }
    }

    @Test public void rapidRegeneratorCountsOnlyActualHealing() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.RapidRegenerator rapid = f.play(new com.visitor.sets.base.RapidRegenerator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            rapid.triggeringForTransform().checkEvent(com.visitor.game.Event.healthHealed(rapid, 2));
            rapid.triggeringForTransform().checkEvent(com.visitor.game.Event.healthHealed(rapid, 3));
            assertEquals(5, rapid.getTransformProgress().total());
            assertEquals(0, f.game.pendingTransformCount());
            rapid.triggeringForTransform().checkEvent(com.visitor.game.Event.healthHealed(rapid, 1));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertTrue(f.game.getCard(rapid.getId()) instanceof com.visitor.sets.base.ImmortalMutant);
        }
    }

    @Test public void securityOfficerShieldAbsorptionTriggersAtThree() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.SecurityOfficer officer = f.play(new com.visitor.sets.base.SecurityOfficer(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            officer.triggeringForTransform().checkEvent(com.visitor.game.Event.shieldDamageAbsorbed(officer, 2));
            assertEquals(0, f.game.pendingTransformCount());
            officer.triggeringForTransform().checkEvent(com.visitor.game.Event.shieldDamageAbsorbed(officer, 1));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            assertTrue(f.game.getCard(officer.getId()) instanceof com.visitor.sets.base.AegisMarshal);
        }
    }

    @Test public void registryFreeSourceOwnedCheckpointAndCopyPreserveFormIdentity() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ExperimentalDrone source = f.play(
                    new com.visitor.sets.base.ExperimentalDrone(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(source,
                    "base.ExperimentalDrone", "base.PredictiveDrone")));
            f.game.changePhase();
            com.visitor.card.Card transformed = f.game.getCard(source.getId());
            assertTrue(transformed instanceof com.visitor.sets.base.PredictiveDrone);
            assertEquals(source.getId(), transformed.getId());
            com.visitor.card.Card copy = new com.visitor.sets.base.ExperimentalDrone(f.game, f.player.getId());
            com.visitor.card.Card transformedCopy = f.game.copyTransformedCard(transformed, copy);
            assertTrue(transformedCopy instanceof com.visitor.sets.base.PredictiveDrone);
            assertNotSame(transformed, transformedCopy);
            assertEquals(copy.getId(), transformedCopy.getId());
        }
    }

    @Test public void sourceOwnedDefinitionRejectsUnapprovedDestinationWithoutMutatingSource() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ExperimentalDrone source = f.play(
                    new com.visitor.sets.base.ExperimentalDrone(f.game, f.player.getId()), f.player);
            assertThrows(IllegalArgumentException.class,
                    () -> com.visitor.game.TransformCheckpointTransaction.sourceOwnedDefinition(
                            source, "base.ApexPredator"));
            assertSame(source, f.game.getCard(source.getId()));
            assertFalse(source.getTransformProgress().isTransformed());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void registryFreeFailedCheckpointRetainsSourceAndQueuedRequest() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper source = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(source,
                    "base.ExperimentalDrone", "base.PredictiveDrone")));
            assertThrows(IllegalArgumentException.class, f.game::changePhase);
            assertSame(source, f.game.getCard(source.getId()));
            assertFalse(source.getTransformProgress().isTransformed());
            assertEquals(1, f.game.pendingTransformCount());
            assertEquals(com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
        }
    }

    @Test public void missingOrFailingTransformExecutorBlocksPhaseAndRetainsRequest() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper card = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            PendingTransform request = new PendingTransform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
            f.game.enqueuePendingTransform(request);
            // Production installs the source-owned executor by default; explicitly
            // remove it to exercise the missing-executor checkpoint contract.
            f.game.setTransformCheckpointExecutor(null);
            f.game.changePhase();
            assertEquals(com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
            assertEquals(1, f.game.pendingTransformCount());
            f.game.setTransformCheckpointExecutor(pending -> { throw new IllegalStateException("Transition incomplete"); });
            assertThrows(IllegalStateException.class, f.game::changePhase);
            assertEquals(com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
            assertEquals(1, f.game.pendingTransformCount());
        }
    }
    @Test public void gameExecutesInjectedFormDefinitionAtPhaseCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper card = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            f.game.setTransformCheckpointExecutor(new com.visitor.game.TransformCheckpointTransaction(
                    f.game, pending -> new com.visitor.game.TransformFormDefinition(
                            pending.destinationId(), new Stormtrooper(f.game, pending.card().controller),
                            java.util.Collections.emptyList(), java.util.Collections.emptyList()))::execute);
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    card, "base.ExperimentalDrone", "base.PredictiveDrone")));
            f.game.changePhase();
            assertEquals(0, f.game.pendingTransformCount());
            assertEquals("base.PredictiveDrone", card.getTransformProgress().transformedDestination());
            com.visitor.card.Card active = f.game.getCard(card.getId());
            assertNotSame(card, active);
            assertEquals(card.getId(), active.getId());
            assertSame(active, active.getTransforming().activeForm());
            assertTrue(active.toCardMessage().hasTransforming());
            assertEquals("base.ExperimentalDrone", active.toCardMessage().getTransforming().getSourceFormId());
            assertEquals("base.PredictiveDrone", active.toCardMessage().getTransforming().getDestinationFormId());
            assertTrue(active.toCardMessage().getTransforming().getTransformed());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
        }
    }


    @Test public void everyApprovedSourceBuildsItsDestinationThroughProductionOwnedConstructor() throws Exception {
        assertEquals(26, com.visitor.game.TransformCatalog.links().size());
        for (java.util.Map.Entry<String, String> pair :
                com.visitor.game.TransformCatalog.links().entrySet()) {
            try (GameTestFixture f = new GameTestFixture()) {
                String sourceId = pair.getKey();
                String destinationId = pair.getValue();
                Class<?> sourceType = Class.forName("com.visitor.sets.base."
                        + sourceId.substring("base.".length()));
                com.visitor.card.Card source = (com.visitor.card.Card) sourceType
                        .getConstructor(Game.class, java.util.UUID.class)
                        .newInstance(f.game, f.player.getId());
                com.visitor.game.TransformFormDefinition definition =
                        com.visitor.game.TransformCheckpointTransaction.sourceOwnedDefinition(
                                source, destinationId);
                assertEquals(sourceId, destinationId, definition.destinationId());
                assertNotNull(sourceId, definition);
                assertFalse(sourceId, source.getTransformProgress().isTransformed());
            }
        }
    }


    @Test public void allApprovedSourcesCompleteRegistryFreeProductionCheckpoints() throws Exception {
        assertEquals(26, com.visitor.game.TransformCatalog.links().size());
        for (java.util.Map.Entry<String, String> pair :
                com.visitor.game.TransformCatalog.links().entrySet()) {
            try (GameTestFixture f = new GameTestFixture()) {
                String sourceId = pair.getKey();
                String destinationId = pair.getValue();
                Class<?> sourceType = Class.forName("com.visitor.sets.base."
                        + sourceId.substring("base.".length()));
                com.visitor.card.Card source = (com.visitor.card.Card) sourceType
                        .getConstructor(Game.class, java.util.UUID.class)
                        .newInstance(f.game, f.player.getId());
                f.play(source, f.player);
                java.util.UUID identity = source.getId();
                assertTrue(sourceId, f.game.enqueuePendingTransform(
                        new PendingTransform(source, sourceId, destinationId)));
                f.game.changePhase();
                com.visitor.card.Card active = f.game.getCard(identity);
                assertNotNull(sourceId, active);
                assertNotSame(sourceId, source, active);
                assertEquals(sourceId, identity, active.getId());
                assertEquals(sourceId, destinationId,
                        "base." + active.getClass().getSimpleName());
                assertEquals(sourceId, destinationId,
                        active.getTransformProgress().transformedDestination());
                assertSame(sourceId, active, active.getTransforming().activeForm());
                assertEquals(sourceId, 0, f.game.pendingTransformCount());
            }
        }
    }


    @Test public void transformedProgenitorPreservesIdentityAndControllerAcrossCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator incubator = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            java.util.UUID identity = incubator.getId();
            java.util.UUID controller = incubator.controller;
            f.game.installSourceOwnedTransforms();
            java.lang.reflect.Field field = Base.class.getDeclaredField("turnCount");
            field.setAccessible(true);
            for (int turn = 0; turn < 3; turn++) {
                field.setInt(f.game, turn);
                incubator.getTransformProgress().creditQualifiedTurn(f.game.currentGlobalTurn(), true);
            }
            incubator.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(controller));
            assertEquals(1, f.game.pendingTransformCount());
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertNotNull(evolved);
            assertNotSame(incubator, evolved);
            assertEquals(identity, evolved.getId());
            assertEquals(controller, evolved.controller);
            assertEquals(Base.Zone.Play, evolved.zone);
            assertSame(incubator.getTransformProgress(), evolved.getTransformProgress());
            assertEquals("base.TheProgenitor", evolved.getTransformProgress().transformedDestination());
        }
    }

    @Test public void evolvedUnitRetainsPermanentTemporaryCombatStateAndDepletion() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator incubator = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            incubator.deplete();
            java.util.UUID id = incubator.getId();
            for (int turn = 0; turn < 3; turn++)
                incubator.getTransformProgress().creditEvent(1);
            assertTrue(f.game.enqueuePendingTransform(new com.visitor.game.PendingTransform(
                    incubator, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(id);
            assertNotNull(evolved);
            assertFalse(evolved.isDepleted()); // Approved Asset-to-Unit readying exception.
            assertEquals(id, evolved.getId());
            assertEquals(0, evolved.getShields()); // Asset has no Shield pool; do not invent Shield on Transform.
            int printedAttack = evolved.damagable.getPrintedAttack();
            evolved.addAttackAndHealth(2, 1, false);
            evolved.addAttackAndHealth(1, 1, true);
            assertEquals(printedAttack + 3, evolved.getAttack());
            com.visitor.card.properties.Damagable.TransformCombatSnapshot state =
                    evolved.damagable.transformCombatSnapshot();
            assertEquals(0, state.persistentAttackBonus()); // Ordinary non-turnly bonus is in attack, not the persistent-after-leaving-Play field.
            assertEquals(printedAttack + 2, state.attack());
            assertEquals(1, state.temporaryAttack());
            assertTrue(evolved.getTransformProgress().isTransformed());
        }
    }

    @Test public void predatorCheckpointRetainsPermanentTemporaryBonusesAndSpentShields() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AlphaPredator source = f.play(
                    new com.visitor.sets.base.AlphaPredator(f.game, f.player.getId()), f.player);
            source.addAttackAndHealth(2, 2, false);
            source.addAttackAndHealth(1, 1, true);
            source.addShield(3, false);
            source.damagable.removeShield(1);
            source.damagable.receiveDamage(new com.visitor.card.containers.Damage(1), null);
            source.deplete();
            java.util.UUID attackTarget = java.util.UUID.randomUUID();
            source.damagable.setAttacking(attackTarget);
            source.damagable.markAttackedThisTurn();
            java.util.UUID id = source.getId();
            com.visitor.card.properties.Damagable.TransformCombatSnapshot before =
                    source.damagable.transformCombatSnapshot();
            assertTrue(f.game.enqueuePendingTransform(new com.visitor.game.PendingTransform(
                    source, "base.AlphaPredator", "base.ApexPredator")));
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(id);
            assertTrue(evolved instanceof com.visitor.sets.base.ApexPredator);
            com.visitor.card.properties.Damagable.TransformCombatSnapshot after =
                    evolved.damagable.transformCombatSnapshot();
            assertEquals(id, evolved.getId());
            assertTrue(evolved.isDepleted());
            assertEquals(before.persistentAttackBonus(), after.persistentAttackBonus());
            assertEquals(before.persistentHealthBonus(), after.persistentHealthBonus());
            assertEquals(before.temporaryAttack(), after.temporaryAttack());
            assertEquals(before.temporaryHealth(), after.temporaryHealth());
            assertEquals(before.shield(), after.shield());
            assertEquals(before.maxHealth() - before.health(), after.maxHealth() - after.health());
            assertEquals(before.attackTarget(), after.attackTarget());
            assertEquals(attackTarget, after.attackTarget());
            assertEquals(before.attackedThisTurn(), after.attackedThisTurn());
            assertTrue(after.attackedThisTurn());
            assertEquals(6, after.printedAttack());
            assertEquals(6, after.printedHealth());
        }
    }

    @Test public void unitTransformReconcilesIllegalHostedAttachmentOnce() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AlphaPredator source = f.play(
                    new com.visitor.sets.base.AlphaPredator(f.game, f.player.getId()), f.player);
            com.visitor.sets.base.Stormtrooper attachment = f.play(
                    new com.visitor.sets.base.Stormtrooper(f.game, f.player.getId()), f.player);
            java.util.concurrent.atomic.AtomicBoolean legal = new java.util.concurrent.atomic.AtomicBoolean(true);
            java.util.concurrent.atomic.AtomicInteger removed = new java.util.concurrent.atomic.AtomicInteger();
            attachment.setAttachable(target -> legal.get() && target.getId().equals(source.getId()),
                    ignored -> {}, ignored -> removed.incrementAndGet());
            attachment.setAttachmentTarget(source.getId());
            attachment.attachToSelectedTarget();
            assertEquals(1, source.attachments.size());
            legal.set(false);
            java.util.UUID id = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new com.visitor.game.PendingTransform(
                    source, "base.AlphaPredator", "base.ApexPredator")));
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(id);
            assertTrue(evolved instanceof com.visitor.sets.base.ApexPredator);
            assertTrue(evolved.attachments.isEmpty());
            assertNull(attachment.getAttachmentTarget());
            assertEquals(1, removed.get());
            evolved.reconcileHostedAttachmentsAfterTransform();
            assertEquals(1, removed.get());
        }
    }

    @Test public void transformedUnitLeavingPlayClearsCountersAndCannotRemainInPlay() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AlphaPredator source = f.play(
                    new com.visitor.sets.base.AlphaPredator(f.game, f.player.getId()), f.player);
            source.addCounters("suppression", 2);
            java.util.UUID id = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new com.visitor.game.PendingTransform(
                    source, "base.AlphaPredator", "base.ApexPredator")));
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(id);
            assertTrue(evolved.hasCounters("suppression", 2));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            assertFalse(evolved.hasCounters("suppression", 1));
            assertSame(evolved, f.game.getCard(id));
            com.visitor.protocol.Types.CardP handSnapshot = evolved.toCardMessage().build();
            assertEquals(id.toString(), handSnapshot.getId());
            assertEquals(Base.Zone.Hand.toString(), handSnapshot.getZone());
            assertTrue(handSnapshot.hasTransforming());
            assertTrue(handSnapshot.getTransforming().getTransformed());
            assertEquals("base.AlphaPredator", handSnapshot.getTransforming().getSourceFormId());
            assertEquals("base.ApexPredator", handSnapshot.getTransforming().getDestinationFormId());
            com.visitor.card.Card copy = evolved.freshCopy(f.player.getId());
            assertNotEquals(evolved.getId(), copy.getId());
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals("base.ApexPredator", copy.toCardMessage().build()
                    .getTransforming().getDestinationFormId());
        }
    }

    @Test public void transformedUnitRetainsExternalAndTurnScopedTriggerOwnership() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AlphaPredator source = f.play(
                    new com.visitor.sets.base.AlphaPredator(f.game, f.player.getId()), f.player);
            java.util.concurrent.atomic.AtomicInteger external = new java.util.concurrent.atomic.AtomicInteger();
            java.util.concurrent.atomic.AtomicInteger temporary = new java.util.concurrent.atomic.AtomicInteger();
            source.triggeringForTransform().addExternallyGrantedEventChecker(
                    com.visitor.card.containers.EventChecker.of(f.game, source,
                            com.visitor.game.Event.EventType.Turn_End, event -> true,
                            event -> external.incrementAndGet()));
            source.triggeringForTransform().addEventCheckerUntilTurnEnd(
                    com.visitor.card.containers.EventChecker.of(f.game, source,
                            com.visitor.game.Event.EventType.Turn_End, event -> true,
                            event -> temporary.incrementAndGet()));
            java.util.UUID id = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new com.visitor.game.PendingTransform(
                    source, "base.AlphaPredator", "base.ApexPredator")));
            f.game.changePhase();
            com.visitor.card.Card evolved = f.game.getCard(id);
            assertTrue(evolved instanceof com.visitor.sets.base.ApexPredator);
            evolved.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(f.player.getId()));
            assertEquals(1, external.get());
            assertEquals(1, temporary.get());
            evolved.triggeringForTransform().checkEvent(com.visitor.game.Event.turnEnd(f.player.getId()));
            assertEquals(2, external.get());
            assertEquals(1, temporary.get());
        }
    }
    @Test public void firstPriorityPassDefersQueuedTransformUntilCheckpoint() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper source = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(source,
                    "base.ExperimentalDrone", "base.PredictiveDrone")));
            java.util.concurrent.atomic.AtomicInteger executed = new java.util.concurrent.atomic.AtomicInteger();
            f.game.setTransformCheckpointExecutor(pending -> executed.incrementAndGet());
            f.game.pass(f.player.getId());
            assertEquals(1, f.game.passCount);
            assertEquals(f.opponent.getId(), f.game.activePlayer);
            assertEquals(1, f.game.pendingTransformCount());
            assertEquals(0, executed.get());
            assertEquals(com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
        }
    }

    @Test public void secondPriorityPassExecutesTransformBeforeAdvancingPhase() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper source = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(source,
                    "base.ExperimentalDrone", "base.PredictiveDrone")));
            java.util.concurrent.atomic.AtomicInteger executed = new java.util.concurrent.atomic.AtomicInteger();
            f.game.setTransformCheckpointExecutor(pending -> {
                assertSame(source, pending.card());
                assertEquals(com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
                pending.card().getTransformProgress().markTransformedFrom(pending.sourceId());
                executed.incrementAndGet();
            });
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            assertEquals(1, executed.get());
            assertEquals(0, f.game.pendingTransformCount());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
        }
    }

    @Test public void wrongPriorityPassCannotAdvancePendingTransform() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper source = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(source,
                    "base.ExperimentalDrone", "base.PredictiveDrone")));
            java.util.concurrent.atomic.AtomicInteger executed = new java.util.concurrent.atomic.AtomicInteger();
            f.game.setTransformCheckpointExecutor(pending -> executed.incrementAndGet());
            assertThrows(com.visitor.game.IllegalGameActionException.class,
                    () -> f.game.pass(f.opponent.getId()));
            assertEquals(0, f.game.passCount);
            assertEquals(1, f.game.pendingTransformCount());
            assertEquals(0, executed.get());
            assertEquals(f.player.getId(), f.game.activePlayer);
        }
    }

    @Test public void missingTransformExecutorBlocksSecondPriorityPassPhaseAdvance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper source = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(source,
                    "base.ExperimentalDrone", "base.PredictiveDrone")));
            f.game.setTransformCheckpointExecutor(null);
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            assertEquals(com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
            assertEquals(1, f.game.pendingTransformCount());
            assertSame(source, f.game.getCard(source.getId()));
        }
    }

    @Test public void failingTransformExecutorOnSecondPriorityPassRetainsSourceAndRequest() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper source = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(source,
                    "base.ExperimentalDrone", "base.PredictiveDrone")));
            f.game.setTransformCheckpointExecutor(pending -> {
                throw new IllegalStateException("Transform resolution failed");
            });
            f.game.pass(f.player.getId());
            assertThrows(IllegalStateException.class, () -> f.game.pass(f.opponent.getId()));
            assertEquals(com.visitor.protocol.Types.Phase.MAIN_BEFORE, f.game.phase);
            assertEquals(1, f.game.pendingTransformCount());
            assertSame(source, f.game.getCard(source.getId()));
            assertFalse(source.getTransformProgress().isTransformed());
        }
    }
    @Test public void evolutionaryIncubatorProductionTransformResolvesAfterBothPriorityPasses() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            assertSame("First pass cannot transform the source", source, f.game.getCard(identity));
            assertEquals(1, f.game.pendingTransformCount());
            assertEquals(f.opponent.getId(), f.game.activePlayer);
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheProgenitor);
            assertNotSame(source, evolved);
            assertEquals(identity, evolved.getId());
            assertEquals(f.player.getId(), evolved.controller);
            assertEquals(0, f.game.pendingTransformCount());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            assertTrue(evolved.getTransformProgress().isTransformed());
        }
    }

    @Test public void altarofAscensionProductionTransformResolvesAfterBothPriorityPasses() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            assertSame("First pass cannot transform the source", source, f.game.getCard(identity));
            assertEquals(1, f.game.pendingTransformCount());
            assertEquals(f.opponent.getId(), f.game.activePlayer);
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheUnhallowed);
            assertNotSame(source, evolved);
            assertEquals(identity, evolved.getId());
            assertEquals(f.player.getId(), evolved.controller);
            assertEquals(0, f.game.pendingTransformCount());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            assertTrue(evolved.getTransformProgress().isTransformed());
        }
    }

    @Test public void weaponsDevelopmentFacilityProductionTransformResolvesAfterBothPriorityPasses() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            assertSame("First pass cannot transform the source", source, f.game.getCard(identity));
            assertEquals(1, f.game.pendingTransformCount());
            assertEquals(f.opponent.getId(), f.game.activePlayer);
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.DoomsdayArsenal);
            assertNotSame(source, evolved);
            assertEquals(identity, evolved.getId());
            assertEquals(f.player.getId(), evolved.controller);
            assertEquals(0, f.game.pendingTransformCount());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            assertTrue(evolved.getTransformProgress().isTransformed());
        }
    }

    @Test public void citadelConstructionSiteProductionTransformResolvesAfterBothPriorityPasses() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            assertSame("First pass cannot transform the source", source, f.game.getCard(identity));
            assertEquals(1, f.game.pendingTransformCount());
            assertEquals(f.opponent.getId(), f.game.activePlayer);
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheIronCitadel);
            assertNotSame(source, evolved);
            assertEquals(identity, evolved.getId());
            assertEquals(f.player.getId(), evolved.controller);
            assertEquals(0, f.game.pendingTransformCount());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            assertTrue(evolved.getTransformProgress().isTransformed());
        }
    }

    @Test public void probabilityEngineProductionTransformResolvesAfterBothPriorityPasses() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            assertSame("First pass cannot transform the source", source, f.game.getCard(identity));
            assertEquals(1, f.game.pendingTransformCount());
            assertEquals(f.opponent.getId(), f.game.activePlayer);
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.OracleofSingularity);
            assertNotSame(source, evolved);
            assertEquals(identity, evolved.getId());
            assertEquals(f.player.getId(), evolved.controller);
            assertEquals(0, f.game.pendingTransformCount());
            assertEquals(com.visitor.protocol.Types.Phase.ATTACK, f.game.phase);
            assertTrue(evolved.getTransformProgress().isTransformed());
        }
    }

    @Test public void evolutionaryIncubatorPriorityTransformSerializesAndPersistsAfterHandMove() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(identity));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card transformed = f.game.getCard(identity);
            assertTrue(transformed instanceof com.visitor.sets.base.TheProgenitor);
            assertEquals(identity, transformed.getId());
            assertEquals(f.player.getId(), transformed.controller);
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.protocol.Types.CardP snapshot = transformed.toCardMessage().build();
            assertEquals(identity.toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.EvolutionaryIncubator", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheProgenitor", snapshot.getTransforming().getDestinationFormId());
            transformed.moveToZone(Base.Zone.Hand);
            assertSame(transformed, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, transformed.zone);
            com.visitor.protocol.Types.CardP hand = transformed.toCardMessage().build();
            assertEquals(Base.Zone.Hand.toString(), hand.getZone());
            assertTrue(hand.getTransforming().getTransformed());
            assertEquals("base.TheProgenitor", hand.getTransforming().getDestinationFormId());
        }
    }

    @Test public void altarofAscensionPriorityTransformSerializesAndPersistsAfterHandMove() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(identity));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card transformed = f.game.getCard(identity);
            assertTrue(transformed instanceof com.visitor.sets.base.TheUnhallowed);
            assertEquals(identity, transformed.getId());
            assertEquals(f.player.getId(), transformed.controller);
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.protocol.Types.CardP snapshot = transformed.toCardMessage().build();
            assertEquals(identity.toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.AltarofAscension", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheUnhallowed", snapshot.getTransforming().getDestinationFormId());
            transformed.moveToZone(Base.Zone.Hand);
            assertSame(transformed, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, transformed.zone);
            com.visitor.protocol.Types.CardP hand = transformed.toCardMessage().build();
            assertEquals(Base.Zone.Hand.toString(), hand.getZone());
            assertTrue(hand.getTransforming().getTransformed());
            assertEquals("base.TheUnhallowed", hand.getTransforming().getDestinationFormId());
        }
    }

    @Test public void weaponsDevelopmentFacilityPriorityTransformSerializesAndPersistsAfterHandMove() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(identity));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card transformed = f.game.getCard(identity);
            assertTrue(transformed instanceof com.visitor.sets.base.DoomsdayArsenal);
            assertEquals(identity, transformed.getId());
            assertEquals(f.player.getId(), transformed.controller);
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.protocol.Types.CardP snapshot = transformed.toCardMessage().build();
            assertEquals(identity.toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.WeaponsDevelopmentFacility", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.DoomsdayArsenal", snapshot.getTransforming().getDestinationFormId());
            transformed.moveToZone(Base.Zone.Hand);
            assertSame(transformed, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, transformed.zone);
            com.visitor.protocol.Types.CardP hand = transformed.toCardMessage().build();
            assertEquals(Base.Zone.Hand.toString(), hand.getZone());
            assertTrue(hand.getTransforming().getTransformed());
            assertEquals("base.DoomsdayArsenal", hand.getTransforming().getDestinationFormId());
        }
    }

    @Test public void citadelConstructionSitePriorityTransformSerializesAndPersistsAfterHandMove() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(identity));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card transformed = f.game.getCard(identity);
            assertTrue(transformed instanceof com.visitor.sets.base.TheIronCitadel);
            assertEquals(identity, transformed.getId());
            assertEquals(f.player.getId(), transformed.controller);
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.protocol.Types.CardP snapshot = transformed.toCardMessage().build();
            assertEquals(identity.toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.CitadelConstructionSite", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheIronCitadel", snapshot.getTransforming().getDestinationFormId());
            transformed.moveToZone(Base.Zone.Hand);
            assertSame(transformed, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, transformed.zone);
            com.visitor.protocol.Types.CardP hand = transformed.toCardMessage().build();
            assertEquals(Base.Zone.Hand.toString(), hand.getZone());
            assertTrue(hand.getTransforming().getTransformed());
            assertEquals("base.TheIronCitadel", hand.getTransforming().getDestinationFormId());
        }
    }

    @Test public void probabilityEnginePriorityTransformSerializesAndPersistsAfterHandMove() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(identity));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card transformed = f.game.getCard(identity);
            assertTrue(transformed instanceof com.visitor.sets.base.OracleofSingularity);
            assertEquals(identity, transformed.getId());
            assertEquals(f.player.getId(), transformed.controller);
            assertEquals(0, f.game.pendingTransformCount());
            com.visitor.protocol.Types.CardP snapshot = transformed.toCardMessage().build();
            assertEquals(identity.toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.ProbabilityEngine", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.OracleofSingularity", snapshot.getTransforming().getDestinationFormId());
            transformed.moveToZone(Base.Zone.Hand);
            assertSame(transformed, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, transformed.zone);
            com.visitor.protocol.Types.CardP hand = transformed.toCardMessage().build();
            assertEquals(Base.Zone.Hand.toString(), hand.getZone());
            assertTrue(hand.getTransforming().getTransformed());
            assertEquals("base.OracleofSingularity", hand.getTransforming().getDestinationFormId());
        }
    }


    @Test public void evolutionaryIncubatorPriorityTransformCopyRetainsFormWithoutIdentityAliasing() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(originalId));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheProgenitor);
            assertTrue(evolved.getTransformProgress().isTransformed());
            com.visitor.card.Card copy = evolved.freshCopy(f.player.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.player.getId(), copy.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            com.visitor.protocol.Types.CardP copySnapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), copySnapshot.getId());
            assertTrue(copySnapshot.hasTransforming());
            assertTrue(copySnapshot.getTransforming().getTransformed());
            assertEquals("base.EvolutionaryIncubator", copySnapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheProgenitor", copySnapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void altarofAscensionPriorityTransformCopyRetainsFormWithoutIdentityAliasing() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(originalId));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheUnhallowed);
            assertTrue(evolved.getTransformProgress().isTransformed());
            com.visitor.card.Card copy = evolved.freshCopy(f.player.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.player.getId(), copy.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            com.visitor.protocol.Types.CardP copySnapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), copySnapshot.getId());
            assertTrue(copySnapshot.hasTransforming());
            assertTrue(copySnapshot.getTransforming().getTransformed());
            assertEquals("base.AltarofAscension", copySnapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheUnhallowed", copySnapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void weaponsDevelopmentFacilityPriorityTransformCopyRetainsFormWithoutIdentityAliasing() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(originalId));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.DoomsdayArsenal);
            assertTrue(evolved.getTransformProgress().isTransformed());
            com.visitor.card.Card copy = evolved.freshCopy(f.player.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.player.getId(), copy.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            com.visitor.protocol.Types.CardP copySnapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), copySnapshot.getId());
            assertTrue(copySnapshot.hasTransforming());
            assertTrue(copySnapshot.getTransforming().getTransformed());
            assertEquals("base.WeaponsDevelopmentFacility", copySnapshot.getTransforming().getSourceFormId());
            assertEquals("base.DoomsdayArsenal", copySnapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void citadelConstructionSitePriorityTransformCopyRetainsFormWithoutIdentityAliasing() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(originalId));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheIronCitadel);
            assertTrue(evolved.getTransformProgress().isTransformed());
            com.visitor.card.Card copy = evolved.freshCopy(f.player.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.player.getId(), copy.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            com.visitor.protocol.Types.CardP copySnapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), copySnapshot.getId());
            assertTrue(copySnapshot.hasTransforming());
            assertTrue(copySnapshot.getTransforming().getTransformed());
            assertEquals("base.CitadelConstructionSite", copySnapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheIronCitadel", copySnapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void probabilityEnginePriorityTransformCopyRetainsFormWithoutIdentityAliasing() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            assertSame(source, f.game.getCard(originalId));
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.OracleofSingularity);
            assertTrue(evolved.getTransformProgress().isTransformed());
            com.visitor.card.Card copy = evolved.freshCopy(f.player.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.player.getId(), copy.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            com.visitor.protocol.Types.CardP copySnapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), copySnapshot.getId());
            assertTrue(copySnapshot.hasTransforming());
            assertTrue(copySnapshot.getTransforming().getTransformed());
            assertEquals("base.ProbabilityEngine", copySnapshot.getTransforming().getSourceFormId());
            assertEquals("base.OracleofSingularity", copySnapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }


    @Test public void evolutionaryIncubatorPriorityTransformCopyToOpponentPreservesFormAndControllerIsolation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(originalId);
            assertTrue(original instanceof com.visitor.sets.base.TheProgenitor);
            com.visitor.card.Card opponentCopy = original.freshCopy(f.opponent.getId());
            assertNotEquals(originalId, opponentCopy.getId());
            assertEquals(f.opponent.getId(), opponentCopy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(opponentCopy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), opponentCopy.getPrintedCost());
            assertEquals(original.knowledge, opponentCopy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = opponentCopy.toCardMessage().build();
            assertEquals(opponentCopy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.EvolutionaryIncubator", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheProgenitor", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void altarofAscensionPriorityTransformCopyToOpponentPreservesFormAndControllerIsolation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(originalId);
            assertTrue(original instanceof com.visitor.sets.base.TheUnhallowed);
            com.visitor.card.Card opponentCopy = original.freshCopy(f.opponent.getId());
            assertNotEquals(originalId, opponentCopy.getId());
            assertEquals(f.opponent.getId(), opponentCopy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(opponentCopy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), opponentCopy.getPrintedCost());
            assertEquals(original.knowledge, opponentCopy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = opponentCopy.toCardMessage().build();
            assertEquals(opponentCopy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.AltarofAscension", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheUnhallowed", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void weaponsDevelopmentFacilityPriorityTransformCopyToOpponentPreservesFormAndControllerIsolation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(originalId);
            assertTrue(original instanceof com.visitor.sets.base.DoomsdayArsenal);
            com.visitor.card.Card opponentCopy = original.freshCopy(f.opponent.getId());
            assertNotEquals(originalId, opponentCopy.getId());
            assertEquals(f.opponent.getId(), opponentCopy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(opponentCopy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), opponentCopy.getPrintedCost());
            assertEquals(original.knowledge, opponentCopy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = opponentCopy.toCardMessage().build();
            assertEquals(opponentCopy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.WeaponsDevelopmentFacility", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.DoomsdayArsenal", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void citadelConstructionSitePriorityTransformCopyToOpponentPreservesFormAndControllerIsolation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(originalId);
            assertTrue(original instanceof com.visitor.sets.base.TheIronCitadel);
            com.visitor.card.Card opponentCopy = original.freshCopy(f.opponent.getId());
            assertNotEquals(originalId, opponentCopy.getId());
            assertEquals(f.opponent.getId(), opponentCopy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(opponentCopy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), opponentCopy.getPrintedCost());
            assertEquals(original.knowledge, opponentCopy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = opponentCopy.toCardMessage().build();
            assertEquals(opponentCopy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.CitadelConstructionSite", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheIronCitadel", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void probabilityEnginePriorityTransformCopyToOpponentPreservesFormAndControllerIsolation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(originalId);
            assertTrue(original instanceof com.visitor.sets.base.OracleofSingularity);
            com.visitor.card.Card opponentCopy = original.freshCopy(f.opponent.getId());
            assertNotEquals(originalId, opponentCopy.getId());
            assertEquals(f.opponent.getId(), opponentCopy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(opponentCopy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), opponentCopy.getPrintedCost());
            assertEquals(original.knowledge, opponentCopy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = opponentCopy.toCardMessage().build();
            assertEquals(opponentCopy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.ProbabilityEngine", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.OracleofSingularity", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }


    @Test public void evolutionaryIncubatorPriorityTransformDiscardAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheProgenitor);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, evolved.zone);
            com.visitor.protocol.Types.CardP discarded = evolved.toCardMessage().build();
            assertEquals(Base.Zone.Discard_Pile.toString(), discarded.getZone());
            assertTrue(discarded.getTransforming().getTransformed());
            assertEquals("base.EvolutionaryIncubator", discarded.getTransforming().getSourceFormId());
            assertEquals("base.TheProgenitor", discarded.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP returned = evolved.toCardMessage().build();
            assertEquals(identity.toString(), returned.getId());
            assertEquals(Base.Zone.Hand.toString(), returned.getZone());
            assertTrue(returned.getTransforming().getTransformed());
            assertEquals("base.TheProgenitor", returned.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void altarofAscensionPriorityTransformDiscardAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheUnhallowed);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, evolved.zone);
            com.visitor.protocol.Types.CardP discarded = evolved.toCardMessage().build();
            assertEquals(Base.Zone.Discard_Pile.toString(), discarded.getZone());
            assertTrue(discarded.getTransforming().getTransformed());
            assertEquals("base.AltarofAscension", discarded.getTransforming().getSourceFormId());
            assertEquals("base.TheUnhallowed", discarded.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP returned = evolved.toCardMessage().build();
            assertEquals(identity.toString(), returned.getId());
            assertEquals(Base.Zone.Hand.toString(), returned.getZone());
            assertTrue(returned.getTransforming().getTransformed());
            assertEquals("base.TheUnhallowed", returned.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void weaponsDevelopmentFacilityPriorityTransformDiscardAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.DoomsdayArsenal);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, evolved.zone);
            com.visitor.protocol.Types.CardP discarded = evolved.toCardMessage().build();
            assertEquals(Base.Zone.Discard_Pile.toString(), discarded.getZone());
            assertTrue(discarded.getTransforming().getTransformed());
            assertEquals("base.WeaponsDevelopmentFacility", discarded.getTransforming().getSourceFormId());
            assertEquals("base.DoomsdayArsenal", discarded.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP returned = evolved.toCardMessage().build();
            assertEquals(identity.toString(), returned.getId());
            assertEquals(Base.Zone.Hand.toString(), returned.getZone());
            assertTrue(returned.getTransforming().getTransformed());
            assertEquals("base.DoomsdayArsenal", returned.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void citadelConstructionSitePriorityTransformDiscardAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheIronCitadel);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, evolved.zone);
            com.visitor.protocol.Types.CardP discarded = evolved.toCardMessage().build();
            assertEquals(Base.Zone.Discard_Pile.toString(), discarded.getZone());
            assertTrue(discarded.getTransforming().getTransformed());
            assertEquals("base.CitadelConstructionSite", discarded.getTransforming().getSourceFormId());
            assertEquals("base.TheIronCitadel", discarded.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP returned = evolved.toCardMessage().build();
            assertEquals(identity.toString(), returned.getId());
            assertEquals(Base.Zone.Hand.toString(), returned.getZone());
            assertTrue(returned.getTransforming().getTransformed());
            assertEquals("base.TheIronCitadel", returned.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void probabilityEnginePriorityTransformDiscardAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.OracleofSingularity);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, evolved.zone);
            com.visitor.protocol.Types.CardP discarded = evolved.toCardMessage().build();
            assertEquals(Base.Zone.Discard_Pile.toString(), discarded.getZone());
            assertTrue(discarded.getTransforming().getTransformed());
            assertEquals("base.ProbabilityEngine", discarded.getTransforming().getSourceFormId());
            assertEquals("base.OracleofSingularity", discarded.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP returned = evolved.toCardMessage().build();
            assertEquals(identity.toString(), returned.getId());
            assertEquals(Base.Zone.Hand.toString(), returned.getZone());
            assertTrue(returned.getTransforming().getTransformed());
            assertEquals("base.OracleofSingularity", returned.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }


    @Test public void evolutionaryIncubatorPriorityTransformDeckAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheProgenitor);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Deck, evolved.zone);
            com.visitor.protocol.Types.CardP deckSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), deckSnapshot.getId());
            assertEquals(Base.Zone.Deck.toString(), deckSnapshot.getZone());
            assertTrue(deckSnapshot.getTransforming().getTransformed());
            assertEquals("base.EvolutionaryIncubator", deckSnapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheProgenitor", deckSnapshot.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP handSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), handSnapshot.getId());
            assertTrue(handSnapshot.getTransforming().getTransformed());
            assertEquals("base.TheProgenitor", handSnapshot.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void altarofAscensionPriorityTransformDeckAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheUnhallowed);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Deck, evolved.zone);
            com.visitor.protocol.Types.CardP deckSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), deckSnapshot.getId());
            assertEquals(Base.Zone.Deck.toString(), deckSnapshot.getZone());
            assertTrue(deckSnapshot.getTransforming().getTransformed());
            assertEquals("base.AltarofAscension", deckSnapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheUnhallowed", deckSnapshot.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP handSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), handSnapshot.getId());
            assertTrue(handSnapshot.getTransforming().getTransformed());
            assertEquals("base.TheUnhallowed", handSnapshot.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void weaponsDevelopmentFacilityPriorityTransformDeckAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.DoomsdayArsenal);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Deck, evolved.zone);
            com.visitor.protocol.Types.CardP deckSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), deckSnapshot.getId());
            assertEquals(Base.Zone.Deck.toString(), deckSnapshot.getZone());
            assertTrue(deckSnapshot.getTransforming().getTransformed());
            assertEquals("base.WeaponsDevelopmentFacility", deckSnapshot.getTransforming().getSourceFormId());
            assertEquals("base.DoomsdayArsenal", deckSnapshot.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP handSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), handSnapshot.getId());
            assertTrue(handSnapshot.getTransforming().getTransformed());
            assertEquals("base.DoomsdayArsenal", handSnapshot.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void citadelConstructionSitePriorityTransformDeckAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.TheIronCitadel);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Deck, evolved.zone);
            com.visitor.protocol.Types.CardP deckSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), deckSnapshot.getId());
            assertEquals(Base.Zone.Deck.toString(), deckSnapshot.getZone());
            assertTrue(deckSnapshot.getTransforming().getTransformed());
            assertEquals("base.CitadelConstructionSite", deckSnapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheIronCitadel", deckSnapshot.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP handSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), handSnapshot.getId());
            assertTrue(handSnapshot.getTransforming().getTransformed());
            assertEquals("base.TheIronCitadel", handSnapshot.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void probabilityEnginePriorityTransformDeckAndHandRoundTripPreservesForm() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(identity);
            assertTrue(evolved instanceof com.visitor.sets.base.OracleofSingularity);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Deck, evolved.zone);
            com.visitor.protocol.Types.CardP deckSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), deckSnapshot.getId());
            assertEquals(Base.Zone.Deck.toString(), deckSnapshot.getZone());
            assertTrue(deckSnapshot.getTransforming().getTransformed());
            assertEquals("base.ProbabilityEngine", deckSnapshot.getTransforming().getSourceFormId());
            assertEquals("base.OracleofSingularity", deckSnapshot.getTransforming().getDestinationFormId());
            evolved.moveToZone(Base.Zone.Hand);
            assertSame(evolved, f.game.getCard(identity));
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.protocol.Types.CardP handSnapshot = evolved.toCardMessage().build();
            assertEquals(identity.toString(), handSnapshot.getId());
            assertTrue(handSnapshot.getTransforming().getTransformed());
            assertEquals("base.OracleofSingularity", handSnapshot.getTransforming().getDestinationFormId());
            assertEquals(0, f.game.pendingTransformCount());
        }
    }


    @Test public void evolutionaryIncubatorPriorityTransformCopyAfterDeckRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheProgenitor);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.EvolutionaryIncubator", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheProgenitor", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void altarofAscensionPriorityTransformCopyAfterDeckRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheUnhallowed);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.AltarofAscension", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheUnhallowed", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void weaponsDevelopmentFacilityPriorityTransformCopyAfterDeckRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.DoomsdayArsenal);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.WeaponsDevelopmentFacility", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.DoomsdayArsenal", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void citadelConstructionSitePriorityTransformCopyAfterDeckRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheIronCitadel);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.CitadelConstructionSite", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheIronCitadel", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void probabilityEnginePriorityTransformCopyAfterDeckRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.OracleofSingularity);
            evolved.moveToZone(Base.Zone.Deck);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.ProbabilityEngine", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.OracleofSingularity", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }


    @Test public void evolutionaryIncubatorPriorityTransformCopyAfterDiscardRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheProgenitor);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.EvolutionaryIncubator", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheProgenitor", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void altarofAscensionPriorityTransformCopyAfterDiscardRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheUnhallowed);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.AltarofAscension", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheUnhallowed", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void weaponsDevelopmentFacilityPriorityTransformCopyAfterDiscardRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.DoomsdayArsenal);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.WeaponsDevelopmentFacility", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.DoomsdayArsenal", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void citadelConstructionSitePriorityTransformCopyAfterDiscardRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.TheIronCitadel);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.CitadelConstructionSite", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheIronCitadel", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void probabilityEnginePriorityTransformCopyAfterDiscardRoundTripPreservesProvenance() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID originalId = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card evolved = f.game.getCard(originalId);
            assertTrue(evolved instanceof com.visitor.sets.base.OracleofSingularity);
            evolved.moveToZone(Base.Zone.Discard_Pile);
            assertSame(evolved, f.game.getCard(originalId));
            evolved.moveToZone(Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, evolved.zone);
            com.visitor.card.Card copy = evolved.freshCopy(f.opponent.getId());
            assertNotSame(evolved, copy);
            assertNotEquals(originalId, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), evolved.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(evolved.getPrintedCost(), copy.getPrintedCost());
            assertEquals(evolved.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertEquals(copy.getId().toString(), snapshot.getId());
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.ProbabilityEngine", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.OracleofSingularity", snapshot.getTransforming().getDestinationFormId());
            assertSame(evolved, f.game.getCard(originalId));
            assertEquals(0, f.game.pendingTransformCount());
        }
    }


    @Test public void evolutionaryIncubatorPriorityTransformDiscardCopyDoesNotRequeueOrMutateOriginal() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.EvolutionaryIncubator source = f.play(
                    new com.visitor.sets.base.EvolutionaryIncubator(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.EvolutionaryIncubator", "base.TheProgenitor")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(identity);
            assertTrue(original instanceof com.visitor.sets.base.TheProgenitor);
            original.moveToZone(Base.Zone.Discard_Pile);
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            com.visitor.card.Card copy = original.freshCopy(f.opponent.getId());
            assertNotSame(original, copy);
            assertNotEquals(identity, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), copy.getPrintedCost());
            assertEquals(original.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.EvolutionaryIncubator", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheProgenitor", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void altarofAscensionPriorityTransformDiscardCopyDoesNotRequeueOrMutateOriginal() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.AltarofAscension source = f.play(
                    new com.visitor.sets.base.AltarofAscension(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.AltarofAscension", "base.TheUnhallowed")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(identity);
            assertTrue(original instanceof com.visitor.sets.base.TheUnhallowed);
            original.moveToZone(Base.Zone.Discard_Pile);
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            com.visitor.card.Card copy = original.freshCopy(f.opponent.getId());
            assertNotSame(original, copy);
            assertNotEquals(identity, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), copy.getPrintedCost());
            assertEquals(original.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.AltarofAscension", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheUnhallowed", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void weaponsDevelopmentFacilityPriorityTransformDiscardCopyDoesNotRequeueOrMutateOriginal() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.WeaponsDevelopmentFacility source = f.play(
                    new com.visitor.sets.base.WeaponsDevelopmentFacility(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(identity);
            assertTrue(original instanceof com.visitor.sets.base.DoomsdayArsenal);
            original.moveToZone(Base.Zone.Discard_Pile);
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            com.visitor.card.Card copy = original.freshCopy(f.opponent.getId());
            assertNotSame(original, copy);
            assertNotEquals(identity, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), copy.getPrintedCost());
            assertEquals(original.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.WeaponsDevelopmentFacility", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.DoomsdayArsenal", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void citadelConstructionSitePriorityTransformDiscardCopyDoesNotRequeueOrMutateOriginal() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.CitadelConstructionSite source = f.play(
                    new com.visitor.sets.base.CitadelConstructionSite(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.CitadelConstructionSite", "base.TheIronCitadel")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(identity);
            assertTrue(original instanceof com.visitor.sets.base.TheIronCitadel);
            original.moveToZone(Base.Zone.Discard_Pile);
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            com.visitor.card.Card copy = original.freshCopy(f.opponent.getId());
            assertNotSame(original, copy);
            assertNotEquals(identity, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), copy.getPrintedCost());
            assertEquals(original.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.CitadelConstructionSite", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.TheIronCitadel", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            assertEquals(0, f.game.pendingTransformCount());
        }
    }

    @Test public void probabilityEnginePriorityTransformDiscardCopyDoesNotRequeueOrMutateOriginal() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            com.visitor.sets.base.ProbabilityEngine source = f.play(
                    new com.visitor.sets.base.ProbabilityEngine(f.game, f.player.getId()), f.player);
            f.game.installSourceOwnedTransforms();
            java.util.UUID identity = source.getId();
            assertTrue(f.game.enqueuePendingTransform(new PendingTransform(
                    source, "base.ProbabilityEngine", "base.OracleofSingularity")));
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            com.visitor.card.Card original = f.game.getCard(identity);
            assertTrue(original instanceof com.visitor.sets.base.OracleofSingularity);
            original.moveToZone(Base.Zone.Discard_Pile);
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            com.visitor.card.Card copy = original.freshCopy(f.opponent.getId());
            assertNotSame(original, copy);
            assertNotEquals(identity, copy.getId());
            assertEquals(f.opponent.getId(), copy.controller);
            assertEquals(f.player.getId(), original.controller);
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(original.getPrintedCost(), copy.getPrintedCost());
            assertEquals(original.knowledge, copy.knowledge);
            com.visitor.protocol.Types.CardP snapshot = copy.toCardMessage().build();
            assertTrue(snapshot.hasTransforming());
            assertTrue(snapshot.getTransforming().getTransformed());
            assertEquals("base.ProbabilityEngine", snapshot.getTransforming().getSourceFormId());
            assertEquals("base.OracleofSingularity", snapshot.getTransforming().getDestinationFormId());
            assertSame(original, f.game.getCard(identity));
            assertEquals(Base.Zone.Discard_Pile, original.zone);
            assertEquals(0, f.game.pendingTransformCount());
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
            com.visitor.sets.base.SoulPainter sculptor = f.play(
                    new com.visitor.sets.base.SoulPainter(game, f.player.getId()), f.player);
            com.visitor.sets.base.Stormtrooper ally = f.play(
                    new com.visitor.sets.base.Stormtrooper(game, f.player.getId()), f.player);
            com.visitor.sets.base.Stormtrooper enemy = f.play(
                    new com.visitor.sets.base.Stormtrooper(game, f.opponent.getId()), f.opponent);
            com.visitor.sets.base.Barracks alliedAsset = f.play(
                    new com.visitor.sets.base.Barracks(game, f.player.getId()), f.player);
            assertTrue(alliedAsset.hasType(com.visitor.card.Card.CardType.Asset));
            assertFalse(alliedAsset.hasType(com.visitor.card.Card.CardType.Unit));
            sculptor.triggeringForTransform().checkEvent(com.visitor.game.Event.sacrifice(alliedAsset));
            sculptor.triggeringForTransform().checkEvent(com.visitor.game.Event.sacrifice(enemy));
            assertEquals("Neither an Asset nor an enemy Unit qualifies", 0, game.forecastCalls);
            sculptor.triggeringForTransform().checkEvent(com.visitor.game.Event.sacrifice(ally));
            assertEquals("Exactly one Forecast for an allied sacrificed Unit", 1, game.forecastCalls);
            assertEquals(f.player.getId(), game.lastForecastPlayer);
            assertEquals(0, game.pendingTransformCount());
        }
    }

}
