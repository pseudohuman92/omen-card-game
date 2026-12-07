package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.*;
import com.visitor.card.properties.Targetable;
import com.visitor.card.containers.*;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.*;
import com.visitor.protocol.Types;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.game.IllegalGameActionException.require;

public final class ShieldTechnician extends Unit {
    public ShieldTechnician(Game game, UUID owner) {
        super(game, "Shield Technician", 3, new CounterMap<>(YELLOW, 2), "When this unit enters play, give another allied unit 1{S}.", 2, 3, 1, owner);
        subtypes.add(Human);
        subtypes.add(Engineer);
        addKeyword(Transform, false);
        playable.addAfterResolveEffect(() -> {
            if (game.getAllFrom(controller, Base.Zone.Play, this::anotherFriendlyUnit).isEmpty()) return;
            UUID chosen = game.selectFromZone(controller, Base.Zone.Play, this::anotherFriendlyUnit,
                    1, 1, "Choose another allied unit to gain Shield 1.").get(0);
            Card target = game.getCard(chosen);
            if (target != null && target.zone == Base.Zone.Play) {
                target.addShield(1, false);
                if (zone == Base.Zone.Play && target != this && target.controller.equals(controller)
                        && !getTransformProgress().isTransformed()) {
                    getTransformProgress().creditEvent(1);
                    if (getTransformProgress().reached(5))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.ShieldTechnician", "base.BarrierEngineer"));
                }
            }
        });
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new BarrierEngineer(game, controller);
    }

}
