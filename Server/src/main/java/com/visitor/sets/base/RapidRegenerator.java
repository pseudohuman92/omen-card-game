package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.helpers.CounterMap;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;

public final class RapidRegenerator extends Unit {
    public RapidRegenerator(Game game, UUID owner) {
        super(game, "Regenerative Mutant", 3, new CounterMap<>(GREEN, 2),
                "Transform: This unit has healed a total of at least 6 damage while in play. Transform into Undying Mutant.",
                2, 3, owner);
        addIntrinsicKeyword(com.visitor.card.Card.Keyword.Transform, false);
        subtypes.add(CardSubtype.Mutant);
        subtypes.add(CardSubtype.Regenerator);
        regenerate(2);
        adapt(1);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Health_Healed,
                event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && event.data.get(0) == this && (Integer) event.data.get(1) > 0,
                event -> {
                    getTransformProgress().creditEvent((Integer) event.data.get(1));
                    if (getTransformProgress().reached(6))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.RapidRegenerator", "base.ImmortalMutant"));
                }));
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new ImmortalMutant(game, controller);
    }

}
