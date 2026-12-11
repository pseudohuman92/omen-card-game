package com.visitor.sets.set2;

import com.visitor.game.events.TypedObserver;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;

public final class TacticalDataRunner extends Unit {
  public TacticalDataRunner(Game game, UUID owner) {
    super(
        game,
        "Tactical Data Runner",
        2,
        cost(BLUE, 1, RED, 1),
        "Whenever this unit deals attack damage to a player, gain {B}.",
        2,
        2,
        0,
        owner,
        Blitz);
    subtypes.add(Human);
    subtypes.add(Scout);
    addObserver(
        TypedObserver.onDealCombatDamage(this, fact -> zone == Base.Zone.Play && game.isPlayer(fact.targetId()) && fact.actualAmount() > 0, fact -> game.addKnowledge(controller, new CounterMap<>(BLUE, 1))));
  }
}
