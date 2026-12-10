package com.visitor.sets.base;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
public final class SoulBroker extends Unit {
    public SoulBroker(Game game, UUID owner) {
        super(game, "Soul Broker", 2, new CounterMap<>(PURPLE, 1),
                "When this unit enters play, draw a card and lose 2{H}.", 3, 3, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Occultist);
        addIntrinsicPrintedKeyword(Keyword.Debt, 3);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> zone == Base.Zone.Play && event.data.get(0) == this,
                event -> {
                    game.draw(controller, 1);
                    game.loseHealth(controller, 2);
                }));
    }
}
