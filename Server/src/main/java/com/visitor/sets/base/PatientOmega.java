package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;

/** Generated-only Transform destination; excluded from ordinary card collections. */
public final class PatientOmega extends Unit {
    public PatientOmega(Game game, UUID owner) {
        super(game, "Patient Omega", 1, new CounterMap<>(GREEN, 1), "", 2, 3, owner);
        subtypes.add(CardSubtype.Mutant);
        subtypes.add(CardSubtype.Survivor);
        adapt(1);
        regenerate(1);
    }
}
