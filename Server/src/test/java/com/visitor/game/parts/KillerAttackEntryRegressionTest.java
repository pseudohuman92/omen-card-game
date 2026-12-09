package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import static org.junit.Assert.*;

/** Killer attack callbacks cannot damage a different battlefield entry after departure. */
public class KillerAttackEntryRegressionTest {
    @Test public void attackerLeavingAndReenteringDuringAttackTriggerCancelsDamage() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper attacker = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper defender = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            attacker.addAttackAndHealth(0, 3, false);
            defender.addAttackAndHealth(0, 3, false);
            Stormtrooper observer = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            observer.triggeringForTransform().addEventChecker(EventChecker.of(f.game, observer,
                    Event.EventType.Attack, event -> true, event -> {
                        attacker.moveToZone(Base.Zone.Hand);
                        f.game.possessTo(f.player.getId(), attacker.getId(), Base.Zone.Play);
                    }));
            observer.enterPlay();
            int before = defender.getHealth();
            f.game.killerAttack(attacker.getId(), defender.getId());
            assertEquals(before, defender.getHealth());
            assertEquals(Base.Zone.Play, attacker.zone);
        }
    }

    @Test public void defenderLeavingAndReenteringDuringAttackTriggerCancelsDamage() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper attacker = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper defender = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            attacker.addAttackAndHealth(0, 3, false);
            defender.addAttackAndHealth(0, 3, false);
            Stormtrooper observer = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            observer.triggeringForTransform().addEventChecker(EventChecker.of(f.game, observer,
                    Event.EventType.Attack, event -> true, event -> {
                        defender.moveToZone(Base.Zone.Hand);
                        f.game.possessTo(f.opponent.getId(), defender.getId(), Base.Zone.Play);
                    }));
            observer.enterPlay();
            int before = attacker.getHealth();
            f.game.killerAttack(attacker.getId(), defender.getId());
            assertEquals(before, attacker.getHealth());
            assertEquals(Base.Zone.Play, defender.zone);
        }
    }
}
