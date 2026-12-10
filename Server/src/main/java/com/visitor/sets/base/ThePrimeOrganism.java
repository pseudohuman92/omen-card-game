package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.helpers.CounterMap;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;

public final class ThePrimeOrganism extends Unit {
    public ThePrimeOrganism(Game game, UUID owner) {
        super(game, "The Prime Organism", 6, new CounterMap<>(GREEN, 4),
                "When this unit enters play, give it +1{A}/+1{H} for each other allied unit that died this turn, up to +3{A}/+3{H}.\n" +
                "Harvest: Whenever another allied unit dies, give this unit +1{A}/+1{H}.\n" +
                "Transform: This unit has at least 10{A}, excluding temporary bonuses. Transform into The Perfect Organism.",
                6, 6, owner);
        subtypes.add(Aberration);
        subtypes.add(Chimera);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                e -> zone == Base.Zone.Play && ((Card) e.data.get(0)).getId().equals(getId()),
                e -> {
                    int bonus = Math.min(3, game.getUnitDeathsThisTurn(controller));
                    if (bonus > 0) addAttackAndHealth(bonus, bonus, false);
                    requestTransformIfQualified();
                }));
        harvest(dead -> addAttackAndHealth(1, 1, false));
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
                && damagable != null && damagable.getNonTemporaryAttack() >= 10;
    }

    private void requestTransformIfQualified() {
        if (canRequestTransform()) {
            game.enqueuePendingTransform(new PendingTransform(this,
                    "base.ThePrimeOrganism", "base.ThePerfectOrganism"));
        }
    }

    @Override public void evaluateTurnEndTransformBeforeTriggers(UUID endingTurnPlayer) {
        requestTransformIfQualified();
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new ThePerfectOrganism(game, controller);
    }

}
