package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;

/** Generated-only Transform destination. */
public final class RealityShaper extends Unit {
    private static final int INSIGHT_CAP = 1;

    public RealityShaper(Game game, UUID owner) {
        super(game, "Reality Shaper", 4, new CounterMap<>(BLUE, 2), "When this unit enters play, gain {B}. Forecast 1.\nThe first time each turn you play another card with Insight, draw a card.", 4, 5, 0, owner);
        MulticolorEffects.registerOncePerTurnReset(game, this, triggering);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Architect);
        MulticolorEffects.installInsight(game, this, playable, INSIGHT_CAP);
        addIntrinsicKeyword(Keyword.Evasive, false);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> zone == Base.Zone.Play && event.data.get(0) instanceof Card && ((Card) event.data.get(0)).getId().equals(getId()),
                event -> {
                    game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId());
                    game.forecast(controller, 1);
                }));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Play_Card,
                event -> zone == Base.Zone.Play
                        && MulticolorEffects.canClaimOncePerTurn(game, this)
                        && event.data.get(0) instanceof Card
                        && ((Card) event.data.get(0)).controller.equals(controller)
                        && !((Card) event.data.get(0)).getId().equals(getId())
                        && ((Card) event.data.get(0)).hasKeyword(Keyword.Insight),
                event -> {
                    MulticolorEffects.claimOncePerTurn(game, this);
                    game.draw(controller, 1);
                }));
    }

    @Override
    public int getCost() {
        return MulticolorEffects.syncInsightCost(game, this, playable, INSIGHT_CAP);
    }

    @Override
    public Types.CardP.Builder toCardMessage() {
        MulticolorEffects.syncInsightCost(game, this, playable, INSIGHT_CAP);
        return super.toCardMessage();
    }
}
