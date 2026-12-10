package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;

public final class ShieldTechnician extends Unit {
    public ShieldTechnician(Game game, UUID owner) {
        super(game, "Shield Technician", 3, new CounterMap<>(YELLOW, 2),
                "When this unit enters play, give another allied unit 1{S}.\nTransform: You grant a total of at least 5{S} to other allied units while this unit is in play. Transform into Barrier Engineer.",
                2, 3, 1, owner);
        subtypes.add(Human);
        subtypes.add(Engineer);
        addIntrinsicKeyword(Transform, false);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> zone == Base.Zone.Play && event.data.get(0) == this,
                event -> {
                    if (game.getAllFrom(controller, Base.Zone.Play, this::anotherFriendlyUnit).isEmpty()) return;
                    UUID chosen = game.selectFromZone(controller, Base.Zone.Play, this::anotherFriendlyUnit,
                            1, 1, "Choose another allied unit to gain Shield 1.").get(0);
                    Card target = game.getCard(chosen);
                    if (target != null && target.zone == Base.Zone.Play && anotherFriendlyUnit(target)) {
                        MulticolorEffects.grantShield(game, controller, chosen, 1, false);
                    }
                }));
    }

    public void onAlliedUnitGrantedShield(Card target, int amount) {
        if (zone != Base.Zone.Play || getTransformProgress().isTransformed()
                || target == null || target == this || target.zone != Base.Zone.Play
                || !target.hasType(CardType.Unit) || !controller.equals(target.controller)
                || amount <= 0) {
            return;
        }
        getTransformProgress().creditEvent(amount);
        if (getTransformProgress().reached(5)) {
            game.enqueuePendingTransform(new PendingTransform(this,
                    "base.ShieldTechnician", "base.BarrierEngineer"));
        }
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new BarrierEngineer(game, controller);
    }
}
