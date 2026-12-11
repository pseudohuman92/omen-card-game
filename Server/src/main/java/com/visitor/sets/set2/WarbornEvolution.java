package com.visitor.sets.set2;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class WarbornEvolution extends Asset {
  public WarbornEvolution(Game game, UUID owner) {
    super(
        game,
        "Combat Adaptation",
        4,
        cost(GREEN, 2, RED, 2),
        "Whenever an allied unit deals attack damage to a player, give that unit +1{A}/+1{H}.",
        owner);
    addObserver(
        TypedObserver.on(this, TypedFacts.DamageDealt.class, event -> {
              Card unit = event.sourceCardId() == null ? null : game.getCard(event.sourceCardId());
              return zone == Base.Zone.Play
                  && unit != null
                  && unit.controller.equals(controller)
                  && unit.zone == Base.Zone.Play
                  && game.isPlayer(event.targetId())
                  && event.combat()
                  && event.actualAmount() > 0;
            }, event -> {
              Card unit = game.getCard(event.sourceCardId());
              if (unit.zone == Base.Zone.Play && unit.getHealth() > 0)
                unit.addAttackAndHealth(1, 1, false);
            }));
  }
}
