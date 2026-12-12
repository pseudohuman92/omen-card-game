package com.visitor.game;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.game.events.TestFacts;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.sets.base.CinderMilitant;
import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

public class TransformFormDefinitionTest {
    @Test public void definitionInstallsAbilitiesAndHandlersBoundToLiveCardAndRetainsExternalGrants() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            CinderMilitant live = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            ActivatedAbility external = new ActivatedAbility(fixture.game, live, 0, "external");
            live.activatableForTransform().addExternallyGrantedAbility(external);
            ActivatedAbility evolved = new ActivatedAbility(fixture.game, live, 0, "evolved");
            AtomicInteger triggered = new AtomicInteger();
            TypedObserver<?> handler = TypedObserver.on(live, TypedFacts.CardTransformed.class, event -> true, event -> triggered.incrementAndGet());
            CinderMilitant destinationPrototype = new CinderMilitant(fixture.game, fixture.player.getId());
            destinationPrototype.name = "Evolved Stormtrooper";
            TransformFormDefinition definition = new TransformFormDefinition(destinationPrototype,
                    Arrays.asList(evolved), Collections.singletonList(handler));
            Card active = definition.applyTo(live);
            fixture.game.replaceCardObject(live, active);
            assertNotSame(live, active);
            assertEquals(live.getId(), active.getId());
            assertSame(evolved, active.activatableForTransform().getActivatableAbility(evolved.id));
            assertSame(external, active.activatableForTransform().getActivatableAbility(external.id));
            active.dispatchFact(TestFacts.transform(active,
                    "base.ExperimentalDrone", "base.PredictiveDrone"));
            assertEquals(1, triggered.get());
        }
    }
    @Test public void applyingDestinationFormMigratesPrintedStatsWithoutRefreshingExistingModifiersOrDamage() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            CinderMilitant live = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            UUID identity = live.getId();
            live.damagable.addAttackAndHealth(2, 2, false);
            live.damagable.loseHealth(1);
            CinderMilitant prototype = new CinderMilitant(fixture.game, fixture.player.getId());
            prototype.name = "Apex Form";
            prototype.damagable.applyTransformedPrintedStats(5, 5, 0);
            Card active = new TransformFormDefinition("base.ApexPredator", prototype,
                    Collections.emptyList(), Collections.emptyList()).applyTo(live);
            assertEquals("Apex Form", active.name);
            assertEquals(5, active.damagable.getPrintedAttack());
            assertEquals(5, active.damagable.getPrintedHealth());
            assertEquals(7, active.damagable.getAttack());
            assertEquals(6, active.damagable.getHealth());
            assertEquals(identity, active.getId());
        }
    }

    @Test public void assetToUnitCreatesCombatPropertyAndUnitToAssetRemovesItWithoutChangingIdentity() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            com.visitor.sets.base.AmmunitionCache asset = fixture.play(
                    new com.visitor.sets.base.AmmunitionCache(fixture.game, fixture.player.getId()), fixture.player);
            UUID assetId = asset.getId();
            com.visitor.sets.base.CinderMilitant unitPrototype =
                    new com.visitor.sets.base.CinderMilitant(fixture.game, fixture.player.getId());
            unitPrototype.damagable.applyTransformedPrintedStats(4, 5, 1);
            Card unit = new TransformFormDefinition("base.ApexPredator", unitPrototype,
                    Collections.emptyList(), Collections.emptyList()).applyTo(asset);
            assertEquals(assetId, unit.getId());
            assertNotNull(unit.damagable);
            assertEquals(4, unit.damagable.getPrintedAttack());
            assertEquals(5, unit.damagable.getPrintedHealth());
            assertFalse(unit.isDepleted());

            com.visitor.sets.base.AmmunitionCache assetPrototype =
                    new com.visitor.sets.base.AmmunitionCache(fixture.game, fixture.player.getId());
            Card arsenal = new TransformFormDefinition("base.DoomsdayArsenal", assetPrototype,
                    Collections.emptyList(), Collections.emptyList()).applyTo(unit);
            assertEquals(assetId, arsenal.getId());
            assertNull(arsenal.damagable);
        }
    }

    @Test public void destinationPrintedKeywordReplacementPreservesIndependentGrantsAndNumberedValues() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            CinderMilitant live = fixture.play(new CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            live.addKeyword(Card.Keyword.Blitz, false);
            live.addKeyword(Card.Keyword.Forecast, 2, false);
            CinderMilitant prototype = new CinderMilitant(fixture.game, fixture.player.getId());
            com.visitor.helpers.CounterMap<Card.Keyword> printed = new com.visitor.helpers.CounterMap<>();
            printed.put(Card.Keyword.Evasive, 1);
            printed.put(Card.Keyword.Regenerate, 2);
            prototype.replaceIntrinsicPrintedKeywords(printed);
            Card active = new TransformFormDefinition("base.PredictiveDrone", prototype,
                    Collections.emptyList(), Collections.emptyList()).applyTo(live);
            assertTrue(active.hasKeyword(Card.Keyword.Evasive));
            assertEquals(2, active.getKeywordValue(Card.Keyword.Regenerate));
            assertTrue(active.hasKeyword(Card.Keyword.Blitz));
            assertEquals(2, active.getKeywordValue(Card.Keyword.Forecast));
            assertFalse(active.getIntrinsicKeywords().contains(Card.Keyword.Blitz));
        }
    }

    @Test public void transformedCopiesRebuildDestinationFormWithIndependentIdentityAndHandlers() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            java.util.concurrent.atomic.AtomicInteger transformTriggers = new java.util.concurrent.atomic.AtomicInteger();
            java.util.function.BiFunction<Card, String, TransformFormDefinition> buildForm =
                    (prototype, destinationId) -> {
                        CinderMilitant destination = new CinderMilitant(fixture.game, prototype.controller);
                        destination.name = destinationId.substring("base.".length());
                        destination.text = "Destination form";
                        if (destination.damagable != null)
                            destination.damagable.applyTransformedPrintedStats(2, 3, 0);
                        TypedObserver<?> handler = TypedObserver.on(destination, TypedFacts.CardTransformed.class, event -> true, event -> transformTriggers.incrementAndGet());
                        return new TransformFormDefinition(destinationId, destination,
                                Collections.emptyList(), Collections.singletonList(handler));
                    };
            fixture.game.installTransformFactories(
                    pending -> buildForm.apply(pending.card(), pending.destinationId()), buildForm);
            CinderMilitant source = new CinderMilitant(fixture.game, fixture.player.getId());
            source.name = "Experimental Drone";
            source = fixture.play(source, fixture.player);
            source.enterPlay();
            String sourceId = "base.ExperimentalDrone";
            String destinationId = "base.PredictiveDrone";
            PendingTransform pending = new PendingTransform(source, sourceId, destinationId);
            new TransformCheckpointTransaction(fixture.game,
                    request -> buildForm.apply(request.card(), request.destinationId())).execute(pending);

            Card active = fixture.game.getCard(source.getId());
            assertNotSame(source, active);
            assertEquals(source.getId(), active.getId());
            assertEquals(destinationId.substring("base.".length()), active.name);
            assertTrue(active.getTransformProgress().isTransformed());
            assertEquals(1, transformTriggers.get());
            active.addAttackAndHealth(4, 2, false);
            active.damagable.loseHealth(1);

            Card copy = active.freshCopy(fixture.player.getId());
            assertNotSame(active, copy);
            assertNotEquals(active.getId(), copy.getId());
            assertEquals(active.name, copy.name);
            assertEquals(active.damagable.getPrintedAttack(), copy.damagable.getPrintedAttack());
            assertEquals(active.damagable.getPrintedHealth(), copy.damagable.getPrintedHealth());
            assertEquals(copy.damagable.getPrintedAttack(), copy.damagable.getAttack());
            assertEquals(copy.damagable.getPrintedHealth(), copy.damagable.getHealth());
            assertNotSame(active.getTransforming(), copy.getTransforming());
            assertSame(copy, copy.getTransforming().activeForm());
            assertTrue(copy.getTransformProgress().isTransformed());
            assertEquals(sourceId, copy.getTransforming().sourceFormId());
            assertEquals(destinationId, copy.getTransforming().destinationFormId());
            copy.dispatchFact(TestFacts.transform(copy, sourceId, destinationId));
            assertEquals(2, transformTriggers.get());

            Card secondCopy = copy.freshCopy(fixture.player.getId());
            assertNotEquals(copy.getId(), secondCopy.getId());
            assertEquals(destinationId.substring("base.".length()), secondCopy.name);
            assertTrue(secondCopy.getTransformProgress().isTransformed());

            active.moveToZone(com.visitor.game.parts.Base.Zone.Hand);
            assertEquals(destinationId.substring("base.".length()), active.name);
            assertEquals(destinationId, active.getTransformProgress().transformedDestination());
            active.moveToZone(com.visitor.game.parts.Base.Zone.Play);
            active.enterPlay();
            assertSame(active, fixture.game.getCard(active.getId()));
            assertEquals(destinationId.substring("base.".length()), active.name);
            assertEquals(destinationId, active.getTransformProgress().transformedDestination());
        }
    }

}
