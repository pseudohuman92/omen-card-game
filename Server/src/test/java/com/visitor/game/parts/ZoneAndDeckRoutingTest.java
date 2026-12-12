package com.visitor.game.parts;

import com.visitor.game.events.TestFacts;

import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.game.Player;
import com.visitor.helpers.Arraylist;
import com.visitor.sets.base.CinderMilitant;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;

import static org.junit.Assert.*;

public class ZoneAndDeckRoutingTest {
    private GameTestFixture f;
    @Before public void setUp() { f=new GameTestFixture(); }
    @After public void tearDown() throws Exception { f.close(); }

    @Test public void eachCombinedZoneIncludesOnlyThatZoneExactlyOnce() {
        for (Player p : Arrays.asList(f.player,f.opponent)) {
            f.play(new CinderMilitant(f.game,p.getId()),p);
            Card discarded=new CinderMilitant(f.game,p.getId());
            discarded.zone=Base.Zone.Discard_Pile;
            p.discardPile.add(discarded);
        }
        Card stack=new CinderMilitant(f.game,f.player.getId());
        stack.zone=Base.Zone.Stack; f.game.stack.add(stack);
        for (Base.Zone zone : Arrays.asList(Base.Zone.Deck,Base.Zone.Hand,Base.Zone.Play,Base.Zone.Discard_Pile)) {
            Arraylist<Card> actual=f.game.getBothZones(zone);
            assertEquals(f.game.getZone(f.player.getId(),zone).size()+f.game.getZone(f.opponent.getId(),zone).size(),actual.size());
            assertEquals(actual.size(),new HashSet<>(actual).size());
            for (Card card : actual) assertEquals(zone,card.zone);
        }
        assertEquals(f.game.getBothZones(Base.Zone.Play),f.game.getBothZones(Base.Zone.Both_Play));
        assertEquals(Arrays.asList(stack),f.game.getBothZones(Base.Zone.Stack));
    }

    @Test public void globalTargetEnumerationVisitsSharedZonesExactlyOnce() {
        Card first=f.play(new CinderMilitant(f.game,f.player.getId()),f.player);
        Card second=f.play(new CinderMilitant(f.game,f.opponent.getId()),f.opponent);
        Card stacked=new CinderMilitant(f.game,f.player.getId());
        f.game.addToStack(stacked);
        assertEquals(Arrays.asList(stacked),f.game.getAllFrom(Base.Zone.Stack,x -> true));
        assertEquals(2,f.game.getAllFrom(Base.Zone.Both_Play,x -> true).size());
        assertEquals(new HashSet<>(Arrays.asList(first,second)),
                new HashSet<>(f.game.getAllFrom(Base.Zone.Both_Play,x -> true)));
        assertEquals(4,f.game.getAllFrom(Base.Zone.Both_Play_With_Players,x -> true).size());
        assertEquals(2,f.game.getAllFrom(Base.Zone.Players,x -> true).size());
        assertEquals(Arrays.asList(second),f.game.getAllFrom(Base.Zone.Both_Play,x -> x == second));
        assertEquals(2,f.game.getAllFrom(Base.Zone.Play,x -> true).size());
        assertEquals(f.player.hand.size()+f.opponent.hand.size(),
                f.game.getAllFrom(Base.Zone.Hand,x -> true).size());
        assertStableZones();
    }

    @Test public void resolvingCardIsEnumeratedOnceBeforeAndAfterPlacement() {
        Card card=new CinderMilitant(f.game,f.player.getId());
        card.zone=Base.Zone.Stack;
        f.game.currentlyResolving=card;
        try {
            assertSame(card,f.game.getCard(card.getId()));
            assertEquals(Arrays.asList(card),f.game.getAllCards(x -> x == card));
            card.zone=Base.Zone.Play;
            f.player.playArea.add(card);
            int[] visits={0};
            assertEquals(Arrays.asList(card),f.game.getAllCards(x -> {
                if (x != card) return false;
                visits[0]++;
                return true;
            }));
            assertEquals(1,visits[0]);
            assertEquals(Arrays.asList(card.getId()),f.game.getAllIds(x -> x == card));
            assertSame(card,f.game.getCard(card.getId()));
        } finally {
            f.game.currentlyResolving=null;
        }
        assertStableZones();
    }

