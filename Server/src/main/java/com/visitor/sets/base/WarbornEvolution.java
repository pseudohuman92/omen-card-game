package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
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
    triggering.addEventChecker(
        EventChecker.of(
            game,
            this,
            Event.EventType.Damage,
            event -> {
              Card unit = (Card) event.data.get(0);
              Damage damage = (Damage) event.data.get(2);
              return zone == Base.Zone.Play
                  && unit != null
                  && unit.controller.equals(controller)
                  && unit.zone == Base.Zone.Play
                  && game.isPlayer((UUID) event.data.get(1))
                  && damage.combat
                  && damage.amount > 0;
            },
            event -> {
              Card unit = (Card) event.data.get(0);
              if (unit.zone == Base.Zone.Play && unit.getHealth() > 0)
                unit.addAttackAndHealth(1, 1, false);
            }));
  }
}
