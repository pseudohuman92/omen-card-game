package com.visitor.sets.base;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class ArmoredSurvivor extends Unit {
  public ArmoredSurvivor(Game game, UUID owner) {
    super(
        game,
        "Armored Survivor",
        3,
        cost(GREEN, 1, YELLOW, 1),
        "Whenever this unit survives damage, give it +1{A}/+1{H}.",
        2,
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
                    && damage.amount > 0
                    && getHealth() > 0,
            (source, target, damage) -> addAttackAndHealth(1, 1, false)));
  }
}
