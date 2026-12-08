package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** Independent Command thresholds and an end-of-turn dominion victory. */
public final class AbsoluteDominion extends Asset {
    public AbsoluteDominion(Game game, UUID owner) {
        super(game, "Absolute Dominion", 5, new CounterMap<>(YELLOW, 3),
                "Command 3: At the start of your turn, Mobilize 1.\n" +
                "Command 5: At the end of your turn, give this Asset a dominion counter.\n" +
                "At the end of your turn, if this Asset has at least 5 dominion counters, you win the game.", owner);
        addKeyword(Card.Keyword.Command, false);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_Start,
                event -> zone == Base.Zone.Play && event.playersTurnStart(controller) && readyAllies() >= 3,
                event -> game.mobilize(controller, getId(), 1)));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
                event -> zone == Base.Zone.Play && event.playersTurnEnd(controller) && readyAllies() >= 5,
                event -> addCounters("dominion", 1)));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
                event -> zone == Base.Zone.Play && event.playersTurnEnd(controller)
                        && hasCounters("dominion", 5),
                event -> game.claimAlternateVictory(controller, () ->
                        zone == Base.Zone.Play && hasCounters("dominion", 5))));
    }

    private int readyAllies() {
        return game.getAllFrom(controller, Base.Zone.Play, candidate ->
                candidate instanceof Card && ((Card) candidate).hasType(Card.CardType.Unit)
                        && !((Card) candidate).isDepleted()).size();
    }
}
