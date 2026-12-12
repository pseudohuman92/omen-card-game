package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class ReliquaryoftheFallen extends Asset {
  public ReliquaryoftheFallen(Game game, UUID owner) {
    super(
        game,
        "Reliquary of the Fallen",
        4,
        KnowledgeCost.of(PURPLE, 2, YELLOW, 2),
        "Whenever another allied unit dies, give target allied unit 2{S} until end of turn. Gain 1{H}.",
        owner);
    TriggerDsl.onDeathInPlay(this, event -> alliedDeath(this, event), event -> {
      Card unit = chooseAlly(game, this, false, "Choose an allied unit to gain Shield 2.");
      if (unit != null) grantShield(game, controller, unit.getId(), 2, true);
      game.gainHealth(controller, 1);
    });
  }
}
