package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class ContingencyMatrix extends Cantrip {
  public ContingencyMatrix(Game game, UUID owner) {
    super(
        game,
        "Contingency Matrix",
        3,
        cost(BLUE, 2, YELLOW, 1),
        "Give target allied unit 2{S} until end of turn. Draw a card.\n" +
                "{B}{B}{Y}{Y} - Draw an additional card.",
        owner);
    playable.addTargetSingleUnit(
        Base.Zone.Play,
        Predicates.isAllyUnit(controller),
        id -> {
          Card unit = game.getCard(id);
          if (unit != null && unit.zone == Base.Zone.Play) com.visitor.sets.MulticolorEffects.grantShield(game, controller, unit.getId(), 2, true);
        },
        "Choose an allied unit.",
        false);
    playable.addResolveEffect(
        () -> {
          boolean upgraded = game.getKnowledgeCount(controller, BLUE) >= 2
              && game.getKnowledgeCount(controller, YELLOW) >= 2;
          game.draw(controller, upgraded ? 2 : 1);
        });
  }
}
