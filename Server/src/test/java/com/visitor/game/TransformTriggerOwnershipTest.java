package com.visitor.game;

import com.visitor.card.containers.EventChecker;
import com.visitor.card.properties.Triggering;
import com.visitor.game.parts.Game;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

public class TransformTriggerOwnershipTest {
    @Test public void intrinsicSwapPreservesExternalAndTurnScopedCheckers() {
        Game game = new Game();
        Stormtrooper card = new Stormtrooper(game, java.util.UUID.randomUUID());
        Triggering triggering = new Triggering(game, card);
        AtomicInteger oldIntrinsic = new AtomicInteger(), newIntrinsic = new AtomicInteger();
        AtomicInteger external = new AtomicInteger(), temporary = new AtomicInteger();
        triggering.addEventChecker(EventChecker.of(game, card, Event.EventType.Transform, e -> true,
                e -> oldIntrinsic.incrementAndGet()));
        triggering.addExternallyGrantedEventChecker(EventChecker.of(game, card, Event.EventType.Transform,
                e -> true, e -> external.incrementAndGet()));
        triggering.addEventCheckerUntilTurnEnd(EventChecker.of(game, card, Event.EventType.Transform,
                e -> true, e -> temporary.incrementAndGet()));
        Event event = Event.transform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        triggering.checkEvent(event);
        triggering.replaceIntrinsicEventCheckers(Arrays.asList(EventChecker.of(game, card,
                Event.EventType.Transform, e -> true, e -> newIntrinsic.incrementAndGet())));
        triggering.checkEvent(event);
        assertEquals(1, oldIntrinsic.get());
        assertEquals(1, newIntrinsic.get());
        assertEquals(2, external.get());
        assertEquals(2, temporary.get());
        assertThrows(IllegalArgumentException.class,
                () -> triggering.replaceIntrinsicEventCheckers(Collections.singletonList(null)));
        triggering.checkEvent(event);
        assertEquals(2, newIntrinsic.get());
        assertEquals(3, external.get());
    }
}
