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

public final class GraveScholar extends Unit {
  public GraveScholar(Game game, UUID owner) {
    super(
        game,
        "Grave Scholar",
        2,
        cost(BLUE, 1, PURPLE, 1),
        "When this unit enters play, you may purge a unit card from your discard pile. If you do,"
            + " gain {B}.",
        1,
        3,
        0,
        owner);
    subtypes.add(Human);
    subtypes.add(Scholar);
    triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
        event -> zone == Base.Zone.Play && event.data.get(0) == this,
        event -> {
          if (purgeOptionalUnit(game, this, "You may purge a unit from your discard pile."))
            game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId());
        }));
  }
}
