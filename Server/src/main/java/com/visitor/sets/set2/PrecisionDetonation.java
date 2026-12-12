package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class PrecisionDetonation extends Cantrip {
  public PrecisionDetonation(Game game, UUID owner) {
    super(
        game,
        "Precision Detonation",
        2,
        KnowledgeCost.of(BLUE, 1, RED, 1),
        "Deal 2 damage to target enemy unit.\n"
            + "{B}{B}{R}{R} - Deal 4 damage instead. If that damage kills the unit, draw a card.",
        owner);
    Targets.addEffect(this, Targets.enemyUnit("Choose an enemy unit."), id -> {
      Card target = game.getCard(id);
      if (target == null || target.zone != Base.Zone.Play) return;
      boolean upgraded = game.getKnowledgeCount(controller, BLUE) >= 2
          && game.getKnowledgeCount(controller, RED) >= 2;
      game.dealDamage(getId(), id, upgraded ? 4 : 2);
      if (upgraded && target.zone == Base.Zone.Discard_Pile) game.draw(controller, 1);
    });
  }
}
