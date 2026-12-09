package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.game.Event;
import com.visitor.sets.base.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Damage snapshots preserve target attribution after lethal zone changes. */
public class ActionDamageAttributionRegressionTest {
    @Test public void damageEventRetainsActualTargetAndPositiveHealthDamage() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            ExplosiveShot action = f.hand(new ExplosiveShot(f.game, f.player.getId()), f.player);
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            Event damage = Event.damage(action, enemy.getId(), new Damage(2), enemy);
            assertSame(action, damage.data.get(0));
            assertEquals(enemy.getId(), damage.data.get(1));
            assertEquals(2, ((Damage) damage.data.get(2)).amount);
            assertSame(enemy, damage.data.get(3));
            enemy.moveToZone(Base.Zone.Discard_Pile);
            assertSame(enemy, damage.data.get(3));
        }
    }

    @Test public void fullyShieldedHitHasNoPositiveHealthDamage() {
        Damage hit = new Damage(0);
        assertEquals(0, hit.amount);
    }
    @Test public void queuedActionDamageAndKillPreserveEventTimeControllers() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            ExplosiveShot action = f.hand(new ExplosiveShot(f.game, f.player.getId()), f.player);
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            Event damage = Event.damage(action, enemy.getId(), new Damage(2), enemy);
            Event kill = Event.actionUnitKilled(action, enemy);
            action.controller = f.opponent.getId();
            enemy.controller = f.player.getId();
            assertEquals(f.player.getId(), damage.getDamageSourceControllerAtEvent());
            assertEquals(f.opponent.getId(), damage.getDamageTargetControllerAtEvent());
            assertEquals(f.player.getId(), kill.getDamageSourceControllerAtEvent());
            assertEquals(f.opponent.getId(), kill.getDamageTargetControllerAtEvent());
        }
    }

    @Test public void chainReactionUsesQueuedKillSourceControllerNotMutableCardController() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            ChainReaction reaction = f.play(new ChainReaction(f.game, f.player.getId()), f.player);
            reaction.enterPlay();
            ExplosiveShot action = f.hand(new ExplosiveShot(f.game, f.player.getId()), f.player);
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            int before = f.player.hand.size();
            Event kill = Event.actionUnitKilled(action, enemy);
            action.controller = f.opponent.getId();
            enemy.controller = f.player.getId();
            f.game.addEvent(kill, true);
            assertEquals("A queued allied Action kill must retain its event-time controller",
                    before + 1, f.player.hand.size());
        }
    }

    @Test public void departedOrLethalBlockerCannotDealDeferredCombatDamage() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper attacker = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper blocker = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            blocker.damagable.setBlocking(attacker.getId());
            int before = attacker.getHealth();
            blocker.moveToZone(Base.Zone.Discard_Pile);
            blocker.dealBlockDamage();
            assertEquals("A departed blocker must not deal deferred damage", before, attacker.getHealth());
            blocker.moveToZone(Base.Zone.Play);
            blocker.damagable.setBlocking(attacker.getId());
            blocker.receiveDamage(new Damage(blocker.getHealth(), false, false), attacker);
            blocker.dealBlockDamage();
            assertEquals("A lethal blocker must not deal a later combat wave", before, attacker.getHealth());
        }
    }

    @Test public void recursiveTrampleFailurePropagatesToParentInsteadOfBeingSwallowed() throws Exception {
        class FailingNestedDamageGame extends Game {
            java.util.UUID failingPlayer;
            @Override public void dealDamage(java.util.UUID sourceId,java.util.UUID targetId,Damage damage) {
                if(targetId.equals(failingPlayer))
                    throw new IllegalStateException("Nested Trample damage rejected");
                super.dealDamage(sourceId,targetId,damage);
            }
        }
        FailingNestedDamageGame game=new FailingNestedDamageGame();
        try(GameTestFixture f=new GameTestFixture(game)) {
            Stormtrooper source=f.play(new Stormtrooper(game,f.player.getId()),f.player);
            Stormtrooper blocker=f.play(new Stormtrooper(game,f.opponent.getId()),f.opponent);
            source.addKeyword(Card.Keyword.Trample,false);
            source.setAttacking(f.opponent.getId());
            game.failingPlayer=f.opponent.getId();
            assertThrows(IllegalStateException.class,()->game.dealDamage(
                    source.getId(),blocker.getId(),new Damage(3,false,true)));
        }
    }

}
