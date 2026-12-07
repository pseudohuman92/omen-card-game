package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.game.Event;
import com.visitor.sets.base.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Real engine damage and queued event processing for Chain Reaction. */
public class ChainReactionRuntimeTest {
    @Test public void actionDamageAndLethalKillCreateExactlyOneShot() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            ChainReaction chain = f.play(new ChainReaction(f.game, f.player.getId()), f.player);
            chain.enterPlay();
            ExplosiveShot source = f.hand(new ExplosiveShot(f.game, f.player.getId()), f.player);
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            int initialHand = f.player.hand.size();
            int initialHealth = f.opponent.damagable.getHealth();
            f.game.dealDamage(source.getId(), enemy.getId(), enemy.getHealth());
            f.game.processEvents();
            assertEquals(Base.Zone.Discard_Pile, enemy.zone);
            assertEquals(initialHealth - 1, f.opponent.damagable.getHealth());
            assertEquals(initialHand + 1, f.player.hand.size());
            assertTrue(f.player.hand.stream().anyMatch(c -> c instanceof ExplosiveShot && c != source));
        }
    }

    @Test public void fullyShieldedHitAndOpposingActionDoNotTrigger() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            ChainReaction chain = f.play(new ChainReaction(f.game, f.player.getId()), f.player);
            chain.enterPlay();
            ExplosiveShot allied = f.hand(new ExplosiveShot(f.game, f.player.getId()), f.player);
            ExplosiveShot opposing = f.hand(new ExplosiveShot(f.game, f.opponent.getId()), f.opponent);
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            Stormtrooper ally = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            enemy.addShield(2, false);
            int health = f.opponent.damagable.getHealth();
            int hand = f.player.hand.size();
            f.game.dealDamage(allied.getId(), enemy.getId(), 2);
            f.game.processEvents();
            assertEquals(health, f.opponent.damagable.getHealth());
            assertEquals(hand, f.player.hand.size());
            f.game.dealDamage(opposing.getId(), ally.getId(), 1);
            f.game.processEvents();
            assertEquals(health, f.opponent.damagable.getHealth());
            assertEquals(hand, f.player.hand.size());
        }
    }

    @Test public void positiveNonlethalActionDamageTriggersWithoutShotCreation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            ChainReaction chain = f.play(new ChainReaction(f.game, f.player.getId()), f.player);
            chain.enterPlay();
            ExplosiveShot action = f.hand(new ExplosiveShot(f.game, f.player.getId()), f.player);
            Stormtrooper enemy = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            enemy.addAttackAndHealth(0, 3, false);
            int hand = f.player.hand.size();
            int health = f.opponent.damagable.getHealth();
            f.game.dealDamage(action.getId(), enemy.getId(), 1);
            f.game.processEvents();
            assertEquals(health - 1, f.opponent.damagable.getHealth());
            assertEquals(hand, f.player.hand.size());
            assertEquals(Base.Zone.Play, enemy.zone);
        }
    }
}
