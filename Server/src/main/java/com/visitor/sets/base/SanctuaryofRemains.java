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

public final class SanctuaryofRemains extends Asset {
  public SanctuaryofRemains(Game game, UUID owner) {
    super(
        game,
        "Reliquary of the Fallen",
        4,
        cost(PURPLE, 2, YELLOW, 2),
        "Whenever another allied unit dies, give target allied unit 2{S} until end of turn. Gain 1{H}.",
        owner);
    triggering.addEventChecker(
        EventChecker.of(
            game,
            this,
            Event.EventType.Death,
            event -> zone == Base.Zone.Play && alliedDeath(this, (Card) event.data.get(0)),
            event -> {
              Card unit = chooseAlly(game, this, false, "Choose an allied unit to gain Shield 2.");
              if (unit != null) com.visitor.sets.MulticolorEffects.grantShield(game, controller, unit.getId(), 2, true);
              game.gainHealth(controller, 1);
            }));
  }
}
