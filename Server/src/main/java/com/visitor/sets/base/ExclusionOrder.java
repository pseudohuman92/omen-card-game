package com.visitor.sets.base;

import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.YELLOW;

public class ExclusionOrder extends Cantrip {
    public ExclusionOrder(Game game, UUID owner) {
        super(game, "Exclusion Order", 2,
                new CounterMap<>(YELLOW, 3),
                "Suppress target enemy unit twice.",
                owner);

        playable.addTargetSingleUnit(Base.Zone.Both_Play, Predicates.isEnemyUnit(this),
                target -> com.visitor.sets.MulticolorEffects.suppress(game, target, 2), "Choose an enemy unit to Suppress twice.", false);
    }
}
