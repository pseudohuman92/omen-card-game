package com.visitor.sets.base;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;

public final class NeurogeneticCultivator extends Unit {
  public NeurogeneticCultivator(Game game, UUID owner) {
    super(
        game,
        "Neurogenetic Cultivator",
        3,
        cost(BLUE, 1, GREEN, 2),
        "When this unit enters play, gain {B}.\n" +
                "{B}{B}{G}{G} - Give another allied unit +1{A}/+1{H}.",
        2,
        3,
        0,
        owner);
    subtypes.add(Mutant);
    subtypes.add(Scientist);
    triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
        event -> zone == Base.Zone.Play && event.data.get(0) == this,
        event -> {
          boolean upgraded = game.getKnowledgeCount(controller, BLUE) >= 2
              && game.getKnowledgeCount(controller, GREEN) >= 2;
          game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId());
          if (!upgraded) return;
          Card unit = chooseAlly(game, this, true, "Choose another allied unit to grow.");
          if (unit != null) unit.addAttackAndHealth(1, 1, false);
        }));
  }
}
