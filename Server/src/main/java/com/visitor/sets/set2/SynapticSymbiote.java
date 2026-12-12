package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class SynapticSymbiote extends Unit {
  public SynapticSymbiote(Game game, UUID owner) {
    super(
        game,
        "Synaptic Symbiote",
        2,
        KnowledgeCost.of(BLUE, 1, GREEN, 1),
        "When this unit enters play, gain {B}.\n"
            + "The first time each turn you gain knowledge, give this unit +1{A}/+1{H}.",
        1,
        2,
        0,
        owner);
    subtypes.add(Mutant);
    subtypes.add(Researcher);
    TriggerDsl.onOncePerTurnInPlay(
        game, this, TypedFacts.KnowledgeGained.class,
        event -> controller.equals(event.playerId()),
        event -> addAttackAndHealth(1, 1, false));
    TriggerDsl.onSelfEnterPlay(this, () -> {
      if (zone == Base.Zone.Play) {
        game.addKnowledge(controller, KnowledgeCost.blue(1), getId());
      }
    });
  }
}
