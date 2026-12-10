package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** Generated-only concrete Transform destination. */
public final class BarrierEngineer extends Unit {
    public BarrierEngineer(Game game, UUID owner) {
        super(game, "Barrier Engineer", 3, new CounterMap<>(YELLOW, 2), "When this unit enters play, give another allied unit 1{S}.\n{1}, {Use}: Give another allied unit 1{S}.", 3, 4, 2, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Engineer);

        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> event.data.get(0) instanceof Card
                        && ((Card) event.data.get(0)).getId().equals(getId()),
                event -> {
                    if (game.getAllFrom(controller, Base.Zone.Play,
                            target -> Predicates.isAllyUnit(controller).test(target)
                                    && !target.getId().equals(getId())).isEmpty()) return;
                    UUID chosen = game.selectFromZone(controller, Base.Zone.Play,
                            target -> Predicates.isAllyUnit(controller).test(target)
                                    && !target.getId().equals(getId()),
                            1, 1, "Choose another allied unit to gain Shield 1.").get(0);
                    com.visitor.sets.MulticolorEffects.grantShield(game, controller, chosen, 1, false);
                }));
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 1,
                "{1}, {Use}: Give another allied unit 1{S}.")
                .addTargeting(Base.Zone.Both_Play,
                        target -> Predicates.isAllyUnit(controller).test(target)
                                && !target.getId().equals(getId()),
                        1, 1, "Choose another allied unit.", id -> com.visitor.sets.MulticolorEffects.grantShield(game, controller, id, 1, false), false)
                .setDepleting().setSlow());
    }
}
