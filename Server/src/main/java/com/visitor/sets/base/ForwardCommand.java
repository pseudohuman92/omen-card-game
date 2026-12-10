package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class ForwardCommand extends Asset {
  public ForwardCommand(Game game, UUID owner) {
    super(
        game,
        "Forward Command",
        4,
        cost(RED, 2, YELLOW, 2),
        "Whenever an allied unit attacks, give another attacking allied unit 2{S} until end of turn.",
        owner);
    triggering.addEventChecker(
        EventChecker.attackChecker(
            game,
            this,
            attackers ->
                zone == Base.Zone.Play
                    && attackers.stream().anyMatch(c -> c.controller.equals(controller)),
            attackers -> {
              for (Card attacker : attackers) {
                if (!attacker.controller.equals(controller)) continue;
                Card unit =
                    chooseOtherAttacker(
                        game,
                        controller,
                        attacker.getId(),
                        attackers,
                        "Choose another attacking allied unit to gain Shield 2.");
                if (unit != null) com.visitor.sets.MulticolorEffects.grantShield(game, controller, unit.getId(), 2, true);
              }
            }));
  }
}
