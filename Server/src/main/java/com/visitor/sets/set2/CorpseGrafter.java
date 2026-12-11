package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class CorpseGrafter extends Unit {
  public CorpseGrafter(Game game, UUID owner) {
    super(
        game,
        "Corpse Assimilator",
        3,
        cost(GREEN, 1, PURPLE, 1),
        "{1}, {Use}, Purge a unit card from your discard pile: Give this unit +1{A}/+1{H}.",
        2,
        3,
        0,
        owner);
    subtypes.add(Mutant);
    subtypes.add(Scavenger);
    activatable.addActivatedAbility(
        new ActivatedAbility(game, this, 1, text)
            .addTargeting(
                Base.Zone.Discard_Pile,
                c -> Predicates.isAllyUnit(controller).test(c) && Predicates.isUnit(c),
                1,
                1,
                "Purge a unit card from your discard pile.",
                id -> game.purge(controller, id),
                true)
            .addAbility(
                "Give this unit +1{A}/+1{H}.",
                () -> {
                  if (zone == Base.Zone.Play && getHealth() > 0) addAttackAndHealth(1, 1, false);
                },
                false)
            .setDepleting()
            .setSlow());
  }
}
