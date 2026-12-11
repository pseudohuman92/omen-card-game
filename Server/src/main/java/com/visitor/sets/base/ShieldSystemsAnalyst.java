package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;

public final class ShieldSystemsAnalyst extends Unit {
  public ShieldSystemsAnalyst(Game game, UUID owner) {
    super(
        game,
        "Shield Systems Analyst",
        2,
        cost(BLUE, 1, YELLOW, 1),
        "When this unit enters play, gain {B}.",
        1,
        3,
        1,
        owner);
    subtypes.add(Human);
    subtypes.add(Engineer);
    addObserver(TypedObserver.on(this, TypedFacts.CardEnteredPlay.class, event -> zone == Base.Zone.Play && event.cardId().equals(getId()), event -> game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId())));
  }
}
