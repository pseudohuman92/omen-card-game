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

public final class PredictiveShielding extends Asset {
  public PredictiveShielding(Game game, UUID owner) {
    super(
        game,
        "Predictive Shielding",
        3,
        cost(BLUE, 1, YELLOW, 1),
        "Whenever you gain knowledge, give target allied unit 1{S} until end of turn.",
        owner);
    triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,
        event -> zone == Base.Zone.Play && controller.equals(event.data.get(0)),
        event -> {
          Card unit = chooseAlly(game, this, false, "Choose an allied unit to gain Shield 1.");
          if (unit != null) com.visitor.sets.MulticolorEffects.grantShield(game, controller, unit.getId(), 1, true);
        }));
  }
}
