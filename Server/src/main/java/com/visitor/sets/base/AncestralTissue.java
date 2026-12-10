package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class AncestralTissue extends Ritual {
  public AncestralTissue(Game game, UUID owner) {
    super(
        game,
        "Ancestral Tissue",
        3,
        cost(GREEN, 2, PURPLE, 1),
        "Return target unit card from your discard pile to your hand. Give target allied unit " +
                "+1{A}/+1{H}.",
        owner);
    playable.addTargetSingleCard(
        Base.Zone.Discard_Pile,
        Predicates.isAllyUnit(controller),
        "Choose a unit card to return to hand.",
        id -> com.visitor.sets.MulticolorEffects.returnFromDiscardToHand(game, controller, game.getCard(id)),
        false);
    playable.addTargetSingleUnit(
        Base.Zone.Play,
        Predicates.isAllyUnit(controller),
        id -> {
          Card unit = game.getCard(id);
          if (unit != null && unit.zone == Base.Zone.Play) unit.addAttackAndHealth(1, 1, false);
        },
        "Choose an allied unit.",
        false);
  }
}
