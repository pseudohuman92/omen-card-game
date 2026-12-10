package com.visitor.sets.base;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class FallenGuardian extends Unit {
  public FallenGuardian(Game game, UUID owner) {
    super(
        game,
        "Fallen Guardian",
        2,
        cost(PURPLE, 1, YELLOW, 1),
        "When this unit dies, give another allied unit 2{S} until end of turn.",
        2,
        2,
        1,
        owner);
    subtypes.add(Human);
    subtypes.add(Guardian);
    triggering.addEventChecker(
        EventChecker.selfDeathChecker(
            game,
            this,
            () -> {
              Card unit =
                  chooseAlly(game, this, true, "Choose another allied unit to gain Shield 2.");
              if (unit != null) com.visitor.sets.MulticolorEffects.grantShield(game, controller, unit.getId(), 2, true);
            }));
  }
}