    private void assertStableZones() {
        HashSet<java.util.UUID> ids = new HashSet<>();
        for (Player p : Arrays.asList(f.player, f.opponent)) {
            for (Base.Zone zone : Arrays.asList(Base.Zone.Deck, Base.Zone.Hand, Base.Zone.Play, Base.Zone.Discard_Pile)) {
                for (com.visitor.card.properties.Targetable target : f.game.getZone(p.getId(), zone)) {
                    Card card = (Card) target;
                    assertEquals(zone, card.zone);
                    assertEquals(p.getId(), card.controller);
                    assertTrue("Duplicate live card identity", ids.add(card.getId()));
                    assertSame(card, f.game.getCard(card.getId()));
                }
            }
        }
        for (Card card : f.game.stack) {
            assertEquals(Base.Zone.Stack, card.zone);
            assertTrue(ids.add(card.getId()));
        }
    }

    @Test public void singleDiscardRejectsForeignAndMissingCardsWithoutMutation() {
        Card foreign=f.opponent.hand.get(0);
        GameTestFixture.StateSnapshot before=f.snapshot();
        f.game.discard(f.player.getId(),foreign.getId());
        f.game.discard(f.player.getId(),java.util.UUID.randomUUID());
        assertEquals(before,f.snapshot());
        assertTrue(f.opponent.hand.contains(foreign));
        assertStableZones();
    }

    @Test public void restoreCreatesFreshCardOnlyFromDiscard() {
        Card original=f.player.hand.get(0);
        assertNull(f.game.restore(original.getId()));
        assertTrue(f.player.hand.contains(original));
        f.game.discard(f.player.getId(),original.getId());
        Card restored=f.game.restore(original.getId());
        assertNotNull(restored);
        assertNotEquals(original.getId(),restored.getId());
        assertEquals(original.controller,restored.controller);
        assertEquals(original.getClass(),restored.getClass());
        assertNull(f.game.getCard(original.getId()));
        assertStableZones();
    }

    @Test public void invalidCancellationPreservesZones() {
        Card own=f.player.hand.get(0);
        GameTestFixture.StateSnapshot before=f.snapshot();
        f.game.cancel(own.getId());
        f.game.cancel(java.util.UUID.randomUUID());
        assertEquals(before,f.snapshot());
        Card stacked=new CinderMilitant(f.game,f.player.getId());
        f.game.addToStack(stacked);
        f.game.cancel(stacked.getId());
        assertTrue(f.player.discardPile.contains(stacked));
        assertFalse(f.game.stack.contains(stacked));
        assertStableZones();
    }

    @Test public void randomDiscardFromEmptyHandIsNoOp() {
        f.player.hand.clear();
        GameTestFixture.StateSnapshot before=f.snapshot();
        assertNull(f.game.discardAtRandom(f.player.getId()));
        assertEquals(before,f.snapshot());
    }

    @Test public void directCardDrawCannotDuplicateLiveCardOrChangeController() {
        Card own=f.player.hand.get(0), foreign=new CinderMilitant(f.game,f.opponent.getId());
        GameTestFixture.StateSnapshot before=f.snapshot();
        f.game.draw(f.player.getId(),own);
        f.game.draw(f.player.getId(),foreign);
        assertEquals(before,f.snapshot());
        Card fresh=new CinderMilitant(f.game,f.player.getId());
        f.game.draw(f.player.getId(),fresh);
        assertTrue(f.player.hand.contains(fresh));
        assertStableZones();
    }

    @Test public void emptyDiscardDoesNotQueueEventsOrRequestSelection() {
        GameTestFixture.StateSnapshot before=f.snapshot();
        int events=f.game.liveEventCoordinator().pendingFactCount();
        f.game.discard(f.player.getId(),0);
        f.game.discardAll(f.player.getId(),new Arraylist<Card>());
        assertEquals(before,f.snapshot());
        assertEquals(events,f.game.liveEventCoordinator().pendingFactCount());
    }

    @Test public void missingCardZoneMovesAreNoOps() {
        java.util.UUID missing=java.util.UUID.randomUUID();
        GameTestFixture.StateSnapshot before=f.snapshot();
        f.game.putToTopOfDeck(missing);
        f.game.putToBottomOfDeck(missing);
        f.game.returnToHand(missing);
        assertEquals(before,f.snapshot());
        assertStableZones();
    }

    @Test public void terminalLootDoesNotDiscardAfterDeckOut() {
        f.player.deck.clear();
        int handSize=f.player.hand.size();
        f.game.executeAction(() -> f.game.loot(f.player.getId(),1)).join();
        assertTrue(f.game.isEnded());
        assertEquals(handSize,f.player.hand.size());
    }

