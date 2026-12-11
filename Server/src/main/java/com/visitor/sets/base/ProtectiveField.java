package com.visitor.sets.base;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Game;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.YELLOW;

public class ProtectiveField extends Cantrip {
    public ProtectiveField(Game game, UUID owner) {
        super(game, "Protective Field", 1,
                KnowledgeCost.yellow(1),
                "Give target allied unit 1{S} until end of turn.\n" +
                "{Y}{Y} - Give it 1{S} instead.",
                owner);

        Targets.addEffect(this, Targets.allyUnit(""),
                t -> com.visitor.sets.MulticolorEffects.grantShield(
                        game, controller, t, 1, game.getKnowledgeCount(controller, YELLOW) < 2));
    }
}
