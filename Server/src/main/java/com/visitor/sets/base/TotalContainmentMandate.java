package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Queries;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.dsl.VictoryHooks;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;

import java.util.UUID;

/** Independent Command thresholds and an end-of-turn dominion victory. */
public final class TotalContainmentMandate extends Asset {
    public TotalContainmentMandate(Game game, UUID owner) {
        super(game, "Total Containment Mandate", 5, KnowledgeCost.yellow(3),
                "Command 3: At the start of your turn, Mobilize 1.\n" +
                "Command 5: At the end of your turn, give this Asset a dominion counter.\n" +
                "At the end of your turn, if this Asset has at least 5 dominion counters, you win the game.", owner);
        addIntrinsicKeyword(Card.Keyword.Command, false);
        TriggerDsl.onMyTurnStart(this, () -> Queries.readyAllyUnits(game, this) >= 3,
                () -> game.mobilize(controller, getId(), 1));
        TriggerDsl.onMyTurnEnd(this, () -> Queries.readyAllyUnits(game, this) >= 5,
                () -> addCounters("dominion", 1));
        VictoryHooks.atEndOfMyTurn(this, () -> hasCounters("dominion", 5));
    }
}
