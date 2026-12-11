package com.visitor.sets.set2;

import com.visitor.game.events.TypedObserver;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class ShieldedSkirmisher extends Unit {
  public ShieldedSkirmisher(Game game, UUID owner) {
    super(
        game,
        "Shielded Skirmisher",
        2,
        cost(RED, 1, YELLOW, 1),
        "Whenever this unit attacks, give another attacking allied unit 1{S} until end of turn.",
        2,
        2,
        1,
        owner,
        Blitz);
    subtypes.add(Human);
    subtypes.add(Soldier);
    addObserver(
        TypedObserver.onAttack(this, fact -> { com.visitor.helpers.Arraylist<Card> attackers = game.getAllCardsById(new com.visitor.helpers.Arraylist<>(fact.attackerIds())); return zone == Base.Zone.Play && attackers.hasOne(c -> c.getId().equals(getId())); }, fact -> { com.visitor.helpers.Arraylist<Card> attackers = game.getAllCardsById(new com.visitor.helpers.Arraylist<>(fact.attackerIds())); Card unit =
                  chooseOtherAttacker(
                      game,
                      controller,
                      getId(),
                      fact.attackerIds(),
                      "Choose another attacking allied unit to gain Shield 1.");
              if (unit != null) com.visitor.sets.MulticolorEffects.grantShield(game, controller, unit.getId(), 1, true); }));
  }
}
