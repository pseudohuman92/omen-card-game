package com.visitor.sets.base;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class CarrionMutator extends Unit {
  public CarrionMutator(Game game, UUID owner) {
    super(
        game,
        "Carrion Mutator",
        2,
        cost(GREEN, 1, PURPLE, 1),
        "When this unit enters play, you may purge a unit card from your discard pile. If you do, give " +
                "this unit +1{A}/+1{H}.",
        2,
        2,
        0,
        owner);
    subtypes.add(Mutant);
    subtypes.add(Scavenger);
    playable.addAfterResolveEffect(
        () -> {
          if (purgeOptionalUnit(game, this, "You may purge a unit from your discard pile."))
            addAttackAndHealth(1, 1, false);
        });
  }
}
