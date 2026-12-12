package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.card.containers.Damage;
import java.util.UUID;

public final class FeralAssault extends Cantrip {
  private UUID ally;
  private UUID enemy;

  public FeralAssault(Game game, UUID owner) {
    super(
        game,
        "Feral Assault",
        3,
        KnowledgeCost.of(GREEN, 2, RED, 1),
        "Target allied unit deals damage equal to its Attack to target enemy unit.\n"
            + "{G}{G}{R}{R} - Give the allied unit +1{A}/+1{H} if the enemy unit dies from this damage.",
        owner);
    playable.addPlay(withCost -> {
      ally = null;
      enemy = null;
    });
    Targets.addEffect(this, Targets.allyUnit("Choose an allied unit."), id -> ally = id);
    Targets.addEffect(this, Targets.enemyUnit("Choose an enemy unit."), id -> enemy = id);
    playable.addResolveEffect(() -> {
      Card alliedUnit = game.getCard(ally);
      Card enemyUnit = game.getCard(enemy);
      if (alliedUnit == null
          || alliedUnit.zone != Base.Zone.Play
          || enemyUnit == null
          || enemyUnit.zone != Base.Zone.Play) return;
      game.dealDamage(ally, enemy, new Damage(alliedUnit.getAttack(), true, false));
      if (game.getKnowledgeCount(controller, GREEN) >= 2
          && game.getKnowledgeCount(controller, RED) >= 2
          && alliedUnit.zone == Base.Zone.Play
          && enemyUnit.zone == Base.Zone.Discard_Pile) {
        alliedUnit.addAttackAndHealth(1, 1, false);
      }
    });
  }
}
