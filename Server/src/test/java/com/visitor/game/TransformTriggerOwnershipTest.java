package com.visitor.game;

import com.visitor.game.events.EventFact;
import com.visitor.game.events.TestFacts;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;
import com.visitor.game.parts.Base;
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
        card.zone = Base.Zone.Play;
        card.resetIntrinsicObservers();
        AtomicInteger oldIntrinsic = new AtomicInteger(), newIntrinsic = new AtomicInteger();
        AtomicInteger external = new AtomicInteger(), temporary = new AtomicInteger();
        card.addObserver(TypedObserver.on(card, TypedFacts.CardTransformed.class, e -> true,
                e -> oldIntrinsic.incrementAndGet()));
        card.addExternallyGrantedObserver(TypedObserver.on(card, TypedFacts.CardTransformed.class,
                e -> true, e -> external.incrementAndGet()));
        card.watchUntilTurnEnd(TypedObserver.on(card, TypedFacts.CardTransformed.class,
                e -> true, e -> temporary.incrementAndGet()));
        EventFact event = TestFacts.transform(card, "base.ExperimentalDrone", "base.PredictiveDrone");
        card.dispatchFact(event);
        card.replaceIntrinsicObservers(Arrays.asList(TypedObserver.on(card,
                TypedFacts.CardTransformed.class, e -> true, e -> newIntrinsic.incrementAndGet())));
        card.dispatchFact(event);
        assertEquals(1, oldIntrinsic.get());
        assertEquals(1, newIntrinsic.get());
        assertEquals(2, external.get());
        assertEquals(2, temporary.get());
        assertThrows(IllegalArgumentException.class,
                () -> card.replaceIntrinsicObservers(Collections.singletonList(null)));
        card.dispatchFact(event);
        assertEquals(2, newIntrinsic.get());
        assertEquals(3, external.get());
    }
}
