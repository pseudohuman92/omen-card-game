package com.visitor.sets.base;

import com.visitor.card.types.Cantrip;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.YELLOW;

public class MassUpgrade extends Ritual {
    public MassUpgrade(Game game, UUID owner) {
        super(game, "Combat Retrofit", 3,
                new CounterMap<>(YELLOW, 1), "Each allied unit gains 1{S}.",
                owner);

        playable.addResolveEffect(() -> {
            game.forEachInZone(controller, Base.Zone.Play, Predicates.isAllyUnit(controller), c -> com.visitor.sets.MulticolorEffects.grantShield(game, controller, c, 1, false));
        });
    }
}
