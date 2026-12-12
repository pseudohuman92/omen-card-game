package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.YELLOW;

import com.visitor.card.Card;
import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;

/** Generated-only infrastructure Asset. */
public final class ShieldStation extends Asset {
    public ShieldStation(Game game, UUID owner) {
        super(game, "Shield Station", 1, KnowledgeCost.yellow(1),
                "{1}, {Use}: Give target allied unit 1{S} until end of turn.", owner);
        Ability.slow(this, 1, text)
                .depleting()
                .target(Targets.allyUnit("Choose an allied unit."), id -> {
                    Card target = game.getCard(id);
                    if (target != null && target.zone == Game.Zone.Play) {
                        MulticolorEffects.grantShield(game, controller, target.getId(), 1, true);
                    }
                })
                .register();
    }
}
