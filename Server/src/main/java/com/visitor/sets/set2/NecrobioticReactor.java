package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class NecrobioticReactor extends Asset {
  public NecrobioticReactor(Game game, UUID owner) {
    super(
        game,
        "Necrobiotic Reactor",
        5,
        KnowledgeCost.of(GREEN, 2, PURPLE, 2),
        "Whenever another allied unit dies, give target allied unit +1{A}/+1{H}.",
        owner);
    TriggerDsl.onDeathInPlay(this, event -> alliedDeath(this, event), event -> {
      Card unit = chooseAlly(game, this, false, "Choose an allied unit to grow.");
      if (unit != null) unit.addAttackAndHealth(1, 1, false);
    });
  }
}
