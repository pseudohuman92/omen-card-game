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

public final class PatientZero extends Unit {
    public PatientZero(Game game, UUID owner) {
        super(game, "Patient Zero", 1, new CounterMap<>(GREEN, 1),
                "Transform: This unit survives actual Health damage on three different turns. Transform into Patient Omega.",
                1, 2, owner);
        addIntrinsicKeyword(com.visitor.card.Card.Keyword.Transform, false);
        subtypes.add(CardSubtype.Mutant);
        subtypes.add(CardSubtype.Survivor);
        adapt(1);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Health_Damage_Survived,
                event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && event.data.get(0) == this && (Integer) event.data.get(1) > 0,
                event -> {
                    if (getTransformProgress().creditQualifiedTurn(game.currentGlobalTurn(), true)
                            && getTransformProgress().reached(3))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.PatientZero", "base.PatientOmega"));
                }));
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new PatientOmega(game, controller);
    }

}
