package com.visitor.sets.base;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class AcceleratedWarhead extends Unit {
  public AcceleratedWarhead(Game game, UUID owner) {
    super(
        game,
        "Warhead Drone",
        4,
        cost(BLUE, 2, RED, 2),
        "When this unit enters play, deal 2 damage to target enemy unit.\n"
            + "{B}{B}{B}{R}{R} - Deal 4 damage instead.",
        3,
        3,
        0,
        owner);
    subtypes.add(Machine);
    subtypes.add(Artillerist);
    triggering.addEventChecker(EventChecker.of(
        game,
        this,
        Event.EventType.Enter_Play,
        event -> zone == Base.Zone.Play && event.data.get(0) == this,
        event -> {
          if (game.getAllFrom(controller, Base.Zone.Both_Play, Predicates.isEnemyUnit(controller))
              .isEmpty()) return;
          UUID id =
              game.selectFromZone(
                      controller,
                      Base.Zone.Both_Play,
                      Predicates.isEnemyUnit(controller),
                      1,
                      1,
                      "Choose an enemy unit for Warhead Drone.")
                  .get(0);
          Card enemy = game.getCard(id);
          if (enemy != null
              && enemy.zone == Base.Zone.Play
              && Predicates.isEnemyUnit(controller).test(enemy)) {
            boolean upgraded = game.getKnowledgeCount(controller, BLUE) >= 3
                && game.getKnowledgeCount(controller, RED) >= 2;
            game.dealDamage(getId(), id, upgraded ? 4 : 2);
          }
        }));
  }
}
