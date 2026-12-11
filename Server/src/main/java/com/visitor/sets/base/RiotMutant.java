package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class RiotMutant extends Unit {
  public RiotMutant(Game game, UUID owner) {
    super(
        game,
        "Barricade Mutant",
        2,
        cost(GREEN, 1, RED, 1),
        "When this unit enters play, if you attacked with a unit this turn, give it +1{A}/+1{H}.",
        2,
        2,
        0,
        owner,
        Blitz);
    subtypes.add(Mutant);
    subtypes.add(Raider);
    addObserver(
        TypedObserver.lifecycle(this, TypedFacts.CardEnteredPlay.class, event -> zone == Base.Zone.Play && event.cardId().equals(getId()), event -> {
              if (game.hasAttackedThisTurn(controller)) addAttackAndHealth(1, 1, false);
            }));
  }
}
