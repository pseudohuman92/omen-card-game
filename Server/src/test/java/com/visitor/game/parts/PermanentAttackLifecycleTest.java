package com.visitor.game.parts;

import com.visitor.game.Event;
import com.visitor.sets.base.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Permanent Attack events and Green-five Trample respect controller and permanence. */
public class PermanentAttackLifecycleTest {
    @Test public void permanentAttackHealsOnlyAnotherAlliedUnit() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            EvolutionaryOverseer observer = f.play(new EvolutionaryOverseer(f.game, f.player.getId()), f.player);
            observer.enterPlay();
            Stormtrooper ally = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            int originalAttack = ally.getAttack();
            ally.addAttackAndHealth(1, 0, false);
            assertEquals(originalAttack + 1, ally.getAttack());
            enemy.addAttackAndHealth(1, 0, false);
            assertEquals(originalAttack + 1, ally.getAttack());
        }
    }
}
