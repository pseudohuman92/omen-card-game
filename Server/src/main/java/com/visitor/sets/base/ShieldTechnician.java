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
        super(game, "Shield Technician", 3, new CounterMap<>(YELLOW, 2),
                "When this unit enters play, give another allied unit 1{S}.\nTransform: You grant a total of at least 5{S} to other allied units while this unit is in play. Transform into Barrier Engineer.",
                2, 3, 1, owner);
        subtypes.add(Human);
        subtypes.add(Engineer);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Shield_Granted,
                event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && event.data.size() >= 2 && event.data.get(0) instanceof Card
                        && event.data.get(0) != this
                        && ((Card) event.data.get(0)).zone == Base.Zone.Play
                        && ((Card) event.data.get(0)).hasType(CardType.Unit)
                        && controller.equals(((Card) event.data.get(0)).controller)
                        && (Integer) event.data.get(1) > 0,
                event -> {
                    getTransformProgress().creditEvent((Integer) event.data.get(1));
                    if (getTransformProgress().reached(5))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.ShieldTechnician", "base.BarrierEngineer"));
                }));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> zone == Base.Zone.Play && event.data.get(0) == this,
                event -> {
                    if (game.getAllFrom(controller, Base.Zone.Play, this::anotherFriendlyUnit).isEmpty()) return;
                    UUID chosen = game.selectFromZone(controller, Base.Zone.Play, this::anotherFriendlyUnit,
                            1, 1, "Choose another allied unit to gain Shield 1.").get(0);
                    Card target = game.getCard(chosen);
                    if (target != null && target.zone == Base.Zone.Play && anotherFriendlyUnit(target)) {
                        target.addShield(1, false);
                    }
                }));
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new BarrierEngineer(game, controller);
    }

}
