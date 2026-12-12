package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Game;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;

public final class ContingencyMatrix extends Cantrip {
  public ContingencyMatrix(Game game, UUID owner) {
    super(
        game,
        "Contingency Matrix",
        3,
        KnowledgeCost.of(BLUE, 2, YELLOW, 1),
        "Suppress target enemy unit.\n"
            + "{B}{B}{Y}{Y} - Draw a card.",
        owner);
    addIntrinsicPrintedKeyword(Keyword.Forecast, 2);
    Targets.addEffect(this, Targets.enemyUnit("Choose an enemy unit."),
        id -> MulticolorEffects.suppress(game, id));
    playable.addResolveEffect(() -> {
      if (game.getKnowledgeCount(controller, BLUE) >= 2
          && game.getKnowledgeCount(controller, YELLOW) >= 2) {
        game.draw(controller, 1);
      }
    });
  }
}
