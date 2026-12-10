package com.visitor.sets.base;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class LivingRampart extends Unit {
  public LivingRampart(Game game, UUID owner) {
    super(
        game,
        "Living Rampart",
        2,
        cost(GREEN, 1, YELLOW, 1),
        "Whenever this unit survives combat damage, heal 1{H} from it.",
        1,
        3,
        1,
        owner);
    subtypes.add(Mutant);
    subtypes.add(Guardian);
    triggering.addEventChecker(
        EventChecker.damageChecker(
            game,
            this,
            (source, target, damage) ->
                zone == Base.Zone.Play
                    && getId().equals(target)
                    && damage.combat
                    && damage.amount > 0
                    && getHealth() > 0,
            (source, target, damage) -> heal(1)));
  }
}
