package com.visitor.sets.base;

import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class ExperimentalBreakthrough extends Ritual {
    private static final int INSIGHT_CAP = 1;

    public ExperimentalBreakthrough(Game game, UUID owner) {
        super(game, "Experimental Breakthrough", 3, new CounterMap<>(BLUE, 2), "Gain {B}. Draw a card.\n" +
                "{B}{B}{B}{B}{B} - Draw an additional card.", owner);
        addIntrinsicPrintedKeyword(Keyword.Forecast, 2);
        com.visitor.sets.MulticolorEffects.installInsight(game, this, playable, INSIGHT_CAP);
        playable.addResolveEffect(() -> {
            boolean fiveBlueBefore = game.getKnowledgeCount(controller, BLUE) >= 5;
            game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId());
            game.draw(controller, fiveBlueBefore ? 2 : 1);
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
