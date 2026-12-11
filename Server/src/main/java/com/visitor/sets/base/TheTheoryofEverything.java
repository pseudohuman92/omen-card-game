package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Asset;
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
        addObserver(TypedObserver.on(this, TypedFacts.TurnStarted.class, event -> zone == Base.Zone.Play && event.isPlayersTurn(controller), event -> game.forecast(controller, 2)));
        addObserver(TypedObserver.on(this, TypedFacts.TurnEnded.class, event -> zone == Base.Zone.Play && event.isPlayersTurn(controller)
                        && game.getKnowledgeCount(controller, BLUE) >= 15, event -> claimBattlefieldVictory(() ->
                        zone == Base.Zone.Play && game.getKnowledgeCount(controller, BLUE) >= 15)));
    }
}
