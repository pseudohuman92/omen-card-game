package com.visitor.game.parts;

import com.visitor.game.events.EventFact;
import com.visitor.game.events.TestFacts;

import org.junit.Test;
import static org.junit.Assert.*;

/** Real Game match-owner regression for deferred fact publication. */
public class GameBufferedEventPublicationTest {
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
}