    @Test public void specificDrawPreservesControllerAndRejectsInvalidTargets() {
        Card own=f.player.deck.get(0), foreign=f.opponent.deck.get(0);
        GameTestFixture.StateSnapshot before=f.snapshot();
        f.game.draw(f.player.getId(),foreign.getId());
        f.game.draw(f.player.getId(),java.util.UUID.randomUUID());
        assertEquals(before,f.snapshot());
        f.game.draw(f.player.getId(),own.getId());
        assertTrue(f.player.hand.contains(own));
        assertFalse(f.player.deck.contains(own));
        assertStableZones();
    }

    @Test public void invalidBulkDiscardIsAtomic() {
        Card own=f.player.hand.get(0), foreign=f.opponent.hand.get(0);
        GameTestFixture.StateSnapshot before=f.snapshot();
        int events=f.game.liveEventCoordinator().pendingFactCount();
        f.game.discardAll(f.player.getId(),new Arraylist<>(Arrays.asList(own,foreign)));
        f.game.discardAll(f.player.getId(),new Arraylist<>(Arrays.asList(own,own)));
        f.game.discardAll(f.player.getId(),new Arraylist<>(Arrays.asList(own,null)));
        assertEquals(before,f.snapshot());
        assertEquals(events,f.game.liveEventCoordinator().pendingFactCount());
        assertStableZones();
    }

    @Test public void bulkDiscardPreservesSelectionAndRestoresHealth() {
        Card first=f.player.hand.get(0), second=f.player.hand.get(1);
        first.setHealth(5);
        first.damagable.restoreHealthToMax();
        int max=first.getHealth();
        first.loseHealth(1);
        Arraylist<Card> selected=new Arraylist<>(Arrays.asList(first,second));
        f.game.discardAll(f.player.getId(),selected);
        assertEquals(Arrays.asList(first,second),selected);
        assertEquals(max,first.getHealth());
        assertTrue(f.player.discardPile.containsAll(selected));
        com.visitor.game.events.EventFact rawEvent=f.game.liveEventCoordinator().pendingFactsView().get(f.game.liveEventCoordinator().pendingFactCount()-1);
        assertTrue(rawEvent instanceof com.visitor.game.events.TypedFacts.CardsDiscarded);
        com.visitor.game.events.TypedFacts.CardsDiscarded event=(com.visitor.game.events.TypedFacts.CardsDiscarded) rawEvent;
        assertEquals(f.player.getId(),event.playerId());
        java.util.List<java.util.UUID> expectedIds = new java.util.ArrayList<>();
        selected.forEach(c -> expectedIds.add(c.getId()));
        assertEquals(expectedIds,event.discardedCardIds());
        assertStableZones();
    }

    @Test public void repeatedRedrawPreservesZoneAndIdentityInvariants() {
        int total = f.player.deck.size() + f.player.hand.size();
        for (int i = 0; i < 3; i++) {
            int handSize = f.player.hand.size();
            f.player.redraw();
            assertEquals(handSize - 1, f.player.hand.size());
            assertEquals(total, f.player.deck.size() + f.player.hand.size());
            assertStableZones();
        }
    }

    @Test public void controllerTransferRechecksLethalAfterLosingAlliedHealthAura() {
        Card aura=f.play(new CinderMilitant(f.game,f.player.getId()) {
            @Override public int getContinuousHealthBonusFor(Card target) {
                return target == this ? 0 : 2;
            }
        },f.player);
        Card ally=f.play(new CinderMilitant(f.game,f.player.getId()),f.player);
        ally.loseHealth(2);
        assertEquals(1,ally.getHealth());
        f.game.possessTo(f.opponent.getId(),aura.getId(),Base.Zone.Play);
        assertTrue(f.player.discardPile.contains(ally));
        assertTrue(f.opponent.playArea.contains(aura));
        assertStableZones();
    }

    @Test public void transferredUnitLosesFormerControllersHealthAura() {
        Card aura=f.play(new CinderMilitant(f.game,f.player.getId()) {
            @Override public int getContinuousHealthBonusFor(Card target) {
                return target == this ? 0 : 2;
            }
        },f.player);
        Card ally=f.play(new CinderMilitant(f.game,f.player.getId()),f.player);
        ally.loseHealth(2);
        assertEquals(1,ally.getHealth());
        f.game.possessTo(f.opponent.getId(),ally.getId(),Base.Zone.Play);
        assertTrue(f.opponent.discardPile.contains(ally));
        assertTrue(f.player.playArea.contains(aura));
        assertStableZones();
    }

