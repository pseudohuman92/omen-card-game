package com.visitor.sets.base;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.containers.Damage;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class ArmoredSurvivor extends Unit {
  public ArmoredSurvivor(Game game, UUID owner) {
    super(
        game,
        "Armored Survivor",
        3,
        cost(GREEN, 1, YELLOW, 1),
        "The first time each turn this unit survives damage, give it +1{A}/+1{H}.",
        2,
        3,
        1,
        owner);
    subtypes.add(Mutant);
    subtypes.add(Guardian);
    oncePerTurn(
        game,
        this,
        triggering,
        Event.EventType.Damage,
        event ->
            survivingUnit(
                    game, (UUID) event.data.get(1), ((Damage) event.data.get(2)).amount, controller)
                && getId().equals(event.data.get(1)),
        event -> {
          addAttackAndHealth(1, 1, false);
        });
  }
}
