package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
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
        MulticolorEffects.registerOncePerTurnReset(game, this);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Architect);
        MulticolorEffects.installInsight(game, this, playable, INSIGHT_CAP);
        addIntrinsicKeyword(Keyword.Evasive, false);
        addObserver(TypedObserver.lifecycle(this, TypedFacts.CardEnteredPlay.class, event -> zone == Base.Zone.Play && event.cardId().equals(getId()), event -> {
                    game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId());
                    game.forecast(controller, 1);
                }));
        addObserver(TypedObserver.lifecycle(this, TypedFacts.CardPlayed.class, event -> zone == Base.Zone.Play
                        && MulticolorEffects.canClaimOncePerTurn(game, this)
                        && event.controllerId().equals(controller)
                        && !event.cardId().equals(getId())
                        && game.getCard(event.cardId()).hasKeyword(Keyword.Insight), event -> {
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
