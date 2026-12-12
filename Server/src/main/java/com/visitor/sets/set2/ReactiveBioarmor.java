package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class ReactiveBioarmor extends Asset {
  public ReactiveBioarmor(Game game, UUID owner) {
    super(
        game,
        "Reactive Bioarmor",
        4,
        KnowledgeCost.of(GREEN, 2, YELLOW, 2),
        "Whenever an allied unit survives damage or its Shield absorbs damage, give it +0{A}/+1{H}.",
        owner);
    TriggerDsl.onDamageInPlay(
        this,
        fact -> survivingUnit(game, fact.targetId(), fact.actualAmount(), controller),
        fact -> {
          Card unit = game.getCard(fact.targetId());
          if (unit != null && unit.zone == Base.Zone.Play) unit.addAttackAndHealth(0, 1, false);
        });
    TriggerDsl.onWhenInPlay(
        this,
        TypedFacts.ShieldDamageAbsorbed.class,
        fact -> {
          Card unit = game.getCard(fact.cardId());
          return unit != null && unit.zone == Base.Zone.Play
              && unit.hasType(Card.CardType.Unit)
              && controller.equals(fact.controllerId())
              && fact.amount() > 0;
        },
        fact -> {
          Card unit = game.getCard(fact.cardId());
          if (unit != null && unit.zone == Base.Zone.Play) unit.addAttackAndHealth(0, 1, false);
        }).asLifecycle();
  }
}
