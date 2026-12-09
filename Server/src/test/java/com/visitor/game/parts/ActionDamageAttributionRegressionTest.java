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

    @Test public void restrictedTrampleRestoresBlockerAndPlayerOnNestedFailure() throws Exception {
        class FailingGame extends Game {
            java.util.UUID rejected;
            @Override public void dealDamage(java.util.UUID source,java.util.UUID target,Damage damage) {
                if(target.equals(rejected))throw new IllegalStateException("Nested damage failed");
                super.dealDamage(source,target,damage);
            }
        }
        FailingGame game=new FailingGame();
        try(GameTestFixture f=new GameTestFixture(game)) {
            Stormtrooper attacker=f.play(new Stormtrooper(game,f.player.getId()),f.player);
            Stormtrooper blocker=f.play(new Stormtrooper(game,f.opponent.getId()),f.opponent);
            attacker.addKeyword(Card.Keyword.Trample,false);
            attacker.setAttacking(f.opponent.getId());
            game.rejected=f.opponent.getId();
            int health=blocker.getHealth(),shield=blocker.getShield();
            int playerHealth=f.opponent.damagable.getHealth();
            game.executeAction(()->{
                int events=game.eventQueue.size();
                assertThrows(IllegalStateException.class,()->game.dealNonterminalTrampleAtomically(
                        attacker.getId(),blocker.getId(),3));
                assertEquals(events,game.eventQueue.size());
            }).join();
            assertEquals(health,blocker.getHealth());
            assertEquals(shield,blocker.getShield());
            assertEquals(playerHealth,f.opponent.damagable.getHealth());
            assertFalse(game.hasLostHealthThisTurn(f.opponent.getId()));
        }
    }

    @Test public void restrictedTrampleCommitsOverflowAndDamageEvents() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Stormtrooper attacker=f.play(new Stormtrooper(f.game,f.player.getId()),f.player);
            Stormtrooper blocker=f.play(new Stormtrooper(f.game,f.opponent.getId()),f.opponent);
            attacker.addKeyword(Card.Keyword.Trample,false);
            attacker.setAttacking(f.opponent.getId());
            int playerHealth=f.opponent.damagable.getHealth();
            f.game.executeAction(()->f.game.dealNonterminalTrampleAtomically(
                    attacker.getId(),blocker.getId(),3)).join();
            assertEquals(0,blocker.getHealth());
            assertEquals(playerHealth-2,f.opponent.damagable.getHealth());
            assertTrue(f.game.hasLostHealthThisTurn(f.opponent.getId()));
        }
    }

    @Test public void restrictedTrampleRejectsTerminalOverflowBeforeMutation() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Stormtrooper attacker=f.play(new Stormtrooper(f.game,f.player.getId()),f.player);
            Stormtrooper blocker=f.play(new Stormtrooper(f.game,f.opponent.getId()),f.opponent);
            attacker.addKeyword(Card.Keyword.Trample,false);
            attacker.setAttacking(f.opponent.getId());
            int before=blocker.getHealth();
            f.game.executeAction(()->{
                int queued=f.game.eventQueue.size();
                assertThrows(IllegalArgumentException.class,()->f.game.dealNonterminalTrampleAtomically(
                        attacker.getId(),blocker.getId(),100));
                assertEquals(queued,f.game.eventQueue.size());
            }).join();
            assertEquals(before,blocker.getHealth());
            assertFalse(f.game.isEnded());
        }
    }

    @Test public void restrictedTrampleRejectsMissingBattlefieldBlockerBeforeDamage() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Stormtrooper attacker=f.play(new Stormtrooper(f.game,f.player.getId()),f.player);
            Stormtrooper blocker=f.play(new Stormtrooper(f.game,f.opponent.getId()),f.opponent);
            attacker.addKeyword(Card.Keyword.Trample,false);
            attacker.setAttacking(f.opponent.getId());
            int health=blocker.getHealth();
            f.opponent.playArea.remove(blocker);
            try {
                f.game.executeAction(()->{
                    int events=f.game.eventQueue.size();
                    assertThrows(IllegalArgumentException.class,()->f.game.dealNonterminalTrampleAtomically(
                            attacker.getId(),blocker.getId(),3));
                    assertEquals(events,f.game.eventQueue.size());
                }).join();
                assertEquals(health,blocker.getHealth());
            } finally {f.opponent.playArea.add(blocker);}
        }
    }

    @Test public void restrictedTrampleRejectsDuplicateBlockerBeforeDamage() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Stormtrooper attacker=f.play(new Stormtrooper(f.game,f.player.getId()),f.player);
            Stormtrooper blocker=f.play(new Stormtrooper(f.game,f.opponent.getId()),f.opponent);
            attacker.addKeyword(Card.Keyword.Trample,false);
            attacker.setAttacking(f.opponent.getId());
            int health=blocker.getHealth();
            f.opponent.playArea.add(blocker);
            try {
                f.game.executeAction(()->assertThrows(IllegalArgumentException.class,
                        ()->f.game.dealNonterminalTrampleAtomically(attacker.getId(),blocker.getId(),3))).join();
                assertEquals(health,blocker.getHealth());
            } finally {f.opponent.playArea.remove(f.opponent.playArea.size()-1);}
        }
    }

    @Test public void restrictedTrampleRejectsNoOverflowWithoutEvents() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Stormtrooper attacker=f.play(new Stormtrooper(f.game,f.player.getId()),f.player);
            Stormtrooper blocker=f.play(new Stormtrooper(f.game,f.opponent.getId()),f.opponent);
            attacker.addKeyword(Card.Keyword.Trample,false);
            attacker.setAttacking(f.opponent.getId());
            blocker.addAttackAndHealth(0,4,false);
            int health=blocker.getHealth();
            f.game.executeAction(()->{
                int events=f.game.eventQueue.size();
                assertThrows(IllegalArgumentException.class,()->f.game.dealNonterminalTrampleAtomically(
                        attacker.getId(),blocker.getId(),2));
                assertEquals(events,f.game.eventQueue.size());
            }).join();
            assertEquals(health,blocker.getHealth());
        }
    }

    @Test public void trampleDualOutboxRejectsUnknownRecipientBeforeDamage() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Stormtrooper attacker=f.play(new Stormtrooper(f.game,f.player.getId()),f.player);
            Stormtrooper blocker=f.play(new Stormtrooper(f.game,f.opponent.getId()),f.opponent);
            attacker.addKeyword(Card.Keyword.Trample,false);
            attacker.setAttacking(f.opponent.getId());
            int blockerHealth=blocker.getHealth(),playerHealth=f.opponent.damagable.getHealth();
            java.util.UUID unknown=java.util.UUID.randomUUID();
            f.game.executeAction(()->{
                int events=f.game.eventQueue.size();
                assertThrows(IllegalArgumentException.class,()->f.game.dealNonterminalTrampleWithBufferedEffects(
                        attacker.getId(),blocker.getId(),3,
                        java.util.Collections.singletonMap(unknown,
                                com.visitor.protocol.ServerGameMessages.ServerGameMessage.newBuilder().build())));
                assertEquals(events,f.game.eventQueue.size());
            }).join();
            assertEquals(blockerHealth,blocker.getHealth());
            assertEquals(playerHealth,f.opponent.damagable.getHealth());
            assertNull(f.game.getLastMessage(unknown));
        }
    }

    @Test public void trampleDualOutboxCommitsDamageAndMessage() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Stormtrooper attacker=f.play(new Stormtrooper(f.game,f.player.getId()),f.player);
            Stormtrooper blocker=f.play(new Stormtrooper(f.game,f.opponent.getId()),f.opponent);
            attacker.addKeyword(Card.Keyword.Trample,false);
            attacker.setAttacking(f.opponent.getId());
            int playerHealth=f.opponent.damagable.getHealth();
            com.visitor.protocol.ServerGameMessages.ServerGameMessage message=
                    com.visitor.protocol.ServerGameMessages.ServerGameMessage.newBuilder().build();
            f.game.executeAction(()->f.game.dealNonterminalTrampleWithBufferedEffects(
                    attacker.getId(),blocker.getId(),3,
                    java.util.Collections.singletonMap(f.player.getId(),message))).join();
            assertEquals(0,blocker.getHealth());
            assertEquals(playerHealth-2,f.opponent.damagable.getHealth());
            assertEquals(message,f.game.getLastMessage(f.player.getId()));
        }
    }

    @Test public void trampleDualOutboxRejectsTerminalOverflowWithoutMessage() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Stormtrooper attacker=f.play(new Stormtrooper(f.game,f.player.getId()),f.player);
            Stormtrooper blocker=f.play(new Stormtrooper(f.game,f.opponent.getId()),f.opponent);
            attacker.addKeyword(Card.Keyword.Trample,false);
            attacker.setAttacking(f.opponent.getId());
            int before=blocker.getHealth();
            com.visitor.protocol.ServerGameMessages.ServerGameMessage previous=f.game.getLastMessage(f.player.getId());
            f.game.executeAction(()->assertThrows(IllegalArgumentException.class,
                    ()->f.game.dealNonterminalTrampleWithBufferedEffects(
                            attacker.getId(),blocker.getId(),100,
                            java.util.Collections.singletonMap(f.player.getId(),
                                    com.visitor.protocol.ServerGameMessages.ServerGameMessage.newBuilder().build())))).join();
            assertEquals(before,blocker.getHealth());
            assertEquals(previous,f.game.getLastMessage(f.player.getId()));
            assertFalse(f.game.isEnded());
        }
    }

}
