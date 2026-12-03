package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class BastionEvolution extends Asset {
  public BastionEvolution(Game game, UUID owner) {
    super(
        game,
        "Bastion Evolution",
        4,
        cost(GREEN, 2, YELLOW, 2),
        "The first time each turn an allied unit survives damage, give it +1{A}/+1{H}.",
        owner);
    oncePerTurn(
        game,
        this,
        triggering,
        Event.EventType.Damage,
        event ->
            survivingUnit(
                    game, (UUID) event.data.get(1), ((Damage) event.data.get(2)).amount, controller)
                && true,
        event -> {
          Card unit = game.getCard((UUID) event.data.get(1));
          if (unit != null && unit.zone == Base.Zone.Play) unit.addAttackAndHealth(1, 1, false);
        });
  }
}
