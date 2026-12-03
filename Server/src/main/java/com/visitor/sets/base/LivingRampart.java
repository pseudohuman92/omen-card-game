package com.visitor.sets.base;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.containers.Damage;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class LivingRampart extends Unit {
  public LivingRampart(Game game, UUID owner) {
    super(
        game,
        "Living Rampart",
        2,
        cost(GREEN, 1, YELLOW, 1),
        "When this unit survives damage, heal 1 damage from it. This ability triggers at most once"
            + " each turn.",
        1,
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
          heal(1);
        });
  }
}
