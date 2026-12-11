package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.game.events.EventFact;
import com.visitor.game.events.TypedFacts;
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
        Card[] replacement = new Card[1];
        TransformCheckpointTransaction transaction = new TransformCheckpointTransaction(game,
                live -> { assertNotSame(card, live); assertEquals(card.getId(), live.getId()); replacement[0] = live; order.add("form-and-intrinsic"); },
                live -> { assertSame(replacement[0], live); order.add("attachments"); },
                fact -> {
                    assertTrue(fact instanceof TypedFacts.CardTransformed);
                    TypedFacts.CardTransformed tf = (TypedFacts.CardTransformed) fact;
                    assertEquals(replacement[0].getId(), tf.cardId());
                    assertEquals("base.PredictiveDrone", replacement[0].getTransformProgress().transformedDestination());
                    order.add("transform-event");
                }, () -> order.add("lethal"));
        transaction.execute(request);
        assertEquals(Arrays.asList("form-and-intrinsic", "attachments", "transform-event", "lethal"), order);
        assertEquals(card.getId(), request.cardId());
        assertEquals("base.PredictiveDrone", card.getTransformProgress().transformedDestination());
        assertNotSame(card, replacement[0]);
        assertEquals(card.getId(), replacement[0].getId());
        assertSame(replacement[0], card.getTransforming().activeForm());
    }

    @Test public void transactionRejectsCardThatLeftPlayBeforeCheckpoint() {
        Game game = new Game();
        Stormtrooper card = new Stormtrooper(game, UUID.randomUUID());
        PendingTransform request = new PendingTransform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        TransformCheckpointTransaction transaction = new TransformCheckpointTransaction(game,
                (java.util.function.Consumer<Card>) live -> fail("Must not replace form"),
                (java.util.function.Consumer<Card>) live -> fail("Must not reconcile attachments"),
                (java.util.function.Consumer<EventFact>) fact -> fail("Must not emit Transform"),
                (Runnable) () -> fail("Must not run lethal checkpoint"));
        assertThrows(IllegalStateException.class, () -> transaction.execute(request));
        assertFalse(card.getTransformProgress().isTransformed());
    }

    @Test public void transactionRejectsStageThatMovesCardOutOfPlay() {
        Game game = new Game();
        Stormtrooper card = new Stormtrooper(game, UUID.randomUUID());
        card.zone = Base.Zone.Play;
        PendingTransform request = new PendingTransform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        TransformCheckpointTransaction transaction = new TransformCheckpointTransaction(game,
                (java.util.function.Consumer<Card>) live -> { live.zone = Base.Zone.Hand; },
                (java.util.function.Consumer<Card>) live -> fail("Attachment stage must not run"),
                (java.util.function.Consumer<EventFact>) fact -> fail("Event must not emit"),
                (Runnable) () -> fail("Lethal check must not run"));
        assertThrows(IllegalStateException.class, () -> transaction.execute(request));
        assertFalse(card.getTransformProgress().isTransformed());
    }
}
