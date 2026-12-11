package com.visitor.sets.set2;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;
public final class LastCredit extends Ritual {
    public LastCredit(Game game, UUID owner) {
        super(game, "Desperate Bargain", 2, new CounterMap<>(PURPLE, 1).add(RED, 1),
                "Gain {4} this turn. Draw a card.", owner);
        addIntrinsicPrintedKeyword(Keyword.Debt, 4);
        playable.addResolveEffect(() -> {
            game.addEnergy(controller, 4, true);
            game.draw(controller, 1);
        });
    }
}
