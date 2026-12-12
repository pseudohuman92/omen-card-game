package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class NeurogeneticCultivator extends Unit {
  public NeurogeneticCultivator(Game game, UUID owner) {
    super(
        game,
        "Neurogenetic Cultivator",
        3,
        KnowledgeCost.of(BLUE, 1, GREEN, 2),
        "When this unit enters play, gain {B}.\n"
            + "{B}{B}{G}{G} - Give another allied unit +1{A}/+1{H}.",
        2,
        3,
        0,
        owner);
    subtypes.add(Mutant);
    subtypes.add(Scientist);
    TriggerDsl.onSelfEnterPlay(this, () -> {
      if (zone != Base.Zone.Play) return;
      game.addKnowledge(controller, KnowledgeCost.blue(1), getId());
      boolean upgraded = game.getKnowledgeCount(controller, BLUE) >= 2
          && game.getKnowledgeCount(controller, GREEN) >= 2;
      if (!upgraded) return;
      Card unit = chooseAlly(game, this, true, "Choose another allied unit to grow.");
      if (unit != null) unit.addAttackAndHealth(1, 1, false);
    });
  }
}
