package com.visitor.sets.base;

import com.visitor.game.events.TypedObserver;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class ArmoredSurvivor extends Unit {
  public ArmoredSurvivor(Game game, UUID owner) {
    super(
        game,
        "Armored Survivor",
        3,
        cost(GREEN, 1, YELLOW, 1),
        "Whenever this unit survives damage, give it +1{A}/+1{H}.",
        2,
        3,
        1,
        owner);
    subtypes.add(Mutant);
    subtypes.add(Guardian);
    addObserver(
        TypedObserver.onDamage(this, fact -> zone == Base.Zone.Play
                    && getId().equals(fact.targetId())
                    && fact.actualAmount() > 0
                    && getHealth() > 0, fact -> addAttackAndHealth(1, 1, false)));
  }
}
