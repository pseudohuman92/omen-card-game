package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class AdaptiveBulwark extends Asset {
  public AdaptiveBulwark(Game game, UUID owner) {
    super(
        game,
        "Adaptive Bulwark",
        3,
        KnowledgeCost.of(GREEN, 1, YELLOW, 1),
        "At the start of your turn, give target allied unit 1{S} until end of turn.\n"
            + "{G}{G}{Y}{Y} - Heal 2{H} from that unit.",
        owner);
    TriggerDsl.onMyTurnStart(this, () -> {
      Card unit = chooseAlly(game, this, false, "Choose an allied unit for Adaptive Bulwark.");
      if (unit == null) return;
      grantShield(game, controller, unit.getId(), 1, true);
      if (has(game, controller, GREEN, 2, YELLOW, 2)) unit.heal(2);
    }).asLifecycle();
  }
}
