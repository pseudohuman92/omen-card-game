package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.Card.Keyword;
import com.visitor.card.Card.CardSubtype;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;
public final class WeaponsDevelopmentFacility extends Asset {
 public WeaponsDevelopmentFacility(Game game, UUID owner) {
  super(game, "Weapons Development Facility", 2, new CounterMap<>(RED, 2),
   "{1}, {Use}: Deal 1 damage to your opponent.\nTransform: At the end of your turn, if you have dealt damage to your opponent on three of your turns while this Asset is in play, transform into Doomsday Arsenal.", owner);
  addKeyword(Keyword.Transform, false);
  activatable.addActivatedAbility(new ActivatedAbility(game, this, 1, text,
   () -> game.dealDamage(getId(), game.getOpponentId(controller), 1)).setDepleting().setSlow());
 }

    @Override public Card createTransformDestination() {
        return new DoomsdayArsenal(game, controller);
    }
}