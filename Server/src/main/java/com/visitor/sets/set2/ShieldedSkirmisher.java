package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class ShieldedSkirmisher extends Unit {
  public ShieldedSkirmisher(Game game, UUID owner) {
    super(
        game,
        "Shielded Skirmisher",
        2,
        KnowledgeCost.of(RED, 1, YELLOW, 1),
        "Whenever this unit attacks, give another attacking allied unit 1{S} until end of turn.",
        2,
        2,
        1,
        owner,
        Blitz);
    subtypes.add(Human);
    subtypes.add(Soldier);
    TriggerDsl.onSelfAttack(this, fact -> {
      Card unit = chooseOtherAttacker(
          game, controller, getId(), fact.attackerIds(),
          "Choose another attacking allied unit to gain Shield 1.");
      if (unit != null) grantShield(game, controller, unit.getId(), 1, true);
    });
  }
}
