package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Soul counters count actual sacrifices, including this Asset's activation cost. */
public final class TheGreatOffering extends Asset {
    public TheGreatOffering(Game game, UUID owner) {
        super(game, "The Great Offering", 4, new CounterMap<>(PURPLE, 3),
                "Whenever you sacrifice an allied unit, give this Asset a soul counter.\n" +
                "{1}, {Use}, Sacrifice an allied unit: Forecast 1.\n" +
                "At the end of your turn, if this Asset has at least 20 soul counters, you win the game.", owner);
        addObserver(TypedObserver.on(this, TypedFacts.CardSacrificed.class, event -> zone == Base.Zone.Play && event.wasUnit()
                        && controller.equals(event.before().controllerId()), event -> addCounters("soul", 1)));
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 1, text)
                .addTargeting(Base.Zone.Play, target -> Predicates.isAllyUnit(controller).test(target)
                        && Predicates.isUnit(target), 1, 1,
                        "Sacrifice an allied unit.", game::destroy, true)
                .addAbility("Forecast 1", () -> game.forecast(controller, 1), false)
                .setDepleting().setSlow());
        addObserver(TypedObserver.on(this, TypedFacts.TurnEnded.class, event -> zone == Base.Zone.Play && event.isPlayersTurn(controller)
                        && hasCounters("soul", 20), event -> claimBattlefieldVictory(() ->
                        zone == Base.Zone.Play && hasCounters("soul", 20))));
    }
}
