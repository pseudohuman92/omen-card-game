package com.visitor.game.parts;

import com.visitor.card.Card;
import java.util.Arrays;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

/** Real match-worker checks for the authoritative Deck-to-Hand batch boundary. */
public class GameInactiveZoneTransactionTest {
    @Test public void transfersRealCardsTogetherOnOwnerWorker() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0),second=f.player.deck.get(1);
            int before=f.player.hand.size();
            f.game.executeAction(()->f.game.transferDeckCardsAtomically(
                    f.player.getId(),Arrays.asList(first.getId(),second.getId()))).join();
            assertEquals(before+2,f.player.hand.size());
            assertFalse(f.player.deck.contains(first));
            assertFalse(f.player.deck.contains(second));
            assertEquals(Base.Zone.Hand,first.zone);
            assertEquals(Base.Zone.Hand,second.zone);
        }
    }
    @Test public void invalidLaterChildLeavesEarlierRealCardUnchanged() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            java.util.List<Card> before=new java.util.ArrayList<>(f.player.deck);
            int handBefore=f.player.hand.size();
            assertThrows(java.util.concurrent.CompletionException.class,()->f.game.executeAction(
                    ()->f.game.transferDeckCardsAtomically(f.player.getId(),
                            Arrays.asList(first.getId(),UUID.randomUUID()))).join());
            assertEquals(before,new java.util.ArrayList<>(f.player.deck));
            assertEquals(handBefore,f.player.hand.size());
            assertEquals(Base.Zone.Deck,first.zone);
        }
    }
    @Test public void rejectsDuplicateIdsAndNonOwnerExecution() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0);
            assertThrows(IllegalStateException.class,()->f.game.transferDeckCardsAtomically(
                    f.player.getId(),java.util.Collections.singletonList(first.getId())));
            assertThrows(java.util.concurrent.CompletionException.class,()->f.game.executeAction(
                    ()->f.game.transferDeckCardsAtomically(f.player.getId(),
                            Arrays.asList(first.getId(),first.getId()))).join());
            assertTrue(f.player.deck.contains(first));
        }
    }
    @Test public void productionCountDrawRoutesThroughOwnerBatch() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0),second=f.player.deck.get(1);
            int handBefore=f.player.hand.size();
            f.game.executeAction(()->{
                com.visitor.helpers.Arraylist<UUID> ids=f.game.draw(f.player.getId(),2);
                assertEquals(Arrays.asList(first.getId(),second.getId()),ids);
            }).join();
            assertEquals(handBefore+2,f.player.hand.size());
            assertEquals(Base.Zone.Hand,first.zone);
            assertEquals(Base.Zone.Hand,second.zone);
        }
    }

    @Test public void productionCountDrawInvalidLaterCardDoesNotMoveEarlier() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0),second=f.player.deck.get(1);
            Base.Zone original=second.zone;
            second.zone=Base.Zone.Hand;
            java.util.List<Card> deckBefore=new java.util.ArrayList<>(f.player.deck);
            int handBefore=f.player.hand.size();
            try {
                assertThrows(java.util.concurrent.CompletionException.class,()->f.game.executeAction(
                        ()->f.game.draw(f.player.getId(),2)).join());
                assertEquals(deckBefore,new java.util.ArrayList<>(f.player.deck));
                assertEquals(handBefore,f.player.hand.size());
                assertEquals(Base.Zone.Deck,first.zone);
            } finally {second.zone=original;}
        }
    }

    @Test public void committedFactsAppearOnlyAfterSuccessfulAuthoritativeBatch() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0),second=f.player.deck.get(1);
            f.game.executeAction(()->{
                assertTrue(f.game.committedDrawFacts().isEmpty());
                assertThrows(IllegalArgumentException.class,()->f.game.transferDeckCardsAtomically(
                        f.player.getId(),Arrays.asList(first.getId(),UUID.randomUUID())));
                assertTrue(f.game.committedDrawFacts().isEmpty());
                f.game.transferDeckCardsAtomically(f.player.getId(),
                        Arrays.asList(first.getId(),second.getId()));
                java.util.List<com.visitor.game.events.EventFact> facts=f.game.committedDrawFacts();
                assertEquals(2,facts.size());
                assertEquals(0,facts.get(0).sequence());
                assertEquals(1,facts.get(1).sequence());
                assertEquals(first.getId(),((com.visitor.game.events.TypedFacts.CardDrawn)facts.get(0)).cardId());
                assertEquals(second.getId(),((com.visitor.game.events.TypedFacts.CardDrawn)facts.get(1)).cardId());
            }).join();
        }
    }

    @Test public void coordinatorFrameIsInvisibleUntilCompleteBatchCommits() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            Card first=f.player.deck.get(0),second=f.player.deck.get(1);
            f.game.executeAction(()->{
                assertThrows(IllegalArgumentException.class,()->f.game.transferDeckCardsAtomically(
                        f.player.getId(),Arrays.asList(first.getId(),UUID.randomUUID())));
                assertTrue(f.game.committedDrawFrames().isEmpty());
                f.game.transferDeckCardsAtomically(f.player.getId(),
                        Arrays.asList(first.getId(),second.getId()));
                java.util.List<com.visitor.game.events.EventCoordinator.ActionFrame> frames =
                        f.game.committedDrawFrames();
                assertEquals(1,frames.size());
                assertTrue(frames.get(0).isClosed());
                assertEquals(2,frames.get(0).outcomes().size());
                assertEquals(2,frames.get(0).facts().size());
                assertEquals(first.getId(),((com.visitor.game.events.TypedFacts.CardDrawn)
                        frames.get(0).facts().get(0)).cardId());
                assertEquals(second.getId(),((com.visitor.game.events.TypedFacts.CardDrawn)
                        frames.get(0).facts().get(1)).cardId());
            }).join();
        }
    }

}
