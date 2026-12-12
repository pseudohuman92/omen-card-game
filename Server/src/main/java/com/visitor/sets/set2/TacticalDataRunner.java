package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class TacticalDataRunner extends Unit {
  public TacticalDataRunner(Game game, UUID owner) {
    super(
        game,
        "Tactical Data Runner",
        2,
        KnowledgeCost.of(BLUE, 1, RED, 1),
        "Whenever this unit deals attack damage to a player, gain {B}.",
        2,
        2,
        0,
        owner,
        Blitz);
    subtypes.add(Human);
    subtypes.add(Scout);
    TriggerDsl.onDamageInPlay(
        this,
        fact -> getId().equals(fact.sourceCardId())
            && fact.combat()
            && game.isPlayer(fact.targetId())
            && fact.actualAmount() > 0,
        fact -> game.addKnowledge(controller, KnowledgeCost.blue(1)));
  }
}
