package com.visitor.sets.base;

import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;

public class AbsoluteUnderstanding extends Ritual {
    private static final int INSIGHT_CAP = 3;

    public AbsoluteUnderstanding(Game game, UUID owner) {
        super(game, "Absolute Understanding", 7, new CounterMap<>(BLUE, 4),
                "Gain {B}. Draw 3 cards.\n6{B} - Draw an additional card.", owner);
        MulticolorEffects.installInsight(game, this, playable, INSIGHT_CAP);
        addIntrinsicPrintedKeyword(Keyword.Forecast, 2);
        playable.addResolveEffect(() -> {
            boolean sixBlueBefore = game.getKnowledgeCount(controller, BLUE) >= 6;
            game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId());
            game.draw(controller, sixBlueBefore ? 4 : 3);
        });
    }

    @Override
    public int getCost() {
        return MulticolorEffects.syncInsightCost(game, this, playable, INSIGHT_CAP);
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
    public Types.CardP.Builder toCardMessage() {
        MulticolorEffects.syncInsightCost(game, this, playable, INSIGHT_CAP);
        return super.toCardMessage();
    }
}
