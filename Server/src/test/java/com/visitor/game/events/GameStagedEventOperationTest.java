package com.visitor.game.events;

import com.visitor.game.parts.Game;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import static org.junit.Assert.*;

/** Real match worker, isolated typed-value operation only. */
public class GameStagedEventOperationTest {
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
}
