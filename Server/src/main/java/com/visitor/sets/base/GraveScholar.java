package com.visitor.sets.base;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;

public final class GraveScholar extends Unit {
  public GraveScholar(Game game, UUID owner) {
    super(
        game,
        "Grave Scholar",
        2,
        cost(BLUE, 1, PURPLE, 1),
        "When this unit enters play, you may purge a unit card from your discard pile. If you do,"
            + " gain {B}.",
        1,
        3,
        0,
        owner);
    subtypes.add(Human);
    subtypes.add(Scholar);
    playable.addAfterResolveEffect(
        () -> {
          if (purgeOptionalUnit(game, this, "You may purge a unit from your discard pile."))
            game.addKnowledge(controller, new CounterMap<>(BLUE, 1));
        });
  }
}
