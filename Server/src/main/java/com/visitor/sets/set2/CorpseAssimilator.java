package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class CorpseAssimilator extends Unit {
  public CorpseAssimilator(Game game, UUID owner) {
    super(
        game,
        "Corpse Assimilator",
        3,
        KnowledgeCost.of(GREEN, 1, PURPLE, 1),
        "{1}, {Use}, Purge a unit card from your discard pile: Give this unit +1{A}/+1{H}.",
        2,
        3,
        0,
        owner);
    subtypes.add(Mutant);
    subtypes.add(Scavenger);
    Ability.slow(this, 1, text)
        .depleting()
        .cost(
            Targets.inZone(Base.Zone.Discard_Pile, "Purge a unit card from your discard pile.",
                (src, c) -> Predicates.isAllyUnit(src.controller).test(c) && Predicates.isUnit(c)),
            id -> game.purge(controller, id))
        .effect(() -> {
          if (zone == Base.Zone.Play && getHealth() > 0) addAttackAndHealth(1, 1, false);
        })
        .register();
  }
}
