package com.visitor.sets.base;

import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Generated-only infrastructure Asset. */
public final class BoneAltar extends Asset {
    public BoneAltar(Game game, UUID owner) {
        super(game, "Bone Altar", 1, new CounterMap<>(PURPLE, 1), "{Use}, Sacrifice an allied unit: Forecast 1.", owner);
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 0, text)
                .addTargeting(Game.Zone.Play, c -> Predicates.isAllyUnit(controller).test(c)
                        && Predicates.isUnit(c), 1, 1, "Sacrifice an allied unit.", game::destroy, true)
                .addAbility("Forecast 1", () -> game.forecast(controller, 1), false)
                .setDepleting().setSlow());
    }
}
