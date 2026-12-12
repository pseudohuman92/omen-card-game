package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import java.util.UUID;

public final class VanguardCaptain extends Unit {
  public VanguardCaptain(Game game, UUID owner) {
    super(
        game,
        "Vanguard Captain",
        3,
        KnowledgeCost.of(RED, 1, YELLOW, 1),
        "Whenever this unit attacks, give each other attacking allied unit +1{A}/+0{H} until end of turn.",
        3,
        3,
        0,
        owner);
    subtypes.add(Human);
    subtypes.add(Commander);
    TriggerDsl.onSelfAttack(this, fact -> {
      for (Card unit : game.getAllCardsById(new Arraylist<>(fact.attackerIds()))) {
        if (unit != null && !unit.getId().equals(getId())
            && unit.zone == Base.Zone.Play && controller.equals(unit.controller)
            && unit.hasType(CardType.Unit)) {
          unit.addAttackAndHealth(1, 0, true);
        }
      }
    });
  }
}
