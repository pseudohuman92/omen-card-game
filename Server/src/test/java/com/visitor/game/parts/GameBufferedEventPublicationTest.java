package com.visitor.game.parts;

import com.visitor.game.Event;
import org.junit.Test;
import static org.junit.Assert.*;

/** Real Game match-owner regression for deferred legacy event publication. */
public class GameBufferedEventPublicationTest {
    @Test public void abortDoesNotLeakQueuedEvents() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            f.game.executeAction(()->{
                int before=f.game.eventQueue.size();
                f.game.beginBufferedEventPublication();
                f.game.addEvent(Event.turnStart(f.player.getId()),false);
                assertEquals(before,f.game.eventQueue.size());
                assertThrows(IllegalStateException.class,f.game::processEvents);
                f.game.abortBufferedEventPublication();
                assertEquals(before,f.game.eventQueue.size());
            }).join();
        }
    }

    @Test public void commitPublishesOrderedEventsAtLegacyQueueBoundary() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            f.game.executeAction(()->{
                int before=f.game.eventQueue.size();
                Event first=Event.turnStart(f.player.getId());
                Event second=Event.turnEnd(f.player.getId());
                f.game.beginBufferedEventPublication();
                f.game.addEvent(first,false);
                f.game.addEvent(second,false);
                assertEquals(before,f.game.eventQueue.size());
                f.game.commitBufferedEventPublication();
                assertEquals(before+2,f.game.eventQueue.size());
                assertSame(first,f.game.eventQueue.get(before));
                assertSame(second,f.game.eventQueue.get(before+1));
            }).join();
        }
    }

    @Test public void nestedPublicationRejectedAndAbortedBufferCanRestart() throws Exception {
        try(GameTestFixture f=new GameTestFixture()) {
            f.game.executeAction(()->{
                f.game.beginBufferedEventPublication();
                assertThrows(IllegalStateException.class,f.game::beginBufferedEventPublication);
                f.game.abortBufferedEventPublication();
                f.game.beginBufferedEventPublication();
                f.game.commitBufferedEventPublication();
            }).join();
        }
    }
}
