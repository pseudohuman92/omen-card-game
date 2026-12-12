package com.visitor.sets.base;

import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.YELLOW;

public class ForcedWithdrawal extends Cantrip {

    public ForcedWithdrawal(Game game, UUID owner) {
        super(game, "Forced Withdrawal", 2,
                new CounterMap<>(YELLOW, 1),
                "Return target allied unit to your hand. Draw a card.\n{Y}{Y}{Y} - Mobilize 1.",
                owner);

        playable.addTargetSingleUnit(Base.Zone.Play, Predicates.isAllyUnit(this),
                target -> {
                    game.returnToHand(target);
                    game.draw(controller, 1);
                    if (game.getKnowledgeCount(controller, YELLOW) >= 3) {
                        game.mobilize(controller, getId(), 1);
                    }
                },
                "Select an allied unit to return.", false);
    }
}
