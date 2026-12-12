package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.game.PendingTransform;
import com.visitor.game.events.EventFact;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.Arrays;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;

public final class DiscardedSpecimen extends Unit {
    public DiscardedSpecimen(Game game, UUID owner) {
        super(game, "Discarded Specimen", 2, new CounterMap<>(GREEN, 1),
                "Transform: This unit has at least 4{A}, excluding temporary bonuses. Transform into Reconstituted Specimen.",
                2, 2, owner);
        subtypes.add(CardSubtype.Mutant);
        subtypes.add(CardSubtype.Experiment);
        adapt(1);
        addIntrinsicKeyword(Keyword.Transform, false);
        for (Class<? extends EventFact> factType : Arrays.asList(
                TypedFacts.CardEnteredPlay.class, TypedFacts.PermanentAttackGained.class,
                TypedFacts.CardDied.class, TypedFacts.CardMobilized.class, TypedFacts.TurnEnded.class)) {
            addObserver(TypedObserver.lifecycle(this, factType,
                    fact -> canRequestTransform(),
                    fact -> requestTransformIfQualified()));
        }
    }

    private boolean canRequestTransform() {
        return zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                && damagable != null && damagable.getNonTemporaryAttack() >= 4;
    }

    private void requestTransformIfQualified() {
        if (canRequestTransform()) {
            game.enqueuePendingTransform(new PendingTransform(this,
                    "base.DiscardedSpecimen", "base.ReconstitutedSpecimen"));
        }
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new ReconstitutedSpecimen(game, controller);
    }
}
