package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.Card.Keyword;
import com.visitor.card.Card.CardSubtype;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.YELLOW;
public final class CitadelConstructionSite extends Asset {
 public CitadelConstructionSite(Game game, UUID owner) {
  super(game, "Citadel Construction Site", 2, new CounterMap<>(YELLOW, 2),
   "{1}, {Use}: Gain 2{S} until end of turn.\nTransform: At the start of your turn, if this Asset has been in play under your control for three complete intervals between the starts of your turns during which you took no Health damage, transform into The Iron Citadel.", owner);
  addKeyword(Keyword.Transform, false);
 }

    @Override public Card createTransformDestination() {
        return new TheIronCitadel(game, controller);
    }
}