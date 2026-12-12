package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class GraveScholar extends Unit {
  public GraveScholar(Game game, UUID owner) {
    super(
        game,
        "Grave Scholar",
        2,
        KnowledgeCost.of(BLUE, 1, PURPLE, 1),
        "When this unit enters play, you may purge a unit card from your discard pile. If you do,"
            + " gain {B}.",
        1,
        3,
        0,
        owner);
    subtypes.add(Human);
    subtypes.add(Scholar);
    TriggerDsl.onSelfEnterPlay(this, () -> {
      if (zone == Base.Zone.Play && purgeOptionalUnit(game, this, "You may purge a unit from your discard pile.")) {
        game.addKnowledge(controller, KnowledgeCost.blue(1), getId());
      }
    });
  }
}
