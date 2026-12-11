package com.visitor.sets.set2;

import com.visitor.game.events.TypedFacts;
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
        "The first time each turn this unit survives damage or its Shield absorbs damage, give it +1{A}/+1{H}.",
        2,
        3,
        1,
        owner);
    subtypes.add(Mutant);
    subtypes.add(Guardian);
    registerOncePerTurnReset(game, this);
    addObserver(TypedObserver.lifecycle(this, TypedFacts.CardEnteredPlay.class,
        fact -> fact.cardId().equals(getId()),
        fact -> resetOncePerTurn(game, this)));
    addObserver(
        TypedObserver.onDamage(this,
            fact -> zone == Base.Zone.Play
                && canClaimOncePerTurn(game, this)
                && getId().equals(fact.targetId())
                && fact.actualAmount() > 0
                && getHealth() > 0,
            fact -> {
              claimOncePerTurn(game, this);
              addAttackAndHealth(1, 1, false);
            }));
    addObserver(
        TypedObserver.lifecycle(this, TypedFacts.ShieldDamageAbsorbed.class,
            fact -> zone == Base.Zone.Play
                && canClaimOncePerTurn(game, this)
                && getId().equals(fact.cardId())
                && fact.amount() > 0,
            fact -> {
              claimOncePerTurn(game, this);
              addAttackAndHealth(1, 1, false);
            }));
  }
}
