package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class BarricadeMutant extends Unit {
  public BarricadeMutant(Game game, UUID owner) {
    super(
        game,
        "Barricade Mutant",
        2,
        KnowledgeCost.of(GREEN, 1, RED, 1),
        "When this unit enters play, if you attacked with a unit this turn, give it +1{A}/+1{H}.",
        2,
        2,
        0,
        owner,
        Blitz);
    subtypes.add(Mutant);
    subtypes.add(Raider);
    TriggerDsl.onSelfEnterPlay(this, () -> {
      if (zone == Base.Zone.Play && game.hasAttackedThisTurn(controller)) {
        addAttackAndHealth(1, 1, false);
      }
    }).asLifecycle();
  }
}
