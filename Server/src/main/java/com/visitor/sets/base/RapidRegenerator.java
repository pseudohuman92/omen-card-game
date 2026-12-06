package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.helpers.CounterMap;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;

public final class RapidRegenerator extends Unit {
    public RapidRegenerator(Game game, UUID owner) {
        super(game, "Rapid Regenerator", 3, new CounterMap<>(GREEN, 2), "", 2, 4, owner);
        subtypes.add(CardSubtype.Mutant);
        subtypes.add(CardSubtype.Regenerator);
        regenerate(2);
        adapt(1);
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new ImmortalMutant(game, controller);
    }

}
