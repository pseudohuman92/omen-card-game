package com.visitor.sets.base;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.properties.Targetable;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;
import java.util.function.Predicate;

public final class FuneralSentinel extends Unit {
  public FuneralSentinel(Game game, UUID owner) {
    super(
        game,
        "Funeral Sentinel",
        2,
        cost(PURPLE, 1, YELLOW, 1),
        "When this unit dies, return target unit card with cost {1} or less from your discard pile to your hand.",
        2,
        3,
        1,
        owner);
    subtypes.add(Human);
    subtypes.add(Sentinel);
    triggering.addEventChecker(
        EventChecker.selfDeathChecker(
            game,
            this,
            () -> {
              Predicate<Targetable> valid =
                  target ->
                      target instanceof Card
                          && ((Card) target).hasType(CardType.Unit)
                          && controller.equals(((Card) target).controller)
                          && ((Card) target).getPrintedCost() <= 1;
              if (game.getAllFrom(controller, Base.Zone.Discard_Pile, valid).isEmpty()) return;
              UUID id =
                  game.selectFromZone(
                          controller,
                          Base.Zone.Discard_Pile,
                          valid,
                          1,
                          1,
                          "Choose a unit card costing 1 or less to return to your hand.")
                      .get(0);
              Card chosen = game.getCard(id);
              if (chosen != null && chosen.zone == Base.Zone.Discard_Pile && valid.test(chosen)) {
                com.visitor.sets.MulticolorEffects.returnFromDiscardToHand(game, controller, chosen);
              }
            }));
  }
}
