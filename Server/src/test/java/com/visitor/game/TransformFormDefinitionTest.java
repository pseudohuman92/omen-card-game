package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

public class TransformFormDefinitionTest {
    @Test public void definitionInstallsAbilitiesAndHandlersBoundToLiveCardAndRetainsExternalGrants() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Stormtrooper live = fixture.play(new Stormtrooper(fixture.game, fixture.player.getId()), fixture.player);
            ActivatedAbility external = new ActivatedAbility(fixture.game, live, 0, "external");
            live.activatableForTransform().addExternallyGrantedAbility(external);
            ActivatedAbility evolved = new ActivatedAbility(fixture.game, live, 0, "evolved");
            AtomicInteger triggered = new AtomicInteger();
            EventChecker handler = EventChecker.of(fixture.game, live, Event.EventType.Transform,
                    event -> true, event -> triggered.incrementAndGet());
            Stormtrooper destinationPrototype = new Stormtrooper(fixture.game, fixture.player.getId());
            destinationPrototype.name = "Evolved Stormtrooper";
            TransformFormDefinition definition = new TransformFormDefinition(destinationPrototype,
                    Arrays.asList(evolved), Collections.singletonList(handler));
            Card active = definition.applyTo(live);
            fixture.game.replaceCardObject(live, active);
            assertNotSame(live, active);
            assertEquals(live.getId(), active.getId());
            assertSame(evolved, active.activatableForTransform().getActivatableAbility(evolved.id));
            assertSame(external, active.activatableForTransform().getActivatableAbility(external.id));
            active.triggeringForTransform().checkEvent(Event.transform(active,
                    "base.ExperimentalDrone", "base.PredictiveDrone"));
            assertEquals(1, triggered.get());
        }
    }
    @Test public void applyingDestinationFormMigratesPrintedStatsWithoutRefreshingExistingModifiersOrDamage() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Stormtrooper live = fixture.play(new Stormtrooper(fixture.game, fixture.player.getId()), fixture.player);
            UUID identity = live.getId();
            live.damagable.addAttackAndHealth(2, 2, false);
            live.damagable.loseHealth(1);
            Stormtrooper prototype = new Stormtrooper(fixture.game, fixture.player.getId());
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
            com.visitor.sets.base.Stormtrooper unitPrototype =
                    new com.visitor.sets.base.Stormtrooper(fixture.game, fixture.player.getId());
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
            Stormtrooper live = fixture.play(new Stormtrooper(fixture.game, fixture.player.getId()), fixture.player);
            live.addKeyword(Card.Keyword.Blitz, false);
            live.addKeyword(Card.Keyword.Forecast, 2, false);
            Stormtrooper prototype = new Stormtrooper(fixture.game, fixture.player.getId());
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

}
