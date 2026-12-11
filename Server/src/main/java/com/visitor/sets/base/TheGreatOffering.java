package com.visitor.sets.base;

import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.dsl.VictoryHooks;
import com.visitor.card.types.Asset;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Game;

import java.util.UUID;

/** Soul counters count actual sacrifices, including this Asset's activation cost. */
public final class TheGreatOffering extends Asset {
    public TheGreatOffering(Game game, UUID owner) {
        super(game, "The Great Offering", 4, KnowledgeCost.purple(3),
                "Whenever you sacrifice an allied unit, give this Asset a soul counter.\n" +
                "{1}, {Use}, Sacrifice an allied unit: Forecast 1.\n" +
                "At the end of your turn, if this Asset has at least 14 soul counters, you win the game.", owner);
        TriggerDsl.onWhenInPlay(this, TypedFacts.CardSacrificed.class,
                event -> event.wasUnit() && controller.equals(event.before().controllerId()),
                event -> addCounters("soul", 1));
        Ability.slow(this, 1, text)
                .depleting()
                .cost(Targets.allyUnit("Sacrifice an allied unit."), game::destroy)
                .effect(() -> game.forecast(controller, 1))
                .register();
        VictoryHooks.atEndOfMyTurn(this, () -> hasCounters("soul", 14));
    }
}
