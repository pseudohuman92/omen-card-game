package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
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
        cost(GREEN, 1, PURPLE, 1),
        "Purge target unit card from your discard pile. Give target allied unit +2{A}/+2{H}.\n" +
                "{G}{G}{P}{P} - Draw a card.",
        owner);
    playable.addTargetSingleCard(
        Base.Zone.Discard_Pile,
        Predicates.isAllyUnit(controller),
        "Choose a unit card in your discard pile to purge.",
        game::purge,
        false);
    playable.addTargetSingleUnit(
        Base.Zone.Play,
        Predicates.isAllyUnit(controller),
        id -> {
          Card unit = game.getCard(id);
          if (unit != null && unit.zone == Base.Zone.Play) unit.addAttackAndHealth(2, 2, false);
        },
        "Choose an allied unit.",
        false);
    playable.addResolveEffect(
        () -> {
          if (game.getKnowledgeCount(controller, GREEN) >= 2
              && game.getKnowledgeCount(controller, PURPLE) >= 2) game.draw(controller, 1);
        });
  }
}
