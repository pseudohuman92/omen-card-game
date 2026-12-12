package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.PURPLE;

import com.visitor.card.Card;
import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.properties.Targetable;
import com.visitor.card.types.Asset;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

/** Sacrifice-only ritual counters pay for a targeted discard-pile return. */
public final class TheEndlessFuneral extends Asset {
    public TheEndlessFuneral(Game game, UUID owner) {
        super(game, "The Endless Funeral", 4, KnowledgeCost.purple(3),
                "Whenever you sacrifice an allied unit, give this Asset a ritual counter.\n"
                        + "{Use}, Remove three ritual counters from this Asset: Return target unit card with cost {4} or less from your discard pile to play.", owner);
        TriggerDsl.onWhenInPlay(
                this,
                TypedFacts.CardSacrificed.class,
                event -> event.wasUnit() && controller.equals(event.before().controllerId()),
                event -> addCounters("ritual", 1));
        activatable.addActivatedAbility(
                Ability.slow(this, 0, text)
                        .depleting()
                        .condition(() -> hasCounters("ritual", 3))
                        .target(Targets.inZone(Base.Zone.Discard_Pile, "Choose an allied unit card with cost 4 or less.",
                                (src, target) -> canReturn(target)),
                                id -> {
                                    Card target = game.getCard(id);
                                    if (target != null && target.zone == Base.Zone.Discard_Pile && canReturn(target)) {
                                        game.possessTo(controller, id, Base.Zone.Play);
                                    }
                                })
                        .build()
                        .addAbility("Remove three ritual counters", () -> removeCounters("ritual", 3), true));
    }

    private boolean canReturn(Targetable target) {
        return target instanceof Card && ((Card) target).hasType(Card.CardType.Unit)
                && ((Card) target).zone == Base.Zone.Discard_Pile
                && controller.equals(((Card) target).controller)
                && ((Card) target).getPrintedCost() <= 4;
    }
}
