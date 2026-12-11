package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Unit;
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
        addObserver(TypedObserver.on(this, TypedFacts.HealthDamageSurvived.class, event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && event.cardId().equals(getId()) && event.amount() > 0, event -> {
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
