package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class ForbiddenAutopsy extends Ritual {
  public ForbiddenAutopsy(Game game, UUID owner) {
    super(
        game,
        "Forbidden Autopsy",
        2,
        KnowledgeCost.of(BLUE, 1, PURPLE, 1),
        "Additional Cost — Sacrifice an allied unit.\n"
            + "Gain {B}. Draw a card.\n"
            + "{B}{B}{P}{P} - Draw an additional card.",
        owner);
    Targets.addCost(this, Targets.allyUnit("Choose an allied unit to sacrifice."), game::destroy);
    playable.addResolveEffect(() -> {
      boolean upgraded = game.getKnowledgeCount(controller, BLUE) >= 2
          && game.getKnowledgeCount(controller, PURPLE) >= 2;
      game.addKnowledge(controller, KnowledgeCost.blue(1), getId());
      game.draw(controller, upgraded ? 2 : 1);
    });
  }
}
