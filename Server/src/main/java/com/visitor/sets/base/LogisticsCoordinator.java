package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** Mobilize entry and allied readying triggers with independent Command 3 aura. */
public final class LogisticsCoordinator extends Unit {
    public LogisticsCoordinator(Game game, UUID owner) {
        super(game, "Logistics Coordinator", 3, new CounterMap<>(YELLOW, 2),
                "Whenever another allied unit is readied by Mobilize, give it 1{S} until end of turn.\n" +
                "Command 3: Other allied units gain +0{A}/+1{H}.", 2, 3, 1, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Officer);
        addKeyword(Card.Keyword.Command, false);
        addKeyword(Card.Keyword.Mobilize, 1, false);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> zone == Base.Zone.Play && event.data.get(0) == this,
                event -> game.mobilize(controller, getId(), 1)));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Mobilized,
                event -> zone == Base.Zone.Play && event.data.size() >= 2
                        && event.data.get(1) instanceof Card && event.data.get(1) != this
                        && controller.equals(((Card) event.data.get(1)).controller),
                event -> ((Card) event.data.get(1)).addShield(1, true)));
    }

    @Override public int getContinuousHealthBonusFor(Card target) {
        if (zone != Base.Zone.Play || target == this || target.zone != Base.Zone.Play
                || !controller.equals(target.controller) || !target.hasType(Card.CardType.Unit)) return 0;
        return game.getAllFrom(controller, Base.Zone.Play, candidate -> candidate instanceof Card
                && candidate != this && ((Card) candidate).hasType(Card.CardType.Unit)
                && !((Card) candidate).isDepleted()).size() >= 3 ? 1 : 0;
    }
}
