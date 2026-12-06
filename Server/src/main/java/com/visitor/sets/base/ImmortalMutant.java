package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;

/** Generated-only Transform destination; excluded from ordinary card collections. */
public final class ImmortalMutant extends Unit {
    public ImmortalMutant(Game game, UUID owner) {
        super(game, "Undying Mutant", 3, new CounterMap<>(GREEN, 2), "", 3, 5, owner);
        subtypes.add(CardSubtype.Mutant);
        subtypes.add(CardSubtype.Regenerator);
        regenerate(3);
        adapt(1);
        addIntrinsicKeyword(Keyword.Trample, false);
    }
}
