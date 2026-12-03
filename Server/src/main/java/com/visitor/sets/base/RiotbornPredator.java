package com.visitor.sets.base;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class RiotbornPredator extends Unit {
  public RiotbornPredator(Game game, UUID owner) {
    super(
        game,
        "Riotborn Predator",
        3,
        cost(GREEN, 1, RED, 2),
        "When this unit enters play, if you attacked with a unit this turn, give it +1{A}/+1{H}.",
        3,
        2,
        0,
        owner,
        Blitz);
    subtypes.add(Mutant);
    subtypes.add(Berserker);
    playable.addAfterResolveEffect(
        () -> {
          if (game.hasAttackedThisTurn(controller)) addAttackAndHealth(1, 1, false);
        });
  }
}
