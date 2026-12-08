package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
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
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice,
                event -> zone == Base.Zone.Play && event.data.get(0) instanceof Card
                        && ((Card) event.data.get(0)).hasType(Card.CardType.Unit)
                        && controller.equals(((Card) event.data.get(0)).controller),
                event -> addCounters("soul", 1)));
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 1, text)
                .addTargeting(Base.Zone.Play, target -> Predicates.isAllyUnit(controller).test(target)
                        && Predicates.isUnit(target), 1, 1,
                        "Sacrifice an allied unit.", game::destroy, true)
                .addAbility("Forecast 1", () -> game.forecast(controller, 1), false)
                .setDepleting().setSlow());
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
                event -> zone == Base.Zone.Play && event.playersTurnEnd(controller)
                        && hasCounters("soul", 20),
                event -> game.claimAlternateVictory(controller, () ->
                        zone == Base.Zone.Play && hasCounters("soul", 20))));
    }
}
