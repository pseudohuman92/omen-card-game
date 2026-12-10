package com.visitor.sets.base;

import com.visitor.card.types.Cantrip;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.YELLOW;

public class ShieldDome extends Cantrip {
    public ShieldDome(Game game, UUID owner) {
        super(game, "Shield Dome", 3,
                new CounterMap<>(YELLOW, 2), "Each allied unit gains 2{S} until end of turn.",
                owner);

        playable.addResolveEffect(() -> {
            game.forEachInZone(controller, Base.Zone.Play, Predicates.isAllyUnit(controller), c -> com.visitor.sets.MulticolorEffects.grantShield(game, controller, c, 2, true));
        });
    }
}
