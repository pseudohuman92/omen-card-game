package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class SanctuaryofRemains extends Asset {
  public SanctuaryofRemains(Game game, UUID owner) {
    super(
        game,
        "Sanctuary of Remains",
        4,
        cost(PURPLE, 2, YELLOW, 2),
        "The first time each turn another allied unit dies, give target allied unit 2{S} until end of " +
                "turn. Gain 1{H}.",
        owner);
    oncePerTurn(
        game,
        this,
        triggering,
        Event.EventType.Death,
        event -> alliedDeath(this, (Card) event.data.get(0)),
        event -> {
          Card unit = chooseAlly(game, this, false, "Choose an allied unit to gain Shield 2.");
          if (unit != null) unit.addShield(2, true);
          game.gainHealth(controller, 1);
        });
  }
}
