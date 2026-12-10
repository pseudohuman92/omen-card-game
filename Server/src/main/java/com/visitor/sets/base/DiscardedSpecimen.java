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

public final class DiscardedSpecimen extends Unit {
    public DiscardedSpecimen(Game game, UUID owner) {
        super(game, "Discarded Specimen", 2, new CounterMap<>(GREEN, 1),
                "Transform: This unit has at least 4{A}, excluding temporary bonuses. Transform into Reconstituted Specimen.",
                2, 2, owner);
        subtypes.add(CardSubtype.Mutant);
        subtypes.add(CardSubtype.Experiment);
        adapt(1);
        for (Event.EventType eventType : new Event.EventType[]{
                Event.EventType.Enter_Play, Event.EventType.Permanent_Attack_Gained,
                Event.EventType.Death, Event.EventType.Mobilized, Event.EventType.Turn_End}) {
            triggering.addEventChecker(EventChecker.of(game, this, eventType,
                    event -> canRequestTransform(),
                    event -> requestTransformIfQualified()));
        }
    }

    private boolean canRequestTransform() {
        return zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                && damagable != null && damagable.getNonTemporaryAttack() >= 4;
    }

    private void requestTransformIfQualified() {
        if (canRequestTransform()) {
            game.enqueuePendingTransform(new PendingTransform(this,
                    "base.DiscardedSpecimen", "base.RecoveredAberration"));
        }
    }

    @Override public void evaluateTurnEndTransformBeforeTriggers(UUID endingTurnPlayer) {
        requestTransformIfQualified();
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new RecoveredAberration(game, controller);
    }

}
