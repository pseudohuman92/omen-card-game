package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class CombatAdaptation extends Asset {
  public CombatAdaptation(Game game, UUID owner) {
    super(
        game,
        "Combat Adaptation",
        4,
        KnowledgeCost.of(GREEN, 2, RED, 2),
        "Whenever an allied unit deals attack damage to a player, give that unit +1{A}/+1{H}.",
        owner);
    TriggerDsl.onDamageInPlay(
        this,
        event -> {
          Card unit = event.sourceCardId() == null ? null : game.getCard(event.sourceCardId());
          return unit != null
              && unit.controller.equals(controller)
              && unit.zone == Base.Zone.Play
              && game.isPlayer(event.targetId())
              && event.combat()
              && event.actualAmount() > 0;
        },
        event -> {
          Card unit = game.getCard(event.sourceCardId());
          if (unit != null && unit.zone == Base.Zone.Play && unit.getHealth() > 0) {
            unit.addAttackAndHealth(1, 1, false);
          }
        });
  }
}
