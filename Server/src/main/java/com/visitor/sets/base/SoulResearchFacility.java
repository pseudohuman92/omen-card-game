package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class SoulResearchFacility extends Asset {
  public SoulResearchFacility(Game game, UUID owner) {
    super(
        game,
        "Thanatology Laboratory",
        4,
        cost(BLUE, 2, PURPLE, 2),
        "The first time each turn another allied unit dies, draw a card.",
        owner);
    oncePerTurn(
        game,
        this,
        triggering,
        Event.EventType.Death,
        event -> alliedDeath(this, (Card) event.data.get(0)),
        event -> {
          game.draw(controller, 1);
        });
  }
}
