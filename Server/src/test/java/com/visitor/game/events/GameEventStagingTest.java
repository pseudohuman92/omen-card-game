package com.visitor.game.events;

import com.visitor.game.parts.Game;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import static org.junit.Assert.*;

/** Real Game and MatchExecutor ownership; no legacy gameplay mutation routing. */
public class GameEventStagingTest {
    @Test public void ownerWorkerPublishesOnlyAfterValidation() {
        try (Game game=new Game()) {
            UUID id=UUID.randomUUID();
            game.executeAction(() -> {
                StagedMatchTransaction tx=game.beginEventStaging();
                tx.put(id,7);
                assertTrue(game.eventStagingSnapshot().values().isEmpty());
                game.publishEventStaging(tx,s -> assertEquals(Integer.valueOf(7),s.values().get(id)));
                assertEquals(Integer.valueOf(7),game.eventStagingSnapshot().values().get(id));
            }).join();
        }
    }
    @Test public void laterChildValidationFailurePreservesRoot() {
        try (Game game=new Game()) {
            UUID a=UUID.randomUUID(),b=UUID.randomUUID();
            game.executeAction(() -> {
                StagedMatchTransaction tx=game.beginEventStaging();
                tx.put(a,1);tx.put(b,2);
                assertThrows(IllegalArgumentException.class,()->game.publishEventStaging(tx,s -> {
                    throw new IllegalArgumentException("later child invalid");
                }));
                assertTrue(game.eventStagingSnapshot().values().isEmpty());
            }).join();
        }
    }
    @Test public void duplicatePublicationIsRejected() {
        try (Game game=new Game()) {
            UUID id=UUID.randomUUID();
            game.executeAction(() -> {
                StagedMatchTransaction tx=game.beginEventStaging();
                tx.put(id,4);
                game.publishEventStaging(tx,s -> {});
                assertThrows(IllegalStateException.class,()->game.publishEventStaging(tx,s -> {}));
                assertEquals(Integer.valueOf(4),game.eventStagingSnapshot().values().get(id));
            }).join();
        }
    }
    @Test public void staleConcurrentStageCannotOverwriteCommittedRoot() {
        try (Game game=new Game()) {
            UUID id=UUID.randomUUID();
            game.executeAction(() -> {
                StagedMatchTransaction first=game.beginEventStaging();
                StagedMatchTransaction stale=game.beginEventStaging();
                first.put(id,5);stale.put(id,9);
                game.publishEventStaging(first,s -> {});
                assertThrows(IllegalStateException.class,()->game.publishEventStaging(stale,s -> {}));
                assertEquals(Integer.valueOf(5),game.eventStagingSnapshot().values().get(id));
            }).join();
        }
    }
    @Test public void abortLeavesGameOwnedRootUntouched() {
        try (Game game=new Game()) {
            UUID id=UUID.randomUUID();
            game.executeAction(() -> {
                StagedMatchTransaction tx=game.beginEventStaging();
                tx.put(id,3);tx.bufferFact("unpublished");
                tx.abort();
                assertTrue(game.eventStagingSnapshot().values().isEmpty());
            }).join();
        }
    }
    @Test public void stagingRequiresRealMatchOwner() {
        try (Game game=new Game()) {
            assertThrows(IllegalStateException.class,game::beginEventStaging);
            assertThrows(IllegalStateException.class,()->game.publishEventStaging(null,s -> {}));
        }
    }
    @Test public void snapshotsRemainImmutableAcrossCommits() {
        try (Game game=new Game()) {
            UUID id=UUID.randomUUID();
            StagedMatchTransaction.Snapshot original=game.eventStagingSnapshot();
            game.executeAction(() -> {
                StagedMatchTransaction tx=game.beginEventStaging();
                tx.put(id,8);
                game.publishEventStaging(tx,s -> {});
            }).join();
            assertTrue(original.values().isEmpty());
            assertEquals(Integer.valueOf(8),game.eventStagingSnapshot().values().get(id));
            assertThrows(UnsupportedOperationException.class,()->game.eventStagingSnapshot().values().clear());
        }
    }
    @Test public void distinctMatchesDoNotShareStagedRoots() {
        try (Game first=new Game();Game second=new Game()) {
            UUID id=UUID.randomUUID();
            first.executeAction(() -> {
                StagedMatchTransaction tx=first.beginEventStaging();
                tx.put(id,11);first.publishEventStaging(tx,s -> {});
            }).join();
            assertEquals(Integer.valueOf(11),first.eventStagingSnapshot().values().get(id));
            assertTrue(second.eventStagingSnapshot().values().isEmpty());
        }
    }
}
