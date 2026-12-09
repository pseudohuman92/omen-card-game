package com.visitor.game.events;

import com.visitor.game.parts.Game;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import org.junit.Test;
import static org.junit.Assert.*;

/** Live Game pre-state adapter, not a live transaction publisher. */
public class GameLiveCardPreStateTest {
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
}
