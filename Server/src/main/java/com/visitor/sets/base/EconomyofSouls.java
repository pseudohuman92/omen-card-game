package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Every allied unit sacrifice grants temporary essence; no implicit frequency cap. */
public final class EconomyofSouls extends Asset {
    public EconomyofSouls(Game game, UUID owner) {
        super(game, "Economy of Souls", 2, new CounterMap<>(PURPLE, 2),
                "Whenever you sacrifice an allied unit, gain {1} this turn.", owner);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice,
                event -> zone == Base.Zone.Play && event.data.get(0) instanceof Card
                        && ((Card) event.data.get(0)).hasType(Card.CardType.Unit)
                        && controller.equals(((Card) event.data.get(0)).controller),
                event -> game.addEnergy(controller, 1, true)));
    }
}
