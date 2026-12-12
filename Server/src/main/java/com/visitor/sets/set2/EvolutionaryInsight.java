package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class EvolutionaryInsight extends Ritual {
  public EvolutionaryInsight(Game game, UUID owner) {
    super(
        game,
        "Evolutionary Insight",
        2,
        KnowledgeCost.of(BLUE, 1, GREEN, 1),
        "Draw a card. Give target allied unit +1{A}/+1{H}.\n"
            + "{B}{B}{G}{G} - Draw an additional card.",
        owner);
    playable.addResolveEffect(() -> {
      boolean upgraded = game.getKnowledgeCount(controller, BLUE) >= 2
          && game.getKnowledgeCount(controller, GREEN) >= 2;
      game.draw(controller, upgraded ? 2 : 1);
    });
    Targets.addEffect(this, Targets.allyUnit("Choose an allied unit."), id -> {
      Card unit = game.getCard(id);
      if (unit != null && unit.zone == Base.Zone.Play) unit.addAttackAndHealth(1, 1, false);
    });
  }
}
