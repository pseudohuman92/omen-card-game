package com.visitor.sets.base;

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

public final class VanguardCaptain extends Unit {
  public VanguardCaptain(Game game, UUID owner) {
    super(
        game,
        "Vanguard Captain",
        3,
        cost(RED, 1, YELLOW, 1),
        "Whenever this unit attacks, give each other attacking allied unit +1{A}/+0{H} until end of turn.",
        3,
        3,
        0,
        owner);
    subtypes.add(Human);
    subtypes.add(Commander);
    addObserver(
        TypedObserver.onAttack(this, fact -> { com.visitor.helpers.Arraylist<Card> attackers = game.getAllCardsById(new com.visitor.helpers.Arraylist<>(fact.attackerIds())); return zone == Base.Zone.Play && attackers.hasOne(c -> c.getId().equals(getId())); }, fact -> { com.visitor.helpers.Arraylist<Card> attackers = game.getAllCardsById(new com.visitor.helpers.Arraylist<>(fact.attackerIds())); for (Card unit : attackers) {
                if (unit != null && !unit.getId().equals(getId())
                    && unit.zone == Base.Zone.Play && controller.equals(unit.controller)
                    && unit.hasType(CardType.Unit)) {
                  unit.addAttackAndHealth(1, 0, true);
                }
              } }));
  }
}
