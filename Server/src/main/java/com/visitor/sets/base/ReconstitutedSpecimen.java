package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;

/** Generated-only Transform destination; excluded from ordinary card collections. */
public final class ReconstitutedSpecimen extends Unit {
    public ReconstitutedSpecimen(Game game, UUID owner) {
        super(game, "Reconstituted Specimen", 2, new CounterMap<>(GREEN, 1), "", 3, 3, owner);
        subtypes.add(CardSubtype.Mutant);
        subtypes.add(CardSubtype.Experiment);
        adapt(1);
        addIntrinsicKeyword(Keyword.Trample, false);
    }
}
