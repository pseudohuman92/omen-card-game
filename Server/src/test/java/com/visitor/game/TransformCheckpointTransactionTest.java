package com.visitor.game;

import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.UUID;
import static org.junit.Assert.*;

public class TransformCheckpointTransactionTest {
    @Test public void transactionOrdersFormAttachmentsEventAndLethalCheck() {
        Game game = new Game();
        Stormtrooper card = new Stormtrooper(game, UUID.randomUUID());
        card.zone = Base.Zone.Play;
        PendingTransform request = new PendingTransform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        ArrayList<String> order = new ArrayList<>();
        TransformCheckpointTransaction transaction = new TransformCheckpointTransaction(game,
                live -> { assertSame(card, live); order.add("form-and-intrinsic"); },
                live -> { assertSame(card, live); order.add("attachments"); },
                event -> {
                    assertEquals(Event.EventType.Transform, event.type);
                    assertSame(card, event.getTransformedCard());
                    assertEquals("base.PredictiveDrone", card.getTransformProgress().transformedDestination());
                    order.add("transform-event");
                }, () -> order.add("lethal"));
        transaction.execute(request);
        assertEquals(Arrays.asList("form-and-intrinsic", "attachments", "transform-event", "lethal"), order);
        assertEquals(card.getId(), request.cardId());
        assertEquals("base.PredictiveDrone", card.getTransformProgress().transformedDestination());
    }

    @Test public void transactionRejectsCardThatLeftPlayBeforeCheckpoint() {
        Game game = new Game();
        Stormtrooper card = new Stormtrooper(game, UUID.randomUUID());
        PendingTransform request = new PendingTransform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        TransformCheckpointTransaction transaction = new TransformCheckpointTransaction(game,
                live -> fail("Must not replace form"), live -> fail("Must not reconcile attachments"),
                event -> fail("Must not emit Transform"), () -> fail("Must not run lethal checkpoint"));
        assertThrows(IllegalStateException.class, () -> transaction.execute(request));
        assertFalse(card.getTransformProgress().isTransformed());
    }

    @Test public void transactionRejectsStageThatMovesCardOutOfPlay() {
        Game game = new Game();
        Stormtrooper card = new Stormtrooper(game, UUID.randomUUID());
        card.zone = Base.Zone.Play;
        PendingTransform request = new PendingTransform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        TransformCheckpointTransaction transaction = new TransformCheckpointTransaction(game,
                live -> live.zone = Base.Zone.Hand, live -> fail("Attachment stage must not run"),
                event -> fail("Event must not emit"), () -> fail("Lethal check must not run"));
        assertThrows(IllegalStateException.class, () -> transaction.execute(request));
        assertFalse(card.getTransformProgress().isTransformed());
    }
}
