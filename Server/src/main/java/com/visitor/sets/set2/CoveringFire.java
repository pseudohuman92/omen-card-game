package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;

public final class CoveringFire extends Cantrip {
  public CoveringFire(Game game, UUID owner) {
    super(
        game,
        "Covering Fire",
        2,
        KnowledgeCost.of(RED, 1, YELLOW, 1),
        "Deal 2 damage to target enemy unit. Give target allied unit 1{S} until end of turn.\n"
            + "{R}{R}{Y}{Y} - Deal 3 damage instead.",
        owner);
    Targets.addEffect(this, Targets.enemyUnit("Choose an enemy unit."), id -> {
      Card unit = game.getCard(id);
      boolean upgraded = game.getKnowledgeCount(controller, RED) >= 2
          && game.getKnowledgeCount(controller, YELLOW) >= 2;
      if (unit != null && unit.zone == Base.Zone.Play) {
        game.dealDamage(getId(), id, upgraded ? 3 : 2);
      }
    });
    Targets.addEffect(this, Targets.allyUnit("Choose an allied unit."), id -> {
      Card unit = game.getCard(id);
      if (unit != null && unit.zone == Base.Zone.Play) {
        MulticolorEffects.grantShield(game, controller, unit.getId(), 1, true);
      }
    });
  }
}
