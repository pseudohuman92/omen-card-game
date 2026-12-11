package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class KnowledgeBastion extends Asset {
  public KnowledgeBastion(Game game, UUID owner) {
    super(
        game,
        "Containment Telemetry Grid",
        4,
        cost(BLUE, 2, YELLOW, 2),
        "Whenever you Forecast, give target allied unit 2{S} until end of turn.",
        owner);
    addObserver(TypedObserver.on(this, TypedFacts.ForecastCompleted.class, event -> zone == Base.Zone.Play && controller.equals(event.playerId())
            && event.inspectedCount() > 0, event -> {
          Card unit = chooseAlly(game, this, false, "Choose an allied unit to gain Shield 2.");
          if (unit != null) com.visitor.sets.MulticolorEffects.grantShield(game, controller, unit.getId(), 2, true);
        }));
  }
}
