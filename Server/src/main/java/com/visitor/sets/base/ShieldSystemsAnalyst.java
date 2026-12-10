package com.visitor.sets.base;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;

public final class ShieldSystemsAnalyst extends Unit {
  public ShieldSystemsAnalyst(Game game, UUID owner) {
    super(
        game,
        "Shield Systems Analyst",
        2,
        cost(BLUE, 1, YELLOW, 1),
        "When this unit enters play, gain {B}.",
        1,
        3,
        1,
        owner);
    subtypes.add(Human);
    subtypes.add(Engineer);
    triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
        event -> zone == Base.Zone.Play && event.data.get(0) == this,
        event -> game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId())));
  }
}
