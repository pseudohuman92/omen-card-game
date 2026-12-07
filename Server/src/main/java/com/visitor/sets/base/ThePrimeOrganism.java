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
        super(game, "The Prime Organism", 6, new CounterMap<>(GREEN, 4), "When this unit enters play, give it +1{A}/+1{H} for each other friendly unit that died this " +
                "turn, up to +3{A}/+3{H}.\n" +
                "Graft: When this unit dies, give another allied unit +3{A}/+3{H}.", 6, 6, owner);
        subtypes.add(Aberration);
        subtypes.add(Chimera);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                e -> ((Card) e.data.get(0)).getId().equals(getId()),
                e -> {
                    int bonus = Math.min(3, game.getUnitDeathsThisTurn(controller));
                    addAttackAndHealth(bonus, bonus, false);
                }));
        graft(3, 3);
        addKeyword(Keyword.Transform, false);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
                event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && damagable.getNonTemporaryAttack() >= 10,
                event -> game.enqueuePendingTransform(new PendingTransform(this,
                        "base.ThePrimeOrganism", "base.ThePerfectOrganism"))));
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new ThePerfectOrganism(game, controller);
    }

}
