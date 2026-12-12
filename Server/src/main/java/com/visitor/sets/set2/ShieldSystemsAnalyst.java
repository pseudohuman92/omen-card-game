package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class ShieldSystemsAnalyst extends Unit {
  public ShieldSystemsAnalyst(Game game, UUID owner) {
    super(
        game,
        "Shield Systems Analyst",
        2,
        KnowledgeCost.of(BLUE, 1, YELLOW, 1),
        "When this unit enters play, gain {B}.",
        1,
        3,
        1,
        owner);
    subtypes.add(Human);
    subtypes.add(Analyst);
    TriggerDsl.onSelfEnterPlay(this, () -> {
      if (zone == Base.Zone.Play) {
        game.addKnowledge(controller, KnowledgeCost.blue(1), getId());
      }
    });
  }
}
