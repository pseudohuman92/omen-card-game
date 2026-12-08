package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Generated-only concrete Transform destination. */
public final class SoulPainter extends Unit {
    public SoulPainter(Game game, UUID owner) {
        super(game, "Soul Sculptor", 2, new CounterMap<>(PURPLE, 1), "Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.\nWhenever you sacrifice an allied unit, Forecast 1.", 2, 3, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Necromancer);

        triggering.addEventChecker(EventChecker.deathChecker(game, this, dead -> {
            if (dead.hasType(CardType.Unit)) {
                game.loseHealth(game.getOpponentId(controller), 1);
                game.gainHealth(controller, 1);
            }
        }));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice,
                event -> event.data.get(0) instanceof com.visitor.card.Card
                        && ((com.visitor.card.Card) event.data.get(0)).hasType(CardType.Unit)
                        && ((com.visitor.card.Card) event.data.get(0)).controller.equals(controller),
                event -> game.forecast(controller, 1)));
    }
}
