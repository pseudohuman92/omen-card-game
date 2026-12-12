package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.*;
import com.visitor.card.properties.Targetable;
import com.visitor.card.containers.*;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.*;
import com.visitor.protocol.Types;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.game.IllegalGameActionException.require;

public final class SpatialDisplacement extends Cantrip {
    private static final int INSIGHT_CAP = 1;

    public SpatialDisplacement(Game game, UUID owner) {
        super(game, "Spatial Displacement", 3, new CounterMap<>(BLUE, 2),
                "Displace target enemy unit or Asset 3.\n{B}{B}{B}{B} - Displace it 4 instead.", owner);
        com.visitor.sets.MulticolorEffects.installInsight(game, this, playable, INSIGHT_CAP);
        playable.addTargetSingleCard(Base.Zone.Both_Play,
                target -> target instanceof Card
                        && Predicates.isEnemy(controller).test(target)
                        && (((Card) target).hasType(CardType.Unit) || ((Card) target).hasType(CardType.Asset)),
                "Choose an enemy unit or Asset.",
                id -> {
                    int depth = game.getKnowledgeCount(controller, BLUE) >= 4 ? 4 : 3;
                    game.displace(id, depth);
                }, false);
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
    public Types.CardP.Builder toCardMessage() {
        com.visitor.sets.MulticolorEffects.syncInsightCost(game, this, playable, INSIGHT_CAP);
        return super.toCardMessage();
    }
}
