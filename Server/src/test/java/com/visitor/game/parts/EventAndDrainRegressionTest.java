package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.game.events.EventFact;
import com.visitor.game.events.TestFacts;
import com.visitor.game.events.TypedFacts;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.Types.CounterGroup;
import com.visitor.sets.base.*;
import org.junit.Test;

import static org.junit.Assert.*;

/** Consolidated Chain Reaction, Drain, spell-exchange legality, named counters, and buffered event/outbound publication regressions. */
public class EventAndDrainRegressionTest {

    // --- Consolidated from ChainReactionAttributionTest ---

    @Test public void printedMetadataAndActionKillPayload() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            ChainReaction chain = f.play(new ChainReaction(f.game, f.player.getId()), f.player);
            assertEquals(4, chain.getCost());
            ExplosiveShot source = f.hand(new ExplosiveShot(f.game, f.player.getId()), f.player);
            CinderMilitant enemy = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            TypedFacts.ActionUnitKilled kill = TestFacts.actionUnitKilled(source, enemy);
            assertEquals(source.getId(), kill.sourceCardId());
            assertEquals(enemy.getId(), kill.targetCardId());
            assertEquals(0, new Damage(0).amount);
        }
    }

    // --- Consolidated from ChainReactionRuntimeTest ---

    @Test public void actionDamageAndLethalKillCreateExactlyOneShot() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            ChainReaction chain = f.play(new ChainReaction(f.game, f.player.getId()), f.player);
            chain.enterPlay();
            ExplosiveShot source = f.hand(new ExplosiveShot(f.game, f.player.getId()), f.player);
            CinderMilitant enemy = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            int initialHand = f.player.hand.size();
            int initialHealth = f.opponent.damagable.getHealth();
            f.game.dealDamage(source.getId(), enemy.getId(), enemy.getHealth());
            f.game.flushFacts();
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
            CinderMilitant enemy = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            CinderMilitant ally = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            enemy.addShield(2, false);
            int health = f.opponent.damagable.getHealth();
            int hand = f.player.hand.size();
            f.game.dealDamage(allied.getId(), enemy.getId(), 2);
            f.game.flushFacts();
            assertEquals(health, f.opponent.damagable.getHealth());
            assertEquals(hand, f.player.hand.size());
            f.game.dealDamage(opposing.getId(), ally.getId(), 1);
            f.game.flushFacts();
            assertEquals(health, f.opponent.damagable.getHealth());
            assertEquals(hand, f.player.hand.size());
        }
    }

    @Test public void positiveNonlethalActionDamageTriggersWithoutShotCreation() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            ChainReaction chain = f.play(new ChainReaction(f.game, f.player.getId()), f.player);
            chain.enterPlay();
            ExplosiveShot action = f.hand(new ExplosiveShot(f.game, f.player.getId()), f.player);
            CinderMilitant enemy = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            enemy.addAttackAndHealth(0, 3, false);
            int hand = f.player.hand.size();
            int health = f.opponent.damagable.getHealth();
            f.game.dealDamage(action.getId(), enemy.getId(), 1);
            f.game.flushFacts();
            assertEquals(health - 1, f.opponent.damagable.getHealth());
            assertEquals(hand, f.player.hand.size());
            assertEquals(Base.Zone.Play, enemy.zone);
        }
    }

    // --- Consolidated from DrainInvariantRegressionTest ---

    @Test public void missingTargetOrPlayerDoesNotMutateHealth() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant target = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            int health = target.getHealth();
            int playerHealth = f.player.damagable.getHealth();
            f.game.drain(f.player.getId(), java.util.UUID.randomUUID(), 2);
            f.game.drain(java.util.UUID.randomUUID(), target.getId(), 2);
            f.game.drain(null, target.getId(), 2);
            f.game.drain(f.player.getId(), null, 2);
            assertEquals(health, target.getHealth());
            assertEquals(playerHealth, f.player.damagable.getHealth());
            assertEquals(Base.Zone.Play, target.zone);
        }
    }

    @Test public void departedTargetAndNonpositiveAmountAreNoOps() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant target = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            int health = target.getHealth();
            int playerHealth = f.player.damagable.getHealth();
            f.game.drain(f.player.getId(), target.getId(), 0);
            f.game.drain(f.player.getId(), target.getId(), -2);
            assertEquals(health, target.getHealth());
            target.moveToZone(Base.Zone.Hand);
            f.game.drain(f.player.getId(), target.getId(), 2);
            assertEquals(health, target.getHealth());
            assertEquals(playerHealth, f.player.damagable.getHealth());
        }
    }

    @Test public void validDrainCreditsOnlyHealthActuallyRemoved() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant target = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            int before = f.player.damagable.getHealth();
            f.game.drain(f.player.getId(), target.getId(), 3);
            assertEquals(Base.Zone.Discard_Pile, target.zone);
            assertEquals(before + 1, f.player.damagable.getHealth());
        }
    }

    // --- Consolidated from SpellExchangeLegalityRegressionTest ---

    @Test public void repeatedUnitIdentityCannotDamageItselfTwice() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant unit = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            int health = unit.getHealth();
            f.game.exchangeSpellDamage(unit.getId(), unit.getId());
            assertEquals(Base.Zone.Play, unit.zone);
            assertEquals(health, unit.getHealth());
        }
    }

    @Test public void missingOrDepartedParticipantDoesNotDamageRemainingUnit() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant first = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            CinderMilitant second = f.play(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
            f.game.exchangeSpellDamage(first.getId(), java.util.UUID.randomUUID());
            assertEquals(1, first.getHealth());
            second.moveToZone(Base.Zone.Hand);
            f.game.exchangeSpellDamage(first.getId(), second.getId());
            assertEquals(Base.Zone.Play, first.zone);
            assertEquals(1, first.getHealth());
        }
    }

    @Test public void assetIsNotEligibleForUnitDamageExchange() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant unit = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            TotalContainmentMandate asset = f.play(new TotalContainmentMandate(f.game, f.opponent.getId()), f.opponent);
            f.game.exchangeSpellDamage(unit.getId(), asset.getId());
            assertEquals(Base.Zone.Play, unit.zone);
            assertEquals(1, unit.getHealth());
        }
    }

    // --- Consolidated from NamedCounterProtocolTest ---

    @Test public void distinctNamesRoundTripWithoutAnEnum() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            CinderMilitant card = f.play(new CinderMilitant(f.game, f.player.getId()), f.player);
            card.addCounters("suppression", 2);
            card.addCounters("dominion", 5);
            assertTrue(card.hasCounters("suppression", 2));
            assertTrue(card.hasCounters("dominion", 5));
            assertFalse(card.hasCounters("ritual", 1));
            card.removeCounters("suppression", 1);
            assertTrue(card.hasCounters("suppression", 1));
            CounterGroup group = CounterGroup.newBuilder().setName("soul").setCount(20).build();
            assertEquals("soul", CounterGroup.parseFrom(group.toByteArray()).getName());
            assertEquals(20, CounterGroup.parseFrom(group.toByteArray()).getCount());
        }
    }

    // --- Consolidated from GameBufferedEventPublicationTest ---

    @Test public void abortDoesNotLeakQueuedEvents() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            f.game.executeAction(()->{
                int before=f.game.liveEventCoordinator().pendingFactCount();
                f.game.beginBufferedFactPublication();
                f.game.publishFact(TestFacts.turnStart(f.player.getId()),false);
                assertEquals(before,f.game.liveEventCoordinator().pendingFactCount());
                assertThrows(IllegalStateException.class,f.game::flushFacts);
                f.game.abortBufferedFactPublication();
                assertEquals(before,f.game.liveEventCoordinator().pendingFactCount());
            }).join();
        }
    }

    @Test public void commitPublishesOrderedEventsAtLegacyQueueBoundary() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            f.game.executeAction(()->{
                int before=f.game.liveEventCoordinator().pendingFactCount();
                EventFact first=TestFacts.turnStart(f.player.getId());
                EventFact second=TestFacts.turnEnd(f.player.getId());
                f.game.beginBufferedFactPublication();
                f.game.publishFact(first,false);
                f.game.publishFact(second,false);
                assertEquals(before,f.game.liveEventCoordinator().pendingFactCount());
                f.game.commitBufferedFactPublication();
                assertEquals(before+2,f.game.liveEventCoordinator().pendingFactCount());
                assertSame(first,f.game.liveEventCoordinator().pendingFactsView().get(before));
                assertSame(second,f.game.liveEventCoordinator().pendingFactsView().get(before+1));
            }).join();
        }
    }

    @Test public void nestedPublicationRejectedAndAbortedBufferCanRestart() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            f.game.executeAction(()->{
                f.game.beginBufferedFactPublication();
                assertThrows(IllegalStateException.class,f.game::beginBufferedFactPublication);
                f.game.abortBufferedFactPublication();
                f.game.beginBufferedFactPublication();
                f.game.commitBufferedFactPublication();
            }).join();
        }
    }

    // --- Consolidated from GameBufferedOutboundMessagesTest ---

    @Test public void abortPreservesLastMessageAndAllowsRetry() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            f.game.executeAction(()->{
                ServerGameMessages.ServerGameMessage previous=f.game.getLastMessage(f.player.getId());
                f.game.beginBufferedOutboundMessages();
                f.game.updatePlayer(f.player.getId());
                assertEquals(previous,f.game.getLastMessage(f.player.getId()));
                assertThrows(IllegalStateException.class,f.game::updatePlayers);
                f.game.abortBufferedOutboundMessages();
                assertEquals(previous,f.game.getLastMessage(f.player.getId()));
                f.game.beginBufferedOutboundMessages();
                f.game.abortBufferedOutboundMessages();
            }).join();
        }
    }

    @Test public void commitPublishesOnlyAfterTransactionBoundary() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            f.game.executeAction(()->{
                ServerGameMessages.ServerGameMessage previous=f.game.getLastMessage(f.player.getId());
                f.game.beginBufferedOutboundMessages();
                f.game.updatePlayer(f.player.getId());
                assertEquals(previous,f.game.getLastMessage(f.player.getId()));
                assertThrows(IllegalStateException.class,f.game::beginBufferedOutboundMessages);
                f.game.commitBufferedOutboundMessages();
                assertNotNull(f.game.getLastMessage(f.player.getId()));
                assertTrue(f.game.getLastMessage(f.player.getId()).hasUpdateGameStateP());
            }).join();
        }
    }
}
