package com.visitor.sets.base;

import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;

/** Generated-only infrastructure Asset. */
public final class IncubationPod extends Asset {
    public IncubationPod(Game game, UUID owner) {
        super(game, "Incubation Pod", 1, new CounterMap<>(GREEN, 1), "{1}, {Use}: Heal 1{H} from target allied unit.", owner);
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 1, text)
                .addTargeting(Game.Zone.Play, Predicates.isAllyUnit(controller), 1, 1,
                        "Choose an allied unit.", id -> { com.visitor.card.Card target = game.getCard(id); if (target != null && target.zone == Game.Zone.Play) target.heal(1); }, false)
                .setDepleting().setSlow());
    }
}
