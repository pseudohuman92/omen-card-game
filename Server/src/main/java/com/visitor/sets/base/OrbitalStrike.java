package com.visitor.sets.base;

import com.visitor.card.types.Cantrip;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.YELLOW;

public class OrbitalStrike extends Ritual {
    public OrbitalStrike(Game game, UUID owner) {
        super(game, "Orbital Strike", 5,
                new CounterMap<>(YELLOW, 3),
                "Destroy all units without Shield, then remove all {S} from remaining units and deplete them.",
                owner);
        playable.addResolveEffect(() -> {
            game.forEachInZone(controller, Base.Zone.Both_Play, Predicates::isUnit, id -> {
                com.visitor.card.Card unit = game.getCard(id);
                if (unit != null && unit.zone == Base.Zone.Play && unit.getShields() <= 0) {
                    game.destroy(id);
                }
            });
            game.forEachInZone(controller, Base.Zone.Both_Play, Predicates::isUnit, id -> {
                com.visitor.card.Card unit = game.getCard(id);
                if (unit != null && unit.zone == Base.Zone.Play) {
                    if (unit.getShields() > 0) {
                        unit.removeShields(unit.getShields());
                    }
                    unit.deplete();
                }
            });
        });
    }
}
