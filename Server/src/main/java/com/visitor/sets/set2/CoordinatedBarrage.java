package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Queries;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;

public final class CoordinatedBarrage extends Cantrip {
  public CoordinatedBarrage(Game game, UUID owner) {
    super(
        game,
        "Coordinated Barrage",
        3,
        KnowledgeCost.of(RED, 2, YELLOW, 1),
        "Deal damage to target enemy unit equal to the number of allied units in play that attacked this turn.\n"
            + "Each attacking allied unit gains 1{S} until end of turn.",
        owner);
    Targets.addEffect(this, Targets.enemyUnit("Choose an enemy unit."), id -> {
      int attackedCount = (int) Queries.allyUnits(game, this).stream()
          .filter(Card::attackedThisTurn)
          .count();
      Card enemy = game.getCard(id);
      if (enemy != null && enemy.zone == Base.Zone.Play && attackedCount > 0) {
        game.dealDamage(getId(), id, attackedCount);
      }
      for (Card attacker : Queries.allyUnits(game, this)) {
        if (attacker.isAttacking() && attacker.zone == Base.Zone.Play) {
          MulticolorEffects.grantShield(game, controller, attacker.getId(), 1, true);
        }
      }
    });
  }
}
