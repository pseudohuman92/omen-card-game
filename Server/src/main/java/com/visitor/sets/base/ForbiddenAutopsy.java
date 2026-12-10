package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class ForbiddenAutopsy extends Ritual {
  public ForbiddenAutopsy(Game game, UUID owner) {
    super(
        game,
        "Forbidden Autopsy",
        2,
        cost(BLUE, 1, PURPLE, 1),
        "Additional Cost — Sacrifice an allied unit.\n"
            + "Gain {B}. Draw a card.\n"
            + "{B}{B}{P}{P} - Draw an additional card.",
        owner);
    playable.addTargetSingleUnit(
        Base.Zone.Play,
        Predicates.isAllyUnit(controller),
        game::destroy,
        "Choose an allied unit to sacrifice.",
        true);
    playable.addResolveEffect(
        () -> {
          boolean upgraded = game.getKnowledgeCount(controller, BLUE) >= 2
              && game.getKnowledgeCount(controller, PURPLE) >= 2;
          game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId());
          game.draw(controller, upgraded ? 2 : 1);
        });
  }
}
