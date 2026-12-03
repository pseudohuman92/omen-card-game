package com.visitor.sets.base;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class FuneralSentinel extends Unit {
  public FuneralSentinel(Game game, UUID owner) {
    super(
        game,
        "Funeral Sentinel",
        2,
        cost(PURPLE, 1, YELLOW, 1),
        "When this unit dies, give another allied unit 2{S} until end of turn.",
        2,
        2,
        1,
        owner);
    subtypes.add(Human);
    subtypes.add(Sentinel);
    triggering.addEventChecker(
        EventChecker.selfDeathChecker(
            game,
            this,
            () -> {
              Card unit =
                  chooseAlly(game, this, true, "Choose another allied unit to gain Shield 2.");
              if (unit != null) unit.addShield(2, true);
            }));
  }
}
