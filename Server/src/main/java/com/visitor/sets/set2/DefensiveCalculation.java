package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;

public final class DefensiveCalculation extends Cantrip {
  public DefensiveCalculation(Game game, UUID owner) {
    super(
        game,
        "Defensive Calculation",
        2,
        KnowledgeCost.of(BLUE, 1, YELLOW, 1),
        "Give target allied unit 2{S} until end of turn. Forecast 1. Draw a card.\n"
            + "{B}{B}{Y}{Y} - Give it 3{S} instead.",
        owner);
    Targets.addEffect(this, Targets.allyUnit("Choose an allied unit."), id -> {
      Card unit = game.getCard(id);
      boolean upgraded = game.getKnowledgeCount(controller, BLUE) >= 2
          && game.getKnowledgeCount(controller, YELLOW) >= 2;
      if (unit != null && unit.zone == Base.Zone.Play) {
        MulticolorEffects.grantShield(game, controller, unit.getId(), upgraded ? 3 : 2, true);
      }
    });
    playable.addResolveEffect(() -> {
      game.forecast(controller, 1);
      game.draw(controller, 1);
    });
  }
}
