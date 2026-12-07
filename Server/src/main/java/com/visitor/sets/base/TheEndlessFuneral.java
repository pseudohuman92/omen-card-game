package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.properties.Targetable;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Sacrifice-only ritual counters pay for a targeted discard-pile return. */
public final class TheEndlessFuneral extends Asset {
    public TheEndlessFuneral(Game game, UUID owner) {
        super(game, "The Endless Funeral", 4, new CounterMap<>(PURPLE, 3),
                "Whenever you sacrifice an allied unit, give this Asset a ritual counter.\n" +
                "{Use}, Remove three ritual counters from this Asset: Return target unit card with cost {4} or less from your discard pile to play.", owner);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice,
                event -> zone == Base.Zone.Play && event.data.get(0) instanceof Card
                        && ((Card) event.data.get(0)).hasType(Card.CardType.Unit)
                        && controller.equals(((Card) event.data.get(0)).controller),
                event -> addCounters("ritual", 1)));
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 0, text)
                .addCanActivateAdditional(() -> hasCounters("ritual", 3))
                .addAbility("Remove three ritual counters", () -> removeCounters("ritual", 3), true)
                .addTargeting(Base.Zone.Discard_Pile, this::canReturn, 1, 1,
                        "Choose an allied unit card with cost 4 or less.",
                        id -> {
                            Card target = game.getCard(id);
                            if (target != null && target.zone == Base.Zone.Discard_Pile && canReturn(target))
                                game.possessTo(controller, id, Base.Zone.Play);
                        }, false)
                .setDepleting().setSlow());
    }

    private boolean canReturn(Targetable target) {
        return target instanceof Card && ((Card) target).hasType(Card.CardType.Unit)
                && ((Card) target).zone == Base.Zone.Discard_Pile
                && controller.equals(((Card) target).controller)
                && ((Card) target).getPrintedCost() <= 4;
    }
}
