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

public final class CognitiveSuppression extends Cantrip {
    private static final int INSIGHT_CAP = 1;

    public CognitiveSuppression(Game game, UUID owner) {
        super(game, "Cognitive Suppression", 3, new CounterMap<>(BLUE, 2),
                "Give target enemy unit -3{A}/-0{H} until end of turn.\n" +
                "{B}{B}{B}{B} - That unit cannot attack or block during its controller's next turn.", owner);
        com.visitor.sets.MulticolorEffects.installInsight(game, this, playable, INSIGHT_CAP);
        playable.addTargetSingleUnit(Base.Zone.Both_Play, Predicates.isEnemyUnit(controller), id -> {
            Card unit = game.getCard(id);
            if (unit == null || unit.zone != Base.Zone.Play) return;
            unit.damagable.reduceAttackUntilEndOfTurn(3);
            if (game.getKnowledgeCount(controller, BLUE) >= 4)
                unit.damagable.lockDuringNextControllerTurn();
        }, "Choose an enemy unit.", false);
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
