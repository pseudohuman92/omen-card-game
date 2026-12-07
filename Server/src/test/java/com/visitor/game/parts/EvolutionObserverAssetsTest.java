package com.visitor.game.parts;

import com.visitor.sets.base.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Printed Green Transform-observer metadata and opponent isolation. */
public class EvolutionObserverAssetsTest {
    @Test public void printedStatsAndCosts() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            EvolutionaryOverseer overseer = f.play(new EvolutionaryOverseer(f.game, f.player.getId()), f.player);
            TheFinalEvolution evolution = f.play(new TheFinalEvolution(f.game, f.player.getId()), f.player);
            assertEquals(3, overseer.getCost());
            assertEquals(2, overseer.getAttack());
            assertEquals(4, overseer.getHealth());
            assertEquals(4, evolution.getCost());
            assertFalse(evolution.hasCounters("soul", 1));
        }
    }
}
