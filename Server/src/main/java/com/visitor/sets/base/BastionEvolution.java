package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class BastionEvolution extends Asset {
  public BastionEvolution(Game game, UUID owner) {
    super(
        game,
        "Reactive Bioarmor",
        4,
        cost(GREEN, 2, YELLOW, 2),
        "Whenever an allied unit survives damage, give it +0{A}/+1{H}.",
        owner);
    triggering.addEventChecker(
        EventChecker.damageChecker(
            game,
            this,
            (source, target, damage) ->
                zone == Base.Zone.Play && survivingUnit(game, target, damage.amount, controller),
            (source, target, damage) -> {
              Card unit = game.getCard(target);
              if (unit != null && unit.zone == Base.Zone.Play) unit.addAttackAndHealth(0, 1, false);
            }));
  }
}
