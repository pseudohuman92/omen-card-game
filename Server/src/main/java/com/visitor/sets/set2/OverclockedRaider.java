package com.visitor.sets.set2;

import com.visitor.card.Card;

import com.visitor.game.events.TypedObserver;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class OverclockedRaider extends Unit {
  public OverclockedRaider(Game game, UUID owner) {
    super(
        game,
        "Overclocked Raider",
        3,
        cost(BLUE, 1, RED, 1),
        "Whenever this unit attacks, if you have at least {B}{B}, it gains +2{A}/+0{H} until end of turn.",
        3,
        2,
        0,
        owner,
        Blitz);
    subtypes.add(Human);
    subtypes.add(Raider);
    addObserver(
        TypedObserver.onAttack(this, fact -> { com.visitor.helpers.Arraylist<Card> attackers = game.getAllCardsById(new com.visitor.helpers.Arraylist<>(fact.attackerIds())); return zone == Base.Zone.Play
                    && attackers.hasOne(c -> c.getId().equals(getId()))
                    && game.getKnowledgeCount(controller, BLUE) >= 2; }, fact -> addAttackAndHealth(2, 0, true)));
  }
}
