package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

public class TransformFormDefinitionTest {
    @Test public void definitionInstallsAbilitiesAndHandlersBoundToLiveCardAndRetainsExternalGrants() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Stormtrooper live = fixture.play(new Stormtrooper(fixture.game, fixture.player.getId()), fixture.player);
            ActivatedAbility external = new ActivatedAbility(fixture.game, live, 0, "external");
            live.activatableForTransform().addExternallyGrantedAbility(external);
            ActivatedAbility evolved = new ActivatedAbility(fixture.game, live, 0, "evolved");
            AtomicInteger triggered = new AtomicInteger();
            EventChecker handler = EventChecker.of(fixture.game, live, Event.EventType.Transform,
                    event -> true, event -> triggered.incrementAndGet());
            TransformFormDefinition definition = new TransformFormDefinition(live, Arrays.asList(evolved),
                    Collections.singletonList(handler));
            definition.applyTo(live);
            assertSame(evolved, live.activatableForTransform().getActivatableAbility(evolved.id));
            assertSame(external, live.activatableForTransform().getActivatableAbility(external.id));
            assertSame(live, evolved.ownerCard());
            live.triggeringForTransform().checkEvent(Event.transform(live,
                    "base.ExperimentalDrone", "base.PredictiveDrone"));
            assertEquals(1, triggered.get());
        }
    }
}
