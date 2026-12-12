package com.visitor.sets.base;

import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.protocol.Types;

import java.util.UUID;

public class IncendiaryStrike extends Ritual {
    public IncendiaryStrike(Game game, UUID owner) {
        super(game, "Incendiary Strike", 2,
                new CounterMap<>(Types.Knowledge.RED, 1),
                "Deal damage to any enemy equal to the number of {R} you have.",
                owner);

        playable.addTargetSingleUnitOrPlayer(Base.Zone.Both_Play_With_Players, Predicates.isEnemy(this),
                t -> game.dealDamage(getId(), t, game.getKnowledgeCount(controller, Types.Knowledge.RED)), false);
    }
}
