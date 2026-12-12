package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class LivingRampart extends Unit {
  public LivingRampart(Game game, UUID owner) {
    super(
        game,
        "Living Rampart",
        2,
        KnowledgeCost.of(GREEN, 1, YELLOW, 1),
        "Whenever this unit survives combat damage, heal 1{H} from it.",
        1,
        3,
        1,
        owner);
    subtypes.add(Mutant);
    subtypes.add(Guardian);
    TriggerDsl.onDamageInPlay(
        this,
        fact -> getId().equals(fact.targetId())
            && fact.combat()
            && fact.actualAmount() > 0
            && getHealth() > 0,
        fact -> heal(1));
  }
}
