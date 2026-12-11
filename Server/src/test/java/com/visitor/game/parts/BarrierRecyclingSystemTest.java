package com.visitor.game.parts;

import com.visitor.game.events.TestFacts;

import com.visitor.sets.base.BarrierRecyclingSystem;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import static org.junit.Assert.*;

/** Shield recycling is allied-only and first-absorption-only. */
public class BarrierRecyclingSystemTest {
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
            Stormtrooper ally = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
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
}
