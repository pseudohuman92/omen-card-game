package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.helpers.Predicates.and;
import static com.visitor.protocol.Types.Knowledge.PURPLE;


public class BloodCommunion extends Cantrip {
    private int sacrificedRemainingHealth = 0;

    public BloodCommunion(Game game, UUID owner) {
        super(game, "Blood Communion", 2,
                new CounterMap<>(PURPLE, 1),
                "Additional Cost — Sacrifice an allied unit.\n" +
                "Gain {H} equal to the sacrificed unit's remaining Health. Draw 2 cards.",
                owner);

        playable.addPlay(withCost -> sacrificedRemainingHealth = 0);
        playable.addTargetSingleUnit(Base.Zone.Play, Predicates.isAllyUnit(this),
                c -> {
                    Card unit = game.getCard(c);
                    sacrificedRemainingHealth = unit != null ? Math.max(0, unit.getHealth()) : 0;
                    game.destroy(c);
                }, "Select an allied unit to sacrifice", true);

        playable.addResolveEffect(() -> {
            if (sacrificedRemainingHealth > 0) {
                game.gainHealth(controller, sacrificedRemainingHealth);
            }
            game.draw(controller, 2);
        });
    }
}
