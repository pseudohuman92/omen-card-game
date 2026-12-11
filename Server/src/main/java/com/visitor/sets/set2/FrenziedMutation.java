package com.visitor.sets.set2;

import com.visitor.game.events.TypedObserver;

import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class FrenziedMutation extends Cantrip {
  public FrenziedMutation(Game game, UUID owner) {
    super(
        game,
        "Frenzied Mutation",
        2,
        cost(GREEN, 1, RED, 1),
        "Give target allied unit +2{A}/+0{H} and Blitz until end of turn.\n" +
                "If that unit deals attack damage to a player this turn, give it +1{A}/+1{H}.",
        owner);
    playable.addTargetSingleUnit(
        Base.Zone.Play,
        Predicates.isAllyUnit(controller),
        id -> {
          Card unit = game.getCard(id);
          if (unit != null && unit.zone == Base.Zone.Play) {
            unit.addAttackAndHealth(2, 0, true);
            unit.addKeyword(Blitz, true);
            final boolean[] grew = {false};
            unit.watchUntilTurnEnd(
                TypedObserver.onDealCombatDamage(unit, fact -> !grew[0]
                            && fact.actualAmount() > 0
                            && game.isPlayer(fact.targetId())
                            && unit.zone == Base.Zone.Play, fact -> {
                      grew[0] = true;
                      unit.addAttackAndHealth(1, 1, false);
                    }));
          }
        },
        "Choose an allied unit.",
        false);
  }
}
