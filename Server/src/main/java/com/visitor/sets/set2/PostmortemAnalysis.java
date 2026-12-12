package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;

public final class PostmortemAnalysis extends Ritual {
  public PostmortemAnalysis(Game game, UUID owner) {
    super(
        game,
        "Postmortem Analysis",
        3,
        KnowledgeCost.of(BLUE, 1, PURPLE, 2),
        "Return target unit card from your discard pile to your hand. Draw a card.\n"
            + "{B}{B}{P}{P} - Gain {B}.",
        owner);
    Targets.addEffect(
        this,
        Targets.inZone(Base.Zone.Discard_Pile, "Choose a unit card to return to hand.",
            (src, t) -> Predicates.isAllyUnit(src.controller).test(t)),
        id -> MulticolorEffects.returnFromDiscardToHand(game, controller, game.getCard(id)));
    playable.addResolveEffect(() -> {
      game.draw(controller, 1);
      if (game.getKnowledgeCount(controller, BLUE) >= 2
          && game.getKnowledgeCount(controller, PURPLE) >= 2) {
        game.addKnowledge(controller, KnowledgeCost.blue(1));
      }
    });
  }
}
