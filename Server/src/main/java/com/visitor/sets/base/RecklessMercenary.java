package com.visitor.sets.base;
import com.visitor.card.Card.Keyword;
import com.visitor.card.Card.CardSubtype;
import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;
public final class RecklessMercenary extends Unit {
 public RecklessMercenary(Game game, UUID owner) {
  super(game, "Reckless Mercenary", 2, new CounterMap<>(RED, 1),
   "Transform: This unit has dealt a total of at least 8 attack damage to your opponent. Transform into Infamous Mercenary.",
   4, 3, owner);
        addIntrinsicKeyword(com.visitor.card.Card.Keyword.Transform, false);
  subtypes.add(CardSubtype.Human); subtypes.add(CardSubtype.Mercenary);
  addIntrinsicPrintedKeyword(Keyword.Debt, 3);
  addIntrinsicKeyword(Keyword.Blitz, false);
  triggering.addEventChecker(EventChecker.dealCombatDamageChecker(game, this,
   (source, target, damage) -> zone == Base.Zone.Play
    && !getTransformProgress().isTransformed()
    && game.getOpponentId(controller).equals(target) && damage.amount > 0,
   (source, target, damage) -> {
    getTransformProgress().creditEvent(damage.amount);
    if (getTransformProgress().reached(8))
     game.enqueuePendingTransform(new PendingTransform(this,
      "base.RecklessMercenary", "base.InfamousMercenary"));
   }));
 }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new InfamousMercenary(game, controller);
    }

}