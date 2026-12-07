package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Generated-only Transform destination. */
public final class PactAscendant extends Unit {
    public PactAscendant(Game game, UUID owner) {
        super(game, "Exalted Pactkeeper", 3, new CounterMap<>(PURPLE, 2), "Whenever you incur Debt, Forecast 2. Gain 2{H}.", 4, 5, 0, owner);
        subtypes.add(CardSubtype.Demon);
        subtypes.add(CardSubtype.Occultist);
        addIntrinsicKeyword(Keyword.Drain, false);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Debt_Incurred,
                event -> zone == Base.Zone.Play && controller.equals(event.data.get(0)),
                event -> {
                    game.forecast(controller, 2);
                    game.gainHealth(controller, 2);
                }));

    }
}
