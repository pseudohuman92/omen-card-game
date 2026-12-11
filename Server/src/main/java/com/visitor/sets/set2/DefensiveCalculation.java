package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class DefensiveCalculation extends Cantrip {
  public DefensiveCalculation(Game game, UUID owner) {
    super(
        game,
        "Defensive Calculation",
        2,
        cost(BLUE, 1, YELLOW, 1),
        "Give target allied unit 2{S} until end of turn. Draw a card.\n" +
                "{B}{B}{Y}{Y} - Give it 3{S} instead.",
        owner);
    playable.addTargetSingleUnit(
        Base.Zone.Play,
        Predicates.isAllyUnit(controller),
        id -> {
          Card unit = game.getCard(id);
          boolean upgraded = game.getKnowledgeCount(controller, BLUE) >= 2
              && game.getKnowledgeCount(controller, YELLOW) >= 2;
          if (unit != null && unit.zone == Base.Zone.Play)
            com.visitor.sets.MulticolorEffects.grantShield(game, controller, unit.getId(), upgraded ? 3 : 2, true);
        },
        "Choose an allied unit.",
        false);
    playable.addResolveEffect(() -> game.draw(controller, 1));
  }
}
