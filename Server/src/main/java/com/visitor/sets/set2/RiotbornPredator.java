package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class RiotbornPredator extends Unit {
  public RiotbornPredator(Game game, UUID owner) {
    super(
        game,
        "Riotborn Predator",
        3,
        KnowledgeCost.of(GREEN, 1, RED, 2),
        "Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.",
        3,
        2,
        0,
        owner,
        Blitz);
    subtypes.add(Mutant);
    subtypes.add(Predator);
    TriggerDsl.onDamageInPlay(
        this,
        fact -> getId().equals(fact.sourceCardId())
            && fact.combat()
            && getHealth() > 0
            && fact.actualAmount() > 0
            && fact.targetId().equals(game.getOpponentId(controller)),
        fact -> {
          if (zone == Base.Zone.Play && getHealth() > 0) addAttackAndHealth(1, 1, false);
        });
  }
}
