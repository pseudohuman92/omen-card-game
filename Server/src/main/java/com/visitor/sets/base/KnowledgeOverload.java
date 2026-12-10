package com.visitor.sets.base;

import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class KnowledgeOverload extends Ritual {
    public KnowledgeOverload(Game game, UUID owner) {
        super(game, "Neural Overload", 4, new CounterMap<>(BLUE, 3),
                "Return target enemy unit to its controller's hand.\n" +
                "{B}{B}{B}{B}{B} - Put that unit on top of its controller's deck instead.", owner);
        addIntrinsicPrintedKeyword(Keyword.Forecast, 1);
        playable.addTargetSingleUnit(Base.Zone.Both_Play,
                Predicates.isEnemyUnit(controller),
                target -> {
                    if (game.getKnowledgeCount(controller, BLUE) >= 5)
                        game.putToTopOfDeck(target);
                    else
                        game.returnToHand(target);
                },
                "Choose an enemy unit.", false);
    }
}
