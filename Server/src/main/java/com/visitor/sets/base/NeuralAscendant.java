package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;

/** Generated-only concrete Transform destination. */
public final class NeuralAscendant extends Unit {
    public NeuralAscendant(Game game, UUID owner) {
        super(game, "Neural Ascendant", 3, new CounterMap<>(BLUE, 2), "The first time each turn you gain {B}, draw a card.\nWhenever you gain knowledge, give this unit +2{A}/+2{H} until end of turn.", 3, 5, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Analyst);

        java.util.concurrent.atomic.AtomicBoolean blueDrawn = new java.util.concurrent.atomic.AtomicBoolean(false);
        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, () -> blueDrawn.set(false)));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,
                event -> event.data.get(0).equals(controller) && event.getGainedKnowledge(BLUE) > 0,
                event -> { if (!blueDrawn.getAndSet(true)) game.draw(controller, 1); }));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,
                event -> event.data.get(0).equals(controller),
                event -> addAttackAndHealth(2, 2, true)));
    }
}
