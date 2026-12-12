package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Queries;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.properties.Targetable;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;
import java.util.function.Predicate;

public final class FuneralSentinel extends Unit {
  public FuneralSentinel(Game game, UUID owner) {
    super(
        game,
        "Funeral Sentinel",
        2,
        KnowledgeCost.of(PURPLE, 1, YELLOW, 1),
        "When this unit dies, return target unit card with cost {1} or less from your discard pile to your hand.",
        2,
        2,
        1,
        owner);
    subtypes.add(Human);
    subtypes.add(Sentinel);
    TriggerDsl.onSelfDeath(this, () -> {
      if (Queries.cardsInZone(game, controller, Base.Zone.Discard_Pile,
          c -> c.hasType(CardType.Unit) && controller.equals(c.controller) && c.getPrintedCost() <= 1).isEmpty()) {
        return;
      }
      Predicate<Targetable> valid = target -> target instanceof Card
          && ((Card) target).hasType(CardType.Unit)
          && controller.equals(((Card) target).controller)
          && ((Card) target).getPrintedCost() <= 1;
      UUID id = game.selectFromZone(
          controller, Base.Zone.Discard_Pile, valid, 1, 1,
          "Choose a unit card costing 1 or less to return to your hand.").get(0);
      Card chosen = game.getCard(id);
      if (chosen != null && chosen.zone == Base.Zone.Discard_Pile && valid.test(chosen)) {
        MulticolorEffects.returnFromDiscardToHand(game, controller, chosen);
      }
    });
  }
}
