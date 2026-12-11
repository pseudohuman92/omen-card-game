package com.visitor.game.events;

import com.visitor.game.parts.Game;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;

import static org.junit.Assert.*;

/** Consolidated Game event staging, live-card pre-state, staged operation, and selected-draw safety suite. */
public class GameEventStagingSuiteTest {

    // --- Consolidated from GameSelectedDrawSafetyTest ---

    @Test public void missingPlayerAndCardAreNoOps() {
        try (Game game=new Game()) {
            game.executeAction(() -> {
                game.draw(null, UUID.randomUUID());
                game.draw(UUID.randomUUID(), (UUID) null);
                game.draw(UUID.randomUUID(), UUID.randomUUID());
                assertFalse(game.isEnded());
            }).join();
        }
    }

    // --- Consolidated from GameLiveCardPreStateTest ---

    @Test public void ownerCapturesEmptyLiveContainersWithoutMutatingIsolatedRoot() {
        try(Game game=new Game()) {
            game.executeAction(()->{
                assertTrue(game.snapshotLiveCardPreState().cards().isEmpty());
                assertTrue(game.cardStagingSnapshot().cards().isEmpty());
            }).join();
        }
    }
    @Test public void outsideMatchWorkerCannotCaptureLivePreState() {
        try(Game game=new Game()) {
            assertThrows(IllegalStateException.class,game::snapshotLiveCardPreState);
        }
    }
    @Test public void snapshotsAreDetachedImmutableValues() {
        try(Game game=new Game()) {
            game.executeAction(()->{
                StagedCardState.Snapshot first=game.snapshotLiveCardPreState();
                assertThrows(UnsupportedOperationException.class,()->first.cards().put(
                        UUID.randomUUID(),new StagedCardState.CardValue(UUID.randomUUID(),"Play",1)));
                assertTrue(game.snapshotLiveCardPreState().cards().isEmpty());
            }).join();
        }
    }

    // --- Consolidated from GameStagedEventOperationTest ---

    @Test public void sequentialChildrenPublishTogether() {
        try (Game game=new Game()) {
            UUID first=UUID.randomUUID(),second=UUID.randomUUID();
            game.executeStagedEvent(tx -> {
                tx.put(first,1);
                assertTrue(game.eventStagingSnapshot().values().isEmpty());
                tx.put(second,2);
                assertTrue(game.eventStagingSnapshot().values().isEmpty());
            }, snapshot -> assertEquals(2,snapshot.values().size())).join();
            assertEquals(Integer.valueOf(1),game.eventStagingSnapshot().values().get(first));
            assertEquals(Integer.valueOf(2),game.eventStagingSnapshot().values().get(second));
        }
    }
    @Test public void laterChildFailureAbortsEntireOperation() {
        try (Game game=new Game()) {
            UUID id=UUID.randomUUID();
            assertThrows(CompletionException.class,()->game.executeStagedEvent(tx -> {
                tx.put(id,1);
                throw new IllegalArgumentException("later child");
            },s -> {}).join());
            assertTrue(game.eventStagingSnapshot().values().isEmpty());
        }
    }
    @Test public void failedValidationPreservesOriginalRoot() {
        try (Game game=new Game()) {
            UUID id=UUID.randomUUID();
            assertThrows(CompletionException.class,()->game.executeStagedEvent(tx -> tx.put(id,5),
                    s -> {throw new IllegalArgumentException("invalid");}).join());
            assertTrue(game.eventStagingSnapshot().values().isEmpty());
        }
    }
    @Test public void duplicateConcurrentActionsSerialize() {
        try (Game game=new Game()) {
            UUID id=UUID.randomUUID();
            java.util.concurrent.CompletableFuture<Void> first=game.executeStagedEvent(tx -> tx.put(id,1),s -> {});
            java.util.concurrent.CompletableFuture<Void> second=game.executeStagedEvent(tx -> tx.put(id,2),s -> {});
            first.join();second.join();
            assertEquals(Integer.valueOf(2),game.eventStagingSnapshot().values().get(id));
        }
    }
    @Test public void invalidStageCannotRunValidator() {
        try (Game game=new Game()) {
            AtomicInteger called=new AtomicInteger();
            assertThrows(CompletionException.class,()->game.executeStagedEvent(tx -> {
                throw new IllegalStateException("failed stage");
            },s -> called.incrementAndGet()).join());
            assertEquals(0,called.get());
        }
    }
    @Test public void successfulOperationValidatesOnce() {
        try (Game game=new Game()) {
            AtomicInteger called=new AtomicInteger();
            game.executeStagedEvent(tx -> tx.put(UUID.randomUUID(),4),
                    s -> called.incrementAndGet()).join();
            assertEquals(1,called.get());
        }
    }
    @Test public void invalidInputsRejectedBeforeQueueing() {
        try (Game game=new Game()) {
            assertThrows(NullPointerException.class,()->game.executeStagedEvent(null,s -> {}));
            assertThrows(NullPointerException.class,()->game.executeStagedEvent(tx -> {},null));
        }
    }

    // --- Consolidated from GameEventStagingTest ---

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