    @Test public void reentryBeforeDeferredCleanupPreservesNewRegistration() {
        Card card=f.play(new CinderMilitant(f.game,f.player.getId()),f.player);
        card.enterPlay();
        card.moveToZone(Base.Zone.Hand);
        card.moveToZone(Base.Zone.Play);
        card.enterPlay();
        f.game.flushFacts();
        assertTrue(f.game.liveEventCoordinator().observerBucketsView().get(f.player.getId()).contains(card));
        assertEquals(1,java.util.Collections.frequency(f.game.liveEventCoordinator().observerBucketsView().get(f.player.getId()),card));
        assertStableZones();
    }

    @Test public void reentryUnderDifferentControllerPreservesNewRegistration() {
        Card card=f.play(new CinderMilitant(f.game,f.player.getId()),f.player);
        card.enterPlay();
        card.moveToZone(Base.Zone.Hand);
        f.game.possessTo(f.opponent.getId(),card.getId(),Base.Zone.Hand);
        card.moveToZone(Base.Zone.Play);
        card.enterPlay();
        f.game.flushFacts();
        assertFalse(f.game.liveEventCoordinator().observerBucketsView().get(f.player.getId()).contains(card));
        assertTrue(f.game.liveEventCoordinator().observerBucketsView().get(f.opponent.getId()).contains(card));
        assertStableZones();
    }

    @Test public void possessionFromHandToPlayRegistersEnteringCard() {
        Card card=f.player.hand.get(0);
        f.game.possessTo(f.opponent.getId(),card.getId(),Base.Zone.Play);
        assertTrue(f.opponent.playArea.contains(card));
        assertTrue(f.game.liveEventCoordinator().observerBucketsView().get(f.opponent.getId()).contains(card));
        assertFalse(f.game.liveEventCoordinator().observerBucketsView().get(f.player.getId()).contains(card));
        assertStableZones();
    }

    @Test public void possessionFromDiscardToPlayRegistersEnteringCard() {
        Card card=f.player.hand.get(0);
        f.game.discard(f.player.getId(),card.getId());
        f.game.possessTo(f.player.getId(),card.getId(),Base.Zone.Play);
        assertTrue(f.player.playArea.contains(card));
        assertTrue(f.game.liveEventCoordinator().observerBucketsView().get(f.player.getId()).contains(card));
        assertStableZones();
    }

    @Test public void battlefieldControllerTransferMovesTriggerRegistration() {
        Card card=f.play(new CinderMilitant(f.game,f.player.getId()),f.player);
        card.enterPlay();
        f.game.possessTo(f.opponent.getId(),card.getId(),Base.Zone.Play);
        assertFalse(f.game.liveEventCoordinator().observerBucketsView().get(f.player.getId()).contains(card));
        assertTrue(f.game.liveEventCoordinator().observerBucketsView().get(f.opponent.getId()).contains(card));
        assertStableZones();
    }

    @Test public void battlefieldTransferToHandDeregistersAfterEventBatch() {
        Card card=f.play(new CinderMilitant(f.game,f.player.getId()),f.player);
        card.enterPlay();
        f.game.possessTo(f.opponent.getId(),card.getId(),Base.Zone.Hand);
        f.game.flushFacts();
        assertFalse(f.game.liveEventCoordinator().observerBucketsView().get(f.player.getId()).contains(card));
        assertFalse(f.game.liveEventCoordinator().observerBucketsView().get(f.opponent.getId()).contains(card));
        assertTrue(f.opponent.hand.contains(card));
        assertStableZones();
    }

    @Test public void gainControlRejectsInvalidDestinationBeforeExtraction() {
        Card card=f.player.hand.get(0);
        GameTestFixture.StateSnapshot before=f.snapshot();
        f.game.gainControlFromZone(f.player.getId(),Base.Zone.Hand,Base.Zone.Both_Play,card.getId());
        assertEquals(before,f.snapshot());
        assertStableZones();
    }

    @Test public void terminalZoneOperationsPreserveMembership() {
        Card hand=f.player.hand.get(0), deck=f.player.deck.get(0);
        Card battlefield=f.play(new CinderMilitant(f.game,f.player.getId()),f.player);
        Card stacked=new CinderMilitant(f.game,f.player.getId());
        f.game.addToStack(stacked);
        f.game.close();
        GameTestFixture.StateSnapshot before=f.snapshot();
        f.game.draw(f.player.getId(),1);
        f.game.draw(f.player.getId(),deck.getId());
        f.game.draw(f.player.getId(),new CinderMilitant(f.game,f.player.getId()));
        f.game.discard(f.player.getId(),hand.getId());
        f.game.cancel(stacked.getId());
        f.game.returnToHand(battlefield.getId());
        f.game.putToTopOfDeck(hand.getId());
        f.game.putToBottomOfDeck(hand.getId());
        assertEquals(before,f.snapshot());
        assertStableZones();
    }

