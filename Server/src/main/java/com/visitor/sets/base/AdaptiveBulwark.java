package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class AdaptiveBulwark extends Asset {
  public AdaptiveBulwark(Game game, UUID owner) {
    super(
        game,
        "Adaptive Bulwark",
        3,
        cost(GREEN, 1, YELLOW, 1),
        "At the start of your turn, give target allied unit 1{S} until end of turn.\n{G}{G}{Y}{Y} - Heal 2{H} from that unit.",
        owner);
    triggering.addEventChecker(
        EventChecker.startOfTurnChecker(
            game,
            this,
            true,
            () -> {
              if (zone != Base.Zone.Play) return;
              Card unit =
                  chooseAlly(game, this, false, "Choose an allied unit for Adaptive Bulwark.");
              if (unit == null) return;
              com.visitor.sets.MulticolorEffects.grantShield(game, controller, unit.getId(), 1, true);
              if (has(game, controller, GREEN, 2, YELLOW, 2)) unit.heal(2);
            }));
  }
}
