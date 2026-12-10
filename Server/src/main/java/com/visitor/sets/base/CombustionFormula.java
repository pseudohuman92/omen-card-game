package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class CombustionFormula extends Cantrip {
  public CombustionFormula(Game game, UUID owner) {
    super(
        game,
        "Precision Detonation",
        2,
        cost(BLUE, 1, RED, 1),
        "Deal 2 damage to target enemy unit.\n"
            + "{B}{B}{R}{R} - Deal 4 damage instead. If that damage kills the unit, draw a card.",
        owner);
    playable.addTargetSingleUnit(
        Base.Zone.Both_Play,
        Predicates.isEnemyUnit(controller),
        id -> {
          Card target = game.getCard(id);
          if (target == null || target.zone != Base.Zone.Play) return;
          boolean upgraded = game.getKnowledgeCount(controller, BLUE) >= 2
              && game.getKnowledgeCount(controller, RED) >= 2;
          game.dealDamage(getId(), id, upgraded ? 4 : 2);
          if (upgraded && target.zone == Base.Zone.Discard_Pile) game.draw(controller, 1);
        },
        "Choose an enemy unit.",
        false);
  }
}
