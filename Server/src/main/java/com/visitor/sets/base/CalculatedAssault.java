package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class CalculatedAssault extends Cantrip {
  public CalculatedAssault(Game game, UUID owner) {
    super(
        game,
        "Ballistic Analysis",
        3,
        cost(BLUE, 1, RED, 2),
        "Deal 2 damage to target enemy unit.\n"
            + "{B}{B}{R}{R} - Deal 4 damage instead.\n"
            + "Draw a card.",
        owner);
    playable.addTargetSingleUnit(
        Base.Zone.Both_Play,
        Predicates.isEnemyUnit(controller),
        id -> {
          Card unit = game.getCard(id);
          boolean upgraded = game.getKnowledgeCount(controller, BLUE) >= 2
              && game.getKnowledgeCount(controller, RED) >= 2;
          if (unit != null && unit.zone == Base.Zone.Play)
            game.dealDamage(getId(), id, upgraded ? 4 : 2);
        },
        "Choose an enemy unit.",
        false);
    playable.addResolveEffect(() -> game.draw(controller, 1));
  }
}