    @Test public void nonpositiveDrawDoesNotMutateOrEndMatch() {
        f.player.deck.clear();
        GameTestFixture.StateSnapshot before=f.snapshot();
        assertTrue(f.game.draw(f.player.getId(),0).isEmpty());
        assertTrue(f.game.draw(f.player.getId(),-1).isEmpty());
        assertFalse(f.game.isEnded());
        assertEquals(before,f.snapshot());
    }

    @Test public void seededTerminalModelRejectsMixedTransfersForBothControllers() {
        java.util.Random random=new java.util.Random(906);
        Card first=f.player.hand.get(0), second=f.opponent.hand.get(0);
        java.util.List<Card> tracked=Arrays.asList(first,second);
        f.game.close();
        GameTestFixture.StateSnapshot baseline=f.snapshot();
        for (int step=0;step<150;step++) {
            Card selected=tracked.get(random.nextInt(2));
            Player destination=random.nextBoolean()?f.player:f.opponent;
            switch (random.nextInt(5)) {
                case 0: f.game.possessTo(destination.getId(),selected.getId(),Base.Zone.Hand); break;
                case 1: f.game.possessTo(destination.getId(),selected.getId(),Base.Zone.Deck); break;
                case 2: f.game.possessTo(destination.getId(),selected.getId(),Base.Zone.Discard_Pile); break;
                case 3: f.game.donate(selected.getId(),destination.getId(),Base.Zone.Hand); break;
                default: f.game.gainControlFromZone(destination.getId(),selected.zone,Base.Zone.Hand,selected.getId()); break;
            }
            assertEquals("terminal state changed at step "+step,baseline,f.snapshot());
            for (Card card : tracked) assertSame(card,f.game.getCard(card.getId()));
            assertStableZones();
        }
    }

    @Test public void seededMixedTransfersKeepIndependentReferenceModelForBothCards() {
        java.util.Random random=new java.util.Random(905);
        Card first=f.player.hand.get(0), second=f.opponent.hand.get(0);
        java.util.List<Card> tracked=Arrays.asList(first,second);
        java.util.Map<java.util.UUID,java.util.UUID> controllers=new java.util.HashMap<>();
        java.util.Map<java.util.UUID,Base.Zone> zones=new java.util.HashMap<>();
        for (Card card : tracked) {
            controllers.put(card.getId(),card.controller);
            zones.put(card.getId(),card.zone);
        }
        for (int step=0;step<150;step++) {
            Card selected=tracked.get(random.nextInt(2));
            Player destination=random.nextBoolean()?f.player:f.opponent;
            Base.Zone zone=Arrays.asList(Base.Zone.Hand,Base.Zone.Deck,Base.Zone.Discard_Pile)
                    .get(random.nextInt(3));
            boolean valid=random.nextInt(4)!=0;
            GameTestFixture.StateSnapshot before=f.snapshot();
            f.game.possessTo(destination.getId(),selected.getId(),valid?zone:Base.Zone.Both_Play);
            if (valid) {
                controllers.put(selected.getId(),destination.getId());
                zones.put(selected.getId(),zone);
            } else assertEquals("invalid transfer mutated step "+step,before,f.snapshot());
            for (Card card : tracked) {
                assertSame(card,f.game.getCard(card.getId()));
                assertEquals(controllers.get(card.getId()),card.controller);
                assertEquals(zones.get(card.getId()),card.zone);
            }
            assertStableZones();
        }
    }

    @Test public void seededValidAndInvalidTransfersPreserveAllLiveCardIdentities() {
        java.util.Random random=new java.util.Random(904);
        Card first=f.player.hand.get(0), second=f.opponent.hand.get(0);
        java.util.List<Card> tracked=Arrays.asList(first,second);
        for (int step=0;step<100;step++) {
            Card card=tracked.get(random.nextInt(tracked.size()));
            Player destination=random.nextBoolean()?f.player:f.opponent;
            Base.Zone zone=Arrays.asList(Base.Zone.Hand,Base.Zone.Deck,Base.Zone.Discard_Pile)
                    .get(random.nextInt(3));
            boolean valid=random.nextBoolean();
            GameTestFixture.StateSnapshot before=f.snapshot();
            if (valid) f.game.possessTo(destination.getId(),card.getId(),zone);
            else f.game.possessTo(destination.getId(),card.getId(),Base.Zone.Both_Play);
            if (!valid) assertEquals("invalid transfer mutated step "+step,before,f.snapshot());
            else {
                assertEquals(destination.getId(),card.controller);
                assertEquals(zone,card.zone);
            }
            for (Card trackedCard : tracked)
                assertSame(trackedCard,f.game.getCard(trackedCard.getId()));
            assertStableZones();
        }
    }

