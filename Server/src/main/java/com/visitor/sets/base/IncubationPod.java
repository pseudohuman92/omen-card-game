package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.GREEN;

import com.visitor.card.Card;
import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import java.util.UUID;

/** Generated-only infrastructure Asset. */
public final class IncubationPod extends Asset {
    public IncubationPod(Game game, UUID owner) {
        super(game, "Incubation Pod", 1, KnowledgeCost.green(1),
                "{1}, {Use}: Heal 1{H} from target allied unit.", owner);
        Ability.slow(this, 1, text)
                .depleting()
                .target(Targets.allyUnit("Choose an allied unit."), id -> {
                    Card target = game.getCard(id);
                    if (target != null && target.zone == Game.Zone.Play) {
                        target.heal(1);
                    }
                })
                .register();
    }
}
