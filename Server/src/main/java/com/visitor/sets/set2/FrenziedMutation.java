package com.visitor.sets.set2;

import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Cantrip;
import com.visitor.game.events.TypedObserver;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class FrenziedMutation extends Cantrip {
  public FrenziedMutation(Game game, UUID owner) {
    super(
        game,
        "Frenzied Mutation",
        2,
        KnowledgeCost.of(GREEN, 1, RED, 1),
        "Give target allied unit +2{A}/+0{H} and Blitz until end of turn.\n"
            + "If that unit deals attack damage to a player this turn, give it +1{A}/+1{H}.",
        owner);
    Targets.addEffect(this, Targets.allyUnit("Choose an allied unit."), id -> {
      Card unit = game.getCard(id);
      if (unit != null && unit.zone == Base.Zone.Play) {
        unit.addAttackAndHealth(2, 0, true);
        unit.addKeyword(Blitz, true);
        final boolean[] grew = {false};
        unit.watchUntilTurnEnd(
            TypedObserver.onDealCombatDamage(
                unit,
                fact -> !grew[0]
                    && fact.actualAmount() > 0
                    && game.isPlayer(fact.targetId())
                    && unit.zone == Base.Zone.Play,
                fact -> {
                  grew[0] = true;
                  unit.addAttackAndHealth(1, 1, false);
                }));
      }
    });
  }
}
