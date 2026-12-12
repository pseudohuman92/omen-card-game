package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.RED;

import com.visitor.card.Card;
import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import java.util.UUID;

/** Generated-only infrastructure Asset. */
public final class AmmunitionCache extends Asset {
    public AmmunitionCache(Game game, UUID owner) {
        super(game, "Ammunition Cache", 1, KnowledgeCost.red(1),
                "{1}, {Use}: Give target allied unit +1{A}/+0{H} until end of turn.", owner);
        Ability.slow(this, 1, text)
                .depleting()
                .target(Targets.allyUnit("Choose an allied unit."), id -> {
                    Card target = game.getCard(id);
                    if (target != null && target.zone == Game.Zone.Play) {
                        target.addAttackAndHealth(1, 0, true);
                    }
                })
                .register();
    }
}
