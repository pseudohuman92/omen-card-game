package com.visitor.game.parts;

import com.visitor.game.events.TestFacts;

import com.visitor.sets.base.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Sacrifice is distinct from ordinary destruction for Purple counter Assets. */
public class SacrificeCounterAssetsTest {
    @Test public void printedMetadataAndCounterIsolation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TheEndlessFuneral funeral = f.play(new TheEndlessFuneral(f.game, f.player.getId()), f.player);
            TheGreatOffering offering = f.play(new TheGreatOffering(f.game, f.player.getId()), f.player);
            assertEquals(4, funeral.getCost());
            assertEquals(4, offering.getCost());
            assertFalse(funeral.hasCounters("ritual", 1));
            assertFalse(offering.hasCounters("soul", 1));
            funeral.enterPlay();
            offering.enterPlay();
            Stormtrooper ally = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            f.game.publishFact(TestFacts.sacrifice(enemy), true);
            assertFalse(funeral.hasCounters("ritual", 1));
            assertFalse(offering.hasCounters("soul", 1));
            f.game.publishFact(TestFacts.sacrifice(ally), true);
            assertTrue(funeral.hasCounters("ritual", 1));
            assertTrue(offering.hasCounters("soul", 1));
            f.game.publishFact(TestFacts.death(ally), true);
            assertFalse(funeral.hasCounters("ritual", 2));
            assertFalse(offering.hasCounters("soul", 2));
        }
    }

    @Test public void namedCountersClearOnBattlefieldDeparture() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TheEndlessFuneral funeral = f.play(new TheEndlessFuneral(f.game, f.player.getId()), f.player);
            funeral.addCounters("ritual", 3);
            funeral.moveToZone(Base.Zone.Hand);
            assertFalse(funeral.hasCounters("ritual", 1));
        }
    }
}
