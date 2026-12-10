package com.visitor.sets.base;

import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.YELLOW;

public class ProtectiveField extends Cantrip {
    public ProtectiveField(Game game, UUID owner) {
        super(game, "Protective Field", 1,
                new CounterMap<>(YELLOW, 1),
                "Target allied unit gains 1{S} until end of turn.\n" +
                "{Y}{Y} - That unit gains 1{S} instead.",
                owner);

        playable.addTargetSingleUnit(Base.Zone.Both_Play, Predicates.isAlly(controller),
                t -> com.visitor.sets.MulticolorEffects.grantShield(game, controller, t, 1, game.getKnowledgeCount(controller, YELLOW) < 2), "", false);
    }
}
