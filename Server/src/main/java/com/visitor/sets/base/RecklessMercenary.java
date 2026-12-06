package com.visitor.sets.base;
import com.visitor.card.Card.Keyword;
import com.visitor.card.Card.CardSubtype;
import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;
public final class RecklessMercenary extends Unit {
 public RecklessMercenary(Game game, UUID owner) {
  super(game, "Reckless Mercenary", 2, new CounterMap<>(RED, 1),
   "Transform: This unit has dealt a total of at least 8 attack damage to your opponent. Transform into Infamous Mercenary.",
   4, 3, owner);
  subtypes.add(CardSubtype.Human); subtypes.add(CardSubtype.Mercenary);
  addKeyword(Keyword.Blitz, false);
  addKeyword(Keyword.Trample, false); addKeyword(Keyword.Transform, false);
 }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new InfamousMercenary(game, controller);
    }

}