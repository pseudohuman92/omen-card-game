package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.protocol.Types.Knowledge;
import java.util.UUID;

public final class ExperimentalSerum extends Ritual {
    public ExperimentalSerum(Game game, UUID owner) {
        super(game, "Mutagenic Serum", 2, new CounterMap<>(Knowledge.GREEN, 2),
                "Deal 1 damage to an allied unit. If it survives, give it +2{A}/+2{H}.", owner);
        playable.addTargetSingleUnit(Base.Zone.Both_Play, Predicates.isAllyUnit(controller), id -> {
            Card target = game.getCard(id);
            if (target == null || target.zone != Base.Zone.Play || !target.controller.equals(controller)) return;
            game.dealDamage(getId(), id, new Damage(1, true, false));
            if (target.zone == Base.Zone.Play && target.getHealth() > 0)
                target.addAttackAndHealth(2, 2, false);
        }, "Choose an allied unit.", false);
    }
}
