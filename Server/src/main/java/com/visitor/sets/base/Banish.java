package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.YELLOW;

public class Banish extends Cantrip {
    private int suppressedOnResolve;

    public Banish(Game game, UUID owner) {
        super(game, "Interdiction", 3,
                new CounterMap<>(YELLOW, 2),
                "Suppress target enemy unit.\n{Y}{Y}{Y}{Y} - Suppress up to two target enemy units instead.",
                owner);

        playable.addPlay(withCost -> suppressedOnResolve = 0);
        playable.addTargetDynamicCards(
                Base.Zone.Both_Play,
                Predicates.isEnemyUnit(controller),
                () -> game.getKnowledgeCount(controller, YELLOW) >= 4 ? 0 : 1,
                () -> game.getKnowledgeCount(controller, YELLOW) >= 4 ? 2 : 1,
                "Select enemy unit(s) to Suppress",
                id -> {
                    int cap = getPreResolutionKnowledgeCount(YELLOW) >= 4 ? 2 : 1;
                    if (suppressedOnResolve >= cap) return;
                    Card unit = game.getCard(id);
                    if (unit != null && unit.zone == Base.Zone.Play && Predicates.isEnemyUnit(controller).test(unit)) {
                        game.suppress(id);
                        suppressedOnResolve++;
                    }
                },
                false);
    }
}
