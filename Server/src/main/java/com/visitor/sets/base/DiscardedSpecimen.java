package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.helpers.CounterMap;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;

public final class DiscardedSpecimen extends Unit {
    public DiscardedSpecimen(Game game, UUID owner) {
        super(game, "Discarded Specimen", 2, new CounterMap<>(GREEN, 1), "Graft: When this unit dies, give another allied unit +1{A}/+1{H}.", 2, 2, owner);
        subtypes.add(CardSubtype.Mutant);
        subtypes.add(CardSubtype.Experiment);
        graft(1, 1);
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new RecoveredAberration(game, controller);
    }

}
