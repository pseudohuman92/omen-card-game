package com.visitor.sets.base;

import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;
import static com.visitor.card.Card.Keyword.Evasive;
import static com.visitor.protocol.Types.Knowledge.BLUE;

public class ParallaxEntity extends Unit {
    private static final int INSIGHT_CAP = 2;

    public ParallaxEntity(Game game, UUID owner) {
        super(game, "Parallax Entity", 7, new CounterMap<>(BLUE, 4),
                "When this unit enters play, draw a card for each {B}{B} you have, up to 3 cards.",
                6, 6, owner, Evasive);
        subtypes.add(CardSubtype.Alien);
        subtypes.add(CardSubtype.Entity);
        MulticolorEffects.installInsight(game, this, playable, INSIGHT_CAP);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> zone == Base.Zone.Play && event.data.get(0) == this,
                event -> game.draw(controller,
                        Math.min(3, game.getKnowledgeCount(controller, BLUE) / 2))));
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