    @Test public void seededInvalidTransfersPreserveBothPlayersAndCardIdentity() {
        java.util.Random random=new java.util.Random(903);
        Card first=f.player.hand.get(0), second=f.opponent.hand.get(0);
        for (int step=0;step<100;step++) {
            GameTestFixture.StateSnapshot before=f.snapshot();
            Card selected=random.nextBoolean()?first:second;
            Player destination=random.nextBoolean()?f.player:f.opponent;
            switch (random.nextInt(4)) {
                case 0: f.game.possessTo(destination.getId(),selected.getId(),Base.Zone.Both_Play); break;
                case 1: f.game.possessTo(destination.getId(),java.util.UUID.randomUUID(),Base.Zone.Hand); break;
                case 2: f.game.donate(selected.getId(),java.util.UUID.randomUUID(),Base.Zone.Hand); break;
                default: f.game.gainControlFromZone(destination.getId(),Base.Zone.Hand,Base.Zone.Both_Play,selected.getId()); break;
            }
            assertEquals("rejected transfer changed state at step "+step,before,f.snapshot());
            assertSame(first,f.game.getCard(first.getId()));
            assertSame(second,f.game.getCard(second.getId()));
            assertStableZones();
        }
    }

    @Test public void seededTerminalZoneTransferModelRejectsAllMutations() {
        java.util.Random random=new java.util.Random(902);
        Card card=f.player.hand.get(0);
        java.util.UUID id=card.getId();
        f.game.close();
        GameTestFixture.StateSnapshot baseline=f.snapshot();
        for (int step=0;step<100;step++) {
            Player destination=random.nextBoolean()?f.player:f.opponent;
            switch (random.nextInt(5)) {
                case 0: f.game.possessTo(destination.getId(),id,Base.Zone.Hand); break;
                case 1: f.game.possessTo(destination.getId(),id,Base.Zone.Deck); break;
                case 2: f.game.possessTo(destination.getId(),id,Base.Zone.Discard_Pile); break;
                case 3: f.game.discard(f.player.getId(),id); break;
                default: f.game.draw(f.player.getId(),1); break;
            }
            assertEquals("terminal mutation at step "+step,baseline,f.snapshot());
            assertSame(card,f.game.getCard(id));
            assertStableZones();
        }
    }

    @Test public void seededZoneTransferModelPreservesIdentityAndMembership() {
        java.util.Random random=new java.util.Random(901);
        Card card=f.player.hand.get(0);
        java.util.UUID id=card.getId();
        Player expected=f.player;
        Base.Zone zone=Base.Zone.Hand;
        for (int step=0;step<100;step++) {
            Player next=random.nextBoolean()?f.player:f.opponent;
            Base.Zone destination=Arrays.asList(Base.Zone.Hand,Base.Zone.Deck,Base.Zone.Discard_Pile).get(random.nextInt(3));
            if (random.nextBoolean()) {
                f.game.possessTo(next.getId(),id,destination);
                expected=next;
                zone=destination;
            } else {
                GameTestFixture.StateSnapshot before=f.snapshot();
                f.game.possessTo(next.getId(),id,Base.Zone.Both_Play);
                assertEquals(before,f.snapshot());
            }
            assertEquals(expected.getId(),card.controller);
            assertEquals(zone,card.zone);
            assertSame(card,f.game.getCard(id));
            assertStableZones();
        }
    }

    @Test public void invalidTransfersPreserveSourceMembership() {
        Card card=f.player.hand.get(0);
        GameTestFixture.StateSnapshot before=f.snapshot();
        f.game.possessTo(f.opponent.getId(),card.getId(),Base.Zone.Both_Play);
        f.game.donate(card.getId(),java.util.UUID.randomUUID(),Base.Zone.Hand);
        f.game.possessTo(f.opponent.getId(),java.util.UUID.randomUUID(),Base.Zone.Hand);
        assertEquals(before,f.snapshot());
        assertStableZones();
    }

    @Test public void donationToDiscardRestoresHealthAndPreservesIdentity() {
        Card card=f.player.hand.get(0);
        int max=card.getHealth();
        card.loseHealth(1);
        f.game.donate(card.getId(),f.opponent.getId(),Base.Zone.Discard_Pile);
        assertEquals(max,card.getHealth());
        assertSame(card,f.game.getCard(card.getId()));
        assertTrue(f.opponent.discardPile.contains(card));
        assertStableZones();
    }

