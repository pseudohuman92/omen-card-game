package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class RecycledBiomass extends Ritual {
  public RecycledBiomass(Game game, UUID owner) {
    super(
        game,
        "Recycled Biomass",
        2,
        KnowledgeCost.of(GREEN, 1, PURPLE, 1),
        "Purge target unit card from any discard pile. Give target allied unit +2{A}/+2{H}.\n"
            + "{G}{G}{P}{P} - Draw a card.",
        owner);
    Targets.addEffect(
        this,
        Targets.inZone(Base.Zone.Both_Discard_Pile, "Choose a unit card in any discard pile to purge.",
            (src, t) -> Predicates.isUnit(t)),
        game::purge);
    Targets.addEffect(this, Targets.allyUnit("Choose an allied unit."), id -> {
      Card unit = game.getCard(id);
      if (unit != null && unit.zone == Base.Zone.Play) unit.addAttackAndHealth(2, 2, false);
    });
    playable.addResolveEffect(() -> {
      if (game.getKnowledgeCount(controller, GREEN) >= 2
          && game.getKnowledgeCount(controller, PURPLE) >= 2) {
        game.draw(controller, 1);
      }
    });
  }
}
