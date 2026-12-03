package com.visitor.sets.base;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class CorpseGrafter extends Unit {
  public CorpseGrafter(Game game, UUID owner) {
    super(
        game,
        "Corpse Grafter",
        3,
        cost(GREEN, 1, PURPLE, 1),
        "The first time each turn another allied unit dies, give this unit +1{A}/+1{H}.",
        2,
        3,
        0,
        owner);
    subtypes.add(Mutant);
    subtypes.add(Scavenger);
    oncePerTurn(
        game,
        this,
        triggering,
        Event.EventType.Death,
        event -> alliedDeath(this, (Card) event.data.get(0)),
        event -> {
          addAttackAndHealth(1, 1, false);
        });
  }
}
