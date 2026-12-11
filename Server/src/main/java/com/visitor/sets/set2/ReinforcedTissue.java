package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class ReinforcedTissue extends Cantrip {
  public ReinforcedTissue(Game game, UUID owner) {
    super(
        game,
        "Reinforced Tissue",
        3,
        cost(GREEN, 2, YELLOW, 1),
        "Give target allied unit 2{S} until end of turn. Give it +1{A}/+1{H}.",
        owner);
    playable.addTargetSingleUnit(
        Base.Zone.Play,
        Predicates.isAllyUnit(controller),
        id -> {
          Card unit = game.getCard(id);
          if (unit != null && unit.zone == Base.Zone.Play) {
            com.visitor.sets.MulticolorEffects.grantShield(game, controller, unit.getId(), 2, true);
            unit.addAttackAndHealth(1, 1, false);
          }
        },
        "Choose an allied unit.",
        false);
  }
}
