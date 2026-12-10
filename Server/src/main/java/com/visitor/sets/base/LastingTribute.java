package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class LastingTribute extends Ritual {
  public LastingTribute(Game game, UUID owner) {
    super(
        game,
        "Final Tribute",
        3,
        cost(PURPLE, 2, YELLOW, 1),
        "Additional Cost — Sacrifice an allied unit.\n" +
                "Give up to two other allied units 2{S} until end of turn. Draw a card.",
        owner);
    playable.addTargetSingleUnit(
        Base.Zone.Play,
        Predicates.isAllyUnit(controller),
        game::destroy,
        "Choose an allied unit to sacrifice.",
        true);
    playable.addResolveEffect(
        () -> {
          int available =
              game.getAllFrom(controller, Base.Zone.Play, Predicates.isAllyUnit(controller)).size();
          if (available > 0) {
            for (UUID id :
                game.selectFromZone(
                    controller,
                    Base.Zone.Play,
                    Predicates.isAllyUnit(controller),
                    0,
                    Math.min(2, available),
                    "Choose up to two other allied units to gain Shield 2.")) {
              Card unit = game.getCard(id);
              if (unit != null && unit.zone == Base.Zone.Play) com.visitor.sets.MulticolorEffects.grantShield(game, controller, unit.getId(), 2, true);
            }
          }
          game.draw(controller, 1);
        });
  }
}
