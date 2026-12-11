package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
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
        TypedFacts.CardDied.class,
        event -> alliedDeath(this, event),
        event -> {
          game.draw(controller, 1);
        });
  }
}
