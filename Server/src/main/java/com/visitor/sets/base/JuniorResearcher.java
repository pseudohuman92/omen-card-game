package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class JuniorResearcher extends Unit {
    public JuniorResearcher(Game game, UUID owner) {
        super(game, "Junior Researcher", 1, new CounterMap<>(BLUE, 1), "When this unit enters play, gain {B}.", 1, 1, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Researcher);
        addObserver(TypedObserver.on(this, TypedFacts.CardEnteredPlay.class, event -> zone == Base.Zone.Play && event.cardId().equals(getId()), event -> game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId())));
    }
}
