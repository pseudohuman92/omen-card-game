package com.visitor.game;

import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import java.util.UUID;
import static org.junit.Assert.*;

public class PendingTransformQueueTest {
    @Test public void queueIsFifoAndDeduplicatesByCardIdentity() {
        Stormtrooper first = new Stormtrooper(new com.visitor.game.parts.Game(), UUID.randomUUID());
        Stormtrooper second = new Stormtrooper(new com.visitor.game.parts.Game(), UUID.randomUUID());
        PendingTransform one = new PendingTransform(first, "base.ExperimentalDrone", "base.PredictiveDrone");
        PendingTransform two = new PendingTransform(second, "base.ExperimentalDrone", "base.PredictiveDrone");
        PendingTransformQueue queue = new PendingTransformQueue();
        assertTrue(queue.enqueue(one));
        assertFalse(queue.enqueue(one));
        assertTrue(queue.enqueue(two));
        assertEquals(2, queue.size());
        assertSame(one, queue.peek());
        assertSame(one, queue.poll());
        assertSame(two, queue.peek());
        assertTrue(queue.remove(second.getId()));
        assertFalse(queue.remove(second.getId()));
        assertTrue(queue.isEmpty());
        assertNull(queue.poll());
    }

    @Test public void checkpointRetainsFailedHeadAndAcknowledgesOnlySuccessfulTransition() {
        Stormtrooper first = new Stormtrooper(new com.visitor.game.parts.Game(), UUID.randomUUID());
        Stormtrooper second = new Stormtrooper(new com.visitor.game.parts.Game(), UUID.randomUUID());
        PendingTransform one = new PendingTransform(first, "base.ExperimentalDrone", "base.PredictiveDrone");
        PendingTransform two = new PendingTransform(second, "base.ExperimentalDrone", "base.PredictiveDrone");
        PendingTransformQueue queue = new PendingTransformQueue();
        queue.enqueue(one);
        queue.enqueue(two);
        assertThrows(IllegalStateException.class, () -> queue.processNextAtCheckpoint(request -> {
            assertSame(one, request);
            assertThrows(IllegalStateException.class, queue::poll);
            assertThrows(IllegalStateException.class, () -> queue.remove(first.getId()));
            throw new IllegalStateException("Transition incomplete");
        }));
        assertEquals(2, queue.size());
        assertSame(one, queue.peek());
        assertThrows(IllegalStateException.class, () -> queue.processNextAtCheckpoint(request -> {
            assertSame(one, request);
            // Returning normally without committing a form must not acknowledge the queue.
        }));
        assertEquals(2, queue.size());
        assertSame(one, queue.peek());
        assertTrue(queue.processNextAtCheckpoint(request -> {
            assertSame(one, request);
            first.getTransformProgress().markTransformedFrom(request.sourceId());
        }));
        assertSame(two, queue.peek());
        assertTrue(first.getTransformProgress().isTransformed());
        assertTrue(queue.processNextAtCheckpoint(request -> {
            assertSame(two, request);
            second.getTransformProgress().markTransformedFrom(request.sourceId());
        }));
        assertTrue(queue.isEmpty());
        assertFalse(queue.processNextAtCheckpoint(request -> fail("No pending request")));
    }

    @Test public void queueRejectsStaleRequestBeforeEnqueue() {
        Stormtrooper card = new Stormtrooper(new com.visitor.game.parts.Game(), UUID.randomUUID());
        PendingTransform request = new PendingTransform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        card.getTransformProgress().markTransformedFrom("base.ExperimentalDrone");
        PendingTransformQueue queue = new PendingTransformQueue();
        assertThrows(IllegalStateException.class, () -> queue.enqueue(request));
        assertTrue(queue.isEmpty());
    }
}
