package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class NecroticInquiry extends Ritual {
  public NecroticInquiry(Game game, UUID owner) {
    super(
        game,
        "Postmortem Analysis",
        3,
        cost(BLUE, 1, PURPLE, 2),
        "Return target unit card from your discard pile to your hand. Draw a card.\n"
            + "{B}{B}{P}{P} - Gain {B}.",
        owner);
    playable.addTargetSingleCard(
        Base.Zone.Discard_Pile,
        Predicates.isAllyUnit(controller),
        "Choose a unit card to return to hand.",
        id -> com.visitor.sets.MulticolorEffects.returnFromDiscardToHand(game, controller, game.getCard(id)),
        false);
    playable.addResolveEffect(
        () -> {
          game.draw(controller, 1);
          if (game.getKnowledgeCount(controller, BLUE) >= 2
              && game.getKnowledgeCount(controller, PURPLE) >= 2)
            game.addKnowledge(controller, new CounterMap<>(BLUE, 1));
        });
  }
}
