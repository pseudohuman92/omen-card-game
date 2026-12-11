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
        "Suppress target enemy unit.\n"
            + "{B}{B}{Y}{Y} - Draw a card.",
        owner);
    addIntrinsicPrintedKeyword(Keyword.Forecast, 2);
    playable.addTargetSingleUnit(
        Base.Zone.Both_Play,
        Predicates.isEnemyUnit(controller),
        id -> com.visitor.sets.MulticolorEffects.suppress(game, id),
        "Choose an enemy unit.",
        false);
    playable.addResolveEffect(
        () -> {
          if (game.getKnowledgeCount(controller, BLUE) >= 2
              && game.getKnowledgeCount(controller, YELLOW) >= 2) {
            game.draw(controller, 1);
          }
        });
  }
}
