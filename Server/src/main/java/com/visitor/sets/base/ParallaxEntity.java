package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.card.Card.Keyword.Evasive;
import static com.visitor.protocol.Types.Knowledge.BLUE;

public class ParallaxEntity extends Unit {
    public ParallaxEntity(Game game, UUID owner) {
        super(game, "Parallax Entity", 7, new CounterMap<>(BLUE, 4),
                "When this unit enters play, draw a card for each {B}{B} you have, up to 3 cards.",
                6, 6, owner, Evasive);
        subtypes.add(CardSubtype.Alien);
        subtypes.add(CardSubtype.Entity);
        addIntrinsicPrintedKeyword(Keyword.Insight, 2);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> zone == Base.Zone.Play && event.data.get(0) == this,
                event -> game.draw(controller,
                        Math.min(3, getPreResolutionKnowledgeCount(BLUE) / 2))));
    }
}
