package com.visitor.sets.base;
import com.visitor.card.Card.Keyword;
import com.visitor.card.Card.CardSubtype;
import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
public final class PactKeeper extends Unit {
 public PactKeeper(Game game, UUID owner) {
  super(game, "Pact Keeper", 3, new CounterMap<>(PURPLE, 2),
   "Whenever you incur Debt, Forecast 1. Gain 1{H}.\nTransform: You repay a total of at least {6} in Debt while this unit is in play. Transform into Exalted Pactkeeper.",
   2, 4, owner);
        addIntrinsicKeyword(com.visitor.card.Card.Keyword.Transform, false);
  subtypes.add(CardSubtype.Demon); subtypes.add(CardSubtype.Occultist);
  triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Debt_Incurred,
   event -> zone == Base.Zone.Play && controller.equals(event.data.get(0)),
   event -> {
    game.forecast(controller, 1);
    game.gainHealth(controller, 1);
   }));
  triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Debt_Repaid,
   event -> zone == Base.Zone.Play && controller.equals(event.data.get(0))
    && !getTransformProgress().isTransformed(),
   event -> {
    getTransformProgress().creditEvent((Integer) event.data.get(1));
    if (getTransformProgress().reached(6))
     game.enqueuePendingTransform(new PendingTransform(this,
      "base.PactKeeper", "base.PactAscendant"));
   }));
 }

    @Override public Card createTransformDestination() {
        return new PactAscendant(game, controller);
    }
}