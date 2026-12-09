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
}
