package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.properties.Targetable;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class CoordinatedBarrage extends Cantrip {
  public CoordinatedBarrage(Game game, UUID owner) {
    super(
        game,
        "Coordinated Barrage",
        3,
        cost(RED, 2, YELLOW, 1),
        "Deal damage to target enemy unit equal to the number of allied units in play that attacked this turn.\n"
            + "Each attacking allied unit gains 1{S} until end of turn.",
        owner);
    playable.addTargetSingleUnit(
        Base.Zone.Both_Play,
        Predicates.isEnemyUnit(controller),
        id -> {
          int attackedCount =
              game.getAllFrom(
                      controller,
                      Base.Zone.Play,
                      t -> t instanceof Card && Predicates.isAllyUnit(controller).test(t) && ((Card) t).attackedThisTurn())
                  .size();
          Card enemy = game.getCard(id);
          if (enemy != null && enemy.zone == Base.Zone.Play && attackedCount > 0) {
            game.dealDamage(getId(), id, attackedCount);
          }
          for (Targetable targetable :
              game.getAllFrom(
                  controller,
                  Base.Zone.Play,
                  t -> t instanceof Card && Predicates.isAllyUnit(controller).test(t) && ((Card) t).isAttacking())) {
            Card attacker = (Card) targetable;
            if (attacker.zone == Base.Zone.Play) {
              com.visitor.sets.MulticolorEffects.grantShield(game, controller, attacker.getId(), 1, true);
            }
          }
        },
        "Choose an enemy unit.",
        false);
  }
}
