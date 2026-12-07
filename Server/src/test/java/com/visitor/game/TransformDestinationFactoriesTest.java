package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.game.Event;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.game.parts.Game;
import com.visitor.game.parts.Base;
import com.visitor.card.properties.Targetable;
import com.visitor.helpers.Arraylist;
import java.util.UUID;
import java.util.function.Predicate;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types.Knowledge;
import com.visitor.helpers.HelperFunctions;
import org.junit.Test;
import static org.junit.Assert.*;

public class TransformDestinationFactoriesTest {

    private static final class ChoosingGame extends Game {
        @Override public Arraylist<UUID> selectFromZone(UUID player, Base.Zone zone,
                Predicate<Targetable> valid, int min, int max, String message) {
            Arraylist<UUID> selected = new Arraylist<>();
            for (Targetable target : getAllFrom(player, zone, valid)) {
                if (selected.size() == max) break;
                selected.add(target.getId());
            }
            if (selected.size() < min) throw new AssertionError(message);
            return selected;
        }
    }

    private static Card install(GameTestFixture fixture, Card source, TransformFormDefinition definition) {
        Card replacement = definition.applyTo(source);
        fixture.game.replaceCardObject(source, replacement);
        return replacement;
    }

    @Test public void simpleDestinationFactoriesReplacePrintedStatsKeywordsAndSubtypesButRetainExternalGrants() throws Exception {
        String[][] cases = {
            {"DiscardedSpecimen", "RecoveredAberration", "Reconstituted Specimen", "3", "3", "Adapt", "1", "Trample", "1"},
            {"PatientZero", "PatientOmega", "Patient Omega", "2", "3", "Adapt", "1", "Regenerate", "1"},
            {"RapidRegenerator", "ImmortalMutant", "Undying Mutant", "3", "5", "Regenerate", "3", "Trample", "1"},
            {"Assassin", "Deathbringer", "Deathbringer", "2", "2", "Deadly", "1", "Evasive", "1"}
        };
        try (GameTestFixture fixture = new GameTestFixture()) {
            TransformFormRegistry registry = new TransformFormRegistry();
            TransformDestinationFactories.registerImplemented(registry);
            assertEquals(0, registry.missingSources().size());
            for (String[] row : cases) {
                String sourceId = "base." + row[0];
                String destinationId = "base." + row[1];
                Card live = fixture.play(HelperFunctions.createCard(fixture.game,
                        fixture.player.getId(), sourceId), fixture.player);
                assertNotNull(sourceId, live);
                live.addKeyword(Card.Keyword.Blitz, false);
                PendingTransform request = new PendingTransform(live, sourceId, destinationId);
                TransformFormDefinition definition = registry.create(request);
                Card active = install(fixture, live, definition);
                assertEquals(row[2], active.name);
                assertEquals(Integer.parseInt(row[3]), active.damagable.getPrintedAttack());
                assertEquals(Integer.parseInt(row[4]), active.damagable.getPrintedHealth());
                assertEquals(Integer.parseInt(row[6]), active.getKeywordValue(Card.Keyword.valueOf(row[5])));
                assertEquals(Integer.parseInt(row[8]), active.getKeywordValue(Card.Keyword.valueOf(row[7])));
                assertTrue(active.hasKeyword(Card.Keyword.Blitz));
                assertFalse(active.getIntrinsicKeywords().contains(Card.Keyword.Blitz));
                assertEquals(destinationId, definition.destinationId());
            }
        }
    }
    @Test public void regenerativeDestinationInstallsTurnEndHandlerBoundToTheExistingLiveCard() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Card live = fixture.play(HelperFunctions.createCard(fixture.game,
                    fixture.player.getId(), "base.RapidRegenerator"), fixture.player);
            TransformFormRegistry registry = new TransformFormRegistry();
            TransformDestinationFactories.registerImplemented(registry);
            TransformFormDefinition definition = registry.create(new PendingTransform(
                    live, "base.RapidRegenerator", "base.ImmortalMutant"));
            live = install(fixture, live, definition);
            live.damagable.loseHealth(2);
            assertEquals(3, live.damagable.getHealth());
            live.triggeringForTransform().checkEvent(Event.turnEnd(fixture.player.getId()));
            assertEquals(5, live.damagable.getHealth());
            assertEquals(3, live.triggeringForTransform().snapshotIntrinsicEventCheckers().size());
        }
    }

    @Test public void veteranHitTeamAndSoulSculptorHandlersAreBoundToTheLiveCard() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Card hitTeam = fixture.play(HelperFunctions.createCard(fixture.game,
                    fixture.player.getId(), "base.HitTeam"), fixture.player);
            TransformFormRegistry registry = new TransformFormRegistry();
            TransformDestinationFactories.registerImplemented(registry);
            TransformFormDefinition veteran = registry.create(new PendingTransform(
                    hitTeam, "base.HitTeam", "base.VeteranHitTeam"));
            hitTeam = install(fixture, hitTeam, veteran);
            int opponentHealth = fixture.opponent.damagable.getHealth();
            hitTeam.triggeringForTransform().checkEvent(Event.attack(new Arraylist<>(hitTeam)));
            assertEquals(opponentHealth - 2, fixture.opponent.damagable.getHealth());

            Card painter = fixture.play(HelperFunctions.createCard(fixture.game,
                    fixture.player.getId(), "base.Necropainter"), fixture.player);
            TransformFormDefinition sculptor = registry.create(new PendingTransform(
                    painter, "base.Necropainter", "base.SoulPainter"));
            painter = install(fixture, painter, sculptor);
            Card dead = fixture.play(new com.visitor.sets.base.Stormtrooper(
                    fixture.game, fixture.player.getId()), fixture.player);
            int playerHealth = fixture.player.damagable.getHealth();
            opponentHealth = fixture.opponent.damagable.getHealth();
            painter.triggeringForTransform().checkEvent(Event.death(dead));
            assertEquals(playerHealth + 1, fixture.player.damagable.getHealth());
            assertEquals(opponentHealth - 1, fixture.opponent.damagable.getHealth());
            fixture.player.deck.clear();
            painter.triggeringForTransform().checkEvent(Event.sacrifice(dead));
        }
    }

    @Test public void neuralAscendantGrowsOnKnowledgeEventsAndNotOnlyBlueDrawEvents() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Card analyst = fixture.play(HelperFunctions.createCard(fixture.game,
                    fixture.player.getId(), "base.NeuralAnalyst"), fixture.player);
            TransformFormRegistry registry = new TransformFormRegistry();
            TransformDestinationFactories.registerImplemented(registry);
            TransformFormDefinition ascendant = registry.create(new PendingTransform(
                    analyst, "base.NeuralAnalyst", "base.NeuralAscendant"));
            analyst = install(fixture, analyst, ascendant);
            int attack = analyst.damagable.getAttack();
            int health = analyst.damagable.getHealth();
            CounterMap<Knowledge> gained = new CounterMap<>(Knowledge.GREEN, 1);
            analyst.triggeringForTransform().checkEvent(Event.knowledgeGained(fixture.player.getId(), gained));
            assertEquals(attack + 2, analyst.damagable.getAttack());
            assertEquals(health + 2, analyst.damagable.getHealth());
        }
    }

    @Test public void allPreviouslyMissingTransformSourcesAreConstructibleWithApprovedPrintedCosts() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            String[] ids = {"PactKeeper", "RecklessMercenary", "ProbabilityEngine",
                    "EvolutionaryIncubator", "AltarofAscension",
                    "WeaponsDevelopmentFacility", "CitadelConstructionSite"};
            int[] costs = {3, 2, 2, 2, 2, 2, 2};
            for (int i = 0; i < ids.length; i++) {
                Card source = HelperFunctions.createCard(fixture.game, fixture.player.getId(), "base." + ids[i]);
                assertNotNull(ids[i], source);
                assertEquals(ids[i], costs[i], source.getPrintedCost());
                assertTrue(ids[i], source.hasKeyword(Card.Keyword.Transform));
            }
        }
    }

    @Test public void additionalDestinationFactoriesReplaceFormAndKeepCardSpecificRuntimeHandlers() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            TransformFormRegistry registry = new TransformFormRegistry();
            TransformDestinationFactories.registerImplemented(registry);
            Card mercenary = fixture.play(HelperFunctions.createCard(fixture.game,
                    fixture.player.getId(), "base.RecklessMercenary"), fixture.player);
            TransformFormDefinition infamous = registry.create(new PendingTransform(
                    mercenary, "base.RecklessMercenary", "base.InfamousMercenary"));
            mercenary = install(fixture, mercenary, infamous);
            assertEquals("Infamous Mercenary", mercenary.name);
            assertEquals(5, mercenary.damagable.getPrintedAttack());
            assertEquals(4, mercenary.damagable.getPrintedHealth());
            assertTrue(mercenary.hasKeyword(Card.Keyword.FirstStrike));

            Card predator = fixture.play(HelperFunctions.createCard(fixture.game,
                    fixture.player.getId(), "base.AlphaPredator"), fixture.player);
            TransformFormDefinition apex = registry.create(new PendingTransform(
                    predator, "base.AlphaPredator", "base.ApexPredator"));
            predator = install(fixture, predator, apex);
            assertEquals(6, predator.damagable.getPrintedAttack());
            assertTrue(predator.hasKeyword(Card.Keyword.Killer));

            Card prime = fixture.play(HelperFunctions.createCard(fixture.game,
                    fixture.player.getId(), "base.ThePrimeOrganism"), fixture.player);
            TransformFormDefinition perfect = registry.create(new PendingTransform(
                    prime, "base.ThePrimeOrganism", "base.ThePerfectOrganism"));
            prime = install(fixture, prime, perfect);
            assertEquals(7, prime.damagable.getPrintedHealth());
        }
    }

    @Test public void predictiveDroneAndQuantumEngineerInstallDestinationSpecificRuntimeAbilities() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            TransformFormRegistry registry = new TransformFormRegistry();
            TransformDestinationFactories.registerImplemented(registry);
            Card drone = fixture.play(HelperFunctions.createCard(fixture.game,
                    fixture.player.getId(), "base.ExperimentalDrone"), fixture.player);
            TransformFormDefinition predictive = registry.create(new PendingTransform(
                    drone, "base.ExperimentalDrone", "base.PredictiveDrone"));
            drone = install(fixture, drone, predictive);
            assertEquals("Predictive Drone", drone.name);
            assertTrue(drone.hasKeyword(Card.Keyword.Evasive));
            fixture.player.deck.clear();
            drone.triggeringForTransform().checkEvent(Event.turnStart(fixture.player.getId()));

            Card technician = fixture.play(HelperFunctions.createCard(fixture.game,
                    fixture.player.getId(), "base.QuantumTechnician"), fixture.player);
            TransformFormDefinition engineer = registry.create(new PendingTransform(
                    technician, "base.QuantumTechnician", "base.QuantumEngineer"));
            technician = install(fixture, technician, engineer);
            assertEquals("Quantum Engineer", technician.name);
            assertEquals(1, technician.activatableForTransform().snapshotIntrinsicAbilities().size());
            int energy = fixture.player.getEnergy();
            technician.activatableForTransform().snapshotIntrinsicAbilities().get(0)
                    .snapshotResolutionEffect().run();
            assertEquals(energy + 2, fixture.player.getEnergy());
        }
    }

    @Test public void everyApprovedTransformSourceExposesItsPrintedTransformKeyword() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            for (String sourceId : TransformCatalog.links().keySet()) {
                Card source = HelperFunctions.createCard(fixture.game, fixture.player.getId(), sourceId);
                assertNotNull(sourceId, source);
                assertTrue(sourceId, source.hasKeyword(Card.Keyword.Transform));
            }
        }
    }

    @Test public void barrierEngineerEntryAndActivatedShieldEffectsBindToTheLiveUnit() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture(new ChoosingGame())) {
            Card live = fixture.play(HelperFunctions.createCard(fixture.game,
                    fixture.player.getId(), "base.ShieldTechnician"), fixture.player);
            Card ally = fixture.play(new com.visitor.sets.base.Stormtrooper(
                    fixture.game, fixture.player.getId()), fixture.player);
            TransformFormRegistry registry = new TransformFormRegistry();
            TransformDestinationFactories.registerImplemented(registry);
            TransformFormDefinition barrier = registry.create(new PendingTransform(
                    live, "base.ShieldTechnician", "base.BarrierEngineer"));
            live = install(fixture, live, barrier);
            live.triggeringForTransform().checkEvent(Event.enterPlay(live));
            assertEquals(1, ally.getShield());
            assertEquals(1, live.activatableForTransform().snapshotIntrinsicAbilities().size());
            assertEquals("{1}, {Use}: Give another allied unit 1{S}.",
                    live.activatableForTransform().snapshotIntrinsicAbilities().get(0).getText());
        }
    }

    @Test public void keeperOfTheDeadFirstAlliedDeathForecastsOnceAndUsesThreeCostGate() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture(new ChoosingGame())) {
            Card live = fixture.play(new com.visitor.sets.base.SoulArchivist(
                    fixture.game, fixture.player.getId()), fixture.player);
            TransformFormRegistry registry = new TransformFormRegistry();
            TransformDestinationFactories.registerImplemented(registry);
            live = install(fixture, live, registry.create(new PendingTransform(live, "base.SoulArchivist",
                    "base.KeeperoftheDead")));
            assertEquals("Keeper of the Dead", live.name);
            assertEquals(3, live.damagable.getPrintedAttack());
            assertEquals(5, live.damagable.getPrintedHealth());
            assertTrue(live.hasKeyword(Card.Keyword.Deadly));
            fixture.player.deck.clear();
            Card cheap = new com.visitor.sets.base.Stormtrooper(fixture.game, fixture.player.getId());
            cheap.zone = Base.Zone.Discard_Pile;
            fixture.player.discardPile.add(cheap);
            Card dead = fixture.play(new com.visitor.sets.base.Stormtrooper(
                    fixture.game, fixture.player.getId()), fixture.player);
            live.triggeringForTransform().checkEvent(Event.death(dead));
            assertEquals(Base.Zone.Hand, cheap.zone);
            assertTrue(fixture.player.hand.contains(cheap));
        }
    }

    @Test public void fourConcreteDestinationClassesMatchSourceOwnedConstruction() throws Exception {
        String[][] pairs = {
            {"DiscardedSpecimen", "RecoveredAberration", "3", "3"},
            {"PatientZero", "PatientOmega", "2", "3"},
            {"RapidRegenerator", "ImmortalMutant", "3", "5"},
            {"Assassin", "Deathbringer", "2", "2"}
        };
        try (GameTestFixture fixture = new GameTestFixture()) {
            for (String[] pair : pairs) {
                Card source = HelperFunctions.createCard(fixture.game, fixture.player.getId(), "base." + pair[0]);
                Card destination = source.createTransformDestination();
                assertEquals("base." + pair[1], "base." + destination.getClass().getSimpleName());
                assertEquals(Integer.parseInt(pair[2]), destination.damagable.getPrintedAttack());
                assertEquals(Integer.parseInt(pair[3]), destination.damagable.getPrintedHealth());
                assertEquals(source.getPrintedCost(), destination.getPrintedCost());
                assertEquals(source.controller, destination.controller);
                assertFalse(destination.hasKeyword(Card.Keyword.Transform));
            }
        }
    }

    @Test public void generatedOnlyDestinationsAreIdentifiedByApprovedCatalogLinks() {
        for (String destinationId : TransformCatalog.links().values())
            assertTrue(destinationId, TransformCatalog.isTransformDestination(destinationId));
        assertFalse(TransformCatalog.isTransformDestination("base.Stormtrooper"));
    }

    @Test public void additionalConcreteDestinationClassesOwnPrintedMetadataAndRuntimeEffects() throws Exception {
        String[][] pairs = {
            {"BlitzRobbers", "NotoriousRaiders", "2", "2"},
            {"HitTeam", "VeteranHitTeam", "3", "3"},
            {"ExperimentalDrone", "PredictiveDrone", "2", "3"},
            {"QuantumTechnician", "QuantumEngineer", "3", "5"}
        };
        try (GameTestFixture fixture = new GameTestFixture()) {
            for (String[] pair : pairs) {
                Card source = HelperFunctions.createCard(fixture.game, fixture.player.getId(), "base." + pair[0]);
                assertNotNull(source);
                Card destination = source.createTransformDestination();
                assertNotNull(destination);
                assertEquals("base." + pair[1], "base." + destination.getClass().getSimpleName());
                assertEquals(Integer.parseInt(pair[2]), destination.damagable.getPrintedAttack());
                assertEquals(Integer.parseInt(pair[3]), destination.damagable.getPrintedHealth());
                assertTrue(destination.triggeringForTransform().snapshotIntrinsicEventCheckers().size() >= 1);
                if ("QuantumEngineer".equals(pair[1]))
                    assertEquals(1, destination.activatableForTransform().snapshotIntrinsicAbilities().size());
            }
        }
    }


    @Test public void remainingTenSourcesConstructCataloguedConcreteDestinationForms() throws Exception {
        String[][] pairs = {
            {"Fortress", "Citadel"},
            {"RealityArchitect", "RealityShaper"},
            {"SecurityOfficer", "AegisMarshal"},
            {"AegisCommander", "AegisHighCommander"},
            {"PactKeeper", "PactAscendant"},
            {"ProbabilityEngine", "OracleofSingularity"},
            {"EvolutionaryIncubator", "TheProgenitor"},
            {"AltarofAscension", "TheUnhallowed"},
            {"WeaponsDevelopmentFacility", "DoomsdayArsenal"},
            {"CitadelConstructionSite", "TheIronCitadel"}
        };
        try (GameTestFixture fixture = new GameTestFixture()) {
            TransformFormRegistry registry = new TransformFormRegistry();
            TransformDestinationFactories.registerImplemented(registry);
            assertTrue(registry.missingSources().toString(), registry.isComplete());
            for (String[] pair : pairs) {
                Card source = HelperFunctions.createCard(fixture.game, fixture.player.getId(), "base." + pair[0]);
                assertNotNull(pair[0], source);
                Card destination = source.createTransformDestination();
                assertEquals("base." + pair[1], "base." + destination.getClass().getSimpleName());
                assertEquals(source.controller, destination.controller);
                assertEquals(TransformCatalog.destinationFor("base." + pair[0]), "base." + pair[1]);
                assertFalse(destination.hasKeyword(Card.Keyword.Transform));
                assertEquals("base." + pair[1], registry.createCopy("base." + pair[0], "base." + pair[1], source).destinationId());
            }
        }
    }

    @Test public void incubatorCreditsOnlySurvivingAlliedHealthDamageAndQueuesAtControllerTurnEnd() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Card incubator = fixture.play(new com.visitor.sets.base.EvolutionaryIncubator(
                    fixture.game, fixture.player.getId()), fixture.player);
            Card ally = fixture.play(new com.visitor.sets.base.Stormtrooper(
                    fixture.game, fixture.player.getId()), fixture.player);
            Card enemy = fixture.play(new com.visitor.sets.base.Stormtrooper(
                    fixture.game, fixture.opponent.getId()), fixture.opponent);
            com.visitor.card.containers.Damage damage = new com.visitor.card.containers.Damage(1);
            incubator.triggeringForTransform().checkEvent(Event.damage(incubator, enemy.getId(), damage));
            incubator.triggeringForTransform().checkEvent(Event.damage(incubator, ally.getId(),
                    new com.visitor.card.containers.Damage(0)));
            assertEquals(0, incubator.getTransformProgress().total());
            incubator.triggeringForTransform().checkEvent(Event.damage(incubator, ally.getId(), damage));
            incubator.triggeringForTransform().checkEvent(Event.damage(incubator, ally.getId(), damage));
            assertEquals(1, incubator.getTransformProgress().total());
            incubator.triggeringForTransform().checkEvent(Event.turnEnd(fixture.player.getId()));
            assertEquals(0, fixture.game.pendingTransformCount());

            java.lang.reflect.Field turnField = Base.class.getDeclaredField("turnCount");
            turnField.setAccessible(true);
            for (int turn = 1; turn <= 2; turn++) {
                turnField.setInt(fixture.game, turn);
                fixture.setPhase(com.visitor.protocol.Types.Phase.MAIN_BEFORE,
                        fixture.opponent.getId(), fixture.opponent.getId());
                incubator.triggeringForTransform().checkEvent(Event.damage(incubator, ally.getId(), damage));
                assertEquals(turn, incubator.getTransformProgress().total());
                fixture.setPhase(com.visitor.protocol.Types.Phase.MAIN_BEFORE,
                        fixture.player.getId(), fixture.player.getId());
                incubator.triggeringForTransform().checkEvent(Event.damage(incubator, ally.getId(), damage));
                assertEquals(turn + 1, incubator.getTransformProgress().total());
            }
            incubator.triggeringForTransform().checkEvent(Event.turnEnd(fixture.opponent.getId()));
            assertEquals(0, fixture.game.pendingTransformCount());
            incubator.triggeringForTransform().checkEvent(Event.turnEnd(fixture.player.getId()));
            assertEquals(1, fixture.game.pendingTransformCount());
            incubator.triggeringForTransform().checkEvent(Event.turnEnd(fixture.player.getId()));
            assertEquals(1, fixture.game.pendingTransformCount());
        }
    }

    @Test public void altarCreditsAlliedSacrificeOncePerControllerTurnAndQueuesUnhallowed() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Card altar = fixture.play(new com.visitor.sets.base.AltarofAscension(
                    fixture.game, fixture.player.getId()), fixture.player);
            Card ally = fixture.play(new com.visitor.sets.base.Stormtrooper(
                    fixture.game, fixture.player.getId()), fixture.player);
            Card enemy = fixture.play(new com.visitor.sets.base.Stormtrooper(
                    fixture.game, fixture.opponent.getId()), fixture.opponent);
            altar.triggeringForTransform().checkEvent(Event.sacrifice(enemy));
            assertEquals(0, altar.getTransformProgress().total());
            altar.triggeringForTransform().checkEvent(Event.sacrifice(ally));
            altar.triggeringForTransform().checkEvent(Event.sacrifice(ally));
            assertEquals(1, altar.getTransformProgress().total());
            altar.triggeringForTransform().checkEvent(Event.turnEnd(fixture.player.getId()));
            assertEquals(0, fixture.game.pendingTransformCount());

            java.lang.reflect.Field turnField = Base.class.getDeclaredField("turnCount");
            turnField.setAccessible(true);
            for (int turn = 1; turn <= 2; turn++) {
                turnField.setInt(fixture.game, turn);
                fixture.setPhase(com.visitor.protocol.Types.Phase.MAIN_BEFORE,
                        fixture.opponent.getId(), fixture.opponent.getId());
                altar.triggeringForTransform().checkEvent(Event.sacrifice(ally));
                assertEquals(turn, altar.getTransformProgress().total());
                fixture.setPhase(com.visitor.protocol.Types.Phase.MAIN_BEFORE,
                        fixture.player.getId(), fixture.player.getId());
                altar.triggeringForTransform().checkEvent(Event.sacrifice(ally));
                assertEquals(turn + 1, altar.getTransformProgress().total());
            }
            altar.triggeringForTransform().checkEvent(Event.turnEnd(fixture.opponent.getId()));
            assertEquals(0, fixture.game.pendingTransformCount());
            altar.triggeringForTransform().checkEvent(Event.turnEnd(fixture.player.getId()));
            assertEquals(1, fixture.game.pendingTransformCount());
            altar.triggeringForTransform().checkEvent(Event.turnEnd(fixture.player.getId()));
            assertEquals(1, fixture.game.pendingTransformCount());
        }
    }

    @Test public void weaponsFacilityCreditsOnlyControllerTurnOpponentDamageAndQueuesArsenal() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Card facility = fixture.play(new com.visitor.sets.base.WeaponsDevelopmentFacility(
                    fixture.game, fixture.player.getId()), fixture.player);
            Card ally = fixture.play(new com.visitor.sets.base.Stormtrooper(
                    fixture.game, fixture.player.getId()), fixture.player);
            Card enemy = fixture.play(new com.visitor.sets.base.Stormtrooper(
                    fixture.game, fixture.opponent.getId()), fixture.opponent);
            com.visitor.card.containers.Damage damage = new com.visitor.card.containers.Damage(1);
            facility.triggeringForTransform().checkEvent(Event.damage(enemy,
                    fixture.opponent.getId(), damage));
            facility.triggeringForTransform().checkEvent(Event.damage(ally, ally.getId(), damage));
            facility.triggeringForTransform().checkEvent(Event.damage(ally,
                    fixture.opponent.getId(), new com.visitor.card.containers.Damage(0)));
            assertEquals(0, facility.getTransformProgress().total());
            facility.triggeringForTransform().checkEvent(Event.damage(ally,
                    fixture.opponent.getId(), damage));
            facility.triggeringForTransform().checkEvent(Event.damage(ally,
                    fixture.opponent.getId(), damage));
            assertEquals(1, facility.getTransformProgress().total());
            facility.triggeringForTransform().checkEvent(Event.turnEnd(fixture.player.getId()));
            assertEquals(0, fixture.game.pendingTransformCount());
            java.lang.reflect.Field field = Base.class.getDeclaredField("turnCount");
            field.setAccessible(true);
            for (int turn = 1; turn <= 2; turn++) {
                field.setInt(fixture.game, turn);
                fixture.setPhase(com.visitor.protocol.Types.Phase.MAIN_BEFORE,
                        fixture.opponent.getId(), fixture.opponent.getId());
                facility.triggeringForTransform().checkEvent(Event.damage(ally,
                        fixture.opponent.getId(), damage));
                assertEquals(turn, facility.getTransformProgress().total());
                fixture.setPhase(com.visitor.protocol.Types.Phase.MAIN_BEFORE,
                        fixture.player.getId(), fixture.player.getId());
                facility.triggeringForTransform().checkEvent(Event.damage(ally,
                        fixture.opponent.getId(), damage));
                assertEquals(turn + 1, facility.getTransformProgress().total());
            }
            facility.triggeringForTransform().checkEvent(Event.turnEnd(fixture.opponent.getId()));
            assertEquals(0, fixture.game.pendingTransformCount());
            facility.triggeringForTransform().checkEvent(Event.turnEnd(fixture.player.getId()));
            assertEquals(1, fixture.game.pendingTransformCount());
        }
    }

    @Test public void citadelRequiresThreeCompleteDamageFreeControllerIntervals() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Card site = fixture.play(new com.visitor.sets.base.CitadelConstructionSite(
                    fixture.game, fixture.player.getId()), fixture.player);
            java.lang.reflect.Field field = Base.class.getDeclaredField("turnCount");
            field.setAccessible(true);
            site.triggeringForTransform().checkEvent(Event.turnStart(fixture.player.getId()));
            site.triggeringForTransform().checkEvent(Event.turnStart(fixture.player.getId()));
            assertEquals(0, site.getTransformProgress().total());
            field.setInt(fixture.game, 1);
            site.triggeringForTransform().checkEvent(Event.damage(site,
                    fixture.player.getId(), new com.visitor.card.containers.Damage(0)));
            site.triggeringForTransform().checkEvent(Event.damage(site,
                    fixture.opponent.getId(), new com.visitor.card.containers.Damage(1)));
            assertEquals(0, site.getTransformProgress().total());
            site.triggeringForTransform().checkEvent(Event.damage(site,
                    fixture.player.getId(), new com.visitor.card.containers.Damage(1)));
            site.triggeringForTransform().checkEvent(Event.turnStart(fixture.player.getId()));
            assertEquals(0, site.getTransformProgress().total());
            assertEquals(0, fixture.game.pendingTransformCount());
            for (int turn = 2; turn <= 4; turn++) {
                field.setInt(fixture.game, turn);
                site.triggeringForTransform().checkEvent(Event.turnStart(fixture.opponent.getId()));
                site.triggeringForTransform().checkEvent(Event.turnStart(fixture.player.getId()));
                assertEquals(turn - 1, site.getTransformProgress().total());
            }
            assertEquals(1, fixture.game.pendingTransformCount());
            site.triggeringForTransform().checkEvent(Event.turnStart(fixture.player.getId()));
            assertEquals(3, site.getTransformProgress().total());
            assertEquals(1, fixture.game.pendingTransformCount());
        }
    }

    @Test public void probabilityEngineCreditsOnlyCompletedNonemptyControllerForecasts() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Card engine = fixture.play(new com.visitor.sets.base.ProbabilityEngine(
                    fixture.game, fixture.player.getId()), fixture.player);
            assertThrows(IllegalArgumentException.class,
                    () -> Event.forecastCompleted(fixture.player.getId(), 0));
            engine.triggeringForTransform().checkEvent(
                    Event.forecastCompleted(fixture.opponent.getId(), 1));
            assertEquals(0, engine.getTransformProgress().total());
            engine.triggeringForTransform().checkEvent(
                    Event.forecastCompleted(fixture.player.getId(), 1));
            engine.triggeringForTransform().checkEvent(
                    Event.forecastCompleted(fixture.player.getId(), 2));
            assertEquals(1, engine.getTransformProgress().total());
            java.lang.reflect.Field field = Base.class.getDeclaredField("turnCount");
            field.setAccessible(true);
            for (int turn = 1; turn <= 2; turn++) {
                field.setInt(fixture.game, turn);
                fixture.setPhase(com.visitor.protocol.Types.Phase.MAIN_BEFORE,
                        fixture.opponent.getId(), fixture.opponent.getId());
                engine.triggeringForTransform().checkEvent(
                        Event.forecastCompleted(fixture.player.getId(), 1));
                assertEquals(turn, engine.getTransformProgress().total());
                fixture.setPhase(com.visitor.protocol.Types.Phase.MAIN_BEFORE,
                        fixture.player.getId(), fixture.player.getId());
                engine.triggeringForTransform().checkEvent(
                        Event.forecastCompleted(fixture.player.getId(), 1));
                assertEquals(turn + 1, engine.getTransformProgress().total());
            }
            engine.triggeringForTransform().checkEvent(Event.turnEnd(fixture.opponent.getId()));
            assertEquals(0, fixture.game.pendingTransformCount());
            engine.triggeringForTransform().checkEvent(Event.turnEnd(fixture.player.getId()));
            assertEquals(1, fixture.game.pendingTransformCount());
        }
    }

    @Test public void citadelCountsShieldAbsorptionButRejectsRealPlayerHealthDamage() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Card site = fixture.play(new com.visitor.sets.base.CitadelConstructionSite(
                    fixture.game, fixture.player.getId()), fixture.player);
            Card attacker = fixture.play(new com.visitor.sets.base.Stormtrooper(
                    fixture.game, fixture.opponent.getId()), fixture.opponent);
            site.enterPlay();
            java.lang.reflect.Field turnField = Base.class.getDeclaredField("turnCount");
            turnField.setAccessible(true);
            site.triggeringForTransform().checkEvent(Event.turnStart(fixture.player.getId()));
            fixture.game.addShield(fixture.player.getId(), 2, false);
            int health = fixture.player.damagable.getHealth();
            fixture.game.dealDamage(attacker.getId(), fixture.player.getId(), 2);
            fixture.game.processEvents();
            assertEquals(health, fixture.player.damagable.getHealth());
            turnField.setInt(fixture.game, 1);
            site.triggeringForTransform().checkEvent(Event.turnStart(fixture.player.getId()));
            assertEquals(1, site.getTransformProgress().total());
            fixture.game.dealDamage(attacker.getId(), fixture.player.getId(), 1);
            fixture.game.processEvents();
            assertEquals(health - 1, fixture.player.damagable.getHealth());
            turnField.setInt(fixture.game, 2);
            site.triggeringForTransform().checkEvent(Event.turnStart(fixture.player.getId()));
            assertEquals(1, site.getTransformProgress().total());
            assertEquals(0, fixture.game.pendingTransformCount());
        }
    }

    @Test public void progenitorAndUnhallowedIntrinsicTriggersAffectLiveAllies() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Card progenitor = fixture.play(new com.visitor.sets.base.TheProgenitor(
                    fixture.game, fixture.player.getId()), fixture.player);
            Card ally = fixture.play(new com.visitor.sets.base.Stormtrooper(
                    fixture.game, fixture.player.getId()), fixture.player);
            int allyAttack = ally.damagable.getAttack();
            int allyHealth = ally.damagable.getHealth();
            progenitor.triggeringForTransform().checkEvent(
                    Event.damage(progenitor, ally.getId(), new com.visitor.card.containers.Damage(1)));
            assertEquals(allyAttack + 1, ally.damagable.getAttack());
            assertEquals(allyHealth + 1, ally.damagable.getHealth());
            int unchangedAttack = ally.damagable.getAttack();
            int unchangedHealth = ally.damagable.getHealth();
            progenitor.triggeringForTransform().checkEvent(
                    Event.damage(progenitor, progenitor.getId(),
                            new com.visitor.card.containers.Damage(1)));
            progenitor.triggeringForTransform().checkEvent(
                    Event.damage(progenitor, ally.getId(),
                            new com.visitor.card.containers.Damage(0)));
            assertEquals(unchangedAttack, ally.damagable.getAttack());
            assertEquals(unchangedHealth, ally.damagable.getHealth());

            Card unhallowed = fixture.play(new com.visitor.sets.base.TheUnhallowed(
                    fixture.game, fixture.player.getId()), fixture.player);
            int ownHealth = fixture.player.damagable.getHealth();
            int enemyHealth = fixture.opponent.damagable.getHealth();
            unhallowed.triggeringForTransform().checkEvent(Event.sacrifice(ally));
            assertEquals(ownHealth + 2, fixture.player.damagable.getHealth());
            assertEquals(enemyHealth - 2, fixture.opponent.damagable.getHealth());
            unhallowed.triggeringForTransform().checkEvent(Event.sacrifice(unhallowed));
            assertEquals(ownHealth + 2, fixture.player.damagable.getHealth());
            assertEquals(enemyHealth - 2, fixture.opponent.damagable.getHealth());
        }
    }

    @Test public void progenitorDamageSurvivalAndUnhallowedActivationAreIntrinsic() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Card progenitor = new com.visitor.sets.base.TheProgenitor(fixture.game, fixture.player.getId());
            assertEquals("Progenitor must retain its regeneration, Adapt turn reset, "
                    + "Adapt damage response, and allied damage-survival checkers; actual: "
                    + progenitor.triggeringForTransform().snapshotIntrinsicEventCheckers(),
                    4, progenitor.triggeringForTransform().snapshotIntrinsicEventCheckers().size());
            Card unhallowed = new com.visitor.sets.base.TheUnhallowed(fixture.game, fixture.player.getId());
            assertEquals(1, unhallowed.activatableForTransform().snapshotIntrinsicAbilities().size());
            assertTrue(unhallowed.hasKeyword(Card.Keyword.Deadly));
            assertTrue(unhallowed.hasKeyword(Card.Keyword.Drain));
        }
    }
}
