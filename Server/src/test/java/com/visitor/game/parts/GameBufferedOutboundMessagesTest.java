package com.visitor.game.parts;

import com.visitor.protocol.ServerGameMessages;
import org.junit.Test;
import static org.junit.Assert.*;

/** Real Game match-owner tests for reconnect-visible outward buffering. */
public class GameBufferedOutboundMessagesTest {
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
