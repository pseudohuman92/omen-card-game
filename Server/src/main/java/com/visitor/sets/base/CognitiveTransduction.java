package com.visitor.sets.base;

import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class CognitiveTransduction extends Cantrip {
    private static final int INSIGHT_CAP = 1;

    public CognitiveTransduction(Game game, UUID owner) {
        super(game, "Cognitive Transduction", 2, new CounterMap<>(BLUE, 2),
                "Gain {1} this turn for each {B} you have, up to {4}.\n" +
                "6{B} - Draw a card.", owner);
        com.visitor.sets.MulticolorEffects.installInsight(game, this, playable, INSIGHT_CAP);
        playable.addResolveEffect(() -> {
            int blue = game.getKnowledgeCount(controller, BLUE);
            game.addEnergy(controller, Math.min(4, blue), true);
            if (blue >= 6) game.draw(controller, 1);
        });
    }

    @Override
    public int getCost() {
        return com.visitor.sets.MulticolorEffects.syncInsightCost(game, this, playable, INSIGHT_CAP);
    }

    @Override
    public int getKeywordValue(Keyword keyword) {
        if (keyword == Keyword.Insight) return INSIGHT_CAP;
        return super.getKeywordValue(keyword);
    }

    @Override
    public CounterMap<Keyword> getKeywords() {
        CounterMap<Keyword> result = super.getKeywords();
        result.put(Keyword.Insight, INSIGHT_CAP);
        return result;
    }

    @Override
    public com.visitor.protocol.Types.CardP.Builder toCardMessage() {
        com.visitor.sets.MulticolorEffects.syncInsightCost(game, this, playable, INSIGHT_CAP);
        return super.toCardMessage();
    }
}
