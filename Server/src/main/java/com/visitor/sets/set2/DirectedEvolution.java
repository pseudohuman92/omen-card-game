package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class DirectedEvolution extends Ritual {
  private UUID selectedAlly;
  private UUID selectedEnemy;

  public DirectedEvolution(Game game, UUID owner) {
    super(
        game,
        "Directed Evolution",
        3,
        cost(BLUE, 2, GREEN, 1),
        "Gain {B}. Target allied unit deals damage equal to its Attack to target enemy unit.\n"
            + "{B}{B}{G}{G} - Give that allied unit +1{A}/+1{H} before it deals damage.",
        owner);
    addIntrinsicPrintedKeyword(Keyword.Forecast, 2);
    playable.addTargetSingleUnit(
        Base.Zone.Play,
        Predicates.isAllyUnit(controller),
        id -> selectedAlly = id,
        "Choose an allied unit.",
        false);
    playable.addTargetSingleUnit(
        Base.Zone.Both_Play,
        Predicates.isEnemyUnit(controller),
        id -> selectedEnemy = id,
        "Choose an enemy unit.",
        false);
    playable.addResolveEffect(
        () -> {
          UUID allyId = selectedAlly;
          UUID enemyId = selectedEnemy;
          selectedAlly = null;
          selectedEnemy = null;
          game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId());
          if (game.isEnded() || allyId == null || enemyId == null) return;
          Card ally = game.getCard(allyId);
          Card enemy = game.getCard(enemyId);
          if (ally == null || enemy == null
              || ally.zone != Base.Zone.Play || enemy.zone != Base.Zone.Play) return;
          if (game.getKnowledgeCount(controller, BLUE) >= 2
              && game.getKnowledgeCount(controller, GREEN) >= 2) {
            ally.addAttackAndHealth(1, 1, false);
          }
          if (ally.getAttack() > 0 && enemy.zone == Base.Zone.Play) {
            game.dealDamage(ally.getId(), enemy.getId(), ally.getAttack());
          }
        });
  }
}
