package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.sets.token.UnitToken;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.Collector;
import static com.visitor.card.Card.CardSubtype.Demon;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

public final class InfernalAccountant extends Unit {
    public InfernalAccountant(Game game, UUID owner) {
        super(game, "Infernal Accountant", 3, new CounterMap<>(PURPLE, 2),
                "Whenever you incur Debt, create a Bat.\n"
                        + "Whenever you repay Debt, give each allied Bat +1{A}/+1{H}.",
                2, 3, owner);
        subtypes.add(Demon);
        subtypes.add(Collector);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Debt_Incurred,
                event -> zone == Base.Zone.Play && controller.equals(event.data.get(0)),
                event -> UnitToken.Bat_1_1(game, controller).resolve()));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Debt_Repaid,
                event -> zone == Base.Zone.Play && controller.equals(event.data.get(0)),
                event -> game.getAllFrom(controller, Base.Zone.Play,
                        target -> Predicates.isAllyUnit(controller).test(target)
                                && ((Card) target).hasSubtype(Card.CardSubtype.Bat))
                        .forEach(bat -> ((Card) bat).addAttackAndHealth(1, 1, false))));
    }
}
