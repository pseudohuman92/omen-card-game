package com.visitor.sets.base;

import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.RED;

public class CheapShot extends Cantrip {
    public CheapShot(Game game, UUID owner) {
        super(game, "Cheap Shot", 1,
                new CounterMap<>(RED, 1), "Deal 1 damage to up to two target enemy units.",
                owner);

        playable.addTargetMultipleCards(Base.Zone.Both_Play, Predicates.isEnemyUnit(this),
                0, 2, "Choose up to two enemy units.",
                t -> game.dealDamage(getId(), t, 1), false);
    }
}
