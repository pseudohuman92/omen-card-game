package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.protocol.Types.Knowledge;
import java.util.UUID;

public final class AcceleratedMutation extends Ritual {
    public AcceleratedMutation(Game game, UUID owner) {
        super(game, "Accelerated Mutation", 2, new CounterMap<>(Knowledge.GREEN, 1),
                "Give an allied unit +1{A}/+2{H}. Heal 2{H} from it.", owner);
        playable.addTargetSingleUnit(Base.Zone.Both_Play, Predicates.isAllyUnit(controller), id -> {
            Card target = game.getCard(id);
            if (target != null && target.zone == Base.Zone.Play && target.controller.equals(controller)) {
                target.addAttackAndHealth(1, 2, false);
                game.heal(id, 2);
            }
        }, "Choose an allied unit.", false);
    }
}
