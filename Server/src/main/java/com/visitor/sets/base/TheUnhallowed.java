package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.PURPLE;

import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Game;
import java.util.UUID;

/** Generated-only Transform destination. */
public final class TheUnhallowed extends Unit {
    public TheUnhallowed(Game game, UUID owner) {
        super(game, "The Unhallowed", 2, KnowledgeCost.purple(2),
                "Whenever you sacrifice an allied unit, your opponent loses 2{H} and you gain 2{H}.\n"
                        + "{Use}, Sacrifice another allied unit: Draw a card.", 5, 5, 0, owner);
        subtypes.add(CardSubtype.Demon);
        subtypes.add(CardSubtype.Entity);
        addIntrinsicKeyword(Keyword.Deadly, false);
        addIntrinsicKeyword(Keyword.Drain, false);
        Ability.slow(this, 0, "{Use}, Sacrifice another allied unit: Draw a card.")
                .depleting()
                .cost(Targets.otherAllyUnit("Choose another allied unit to sacrifice."), game::destroy)
                .effect(() -> game.draw(controller, 1))
                .register();
        TriggerDsl.onWhenInPlay(
                this,
                TypedFacts.CardSacrificed.class,
                event -> event.wasUnit()
                        && event.before().controllerId().equals(controller)
                        && !event.cardId().equals(getId()),
                event -> {
                    game.loseHealth(game.getOpponentId(controller), 2);
                    game.gainHealth(controller, 2);
                });
    }
}
