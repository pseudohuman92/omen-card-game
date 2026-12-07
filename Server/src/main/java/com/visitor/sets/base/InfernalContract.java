package com.visitor.sets.base;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
/** Debt is incurred and Forecast completes before this Action's draw effect. */
public final class InfernalContract extends Ritual {
    public InfernalContract(Game game, UUID owner) {
        super(game, "Infernal Contract", 1, new CounterMap<>(PURPLE, 1), "Draw 2 cards.", owner);
        addIntrinsicPrintedKeyword(Keyword.Debt, 3);
        addIntrinsicPrintedKeyword(Keyword.Forecast, 1);
        playable.addResolveEffect(() -> game.draw(controller, 2));
    }
}
