package com.visitor.sets.base;
import com.visitor.card.Card.Keyword;
import com.visitor.card.Card.CardSubtype;
import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
public final class PactKeeper extends Unit {
 public PactKeeper(Game game, UUID owner) {
  super(game, "Pact Keeper", 3, new CounterMap<>(PURPLE, 2),
   "Whenever you incur Debt, Forecast 1. Gain 1{H}.\nTransform: You repay a total of at least {6} in Debt while this unit is in play. Transform into Exalted Pactkeeper.",
   2, 4, owner);
  subtypes.add(CardSubtype.Demon); subtypes.add(CardSubtype.Occultist);
  addKeyword(Keyword.Transform, false);
 }

    @Override public Card createTransformDestination() {
        return new PactAscendant(game, controller);
    }
}