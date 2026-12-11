package com.visitor.server;

import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Game;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Shared recording endpoint stubs and interactive prompt test cards for server/game tests,
 * deduplicating Capture/PromptSpell inner classes across server and draft suites.
 */
public final class TestEndpoints {
    private TestEndpoints() {}

    public static final class RecordingGameEndpoint implements GameEndpointInterface {
        public final List<ServerGameMessage> messages = new CopyOnWriteArrayList<>();
        public final BlockingQueue<ServerGameMessage> prompts = new LinkedBlockingQueue<>();
        public final CountDownLatch updateLatch = new CountDownLatch(1);
        public final CountDownLatch promptLatch = new CountDownLatch(1);

        @Override
        public void send(ServerGameMessage.Builder builder, UUID target) {
            ServerGameMessage message = builder.build();
            messages.add(message);
            if (message.hasUpdateGameStateP() || message.hasApplyGameStateDeltaP()) {
                updateLatch.countDown();
            }
            if (message.hasSelectXValue() || message.hasSelectFrom() || message.hasOrderCards()) {
                prompts.add(message);
                promptLatch.countDown();
            }
        }

        @Override
        public void close() {}

        @Override
        public void resendLastMessage(UUID target) {}
    }

    public static final class RecordingDraftEndpoint extends DraftEndpoint {
        public volatile ServerGameMessage latest;
        public final List<ServerGameMessage> messages = new CopyOnWriteArrayList<>();

        @Override
        public void send(ServerGameMessage.Builder builder) {
            ServerGameMessage msg = builder.build();
            latest = msg;
            messages.add(msg);
        }
    }

    public static final class PromptSpell extends Cantrip {
        public PromptSpell(Game game, UUID owner, AtomicInteger selected) {
            super(game, "Decision", 0, null, "", owner);
            playable.addResolveEffect(() -> selected.set(game.selectX(owner, 3)));
        }
    }
}