    @Test public void zoneMembershipHandlesMissingIdsAndPlayerTargets() {
        assertFalse(f.game.isIn(f.player.getId(),Base.Zone.Hand,java.util.UUID.randomUUID()));
        assertFalse(f.game.isIn(f.player.getId(),Base.Zone.Hand,null));
        assertTrue(f.game.isIn(f.player.getId(),Base.Zone.Players,f.player.getId()));
        assertTrue(f.game.isIn(f.player.getId(),Base.Zone.Hand,f.player.hand.get(0).getId()));
    }

    @Test public void possessionPreservesIdentityAndDestinationMembership() {
        Card card = f.player.hand.get(0);
        java.util.UUID id = card.getId();
        f.game.possessTo(f.opponent.getId(), id, Base.Zone.Hand);
        assertFalse(f.player.hand.contains(card));
        assertTrue(f.opponent.hand.contains(card));
        assertEquals(id, card.getId());
        assertStableZones();
    }

    @Test public void globalDamageHitsBattlefieldOnceAndLeavesOtherZonesAlone() {
        Card source=f.play(new CinderMilitant(f.game,f.player.getId()),f.player);
        Card other=f.play(new CinderMilitant(f.game,f.opponent.getId()),f.opponent);
        source.setHealth(10); other.setHealth(10);
        Card hand=f.player.hand.get(0);
        Card discard=new CinderMilitant(f.game,f.player.getId());
        discard.zone=Base.Zone.Discard_Pile; f.player.discardPile.add(discard);
        Card stacked=new CinderMilitant(f.game,f.player.getId());
        stacked.zone=Base.Zone.Stack; f.game.stack.add(stacked);
        f.game.dealDamageToAll(f.player.getId(),source.getId(),new Damage(2));
        assertEquals(8,source.getHealth()); assertEquals(8,other.getHealth());
        assertEquals(1,hand.getHealth()); assertEquals(1,discard.getHealth()); assertEquals(1,stacked.getHealth());
        assertEquals(28,f.player.damagable.getHealth()); assertEquals(28,f.opponent.damagable.getHealth());
    }

    @Test public void topAndBottomRoutesExtractFromHandAndUseCorrectEnd() {
        Card top=f.player.hand.get(0), bottom=f.player.hand.get(1);
        Card previousTop=f.player.deck.get(0), previousBottom=f.player.deck.get(f.player.deck.size()-1);
        f.game.putToTopOfDeck(top.getId());
        f.game.putToBottomOfDeck(bottom.getId());
        assertSame(top,f.player.deck.get(0));
        assertSame(previousTop,f.player.deck.get(1));
        assertSame(bottom,f.player.deck.get(f.player.deck.size()-1));
        assertSame(previousBottom,f.player.deck.get(f.player.deck.size()-2));
        assertFalse(f.player.hand.contains(top)); assertFalse(f.player.hand.contains(bottom));
        assertEquals(Base.Zone.Deck,top.zone); assertEquals(Base.Zone.Deck,bottom.zone);
    }

    @Test public void gameDeckRoutesAlsoWorkWhenDestinationIsEmpty() {
        f.player.deck.clear();
        Card a=f.player.hand.get(0), b=f.player.hand.get(1), c=f.player.hand.get(2);
        f.game.putToTopOfDeck(a.getId());
        f.game.putToBottomOfDeck(b.getId());
        f.game.putToBottomOfDeck(f.player.getId(),new Arraylist<>(f.game.extractCard(c.getId())));
        assertEquals(Arrays.asList(a,b,c),f.player.deck);
    }
    @Test public void selectedDeckDrawCommitsAuthoritativeMembershipAndZone() {
        Card selected=f.player.deck.get(0);
        int deckSize=f.player.deck.size(),handSize=f.player.hand.size();
        f.game.draw(f.player.getId(),selected.getId());
        assertEquals(deckSize-1,f.player.deck.size());
        assertEquals(handSize+1,f.player.hand.size());
        assertFalse(f.player.deck.contains(selected));
        assertTrue(f.player.hand.contains(selected));
        assertEquals(Base.Zone.Hand,selected.zone);
        assertStableZones();
    }

