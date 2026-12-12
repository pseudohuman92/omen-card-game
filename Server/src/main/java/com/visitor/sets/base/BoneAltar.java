package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.PURPLE;

import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import java.util.UUID;

/** Generated-only infrastructure Asset. */
public final class BoneAltar extends Asset {
    public BoneAltar(Game game, UUID owner) {
        super(game, "Bone Altar", 1, KnowledgeCost.purple(1),
                "{Use}, Sacrifice an allied unit: Forecast 1.", owner);
        Ability.slow(this, 0, text)
                .depleting()
                .cost(Targets.allyUnit("Sacrifice an allied unit."), game::destroy)
                .effect(() -> game.forecast(controller, 1))
                .register();
    }
}
