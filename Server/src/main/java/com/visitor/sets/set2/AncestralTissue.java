package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;

public final class AncestralTissue extends Ritual {
  public AncestralTissue(Game game, UUID owner) {
    super(
        game,
        "Ancestral Tissue",
        3,
        KnowledgeCost.of(GREEN, 2, PURPLE, 1),
        "Return target unit card from your discard pile to your hand. Give target allied unit "
            + "+1{A}/+1{H}.",
        owner);
    Targets.addEffect(
        this,
        Targets.inZone(Base.Zone.Discard_Pile, "Choose a unit card to return to hand.",
            (src, t) -> Predicates.isAllyUnit(src.controller).test(t)),
        id -> MulticolorEffects.returnFromDiscardToHand(game, controller, game.getCard(id)));
    Targets.addEffect(
        this,
        Targets.allyUnit("Choose an allied unit."),
        id -> {
          Card unit = game.getCard(id);
          if (unit != null && unit.zone == Base.Zone.Play) unit.addAttackAndHealth(1, 1, false);
        });
  }
}
