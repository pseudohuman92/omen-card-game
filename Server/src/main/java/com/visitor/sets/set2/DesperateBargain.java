package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class DesperateBargain extends Ritual {
    public DesperateBargain(Game game, UUID owner) {
        super(game, "Desperate Bargain", 2, KnowledgeCost.of(PURPLE, 1, RED, 1),
                "Gain {4} this turn. Draw a card.", owner);
        addIntrinsicPrintedKeyword(Keyword.Debt, 4);
        playable.addResolveEffect(() -> {
            game.addEnergy(controller, 4, true);
            game.draw(controller, 1);
        });
    }
}
