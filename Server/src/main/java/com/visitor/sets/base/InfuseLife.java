package com.visitor.sets.base;

import com.visitor.card.types.Cantrip;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.helpers.Predicates.and;
import static com.visitor.protocol.Types.Knowledge.PURPLE;


public class InfuseLife extends Cantrip {
    int x = 0;
    public InfuseLife(Game game, UUID owner) {
        super(game, "Infuse Life", 2,
                new CounterMap<>(PURPLE, 1),
                "Additional Cost — Destroy an allied unit.\nAll allied units gain +X/+X, where X is the " +
                        "destroyed unit's Health.",
                owner);

        playable.addTargetSingleUnit(Base.Zone.Play, Predicates.isAlly(controller),
                c -> {
                    x = game.getCard(c).getHealth();
                    game.destroy(c);
                }, "Select unit to sacrifice", true);

        playable.addResolveEffect(() -> game.forEachInZone(controller, Base.Zone.Play, Predicates.isAllyUnit(controller), c -> game.addAttackAndHealth(c, x, x, false)));
    }
}
