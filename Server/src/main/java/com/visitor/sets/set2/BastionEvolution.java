package com.visitor.sets.set2;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class BastionEvolution extends Asset {
  public BastionEvolution(Game game, UUID owner) {
    super(
        game,
        "Reactive Bioarmor",
        4,
        cost(GREEN, 2, YELLOW, 2),
        "Whenever an allied unit survives damage or its Shield absorbs damage, give it +0{A}/+1{H}.",
        owner);
    addObserver(
        TypedObserver.onDamage(this, fact -> zone == Base.Zone.Play && survivingUnit(game, fact.targetId(), fact.actualAmount(), controller), fact -> {
              Card unit = game.getCard(fact.targetId());
              if (unit != null && unit.zone == Base.Zone.Play) unit.addAttackAndHealth(0, 1, false);
            }));
    addObserver(
        TypedObserver.lifecycle(this, TypedFacts.ShieldDamageAbsorbed.class,
            fact -> {
              Card unit = game.getCard(fact.cardId());
              return zone == Base.Zone.Play
                  && unit != null && unit.zone == Base.Zone.Play
                  && unit.hasType(Card.CardType.Unit)
                  && controller.equals(fact.controllerId())
                  && fact.amount() > 0;
            },
            fact -> {
              Card unit = game.getCard(fact.cardId());
              if (unit != null && unit.zone == Base.Zone.Play) unit.addAttackAndHealth(0, 1, false);
            }));
  }
}
