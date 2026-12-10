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
import static com.visitor.protocol.Types.Knowledge.BLUE;

/** Generated-only Transform destination. */
public final class RealityShaper extends Unit {
    public RealityShaper(Game game, UUID owner) {
        super(game, "Reality Shaper", 4, new CounterMap<>(BLUE, 2), "When this unit enters play, gain {B}. Forecast 1.\nThe first time each turn you play another card with Insight, draw a card.", 4, 5, 0, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Architect);
        addIntrinsicPrintedKeyword(Keyword.Insight, 1);
        addIntrinsicKeyword(Keyword.Evasive, false);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> zone == Base.Zone.Play && event.data.get(0) instanceof Card && ((Card) event.data.get(0)).getId().equals(getId()),
                event -> {
                    game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId());
                    game.forecast(controller, 1);
                }));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Play_Card,
                event -> zone == Base.Zone.Play
                        && lastOncePerTurnTriggerGlobalTurn != game.currentGlobalTurn()
                        && event.data.get(0) instanceof Card
                        && ((Card) event.data.get(0)).controller.equals(controller)
                        && !((Card) event.data.get(0)).getId().equals(getId())
                        && ((Card) event.data.get(0)).hasKeyword(Keyword.Insight),
                event -> {
                    lastOncePerTurnTriggerGlobalTurn = game.currentGlobalTurn();
                    game.draw(controller, 1);
                }));
    }
}
