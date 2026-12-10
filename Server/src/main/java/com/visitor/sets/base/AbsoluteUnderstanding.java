package com.visitor.sets.base;

import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class AbsoluteUnderstanding extends Ritual {
    public AbsoluteUnderstanding(Game game, UUID owner) {
        super(game, "Absolute Understanding", 7, new CounterMap<>(BLUE, 4),
                "Gain {B}. Draw 3 cards.\n6{B} - Draw an additional card.", owner);
        addIntrinsicPrintedKeyword(Keyword.Insight, 3);
        addIntrinsicPrintedKeyword(Keyword.Forecast, 2);
        playable.addResolveEffect(() -> {
            boolean sixBlueBefore = getPreResolutionKnowledgeCount(BLUE) >= 6;
            game.addKnowledge(controller, new CounterMap<>(BLUE, 1), getId());
            game.draw(controller, sixBlueBefore ? 4 : 3);
        });
    }
}
