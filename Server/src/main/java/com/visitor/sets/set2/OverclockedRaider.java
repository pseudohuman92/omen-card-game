package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class OverclockedRaider extends Unit {
  public OverclockedRaider(Game game, UUID owner) {
    super(
        game,
        "Overclocked Raider",
        3,
        KnowledgeCost.of(BLUE, 1, RED, 1),
        "Whenever this unit attacks, if you have at least {B}{B}, it gains +2{A}/+0{H} until end of turn.",
        3,
        2,
        0,
        owner,
        Blitz);
    subtypes.add(Human);
    subtypes.add(Raider);
    TriggerDsl.onSelfAttack(this, fact -> {
      if (game.getKnowledgeCount(controller, BLUE) >= 2) {
        addAttackAndHealth(2, 0, true);
      }
    });
  }
}
