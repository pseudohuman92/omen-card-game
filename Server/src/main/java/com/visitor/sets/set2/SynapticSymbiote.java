package com.visitor.sets.set2;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;

public final class SynapticSymbiote extends Unit {
  public SynapticSymbiote(Game game, UUID owner) {
    super(
        game,
        "Synaptic Symbiote",
        2,
        cost(BLUE, 1, GREEN, 1),
        "When this unit enters play, gain {B}.\n"
            + "The first time each turn you gain knowledge, give this unit +1{A}/+1{H}.",
        1,
        2,
        0,
        owner);
    subtypes.add(Mutant);
    subtypes.add(Researcher);
    oncePerTurn(game, this, TypedFacts.KnowledgeGained.class,
        event -> zone == Base.Zone.Play && controller.equals(event.playerId()),
        event -> addAttackAndHealth(1, 1, false));
    addObserver(TypedObserver.on(this, TypedFacts.CardEnteredPlay.class, event -> zone == Base.Zone.Play && event.cardId().equals(getId()), event -> game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId())));
  }
}
