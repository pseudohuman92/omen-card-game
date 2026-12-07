package com.visitor.sets.base;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;
public final class EmergencyOverdrive extends Ritual {
    public EmergencyOverdrive(Game game, UUID owner) {
        super(game, "Emergency Reserve", 1, new CounterMap<>(RED, 1), "Gain {3} this turn.", owner);
        addIntrinsicKeyword(Keyword.Debt, 3, false);
        playable.addResolveEffect(() -> game.addEnergy(controller, 3, true));
    }
}
