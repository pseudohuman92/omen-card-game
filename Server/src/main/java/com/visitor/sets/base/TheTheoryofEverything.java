package com.visitor.sets.base;

import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;

/** Forecast at upkeep and win only at the controller's end-of-turn checkpoint. */
public final class TheTheoryofEverything extends Asset {
    public TheTheoryofEverything(Game game, UUID owner) {
        super(game, "The Theory of Everything", 5, new CounterMap<>(BLUE, 4),
                "At the start of your turn, Forecast 2.\n" +
                "At the end of your turn, if you have at least 15{B}, you win the game.", owner);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_Start,
                event -> zone == Base.Zone.Play && event.playersTurnStart(controller),
                event -> game.forecast(controller, 2)));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
                event -> zone == Base.Zone.Play && event.playersTurnEnd(controller)
                        && game.getKnowledgeCount(controller, BLUE) >= 15,
                event -> game.claimAlternateVictory(controller, () ->
                        zone == Base.Zone.Play && game.getKnowledgeCount(controller, BLUE) >= 15)));
    }
}
