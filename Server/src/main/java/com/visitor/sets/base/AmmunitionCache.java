package com.visitor.sets.base;

import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;

/** Generated-only infrastructure Asset. */
public final class AmmunitionCache extends Asset {
    public AmmunitionCache(Game game, UUID owner) {
        super(game, "Ammunition Cache", 1, new CounterMap<>(RED, 1), "{1}, {Use}: Give target allied unit +1{A}/+0{H} until end of turn.", owner);
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 1, text)
                .addTargeting(Game.Zone.Play, Predicates.isAllyUnit(controller), 1, 1,
                        "Choose an allied unit.", id -> { com.visitor.card.Card target = game.getCard(id); if (target != null && target.zone == Game.Zone.Play) target.addAttackAndHealth(1, 0, true); }, false)
                .setDepleting().setSlow());
    }
}
