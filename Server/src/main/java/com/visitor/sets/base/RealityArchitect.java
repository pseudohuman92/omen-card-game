package com.visitor.sets.base;


import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class RealityArchitect extends Unit {
    public RealityArchitect(Game game, UUID owner) {
        super(game, "Reality Architect", 4, new CounterMap<>(BLUE, 2),
                "When this unit enters play, gain {B}.\n" +
                "{B}{B}{B}{B}{B} - Forecast 1.\n" +
                "Transform: You play three other cards with Insight while this unit is in play. Transform into Reality Shaper.",
                3, 4, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Architect);
        addIntrinsicPrintedKeyword(Keyword.Insight, 1);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Play_Card,
                event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && ((Card) event.data.get(0)).controller.equals(controller)
                        && !((Card) event.data.get(0)).getId().equals(getId())
                        && ((Card) event.data.get(0)).hasKeyword(Keyword.Insight),
                event -> {
                    getTransformProgress().creditEvent(1);
                    if (getTransformProgress().reached(3))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.RealityArchitect", "base.RealityShaper"));
                }));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> zone == Base.Zone.Play && event.data.get(0) == this,
                event -> {
                    boolean fiveBlueBefore = getPreResolutionKnowledgeCount(BLUE) >= 5;
                    game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId());
                    if (fiveBlueBefore)
                        game.forecast(controller, 1);
                }));
    }

    @Override public Card createTransformDestination() {
        return new RealityShaper(game, controller);
    }
}
