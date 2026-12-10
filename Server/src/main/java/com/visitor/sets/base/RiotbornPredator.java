package com.visitor.sets.base;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.containers.EventChecker;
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
        cost(GREEN, 1, RED, 2),
        "Whenever this unit deals attack damage to your opponent, give it +1{A}/+1{H}.",
        3,
        2,
        0,
        owner,
        Blitz);
    subtypes.add(Mutant);
    subtypes.add(Berserker);
    triggering.addEventChecker(
        EventChecker.dealCombatDamageChecker(
            game,
            this,
            (c, tid, d) ->
                zone == Base.Zone.Play
                    && getHealth() > 0
                    && d.amount > 0
                    && tid.equals(game.getOpponentId(controller)),
            (c, tid, d) -> {
              if (zone == Base.Zone.Play && getHealth() > 0) addAttackAndHealth(1, 1, false);
            }));
  }
}
