package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;

public final class ReinforcedTissue extends Cantrip {
  public ReinforcedTissue(Game game, UUID owner) {
    super(
        game,
        "Reinforced Tissue",
        3,
        KnowledgeCost.of(GREEN, 2, YELLOW, 1),
        "Give target allied unit 2{S} until end of turn. Give it +1{A}/+1{H}.",
        owner);
    Targets.addEffect(this, Targets.allyUnit("Choose an allied unit."), id -> {
      Card unit = game.getCard(id);
      if (unit != null && unit.zone == Base.Zone.Play) {
        MulticolorEffects.grantShield(game, controller, unit.getId(), 2, true);
        unit.addAttackAndHealth(1, 1, false);
      }
    });
  }
}
