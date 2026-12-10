package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class DirectedEvolution extends Ritual {
  public DirectedEvolution(Game game, UUID owner) {
    super(
        game,
        "Directed Evolution",
        3,
        cost(BLUE, 2, GREEN, 1),
        "Give target allied unit +1{A}/+1{H}.\n"
            + "{B}{B}{G}{G} - Give it +2{A}/+2{H} instead.\n"
            + "Draw a card.",
        owner);
    playable.addTargetSingleUnit(
        Base.Zone.Play,
        Predicates.isAllyUnit(controller),
        id -> {
          Card unit = game.getCard(id);
          boolean upgraded = game.getKnowledgeCount(controller, BLUE) >= 2
              && game.getKnowledgeCount(controller, GREEN) >= 2;
          if (unit != null && unit.zone == Base.Zone.Play)
            unit.addAttackAndHealth(upgraded ? 2 : 1, upgraded ? 2 : 1, false);
        },
        "Choose an allied unit.",
        false);
    playable.addResolveEffect(() -> game.draw(controller, 1));
  }
}
