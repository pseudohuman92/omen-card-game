package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class CoveringFire extends Cantrip {
  public CoveringFire(Game game, UUID owner) {
    super(
        game,
        "Covering Fire",
        2,
        cost(RED, 1, YELLOW, 1),
        "Deal 2 damage to target enemy unit. Give target allied unit 1{S} until end of turn.\n" +
                "{R}{R}{Y}{Y} - Deal 3 damage instead.",
        owner);
    playable.addTargetSingleUnit(
        Base.Zone.Both_Play,
        Predicates.isEnemyUnit(controller),
        id -> {
          Card unit = game.getCard(id);
          boolean upgraded = game.getKnowledgeCount(controller, RED) >= 2
              && game.getKnowledgeCount(controller, YELLOW) >= 2;
          if (unit != null && unit.zone == Base.Zone.Play)
            game.dealDamage(getId(), id, upgraded ? 3 : 2);
        },
        "Choose an enemy unit.",
        false);
    playable.addTargetSingleUnit(
        Base.Zone.Play,
        Predicates.isAllyUnit(controller),
        id -> {
          Card unit = game.getCard(id);
          if (unit != null && unit.zone == Base.Zone.Play) com.visitor.sets.MulticolorEffects.grantShield(game, controller, unit.getId(), 1, true);
        },
        "Choose an allied unit.",
        false);
  }
}
