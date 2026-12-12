package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Queries;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class WarheadDrone extends Unit {
  public WarheadDrone(Game game, UUID owner) {
    super(
        game,
        "Warhead Drone",
        4,
        KnowledgeCost.of(BLUE, 2, RED, 2),
        "When this unit enters play, deal 2 damage to target enemy unit.\n"
            + "{B}{B}{B}{R}{R} - Deal 4 damage instead.",
        3,
        3,
        0,
        owner);
    subtypes.add(Machine);
    subtypes.add(Artillerist);
    TriggerDsl.onSelfEnterPlay(this, () -> {
      if (zone != Base.Zone.Play || Queries.enemyUnits(game, this).isEmpty()) return;
      UUID id = game.selectFromZone(
          controller, Base.Zone.Both_Play, Predicates.isEnemyUnit(this), 1, 1,
          "Choose an enemy unit for Warhead Drone.").get(0);
      Card enemy = game.getCard(id);
      if (enemy != null && enemy.zone == Base.Zone.Play && Predicates.isEnemyUnit(this).test(enemy)) {
        boolean upgraded = game.getKnowledgeCount(controller, BLUE) >= 3
            && game.getKnowledgeCount(controller, RED) >= 2;
        game.dealDamage(getId(), id, upgraded ? 4 : 2);
      }
    });
  }
}
