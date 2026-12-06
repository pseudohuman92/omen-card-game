package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;

/** Generated-only concrete destination for QuantumTechnician. */
public final class QuantumEngineer extends Unit {
    public QuantumEngineer(Game game, UUID owner) {
        super(game, "Quantum Engineer", 3, new CounterMap<>(BLUE, 3), "{Use}: Gain {2} this turn. Forecast 1.", 3, 5, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Technician);
        
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 0, text,
                () -> { game.addEnergy(controller, 2, true); game.forecast(controller, 1); })
                .setDepleting().setSlow());
    }
}