    @Test public void selectedDeckDrawRejectsForeignAndStaleIdentityWithoutMutation() {
        Card foreign=f.opponent.deck.get(0);
        Card selected=f.player.deck.get(0);
        GameTestFixture.StateSnapshot before=f.snapshot();
        f.game.draw(f.player.getId(),foreign.getId());
        f.game.draw(f.player.getId(),java.util.UUID.randomUUID());
        assertEquals(before,f.snapshot());
        assertTrue(f.player.deck.contains(selected));
        assertStableZones();
    }

    @Test public void selectedDeckDrawCannotRepeatCommittedTransfer() {
        Card selected=f.player.deck.get(0);
        f.game.draw(f.player.getId(),selected.getId());
        GameTestFixture.StateSnapshot after=f.snapshot();
        f.game.draw(f.player.getId(),selected.getId());
        assertEquals(after,f.snapshot());
        assertStableZones();
    }

    @Test public void countDrawTransfersOrderedCardsWithoutReorderingDeck() {
        int count=Math.min(2,f.player.deck.size());
        assertTrue(count>0);
        java.util.List<Card> chosen=new java.util.ArrayList<>(f.player.deck.subList(0,count));
        java.util.List<Card> remainder=new java.util.ArrayList<>(f.player.deck.subList(count,f.player.deck.size()));
        int handBefore=f.player.hand.size();
        Arraylist<java.util.UUID> ids=f.player.draw(count);
        assertEquals(count,ids.size());
        for(int i=0;i<count;i++) {
            assertEquals(chosen.get(i).getId(),ids.get(i));
            assertSame(chosen.get(i),f.player.hand.get(handBefore+i));
            assertEquals(Base.Zone.Hand,chosen.get(i).zone);
        }
        assertEquals(remainder,new java.util.ArrayList<>(f.player.deck));
        assertStableZones();
    }

    @Test public void invalidLaterDrawChildPreservesEarlierDeckCard() {
        assertTrue(f.player.deck.size()>1);
        Card first=f.player.deck.get(0),later=f.player.deck.get(1);
        Base.Zone previous=later.zone;
        later.zone=Base.Zone.Hand;
        java.util.List<Card> deckBefore=new java.util.ArrayList<>(f.player.deck);
        java.util.List<Card> handBefore=new java.util.ArrayList<>(f.player.hand);
        try {
            assertThrows(IllegalStateException.class,()->f.player.draw(2));
            assertEquals(deckBefore,new java.util.ArrayList<>(f.player.deck));
            assertEquals(handBefore,new java.util.ArrayList<>(f.player.hand));
            assertEquals(Base.Zone.Deck,first.zone);
        } finally {
            later.zone=previous;
        }
        assertStableZones();
    }

    @Test public void nonpositiveCountDrawPreservesLiveZones() {
        GameTestFixture.StateSnapshot before=f.snapshot();
        assertTrue(f.player.draw(0).isEmpty());
        assertTrue(f.player.draw(-3).isEmpty());
        assertEquals(before,f.snapshot());
        assertStableZones();
    }

    @Test public void generatedDrawRejectsCardStillOwnedByAnotherZone() {
        Card existing=f.player.deck.get(0);
        GameTestFixture.StateSnapshot before=f.snapshot();
        f.game.draw(f.player.getId(),existing);
        assertEquals(before,f.snapshot());
        assertStableZones();
    }

    @Test public void generatedDrawCommitsNewCardOnlyOnce() {
        Card generated=new CinderMilitant(f.game,f.player.getId());
        generated.zone=Base.Zone.None;
        int handBefore=f.player.hand.size();
        f.game.draw(f.player.getId(),generated);
        assertEquals(handBefore+1,f.player.hand.size());
        assertTrue(f.player.hand.contains(generated));
        assertEquals(Base.Zone.Hand,generated.zone);
        f.game.draw(f.player.getId(),generated);
        assertEquals(handBefore+1,f.player.hand.size());
        assertStableZones();
    }

    @Test public void productionDiscardRoutesNonHealthCardThroughOwnerTransaction() {
        // Fixture decks contain only health-bearing Stormtroopers. Convert one
        // fixture-owned card into the non-health branch explicitly.
        Card card=f.player.deck.get(0);
        card.damagable=null;
        f.player.deck.remove(card);
        card.zone=Base.Zone.Hand;
        f.player.hand.add(card);
        int handBefore=f.player.hand.size(),discardBefore=f.player.discardPile.size();
        f.game.executeAction(()->f.game.discard(f.player.getId(),card.getId())).join();
        assertEquals(handBefore-1,f.player.hand.size());
        assertEquals(discardBefore+1,f.player.discardPile.size());
        assertEquals(Base.Zone.Discard_Pile,card.zone);
        assertStableZones();
    }

}
