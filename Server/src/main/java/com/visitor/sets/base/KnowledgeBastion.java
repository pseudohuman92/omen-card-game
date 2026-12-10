package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class KnowledgeBastion extends Asset {
  public KnowledgeBastion(Game game, UUID owner) {
    super(
        game,
        "Predictive Defense Grid",
        4,
        cost(BLUE, 2, YELLOW, 2),
        "Whenever you Forecast, give target allied unit 2{S} until end of turn.",
        owner);
    triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Forecast_Completed,
        event -> zone == Base.Zone.Play && controller.equals(event.data.get(0))
            && (Integer) event.data.get(1) > 0,
        event -> {
          Card unit = chooseAlly(game, this, false, "Choose an allied unit to gain Shield 2.");
          if (unit != null) com.visitor.sets.MulticolorEffects.grantShield(game, controller, unit.getId(), 2, true);
        }));
  }
}
