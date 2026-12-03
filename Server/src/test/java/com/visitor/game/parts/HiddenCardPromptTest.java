package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.properties.Targetable;
import com.visitor.helpers.Arraylist;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types;
import org.junit.Test;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

public class HiddenCardPromptTest {
    @Test public void hiddenChoicesAndRevealsCarryCardDetails() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card first = f.player.deck.get(0);
            Card second = f.player.deck.get(1);
            Card invalid = f.player.deck.get(2);
            Arraylist<Targetable> candidates = new Arraylist<>();
            candidates.add(first, second, invalid);
            AtomicReference<Arraylist<UUID>> chosen = new AtomicReference<>();
            CompletableFuture<Void> pending = f.game.executeAction(() -> chosen.set(
                    f.game.selectFromList(f.player.getId(), candidates,
                            candidate -> candidate != invalid, 1, 2, "Choose a card.")));

            ServerGameMessage prompt = null;
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
            while (System.nanoTime() < deadline) {
                prompt = f.game.getLastMessage(f.player.getId());
                if (prompt != null && prompt.hasSelectFrom()) break;
                Thread.sleep(10);
            }
            assertNotNull(prompt);
            assertTrue(prompt.hasSelectFrom());
            assertEquals(Types.SelectFromType.LIST, prompt.getSelectFrom().getTargets().getTargetingZone());
            assertEquals(3, prompt.getSelectFrom().getCandidatesCount());
            assertEquals(first.getId().toString(), prompt.getSelectFrom().getCandidates(0).getId());
            assertEquals("Choose a card.", prompt.getSelectFrom().getMessageP());
            assertFalse(prompt.getSelectFrom().getTargets().getPossibleTargetsList().contains(invalid.getId().toString()));

            assertTrue(f.game.acceptResponse(f.player.getId(), ClientGameMessages.ClientGameMessage.newBuilder()
                    .setSelectFromResponse(ClientGameMessages.SelectFromResponse.newBuilder()
                            .setMessageType(Types.SelectFromType.LIST)
                            .addSelected(second.getId().toString())).build()));
            pending.get(3, TimeUnit.SECONDS);
            assertEquals(second.getId(), chosen.get().get(0));

            f.game.executeAction(() -> f.game.revealCards(new Arraylist<>(second), "Revealed card.")).get(3, TimeUnit.SECONDS);
            for (UUID playerId : new UUID[]{f.player.getId(), f.opponent.getId()}) {
                ServerGameMessage reveal = f.game.getLastMessage(playerId);
                assertTrue(reveal.hasRevealCards());
                assertEquals(second.getId().toString(), reveal.getRevealCards().getCards(0).getId());
                assertEquals("Revealed card.", reveal.getRevealCards().getMessageP());
            }
        }
    }
}
