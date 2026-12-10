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

public final class SynapticSymbiote extends Unit {
  public SynapticSymbiote(Game game, UUID owner) {
    super(
        game,
        "Synaptic Symbiote",
        2,
        cost(BLUE, 1, GREEN, 1),
        "When this unit enters play, gain {B}.\n"
            + "Whenever you gain knowledge, give this unit +1{A}/+1{H}.",
        1,
        2,
        0,
        owner);
    subtypes.add(Mutant);
    subtypes.add(Researcher);
    triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,
        event -> zone == Base.Zone.Play && controller.equals(event.data.get(0)),
        event -> addAttackAndHealth(1, 1, false)));
    triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
        event -> zone == Base.Zone.Play && event.data.get(0) == this,
        event -> game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId())));
  }
}
