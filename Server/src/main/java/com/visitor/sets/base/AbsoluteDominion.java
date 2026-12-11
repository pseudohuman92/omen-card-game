package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** Independent Command thresholds and an end-of-turn dominion victory. */
public final class AbsoluteDominion extends Asset {
    public AbsoluteDominion(Game game, UUID owner) {
        super(game, "Total Containment Mandate", 5, new CounterMap<>(YELLOW, 3),
                "Command 3: At the start of your turn, Mobilize 1.\n" +
                "Command 5: At the end of your turn, give this Asset a dominion counter.\n" +
                "At the end of your turn, if this Asset has at least 5 dominion counters, you win the game.", owner);
        addIntrinsicKeyword(Card.Keyword.Command, false);
        addObserver(TypedObserver.on(this, TypedFacts.TurnStarted.class, event -> zone == Base.Zone.Play && event.isPlayersTurn(controller) && readyAllies() >= 3, event -> game.mobilize(controller, getId(), 1)));
        addObserver(TypedObserver.on(this, TypedFacts.TurnEnded.class, event -> zone == Base.Zone.Play && event.isPlayersTurn(controller) && readyAllies() >= 5, event -> addCounters("dominion", 1)));
        addObserver(TypedObserver.on(this, TypedFacts.TurnEnded.class, event -> zone == Base.Zone.Play && event.isPlayersTurn(controller)
                        && hasCounters("dominion", 5), event -> claimBattlefieldVictory(() ->
                        zone == Base.Zone.Play && hasCounters("dominion", 5))));
    }

    private int readyAllies() {
        return game.getAllFrom(controller, Base.Zone.Play, candidate ->
                candidate instanceof Card && ((Card) candidate).hasType(Card.CardType.Unit)
                        && !((Card) candidate).isDepleted()).size();
    }
}
